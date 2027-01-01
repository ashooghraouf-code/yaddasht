// KV storage helpers for the Yaddasht sync Worker.

import { HttpError, pick } from "./normalize.js";
export { HttpError };

const MAX_BODY_BYTES = 1000000;
const PENDING_PREFIX = "pending:";
const ITEM_PREFIX = "item:";

export function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8" },
  });
}

export function errorResponse(status, code, message) {
  return jsonResponse({ ok: false, error: { code: code, message: message } }, status);
}

export function timingSafeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  let diff = a.length ^ b.length;
  const len = Math.max(a.length, b.length);
  for (let i = 0; i < len; i++) {
    diff |= (a.charCodeAt(i) || 0) ^ (b.charCodeAt(i) || 0);
  }
  return diff === 0;
}

export function providedToken(request) {
  const auth = request.headers.get("Authorization") || "";
  const bearer = auth.match(/^Bearer\s+(.+)$/i);
  if (bearer) return bearer[1].trim();
  const headerToken = request.headers.get("X-Device-Token") || request.headers.get("X-Api-Key") || "";
  return headerToken.trim();
}

export function requireAuth(request, env) {
  const expected = env && env.DEVICE_TOKEN ? String(env.DEVICE_TOKEN).trim() : "";
  if (!expected) {
    throw new HttpError(500, "server_not_configured", "DEVICE_TOKEN secret is not set on the Worker");
  }
  const provided = providedToken(request);
  if (!provided || !timingSafeEqual(provided, expected)) {
    throw new HttpError(401, "unauthorized", "Missing or invalid device token");
  }
}

export function requireKv(env) {
  if (!env || !env.SYNC_KV) {
    throw new HttpError(500, "kv_not_configured", "SYNC_KV KV namespace binding is not configured");
  }
  return env.SYNC_KV;
}

export async function parseJsonBody(request) {
  const declared = request.headers.get("Content-Length");
  if (declared !== null) {
    const n = Number(declared);
    if (Number.isFinite(n) && n > MAX_BODY_BYTES) {
      throw new HttpError(413, "payload_too_large", "Request body is too large");
    }
  }
  const buffer = await request.arrayBuffer();
  if (buffer.byteLength > MAX_BODY_BYTES) {
    throw new HttpError(413, "payload_too_large", "Request body is too large");
  }
  const text = new TextDecoder().decode(buffer);
  if (!text.trim()) return {};
  try {
    const parsed = JSON.parse(text);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      throw new HttpError(400, "invalid_body", "JSON body must be an object");
    }
    return parsed;
  } catch (e) {
    if (e instanceof HttpError) throw e;
    throw new HttpError(400, "invalid_json", "Request body is not valid JSON");
  }
}

export async function allocateId(kv) {
  for (let attempt = 0; attempt < 5; attempt++) {
    const remoteId = crypto.randomUUID();
    const pending = await kv.get(PENDING_PREFIX + remoteId);
    const stored = await kv.get(ITEM_PREFIX + remoteId);
    if ((pending === null || pending === undefined) && (stored === null || stored === undefined)) {
      return remoteId;
    }
  }
  throw new HttpError(500, "id_collision", "Could not allocate a unique remote_id");
}

export async function createPending(env, type, data) {
  const kv = requireKv(env);
  const remoteId = await allocateId(kv);
  const item = {
    remote_id: remoteId,
    type: type,
    status: "pending",
    created_at: new Date().toISOString(),
    data: data,
  };
  await kv.put(PENDING_PREFIX + remoteId, JSON.stringify(item));
  return item;
}

// Permanent store for items uploaded by the Android app: key item:<remoteId>.
// These items are NOT part of the pending queue, so /pending never returns
// them and /ack never deletes them. Posting the same remoteId again updates
// the stored item in place instead of creating a copy.
export async function createItem(env, type, data, requestedRemoteId) {
  const kv = requireKv(env);
  let remoteId = typeof requestedRemoteId === "string" ? requestedRemoteId.trim() : "";
  if (remoteId.length > 0) remoteId = validateRemoteId(remoteId);
  let existing = null;
  if (remoteId) {
    const text = await kv.get(ITEM_PREFIX + remoteId);
    if (text) {
      try { existing = JSON.parse(text); } catch (e) { existing = null; }
    }
  } else {
    remoteId = await allocateId(kv);
  }
  const now = new Date().toISOString();
  const item = {
    remote_id: remoteId,
    type: type,
    status: "stored",
    created_at: existing && existing.created_at ? existing.created_at : now,
    updated_at: now,
    data: data,
  };
  await kv.put(ITEM_PREFIX + remoteId, JSON.stringify(item));
  return item;
}

