import { createServer as createHttpServer } from "node:http";
import { timingSafeEqual } from "node:crypto";
import { ValidationError, parseRecipeInput } from "./store.js";

const MAX_BODY_BYTES = 1_000_000;

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "content-length": Buffer.byteLength(body),
  });
  res.end(body);
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        reject(new HttpError(413, "request body too large"));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      const raw = Buffer.concat(chunks).toString("utf8");
      if (raw.trim().length === 0) {
        resolve({});
        return;
      }
      try {
        resolve(JSON.parse(raw));
      } catch {
        reject(new HttpError(400, "invalid JSON body"));
      }
    });
    req.on("error", reject);
  });
}

function authorized(req, token) {
  const header = req.headers.authorization ?? "";
  const prefix = "Bearer ";
  if (!header.startsWith(prefix)) {
    return false;
  }
  const provided = Buffer.from(header.slice(prefix.length));
  const expected = Buffer.from(token);
  if (provided.length !== expected.length) {
    return false;
  }
  return timingSafeEqual(provided, expected);
}

function parseSince(rawValue) {
  if (rawValue === null) {
    return 0;
  }
  const parsed = Number(rawValue);
  if (!Number.isInteger(parsed) || parsed < 0) {
    throw new HttpError(400, '"since" must be a non-negative integer');
  }
  return parsed;
}

export function createServer({ token, store }) {
  if (!token) {
    throw new Error("A sync token is required");
  }

  return createHttpServer(async (req, res) => {
    try {
      const url = new URL(req.url ?? "/", "http://localhost");
      const { pathname } = url;

      if (req.method === "GET" && pathname === "/health") {
        sendJson(res, 200, { status: "ok", cursor: store.maxSeq() });
        return;
      }

      if (pathname === "/recipes" || pathname.startsWith("/recipes/")) {
        if (!authorized(req, token)) {
          sendJson(res, 401, { error: "unauthorized" });
          return;
        }
      }

      if (pathname === "/recipes" && req.method === "GET") {
        const since = parseSince(url.searchParams.get("since"));
        sendJson(res, 200, {
          cursor: store.maxSeq(),
          recipes: store.listSince(since),
        });
        return;
      }

      const match = pathname.match(/^\/recipes\/([^/]+)$/);
      if (match) {
        const id = decodeURIComponent(match[1]);

        if (req.method === "PUT") {
          const body = await readJson(req);
          const input = parseRecipeInput(body, id);
          const { recipe, applied } = store.upsert(input);
          sendJson(res, 200, { cursor: store.maxSeq(), applied, recipe });
          return;
        }

        if (req.method === "DELETE") {
          const recipe = store.remove(id);
          if (!recipe) {
            sendJson(res, 404, { error: "not found" });
            return;
          }
          sendJson(res, 200, { cursor: store.maxSeq(), recipe });
          return;
        }
      }

      sendJson(res, 404, { error: "not found" });
    } catch (error) {
      if (error instanceof HttpError) {
        sendJson(res, error.status, { error: error.message });
        return;
      }
      if (error instanceof ValidationError) {
        sendJson(res, 400, { error: error.message });
        return;
      }
      console.error(error);
      sendJson(res, 500, { error: "internal error" });
    }
  });
}
