import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

class MockKV {
  constructor() {
    this.store = new Map();
  }
  async get(key) {
    return this.store.has(key) ? this.store.get(key) : null;
  }
  async put(key, value) {
    this.store.set(key, String(value));
  }
  async delete(key) {
    this.store.delete(key);
  }
  async list({ prefix = "", limit = 100, cursor } = {}) {
    const all = Array.from(this.store.keys()).filter((k) => k.startsWith(prefix)).sort();
    const start = cursor ? Number(cursor) : 0;
    const slice = all.slice(start, start + limit);
    const next = start + slice.length;
    return {
      keys: slice.map((name) => ({ name })),
      list_complete: next >= all.length,
      cursor: next < all.length ? String(next) : undefined,
    };
  }
}

function makeEnv() {
  return { DEVICE_TOKEN: "test-token", SYNC_KV: new MockKV() };
}

async function call(env, method, path, body, token) {
  const headers = { "Content-Type": "application/json" };
  if (token !== undefined) headers.Authorization = "Bearer " + token;
  const init = { method, headers };
  if (body !== undefined) init.body = typeof body === "string" ? body : JSON.stringify(body);
  const res = await worker.fetch(new Request("http://local" + path, init), env);
  const text = await res.text();
  let json = null;
  try { json = JSON.parse(text); } catch {}
  return { status: res.status, json, text };
}

test("health is public", async () => {
  const env = makeEnv();
  const r = await call(env, "GET", "/health");
  assert.equal(r.status, 200);
  assert.equal(r.json.ok, true);
});

test("pending requires the device token", async () => {
  const env = makeEnv();
  assert.equal((await call(env, "GET", "/pending")).status, 401);
  assert.equal((await call(env, "GET", "/pending", undefined, "wrong")).status, 401);
  assert.equal((await call(env, "GET", "/pending", undefined, "test-token")).status, 200);
});

test("missing DEVICE_TOKEN secret fails closed with 500", async () => {
  const env = { SYNC_KV: new MockKV() };
  const r = await call(env, "GET", "/pending", undefined, "anything");
  assert.equal(r.status, 500);
  assert.equal(r.json.error.code, "server_not_configured");
});

test("MCP initialize and tools/list expose add_note and add_task", async () => {
  const env = makeEnv();
  const init = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "initialize",
    params: { protocolVersion: "2025-03-26", capabilities: {}, clientInfo: { name: "t", version: "1" } },
  }, "test-token");
  assert.equal(init.status, 200);
  assert.equal(init.json.result.serverInfo.name, "yaddasht-sync");

  const list = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 2, method: "tools/list", params: {},
  }, "test-token");
  const names = list.json.result.tools.map((t) => t.name);
  assert.deepEqual(names.sort(), ["add_note", "add_task"]);
});

test("MCP add_note then pending returns the FullBackup-shaped note", async () => {
  const env = makeEnv();
  const added = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "tools/call",
    params: { name: "add_note", arguments: { title: "تست", body: "متن یادداشت آزمایشی" } },
  }, "test-token");
  assert.equal(added.status, 200);
  assert.equal(added.json.result.isError, false);
  const remoteId = added.json.result.structuredContent.remote_id;
  assert.match(remoteId, /^[0-9a-f-]{36}$/);

  const pending = await call(env, "GET", "/pending", undefined, "test-token");
  assert.equal(pending.json.items.length, 1);
  const item = pending.json.items[0];
  assert.equal(item.remote_id, remoteId);
  assert.equal(item.type, "note");
  assert.equal(item.data.title, "تست");
  assert.equal(item.data.body, "متن یادداشت آزمایشی");
  assert.equal(item.data.pinned, false);
});

test("MCP add_task converts an ISO due time to epoch ms", async () => {
  const env = makeEnv();
  const added = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "tools/call",
    params: {
      name: "add_task",
      arguments: { title: "وظیفه آزمایشی", dueAt: "2026-12-20T09:00:00+03:30", priority: "high" },
    },
  }, "test-token");
  assert.equal(added.json.result.isError, false);

  const pending = await call(env, "GET", "/pending", undefined, "test-token");
  const task = pending.json.items[0];
  assert.equal(task.type, "task");
  assert.equal(task.data.dueDate, Date.parse("2026-12-20T09:00:00+03:30"));
  assert.equal(task.data.priority, "HIGH");
  assert.equal(task.data.isCompleted, false);
});