function validateRemoteId(raw) {
  const id = typeof raw === "string" ? raw.trim() : "";
  if (id.length === 0 || id.length > 128 || /[\s:/]/.test(id)) {
    throw new HttpError(400, "invalid_field", "remoteId is not valid");
  }
  return id;
}

function storedItem(parsed, fallbackId) {
  return {
    remote_id: parsed.remote_id || fallbackId,
    type: parsed.type,
    status: parsed.status || "stored",
    created_at: parsed.created_at,
    updated_at: parsed.updated_at,
    data: parsed.data,
  };
}

// Read one permanent item stored by the Android app under key item:<remoteId>.
export async function getItem(env, remoteId) {
  const kv = requireKv(env);
  const id = validateRemoteId(remoteId);
  const text = await kv.get(ITEM_PREFIX + id);
  if (!text) return null;
  try {
    return storedItem(JSON.parse(text), id);
  } catch (e) {
    return null;
  }
}

// List permanent items (item:<remoteId> keys only; never the pending queue).
export async function listItems(env, limitRaw) {
  const kv = requireKv(env);
  let limit = Number(limitRaw);
  if (!Number.isFinite(limit) || limit <= 0) limit = 50;
  limit = Math.min(200, Math.trunc(limit));
  const items = [];
  let cursor = undefined;
  while (items.length < limit) {
    const page = await kv.list({ prefix: ITEM_PREFIX, limit: 100, cursor: cursor });
    const keys = page.keys || [];
    for (const k of keys) {
      if (items.length >= limit) break;
      const text = await kv.get(k.name);
      if (!text) continue;
      try {
        items.push(storedItem(JSON.parse(text), k.name.slice(ITEM_PREFIX.length)));
      } catch (e) {
        // Skip a single corrupt entry rather than failing the whole fetch.
        continue;
      }
    }
    if (page.list_complete || !page.cursor) break;
    cursor = page.cursor;
  }
  items.sort(function (a, b) {
    const at = a.created_at || "";
    const bt = b.created_at || "";
    if (at < bt) return -1;
    if (at > bt) return 1;
    return String(a.remote_id).localeCompare(String(b.remote_id));
  });
  return items;
}

export async function listPending(env, limitRaw) {
  const kv = requireKv(env);
  let limit = Number(limitRaw);
  if (!Number.isFinite(limit) || limit <= 0) limit = 50;
  limit = Math.min(200, Math.trunc(limit));
  const items = [];
  let cursor = undefined;
  while (items.length < limit) {
    const page = await kv.list({ prefix: PENDING_PREFIX, limit: 100, cursor: cursor });
    const keys = page.keys || [];
    for (const k of keys) {
      if (items.length >= limit) break;
      const text = await kv.get(k.name);
      if (!text) continue;
      try {
        const parsed = JSON.parse(text);
        items.push({
          remote_id: parsed.remote_id || k.name.slice(PENDING_PREFIX.length),
          type: parsed.type,
          status: parsed.status || "pending",
          created_at: parsed.created_at,
          data: parsed.data,
        });
      } catch (e) {
        // Skip a single corrupt entry rather than failing the whole fetch.
        continue;
      }
    }
    if (page.list_complete || !page.cursor) break;
    cursor = page.cursor;
  }
  items.sort(function (a, b) {
    const at = a.created_at || "";
    const bt = b.created_at || "";
    if (at < bt) return -1;
    if (at > bt) return 1;
    return String(a.remote_id).localeCompare(String(b.remote_id));
  });
  return items;
}

export async function ackPending(env, ids) {
  const kv = requireKv(env);
  const unique = Array.from(new Set(ids));
  for (const id of unique) {
    await kv.delete(PENDING_PREFIX + id);
  }
  return unique;
}
