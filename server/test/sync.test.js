import { test } from "node:test";
import assert from "node:assert/strict";
import { openDatabase, RecipeStore } from "../src/store.js";
import { createServer } from "../src/app.js";

const TOKEN = "test-token";

async function withServer(run) {
  const db = openDatabase(":memory:");
  const store = new RecipeStore(db);
  const server = createServer({ token: TOKEN, store });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const { port } = server.address();
  const base = `http://127.0.0.1:${port}`;
  try {
    await run({ base, store });
  } finally {
    await new Promise((resolve) => server.close(resolve));
    db.close();
  }
}

function authHeaders(extra = {}) {
  return { authorization: `Bearer ${TOKEN}`, ...extra };
}

function recipe(id, overrides = {}) {
  return {
    id,
    title: "Pancakes",
    ingredients: "Flour\nMilk\nEggs",
    instructions: "Mix and cook.",
    createdAt: "2026-01-01T00:00:00.000Z",
    updatedAt: "2026-01-01T00:00:00.000Z",
    ...overrides,
  };
}

test("health is public and reports a cursor", async () => {
  await withServer(async ({ base }) => {
    const res = await fetch(`${base}/health`);
    assert.equal(res.status, 200);
    assert.deepEqual(await res.json(), { status: "ok", cursor: 0 });
  });
});

test("recipe routes require a bearer token", async () => {
  await withServer(async ({ base }) => {
    const res = await fetch(`${base}/recipes`);
    assert.equal(res.status, 401);

    const bad = await fetch(`${base}/recipes`, {
      headers: { authorization: "Bearer wrong" },
    });
    assert.equal(bad.status, 401);
  });
});

test("a put creates a recipe that shows up for a fresh cursor", async () => {
  await withServer(async ({ base }) => {
    const put = await fetch(`${base}/recipes/r1`, {
      method: "PUT",
      headers: authHeaders({ "content-type": "application/json" }),
      body: JSON.stringify(recipe("r1")),
    });
    assert.equal(put.status, 200);
    const putBody = await put.json();
    assert.equal(putBody.applied, true);
    assert.equal(putBody.cursor, 1);

    const list = await fetch(`${base}/recipes?since=0`, { headers: authHeaders() });
    const listBody = await list.json();
    assert.equal(listBody.cursor, 1);
    assert.equal(listBody.recipes.length, 1);
    assert.equal(listBody.recipes[0].title, "Pancakes");
    assert.equal(listBody.recipes[0].deleted, false);

    const empty = await fetch(`${base}/recipes?since=1`, { headers: authHeaders() });
    assert.deepEqual(await empty.json(), { cursor: 1, recipes: [] });
  });
});

test("newer updates win and older updates are ignored", async () => {
  await withServer(async ({ base }) => {
    const url = `${base}/recipes/r1`;
    const headers = authHeaders({ "content-type": "application/json" });

    await fetch(url, { method: "PUT", headers, body: JSON.stringify(recipe("r1")) });

    const newer = await fetch(url, {
      method: "PUT",
      headers,
      body: JSON.stringify(
        recipe("r1", {
          title: "Better Pancakes",
          updatedAt: "2026-02-01T00:00:00.000Z",
        }),
      ),
    });
    assert.equal((await newer.json()).applied, true);

    const older = await fetch(url, {
      method: "PUT",
      headers,
      body: JSON.stringify(
        recipe("r1", {
          title: "Stale Pancakes",
          updatedAt: "2025-12-01T00:00:00.000Z",
        }),
      ),
    });
    const olderBody = await older.json();
    assert.equal(olderBody.applied, false);
    assert.equal(olderBody.recipe.title, "Better Pancakes");

    const list = await fetch(`${base}/recipes?since=0`, { headers: authHeaders() });
    const listBody = await list.json();
    assert.equal(listBody.recipes.length, 1);
    assert.equal(listBody.recipes[0].title, "Better Pancakes");
  });
});

test("a delete leaves a tombstone visible to other clients", async () => {
  await withServer(async ({ base }) => {
    const url = `${base}/recipes/r1`;
    const headers = authHeaders({ "content-type": "application/json" });
    await fetch(url, { method: "PUT", headers, body: JSON.stringify(recipe("r1")) });

    const del = await fetch(url, { method: "DELETE", headers: authHeaders() });
    assert.equal(del.status, 200);
    const delBody = await del.json();
    assert.equal(delBody.recipe.deleted, true);
    assert.equal(delBody.cursor, 2);

    const list = await fetch(`${base}/recipes?since=1`, { headers: authHeaders() });
    const listBody = await list.json();
    assert.equal(listBody.recipes.length, 1);
    assert.equal(listBody.recipes[0].deleted, true);
  });
});

test("invalid input is rejected with 400", async () => {
  await withServer(async ({ base }) => {
    const res = await fetch(`${base}/recipes/r1`, {
      method: "PUT",
      headers: authHeaders({ "content-type": "application/json" }),
      body: JSON.stringify(recipe("r1", { title: "   " })),
    });
    assert.equal(res.status, 400);
  });
});