test("MCP validation errors are tool errors, not crashes", async () => {
  const env = makeEnv();
  const r = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "tools/call",
    params: { name: "add_note", arguments: { title: "بدون متن" } },
  }, "test-token");
  assert.equal(r.status, 200);
  assert.equal(r.json.result.isError, true);
});

test("MCP queued task + ack removes the pending item idempotently", async () => {
  const env = makeEnv();
  const created = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "tools/call",
    params: { name: "add_task", arguments: { title: "کار Wabi", dueAt: 1760000000000 } },
  }, "test-token");
  assert.equal(created.status, 200);
  assert.equal(created.json.result.isError, false);
  const remoteId = created.json.result.structuredContent.remote_id;

  let pending = await call(env, "GET", "/pending", undefined, "test-token");
  assert.equal(pending.json.items.length, 1);

  const ack = await call(env, "POST", "/ack", { remote_ids: [remoteId] }, "test-token");
  assert.equal(ack.status, 200);
  assert.equal(ack.json.acked, 1);

  pending = await call(env, "GET", "/pending", undefined, "test-token");
  assert.equal(pending.json.items.length, 0);

  // Ack again: still ok, nothing breaks.
  const ack2 = await call(env, "POST", "/ack", { remote_id: remoteId }, "test-token");
  assert.equal(ack2.status, 200);
});

test("REST validation: task without title is 400", async () => {
  const env = makeEnv();
  const r = await call(env, "POST", "/tasks", { description: "no title" }, "test-token");
  assert.equal(r.status, 400);
});

test("unknown path is 404 and wrong method is 405", async () => {
  const env = makeEnv();
  assert.equal((await call(env, "GET", "/nope", undefined, "test-token")).status, 404);
  assert.equal((await call(env, "DELETE", "/pending", undefined, "test-token")).status, 405);
});

test("REST upload stores a permanent item that is not pending and survives ack", async () => {
  const env = makeEnv();
  const created = await call(env, "POST", "/notes", { title: "موجود", body: "یادداشت قدیمی" }, "test-token");
  assert.equal(created.status, 201);
  const remoteId = created.json.item.remote_id;
  assert.match(remoteId, /^[0-9a-f-]{36}$/);
  assert.equal(created.json.item.status, "stored");

  // Permanent items never enter the pending queue.
  const pending = await call(env, "GET", "/pending", undefined, "test-token");
  assert.equal(pending.json.items.length, 0);

  // Ack does not delete the permanent item.
  const ack = await call(env, "POST", "/ack", { remote_ids: [remoteId] }, "test-token");
  assert.equal(ack.status, 200);
  const stored = JSON.parse(await env.SYNC_KV.get("item:" + remoteId));
  assert.equal(stored.data.body, "یادداشت قدیمی");
});

test("REST upload with the same remoteId updates in place without a copy", async () => {
  const env = makeEnv();
  const first = await call(env, "POST", "/tasks", {
    title: "کار", description: "نسخه ۱", remoteId: "fixed-id-1",
  }, "test-token");
  assert.equal(first.status, 201);
  assert.equal(first.json.item.remote_id, "fixed-id-1");

  const second = await call(env, "POST", "/tasks", {
    title: "کار", description: "نسخه ۲", remoteId: "fixed-id-1",
  }, "test-token");
  assert.equal(second.status, 201);
  assert.equal(second.json.item.remote_id, "fixed-id-1");
  assert.equal(second.json.item.data.description, "نسخه ۲");

  const itemKeys = Array.from(env.SYNC_KV.store.keys()).filter((k) => k.startsWith("item:"));
  assert.deepEqual(itemKeys, ["item:fixed-id-1"]);
  const pending = await call(env, "GET", "/pending", undefined, "test-token");
  assert.equal(pending.json.items.length, 0);
});

