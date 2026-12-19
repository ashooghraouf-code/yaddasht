// Yaddasht sync inbox — Cloudflare Worker + KV
//
// Wabi (via MCP) puts notes/tasks into a small pending inbox. The Android
// app fetches GET /pending with the same device token, inserts each item
// locally (deduplicating by remote_id), then POSTs /ack.
// The shared secret lives ONLY in env.DEVICE_TOKEN (Worker secret).
// It is never hard-coded here and must never be committed.

const SERVICE = "yaddasht-sync";
const VERSION = "1.0.0";
const DEFAULT_PROTOCOL_VERSION = "2025-03-26";
const MAX_BODY_BYTES = 1000000;
const PENDING_PREFIX = "pending:";

class HttpError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Headers": "Authorization, Content-Type, X-Device-Token, X-Api-Key",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  };
}

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", ...corsHeaders() },
  });
}

function errorResponse(status, code, message) {
  return jsonResponse({ ok: false, error: { code: code, message: message } }, status);
}

function timingSafeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  let diff = a.length ^ b.length;
  const len = Math.max(a.length, b.length);
  for (let i = 0; i < len; i++) {
    diff |= (a.charCodeAt(i) || 0) ^ (b.charCodeAt(i) || 0);
  }
  return diff === 0;
}

function providedToken(request) {
  const auth = request.headers.get("Authorization") || "";
  const bearer = auth.match(/^Bearer\s+(.+)$/i);
  if (bearer) return bearer[1].trim();
  const headerToken = request.headers.get("X-Device-Token") || request.headers.get("X-Api-Key") || "";
  return headerToken.trim();
}

function requireAuth(request, env) {
  const expected = env && env.DEVICE_TOKEN ? String(env.DEVICE_TOKEN).trim() : "";
  if (!expected) {
    throw new HttpError(500, "server_not_configured", "DEVICE_TOKEN secret is not set on the Worker");
  }
  const provided = providedToken(request);
  if (!provided || !timingSafeEqual(provided, expected)) {
    throw new HttpError(401, "unauthorized", "Missing or invalid device token");
  }
}

function requireKv(env) {
  if (!env || !env.SYNC_KV) {
    throw new HttpError(500, "kv_not_configured", "SYNC_KV KV namespace binding is not configured");
  }
  return env.SYNC_KV;
}

