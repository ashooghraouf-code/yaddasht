// Yaddasht sync inbox — Cloudflare Worker + KV
//
// Wabi (via MCP) puts notes/tasks into a small pending inbox. The Android
// app fetches GET /pending with the same device token, inserts each item
// locally (deduplicating by remote_id), then POSTs /ack.
// The shared secret lives ONLY in env.DEVICE_TOKEN (Worker secret).
// It is never hard-coded here and must never be committed.

import {
  HttpError, jsonResponse, errorResponse, requireAuth, parseJsonBody,
  createPending, createItem, getItem, listItems, listPending, ackPending,
} from "./store.js";
import { normalizeNote, normalizeTask, pick } from "./normalize.js";

const SERVICE = "yaddasht-sync";
const VERSION = "1.0.0";
const DEFAULT_PROTOCOL_VERSION = "2025-03-26";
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
    return new Response(null, { status: 202 });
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
        return new Response(null, { status: 204 });
      }

      if (pathname === "/health") {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        return jsonResponse({ ok: true, service: SERVICE, version: VERSION });
      }

      if (pathname === "/") {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        return jsonResponse({
          ok: true, service: SERVICE, version: VERSION,
          endpoints: [
            "GET /health", "POST /mcp", "GET /pending", "POST /ack",
            "POST /notes", "POST /tasks", "GET /items", "GET /items/{remoteId}",
          ],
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

      if (pathname === "/items") {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        requireAuth(request, env);
        const items = await listItems(env, url.searchParams.get("limit"));
        return jsonResponse({ ok: true, items: items });
      }

      if (pathname.startsWith("/items/")) {
        if (method !== "GET") return errorResponse(405, "method_not_allowed", "Use GET");
        requireAuth(request, env);
        let id;
        try {
          id = decodeURIComponent(pathname.slice("/items/".length));
        } catch (e) {
          throw new HttpError(400, "invalid_field", "remoteId is not valid");
        }
        const item = await getItem(env, id);
        if (!item) return errorResponse(404, "not_found", "Item not found");
        return jsonResponse({ ok: true, item: item });
      }

      if (pathname === "/notes" || pathname === "/tasks") {
        if (method !== "POST") return errorResponse(405, "method_not_allowed", "Use POST");
        requireAuth(request, env);
        const body = await parseJsonBody(request);
        const isNote = pathname === "/notes";
        const requestedId = pick(body, ["remoteId", "remote_id"]);
        const item = await createItem(
          env,
          isNote ? "note" : "task",
          isNote ? normalizeNote(body) : normalizeTask(body),
          requestedId
        );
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
