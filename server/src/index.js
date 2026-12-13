import { networkInterfaces } from "node:os";
import { openDatabase, RecipeStore } from "./store.js";
import { createServer } from "./app.js";

try {
  process.loadEnvFile(new URL("../.env", import.meta.url));
} catch {
  // No .env file; fall back to the process environment.
}

const token = process.env.SYNC_TOKEN;
if (!token) {
  console.error(
    "SYNC_TOKEN is not set. Copy server/.env.example to server/.env and set a long random token.",
  );
  process.exit(1);
}

const port = Number(process.env.SYNC_PORT ?? 8787);
const host = process.env.SYNC_HOST ?? "0.0.0.0";
const dbPath = process.env.DB_PATH ?? "./data/recipes.db";

const db = openDatabase(dbPath);
const store = new RecipeStore(db);
const server = createServer({ token, store });

function lanAddresses() {
  return Object.values(networkInterfaces())
    .flat()
    .filter((iface) => iface && iface.family === "IPv4" && !iface.internal)
    .map((iface) => iface.address);
}

server.listen(port, host, () => {
  console.log(`Receipe sync server listening on ${host}:${port}`);
  console.log(`Database: ${dbPath}`);
  if (host === "0.0.0.0") {
    for (const address of lanAddresses()) {
      console.log(`  LAN: http://${address}:${port}`);
    }
  } else {
    console.log(`  LAN: http://${host}:${port}`);
  }
});

function shutdown() {
  server.close(() => {
    db.close();
    process.exit(0);
  });
}

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
