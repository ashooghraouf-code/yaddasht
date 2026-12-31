package ir.yaddasht.app.util

import android.content.Context
import ir.yaddasht.app.data.Note
import ir.yaddasht.app.data.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** یک مورد در انتظار از سرور؛ data دقیقاً هم‌شکل فیلدهای FullBackup اپ است. */
data class PendingItem(
    val remoteId: String,
    val type: String,
    val data: JSONObject
)

/** خطای غیرقابل‌تلاش مجدد (مثل توکن نامعتبر یا آدرس غلط)؛ SyncWorker آن را retry نمی‌کند. */
class SyncFatalException(message: String) : Exception(message)

/**
 * کلاینت ساده REST سرور سینک با HttpURLConnection (بدون وابستگی جدید).
 * همه فراخوانی‌ها روی Dispatchers.IO انجام می‌شوند؛ خطای شبکه/۵xx به IOException تبدیل می‌شود.
 */
object SyncClient {

    private const val TIMEOUT_MS = 15000

    suspend fun fetchPending(context: Context): List<PendingItem> = withContext(Dispatchers.IO) {
        val json = request(context, "GET", "/pending?limit=100", null)
        val arr: JSONArray = json.optJSONArray("items") ?: JSONArray()
        val out = mutableListOf<PendingItem>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val remoteId = item.optString("remote_id", "")
            if (remoteId.isBlank()) continue
            val data = item.optJSONObject("data") ?: continue
            out += PendingItem(
                remoteId = remoteId,
                type = item.optString("type", ""),
                data = data
            )
        }
        out
    }

    suspend fun ack(context: Context, remoteIds: List<String>) {
        if (remoteIds.isEmpty()) return
        withContext(Dispatchers.IO) {
            val body = JSONObject().put(
                "remote_ids",
                JSONArray().apply { remoteIds.forEach { put(it) } }
            )
            request(context, "POST", "/ack", body)
        }
    }

    /** یادداشت محلی را روی سرور می‌گذارد و remote_id برگشتی سرور را برمی‌گرداند. */
    suspend fun createNote(context: Context, note: Note): String = withContext(Dispatchers.IO) {
        val json = request(context, "POST", "/notes", noteToJson(note))
        val item = json.optJSONObject("item") ?: throw IOException("Sync server did not return an item")
        val remoteId = item.optString("remote_id", "")
        if (remoteId.isBlank()) throw IOException("Sync server did not return remote_id")
        remoteId
    }

    /** وظیفه محلی را روی سرور می‌گذارد و remote_id برگشتی سرور را برمی‌گرداند. */
    suspend fun createTask(context: Context, task: Task): String = withContext(Dispatchers.IO) {
        val json = request(context, "POST", "/tasks", taskToJson(task))
        val item = json.optJSONObject("item") ?: throw IOException("Sync server did not return an item")
        val remoteId = item.optString("remote_id", "")
        if (remoteId.isBlank()) throw IOException("Sync server did not return remote_id")
        remoteId
    }

    fun noteToJson(note: Note): JSONObject = JSONObject().apply {
        put("title", note.title)
        put("body", note.body)
        put("color", note.color)
        put("pinned", note.pinned)
        put("reminderAt", note.reminderAt)
        put("createdAt", note.createdAt)
        put("updatedAt", note.updatedAt)
    }

    fun taskToJson(task: Task): JSONObject = JSONObject().apply {
        put("title", task.title)
        put("description", task.description)
        put("dueDate", task.dueDate)
        put("priority", task.priority.name)
        put("isCompleted", task.isCompleted)
        put("reminderTime", task.reminderTime)
        put("hasReminder", task.hasReminder)
    }

    private fun request(context: Context, method: String, path: String, body: JSONObject?): JSONObject {
        val base = SyncSettings.serverUrl(context)
        if (base.isBlank()) throw SyncFatalException("آدرس سرور همگام‌سازی تنظیم نشده است.")
        SyncSettings.validateServerUrl(base)?.let { throw SyncFatalException(it) }
        val token = SyncSettings.deviceToken(context)
        if (token.isBlank()) throw SyncFatalException("توکن دستگاه همگام‌سازی تنظیم نشده است.")

        val conn = try {
            (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        } catch (e: Exception) {
            throw SyncFatalException("آدرس سرور همگام‌سازی معتبر نیست.")
        }
        try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.readBytes()?.toString(Charsets.UTF_8) ?: ""
            if (code !in 200..299) {
                val detail = text.take(200)
                // خطاهای 4xx (به‌جز 429) با تلاش دوباره درست نمی‌شوند.
                if (code in 400..499 && code != 429) {
                    val message = when (code) {
                        401, 403 ->
                            "سرور همگام‌سازی توکن دستگاه را نپذیرفت (HTTP $code). توکن DEVICE_TOKEN را بررسی کن."
                        else -> "سرور همگام‌سازی درخواست را رد کرد (HTTP $code): $detail"
                    }
                    throw SyncFatalException(message)
                }
                throw IOException("Sync server HTTP $code: $detail")
            }
            if (text.isBlank()) return JSONObject()
            return JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }
}
