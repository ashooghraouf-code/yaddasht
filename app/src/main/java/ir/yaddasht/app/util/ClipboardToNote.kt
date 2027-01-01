package ir.yaddasht.app.util

import android.content.ClipboardManager
import android.content.Context
import ir.yaddasht.app.data.AppDatabase
import ir.yaddasht.app.data.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «کپی خودکار در یادداشت»: هر متنی که کاربر در گوشی کپی کند، وقتی چراغ راه باز/در فوکوس
 * باشد به‌صورت یادداشت جدید ذخیره می‌شود.
 *
 * محدودیت اندروید ۱۰ به بعد: اپ‌ها فقط وقتی پنجره‌شان فوکوس دارد به کلیپ‌بورد دسترسی دارند.
 * برای همین خواندن کلیپ‌بورد از MainActivity هنگام فوکوس/بازگشت به اپ انجام می‌شود.
 * گزینه پیش‌فرض خاموش است تا فقط با انتخاب خود کاربر فعال شود.
 */
object ClipboardToNote {

    private const val PREFS = "clipboard_to_note_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LAST = "last_text"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** اگر متن تازه‌ای کپی شده باشد، یادداشت جدید می‌سازد و true برمی‌گرداند. */
    suspend fun captureIfNeeded(context: Context): Boolean {
        val app = context.applicationContext
        if (!isEnabled(app)) return false

        val text = readClipboardText(app) ?: return false
        val p = prefs(app)
        if (p.getString(KEY_LAST, null) == text) return false
        p.edit().putString(KEY_LAST, text).apply()

        val title = text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(40)
            ?: "متن کپی‌شده"

        return withContext(Dispatchers.IO) {
            val dao = AppDatabase.get(app).dao()
            val now = System.currentTimeMillis()
            dao.insert(
                Note(
                    title = title,
                    body = text,
                    createdAt = now,
                    updatedAt = now
                )
            )
            true
        }
    }

    private fun readClipboardText(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = try {
            cm.primaryClip
        } catch (_: Exception) {
            null
        } ?: return null
        if (clip.itemCount <= 0) return null

        val text = (0 until clip.itemCount)
            .mapNotNull { i ->
                val item = clip.getItemAt(i)
                (item.text ?: item.htmlText)?.toString()
            }
            .joinToString("\n")
            .trim()

        return text.ifEmpty { null }
    }
}
