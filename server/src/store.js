import { DatabaseSync } from "node:sqlite";
import { mkdirSync } from "node:fs";
import { dirname } from "node:path";

const MAX_TITLE = 500;
const MAX_INGREDIENTS = 20_000;
const MAX_INSTRUCTIONS = 50_000;
const MAX_ID = 128;

export function openDatabase(path) {
  if (path !== ":memory:") {
    mkdirSync(dirname(path), { recursive: true });
  }

  const db = new DatabaseSync(path);
  db.exec("PRAGMA journal_mode = WAL;");
  db.exec(`
    CREATE TABLE IF NOT EXISTS recipes (
      id TEXT PRIMARY KEY,
      title TEXT NOT NULL,
      ingredients TEXT NOT NULL DEFAULT '',
      instructions TEXT NOT NULL DEFAULT '',
      created_at TEXT NOT NULL,
      updated_at TEXT NOT NULL,
      deleted INTEGER NOT NULL DEFAULT 0,
      seq INTEGER NOT NULL
    );
  `);
  db.exec("CREATE INDEX IF NOT EXISTS idx_recipes_seq ON recipes(seq);");
  return db;
}

export class ValidationError extends Error {}

function requireString(value, field, max) {
  if (typeof value !== "string") {
    throw new ValidationError(`"${field}" must be a string`);
  }
  if (value.length > max) {
    throw new ValidationError(`"${field}" exceeds ${max} characters`);
  }
  return value;
}

function requireDate(value, field, fallback) {
  if (value === undefined || value === null) {
    return fallback;
  }
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) {
    throw new ValidationError(`"${field}" must be an ISO-8601 date`);
  }
  return parsed.toISOString();
}

export function parseRecipeInput(body, id) {
  if (typeof id !== "string" || id.length === 0 || id.length > MAX_ID) {
    throw new ValidationError(`"id" must be 1-${MAX_ID} characters`);
  }
  if (body === null || typeof body !== "object" || Array.isArray(body)) {
    throw new ValidationError("body must be a JSON object");
  }
  if (body.id !== undefined && body.id !== id) {
    throw new ValidationError(`"id" in body must match the URL`);
  }

  const updatedAt = requireDate(body.updatedAt, "updatedAt", new Date().toISOString());
  const createdAt = requireDate(body.createdAt, "createdAt", updatedAt);
  const deleted = body.deleted === true;

  const title = requireString(body.title ?? "", "title", MAX_TITLE).trim();
  if (!deleted && title.length === 0) {
    throw new ValidationError(`"title" is required`);
  }

  const ingredients = requireString(body.ingredients ?? "", "ingredients", MAX_INGREDIENTS);
  const instructions = requireString(
    body.instructions ?? "",
    "instructions",
    MAX_INSTRUCTIONS,
  );

  return { id, title, ingredients, instructions, createdAt, updatedAt, deleted };
}

function toWire(row) {
  return {
    id: row.id,
    title: row.title,
    ingredients: row.ingredients,
    instructions: row.instructions,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
    deleted: row.deleted === 1,
  };
}

export class RecipeStore {
  constructor(db) {
    this.db = db;
  }

  maxSeq() {
    const row = this.db
      .prepare("SELECT COALESCE(MAX(seq), 0) AS seq FROM recipes")
      .get();
    return row.seq;
  }

  listSince(since) {
    const rows = this.db
      .prepare("SELECT * FROM recipes WHERE seq > ? ORDER BY seq ASC")
      .all(since);
    return rows.map(toWire);
  }

  get(id) {
    const row = this.db.prepare("SELECT * FROM recipes WHERE id = ?").get(id);
    return row ? toWire(row) : null;
  }

  upsert(input) {
    this.db.exec("BEGIN IMMEDIATE");
    try {
      const existing = this.db
        .prepare("SELECT * FROM recipes WHERE id = ?")
        .get(input.id);

      if (existing && existing.updated_at > input.updatedAt) {
        this.db.exec("COMMIT");
        return { recipe: toWire(existing), applied: false };
      }

      const seq = this.maxSeq() + 1;
      this.db
        .prepare(
          `INSERT INTO recipes (id, title, ingredients, instructions, created_at, updated_at, deleted, seq)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             title = excluded.title,
             ingredients = excluded.ingredients,
             instructions = excluded.instructions,
             created_at = excluded.created_at,
             updated_at = excluded.updated_at,
             deleted = excluded.deleted,
             seq = excluded.seq`,
        )
        .run(
          input.id,
          input.title,
          input.ingredients,
          input.instructions,
          input.createdAt,
          input.updatedAt,
          input.deleted ? 1 : 0,
          seq,
        );

      this.db.exec("COMMIT");
      return { recipe: { ...input }, applied: true };
    } catch (error) {
      this.db.exec("ROLLBACK");
      throw error;
    }
  }

  remove(id) {
    this.db.exec("BEGIN IMMEDIATE");
    try {
      const existing = this.get(id);
      if (!existing) {
        this.db.exec("COMMIT");
        return null;
      }

      const seq = this.maxSeq() + 1;
      const updatedAt = new Date().toISOString();
      this.db
        .prepare(
          "UPDATE recipes SET deleted = 1, updated_at = ?, seq = ? WHERE id = ?",
        )
        .run(updatedAt, seq, id);

      this.db.exec("COMMIT");
      return { ...existing, deleted: true, updatedAt };
    } catch (error) {
      this.db.exec("ROLLBACK");
      throw error;
    }
  }
}