async function parseJsonBody(request) {
  const text = await request.text();
  if (text.length > MAX_BODY_BYTES) {
    throw new HttpError(413, "payload_too_large", "Request body is too large");
  }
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

// Accepts epoch milliseconds (number or numeric string) or an ISO-8601
// string. ISO strings should carry a timezone offset, e.g.
// 2026-12-20T09:00:00+03:30. Returns epoch milliseconds.
function toMillis(value, field) {
  if (value === undefined || value === null || value === "") return 0;
  if (typeof value === "number") {
    if (!Number.isFinite(value)) throw new HttpError(400, "invalid_field", field + " must be a valid date/time");
    return Math.trunc(value);
  }
  if (typeof value === "string") {
    const v = value.trim();
    if (/^-?\d+$/.test(v)) return Number(v);
    const ms = Date.parse(v);
    if (!Number.isNaN(ms)) return ms;
  }
  throw new HttpError(400, "invalid_field", field + " must be epoch milliseconds or an ISO-8601 date-time");
}

function pick(obj, names) {
  for (const name of names) {
    if (obj[name] !== undefined && obj[name] !== null) return obj[name];
  }
  return undefined;
}

function asString(value, field) {
  if (value === undefined || value === null) return "";
  if (typeof value !== "string") throw new HttpError(400, "invalid_field", field + " must be a string");
  return value;
}

function asBool(value) {
  return value === true;
}

function asInt(value, field) {
  if (value === undefined || value === null) return 0;
  const n = typeof value === "number" ? value : Number(value);
  if (!Number.isFinite(n)) throw new HttpError(400, "invalid_field", field + " must be a number");
  return Math.trunc(n);
}

function normalizePriority(value) {
  if (value === undefined || value === null || value === "") return "NORMAL";
  if (typeof value !== "string") throw new HttpError(400, "invalid_field", "priority must be LOW, NORMAL or HIGH");
  const v = value.trim().toUpperCase();
  const map = {
    LOW: "LOW", NORMAL: "NORMAL", MEDIUM: "NORMAL", HIGH: "HIGH",
    "کم": "LOW", "عادی": "NORMAL", "معمولی": "NORMAL", "زیاد": "HIGH", "بالا": "HIGH",
  };
  if (map[v]) return map[v];
  throw new HttpError(400, "invalid_field", "priority must be LOW, NORMAL or HIGH");
}

function normalizeNote(input) {
  const body = asString(pick(input, ["body", "content"]), "body");
  if (!body.trim()) {
    throw new HttpError(400, "validation_failed", "body is required (note text)");
  }
  let title = asString(input.title, "title");
  if (!title.trim()) {
    title = body.trim().split("\n")[0].slice(0, 80);
  }
  const createdAt = toMillis(pick(input, ["createdAt", "created_at"]), "createdAt") || Date.now();
  const updatedAt = toMillis(pick(input, ["updatedAt", "updated_at"]), "updatedAt") || createdAt;
  return {
    title: title,
    body: body,
    color: asInt(input.color, "color"),
    pinned: asBool(input.pinned),
    reminderAt: toMillis(pick(input, ["reminderAt", "reminder_at", "reminder"]), "reminderAt"),
    createdAt: createdAt,
    updatedAt: updatedAt,
  };
}

function normalizeTask(input) {
  const title = asString(input.title, "title").trim();
  if (!title) {
    throw new HttpError(400, "validation_failed", "title is required (task title)");
  }
  const reminderTime = toMillis(
    pick(input, ["reminderTime", "reminder_time", "reminderAt", "reminder_at", "reminder"]),
    "reminderTime"
  );
  const hasReminderRaw = pick(input, ["hasReminder", "has_reminder"]);
  return {
    title: title,
    description: asString(pick(input, ["description", "body", "content"]), "description"),
    dueDate: toMillis(pick(input, ["dueDate", "due_date", "dueAt", "due_at", "due"]), "dueDate"),
    priority: normalizePriority(input.priority),
    isCompleted: asBool(pick(input, ["isCompleted", "is_completed", "completed"])),
    reminderTime: reminderTime,
    hasReminder: typeof hasReminderRaw === "boolean" ? hasReminderRaw : reminderTime > 0,
  };
}

async function createPending(env, type, data) {
  const kv = requireKv(env);
  for (let attempt = 0; attempt < 5; attempt++) {
    const remoteId = crypto.randomUUID();
    const key = PENDING_PREFIX + remoteId;
    const existing = await kv.get(key);
    if (existing === null || existing === undefined) {
      const item = {
        remote_id: remoteId,
        type: type,
        status: "pending",
        created_at: new Date().toISOString(),
        data: data,
      };
      await kv.put(key, JSON.stringify(item));
      return item;
    }
  }
  throw new HttpError(500, "id_collision", "Could not allocate a unique remote_id");
}

async function listPending(env, limitRaw) {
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

async function ackPending(env, ids) {
  const kv = requireKv(env);
  const unique = Array.from(new Set(ids));
  for (const id of unique) {
    await kv.delete(PENDING_PREFIX + id);
  }
  return unique;
}

const TOOLS = [
  {
    name: "add_note",
    description:
      "Add a note to the Yaddasht (Charagh Rah) personal notes app inbox. The app will download it automatically later. body is the note text. reminderAt may be epoch milliseconds or ISO-8601 with timezone, e.g. 2026-12-20T09:00:00+03:30.",
    inputSchema: {
      type: "object",
      properties: {
        title: { type: "string", description: "Optional note title. Defaults to the first line of body." },
        body: { type: "string", description: "The note text (required)." },
        content: { type: "string", description: "Alias for body." },
        color: { type: "integer", description: "Optional app color index." },
        pinned: { type: "boolean", description: "Pin the note at the top." },
        reminderAt: {
          oneOf: [{ type: "string" }, { type: "number" }],
          description: "Optional reminder time: ISO-8601 with timezone (e.g. 2026-12-20T09:00:00+03:30) or epoch milliseconds.",
        },
      },
      required: ["body"],
    },
  },
  {
    name: "add_task",
    description:
      "Add a task to the Yaddasht (Charagh Rah) app inbox. The app will download it automatically later. dueAt may be epoch milliseconds or ISO-8601 with timezone, e.g. 2026-12-20T09:00:00+03:30. priority is LOW, NORMAL or HIGH.",
    inputSchema: {
      type: "object",
      properties: {
        title: { type: "string", description: "Task title (required)." },
        description: { type: "string", description: "Optional task details." },
        dueAt: {
          oneOf: [{ type: "string" }, { type: "number" }],
          description: "Optional due time: ISO-8601 with timezone (e.g. 2026-12-20T09:00:00+03:30) or epoch milliseconds.",
        },
        dueDate: {
          oneOf: [{ type: "string" }, { type: "number" }],
          description: "Alias for dueAt.",
        },
        priority: { type: "string", enum: ["LOW", "NORMAL", "HIGH"], description: "Task priority." },
        reminderAt: {
          oneOf: [{ type: "string" }, { type: "number" }],
          description: "Optional reminder time: ISO-8601 with timezone or epoch milliseconds.",
        },
        isCompleted: { type: "boolean", description: "Usually false." },
      },
      required: ["title"],
    },
  },
];

function rpcId(body) {
  return body && body.id !== undefined ? body.id : null;
}

function rpcResult(body, result) {
  return { jsonrpc: "2.0", id: rpcId(body), result: result };
}

function rpcError(body, code, message) {
  return { jsonrpc: "2.0", id: rpcId(body), error: { code: code, message: message } };
}

function toolTextResult(payload, isError) {
  const text = typeof payload === "string" ? payload : JSON.stringify(payload, null, 2);
  const result = { content: [{ type: "text", text: text }], isError: !!isError };
  if (!isError && payload && typeof payload === "object") result.structuredContent = payload;
  return result;
}

async function handleMcp(request, env) {
  requireAuth(request, env);
  const body = await parseJsonBody(request);
  const method = typeof body.method === "string" ? body.method : "";

  // Notifications (no id) are acknowledged with 202 and no body.
  if (method.startsWith("notifications/")) {
    return new Response(null, { status: 202, headers: corsHeaders() });
  }

  if (method === "initialize") {
    const params = body.params && typeof body.params === "object" ? body.params : {};
    return jsonResponse(rpcResult(body, {
      protocolVersion: params.protocolVersion || DEFAULT_PROTOCOL_VERSION,
      capabilities: { tools: { listChanged: false } },
      serverInfo: { name: SERVICE, version: VERSION },
      instructions:
        "Tools add_note and add_task queue a note/task for the Yaddasht Android app. The app fetches pending items itself and acknowledges them.",
    }));
  }

  if (method === "ping") {
    return jsonResponse(rpcResult(body, {}));
  }

  if (method === "tools/list") {
    return jsonResponse(rpcResult(body, { tools: TOOLS }));
  }

  if (method === "tools/call") {
    const params = body.params && typeof body.params === "object" ? body.params : {};
    const name = params.name;
    const args = params.arguments && typeof params.arguments === "object" ? params.arguments : {};
    try {
      if (name === "add_note") {
        const item = await createPending(env, "note", normalizeNote(args));
        return jsonResponse(rpcResult(body, toolTextResult({
          ok: true, remote_id: item.remote_id, type: "note", status: "pending",
        })));
      }
      if (name === "add_task") {
        const item = await createPending(env, "task", normalizeTask(args));
        return jsonResponse(rpcResult(body, toolTextResult({
          ok: true, remote_id: item.remote_id, type: "task", status: "pending",
        })));
      }
      return jsonResponse(rpcResult(body, toolTextResult("Unknown tool: " + String(name), true)));
    } catch (e) {
      if (e instanceof HttpError && e.status < 500) {
        return jsonResponse(rpcResult(body, toolTextResult(e.message, true)));
      }
      throw e;
    }
  }

  return jsonResponse(rpcError(body, -32601, "Method not found: " + method));
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    let pathname = url.pathname;
    if (pathname.length > 1 && pathname.endsWith("/")) pathname = pathname.slice(0, -1);
    const method = request.method.toUpperCase();

    try {
      if (method === "OPTIONS") {
        return new Response(null, { status: 204, headers: corsHeaders() });
      }

      if (pathname === "/health") {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        return jsonResponse({ ok: true, service: SERVICE, version: VERSION });
      }

      if (pathname === "/") {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        return jsonResponse({
          ok: true, service: SERVICE, version: VERSION,
          endpoints: ["GET /health", "POST /mcp", "GET /pending", "POST /ack", "POST /notes", "POST /tasks"],
        });
      }

      if (pathname === "/mcp") {
        if (method !== "POST") return errorResponse(405, "method_not_allowed", "Use POST");
        return await handleMcp(request, env);
      }

      if (pathname === "/pending") {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        requireAuth(request, env);
        const items = await listPending(env, url.searchParams.get("limit"));
        return jsonResponse({ ok: true, items: items });
      }

      if (pathname === "/ack") {
        if (method !== "POST") return errorResponse(405, "method_not_allowed", "Use POST");
        requireAuth(request, env);
        const body = await parseJsonBody(request);
        let ids = [];
        if (Array.isArray(body.remote_ids)) ids = body.remote_ids;
        else if (Array.isArray(body.remoteIds)) ids = body.remoteIds;
        else if (typeof body.remote_id === "string") ids = [body.remote_id];
        else if (typeof body.remoteId === "string") ids = [body.remoteId];
        ids = ids.filter(function (x) { return typeof x === "string" && x.length > 0 && x.length <= 128; });
        if (ids.length === 0) {
          throw new HttpError(400, "validation_failed", "remote_ids (array) or remote_id is required");
        }
        const acked = await ackPending(env, ids);
        return jsonResponse({ ok: true, acked: acked.length, remote_ids: acked });
      }

      if (pathname === "/notes" || pathname === "/tasks") {
        if (method !== "POST") return errorResponse(405, "method_not_allowed", "Use POST");
        requireAuth(request, env);
        const body = await parseJsonBody(request);
        const isNote = pathname === "/notes";
        const item = await createPending(env, isNote ? "note" : "task", isNote ? normalizeNote(body) : normalizeTask(body));
        return jsonResponse({ ok: true, item: item }, 201);
      }

      return errorResponse(404, "not_found", "Unknown path: " + pathname);
    } catch (e) {
      if (e instanceof HttpError) {
        return errorResponse(e.status, e.code, e.message);
      }
      console.error(SERVICE + " internal error", e && e.message ? e.message : e);
      return errorResponse(500, "internal_error", "Internal server error");
    }
  },
};
