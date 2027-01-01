// Shared validation and normalization helpers for the Yaddasht sync Worker.

export class HttpError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export function toMillis(value, field) {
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

export function pick(obj, names) {
  for (const name of names) {
    if (obj[name] !== undefined && obj[name] !== null) return obj[name];
  }
  return undefined;
}

export function asString(value, field) {
  if (value === undefined || value === null) return "";
  if (typeof value !== "string") throw new HttpError(400, "invalid_field", field + " must be a string");
  return value;
}

export function asBool(value) {
  return value === true;
}

export function asInt(value, field) {
  if (value === undefined || value === null) return 0;
  const n = typeof value === "number" ? value : Number(value);
  if (!Number.isFinite(n)) throw new HttpError(400, "invalid_field", field + " must be a number");
  return Math.trunc(n);
}

export function normalizePriority(value) {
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

export function normalizeNote(input) {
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

export function normalizeTask(input) {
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