test("MCP queue and REST permanent store stay separate", async () => {
  const env = makeEnv();
  const queued = await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "tools/call",
    params: { name: "add_task", arguments: { title: "کار MCP" } },
  }, "test-token");
  assert.equal(queued.json.result.isError, false);
  const stored = await call(env, "POST", "/tasks", { title: "کار آپلودی" }, "test-token");
  assert.equal(stored.status, 201);

  const pending = await call(env, "GET", "/pending", undefined, "test-token");
  assert.equal(pending.json.items.length, 1);
  assert.equal(pending.json.items[0].data.title, "کار MCP");
});

test("body larger than the byte limit is rejected with 413", async () => {
  const env = makeEnv();
  const big = JSON.stringify({ title: "x", body: "a".repeat(1000001) });
  const r = await call(env, "POST", "/notes", big, "test-token");
  assert.equal(r.status, 413);
  assert.equal(r.json.error.code, "payload_too_large");
});

test("responses do not send a wildcard CORS header", async () => {
  const env = makeEnv();
  const res = await worker.fetch(new Request("http://local/health"), env);
  assert.equal(res.headers.get("Access-Control-Allow-Origin"), null);
});

test("GET /items requires the device token", async () => {
  const env = makeEnv();
  assert.equal((await call(env, "GET", "/items")).status, 401);
  assert.equal((await call(env, "GET", "/items/fixed-id-1")).status, 401);
  assert.equal((await call(env, "GET", "/items", undefined, "wrong")).status, 401);
  assert.equal((await call(env, "GET", "/items", undefined, "test-token")).status, 200);
});

test("GET /items lists only permanent stored items", async () => {
  const env = makeEnv();
  await call(env, "POST", "/notes", { title: "یادداشت", body: "متن" }, "test-token");
  await call(env, "POST", "/tasks", { title: "کار", remoteId: "task-1" }, "test-token");
  await call(env, "POST", "/mcp", {
    jsonrpc: "2.0", id: 1, method: "tools/call",
    params: { name: "add_note", arguments: { body: "در صف" } },
  }, "test-token");

  const r = await call(env, "GET", "/items", undefined, "test-token");
  assert.equal(r.status, 200);
  assert.equal(r.json.ok, true);
  assert.equal(r.json.items.length, 2);
  for (const item of r.json.items) {
    assert.equal(item.status, "stored");
    assert.ok(item.remote_id);
    assert.ok(item.data);
  }
  const task = r.json.items.find((x) => x.remote_id === "task-1");
  assert.equal(task.type, "task");
  assert.equal(task.data.title, "کار");

  const limited = await call(env, "GET", "/items?limit=1", undefined, "test-token");
  assert.equal(limited.json.items.length, 1);
});

test("GET /items/<remoteId> returns one permanent item", async () => {
  const env = makeEnv();
  const created = await call(env, "POST", "/notes", {
    title: "موجود", body: "نسخه ۱", remoteId: "note-1",
  }, "test-token");
  assert.equal(created.status, 201);
  await call(env, "POST", "/notes", {
    title: "موجود", body: "نسخه ۲", remoteId: "note-1",
  }, "test-token");

  const r = await call(env, "GET", "/items/note-1", undefined, "test-token");
  assert.equal(r.status, 200);
  assert.equal(r.json.item.remote_id, "note-1");
  assert.equal(r.json.item.type, "note");
  assert.equal(r.json.item.data.body, "نسخه ۲");
  assert.ok(r.json.item.updated_at);

  const missing = await call(env, "GET", "/items/does-not-exist", undefined, "test-token");
  assert.equal(missing.status, 404);
  assert.equal(missing.json.error.code, "not_found");

  const bad = await call(env, "GET", "/items/a%2Fb", undefined, "test-token");
  assert.equal(bad.status, 400);
  assert.equal(bad.json.error.code, "invalid_field");
});

test("GET /items is not allowed with another method", async () => {
  const env = makeEnv();
  const r = await call(env, "POST", "/items", { title: "x" }, "test-token");
  assert.equal(r.status, 405);
});

test("X-Device-Token header is also accepted", async () => {
  const env = makeEnv();
  const res = await worker.fetch(
    new Request("http://local/pending", { headers: { "X-Device-Token": "test-token" } }),
    env
  );
  assert.equal(res.status, 200);
});
