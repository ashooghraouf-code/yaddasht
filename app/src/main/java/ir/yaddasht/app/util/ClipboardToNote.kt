package ir.yaddasht.app.util

import android.app.ActivityManager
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
 * قواعد:
 * - کپی‌هایی که داخل خود اپ انجام می‌شود (اپ در پیش‌زمینه است) فقط «دیده‌شده» علامت می‌خورند
 *   و یادداشت جدید نمی‌سازند.
 * - روشن‌کردن سوییچ، متن فعلی کلیپ‌بورد را ذخیره نمی‌کند؛ فقط آن را دیده‌شده علامت می‌زند.
 * - محدودیت اندروید ۱۰ به بعد: اپ‌ها فقط وقتی پنجره‌شان فوکوس دارد به کلیپ‌بورد دسترسی دارند.
 *   برای همین خواندن کلیپ‌بورد از MainActivity هنگام فوکوس/بازگشت به اپ انجام می‌شود.
 */
object ClipboardToNote {

    private const val PREFS = "clipboard_to_note_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LAST = "last_text"

    @Volatile
    private var listenerRegistered = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    /**
     * شنوندهٔ سراسری کلیپ‌بورد: هر تغییری که وقتی اپ در پیش‌زمینه است رخ دهد، یعنی کپی داخل
     * خود اپ بوده؛ پس فقط دیده‌شده علامت می‌خورد و یادداشت ساخته نمی‌شود.
     */
    fun ensureListener(context: Context) {
        if (listenerRegistered) return
        synchronized(this) {
            if (listenerRegistered) return
            val app = context.applicationContext
            val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            try {
                cm.addPrimaryClipChangedListener {
                    if (isAppInForeground(app)) markCurrentClipAsSeen(app)
                }
                listenerRegistered = true
            } catch (_: Exception) {
            }
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        val e = prefs(app).edit()
        if (enabled) {
            // متن فعلی کلیپ‌بورد فقط دیده‌شده ثبت می‌شود تا با روشن‌کردن سوییچ ذخیره نشود.
            readClipboardText(app)?.let { e.putString(KEY_LAST, it) }
        }
        e.putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** متن فعلی کلیپ‌بورد را بدون ساختن یادداشت، دیده‌شده علامت می‌زند. */
    fun markCurrentClipAsSeen(context: Context) {
        val app = context.applicationContext
        readClipboardText(app)?.let { prefs(app).edit().putString(KEY_LAST, it).apply() }
    }

    /** آیا همین متن، آخرین متنِ دیده/ذخیره‌شده است؟ برای جلوگیری از ثبت تکراریِ اشتراک‌گذاری. */
    fun isLastText(context: Context, rawText: String): Boolean =
        prefs(context.applicationContext).getString(KEY_LAST, null) == rawText.trim()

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

    /** متن انتخاب‌شده از بیرون اپ (منوی انتخاب متن) را به‌صورت یادداشت جدید ذخیره می‌کند. */
    suspend fun saveTextAsNote(context: Context, rawText: String): Boolean {
        val app = context.applicationContext
        val text = rawText.trim()
        if (text.isEmpty()) return false

        // همین متن اگر در کلیپ‌بورد هم باشد، هنگام بازشدن اپ دوباره یادداشت نشود.
        prefs(app).edit().putString(KEY_LAST, text).apply()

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

    private fun isAppInForeground(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return true
        return try {
            am.runningAppProcesses?.any {
                it.pid == android.os.Process.myPid() &&
                    it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            } == true
        } catch (_: Exception) {
            true
        }
    }
}
