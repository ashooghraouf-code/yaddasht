package ir.yaddasht.app.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * تنظیمات اتصال به سرور سینک (Cloudflare Worker).
 *
 * توکن دستگاه روی گوشی کاربر با EncryptedSharedPreferences (کلید در Android Keystore)
 * ذخیره می‌شود؛ هیچ توکن واقعی داخل ریپو یا APK هاردکد نیست. کاربر خودش آن را در
 * تنظیمات «همگام‌سازی سرور» وارد می‌کند. فایل هر دو SharedPreferences از بکاپ و
 * انتقال اندروید حذف شده است.
 */
object SyncSettings {

    private const val PREF = "sync_settings"
    private const val PREF_TOKEN = "sync_device_token"
    private const val KEY_SERVER_URL = "server_url"
    private const val KEY_DEVICE_TOKEN = "device_token"
    private const val KEY_SYNC_ENABLED = "sync_enabled"
    private const val KEY_UPLOAD_EXISTING = "upload_existing"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"

    @Volatile
    private var securePrefsCache: SharedPreferences? = null

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /** SharedPreferences رمزنگاری‌شده برای توکن دستگاه. */
    private fun securePrefs(context: Context): SharedPreferences {
        securePrefsCache?.let { return it }
        synchronized(this) {
            securePrefsCache?.let { return it }
            val app = context.applicationContext
            val masterKey = MasterKey.Builder(app)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val sp = EncryptedSharedPreferences.create(
                app,
                PREF_TOKEN,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            securePrefsCache = sp
            return sp
        }
    }

    /** اگر Keystore در دسترس نبود، null برمی‌گرداند تا اپ کرش نکند. */
    private fun securePrefsOrNull(context: Context): SharedPreferences? =
        try {
            securePrefs(context)
        } catch (_: Exception) {
            null
        }

    /**
     * آدرس پایه Worker را بررسی می‌کند. پیام خطای فارسی برمی‌گرداند یا null اگر درست است.
     * آدرس خالی مجاز است (یعنی سینک تنظیم نشده).
     */
    fun validateServerUrl(raw: String): String? {
        val url = raw.trim()
        if (url.isEmpty()) return null
        if (!url.startsWith("https://", ignoreCase = true)) {
            return "آدرس سرور باید با https:// شروع شود."
        }
        if (url.any { it.isWhitespace() }) {
            return "آدرس سرور نباید فاصله یا کاراکتر نامعتبر داشته باشد."
        }
        val uri = try {
            java.net.URI(url)
        } catch (_: Exception) {
            null
        } ?: return "آدرس سرور معتبر نیست."
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            return "آدرس سرور معتبر نیست."
        }
        if (uri.rawQuery != null || uri.rawFragment != null || uri.rawUserInfo != null) {
            return "آدرس سرور نباید query، fragment یا نام کاربری داشته باشد."
        }
        val path = (uri.rawPath ?: "").trimEnd('/')
        if (path.contains("/mcp", ignoreCase = true)) {
            return "آدرس سرور نباید /mcp داشته باشد؛ فقط آدرس پایه Worker را وارد کن."
        }
        return null
    }

    fun serverUrl(context: Context): String =
        (prefs(context).getString(KEY_SERVER_URL, "") ?: "").trim().trimEnd('/')

    fun deviceToken(context: Context): String {
        val app = context.applicationContext
        val secure = securePrefsOrNull(app)
        val plain = prefs(app)
        if (secure == null) {
            return (plain.getString(KEY_DEVICE_TOKEN, "") ?: "").trim()
        }
        val stored = secure.getString(KEY_DEVICE_TOKEN, null)
        if (stored != null) return stored.trim()

        // مهاجرت یک‌باره از مقدار رمزنگاری‌نشده قبلی به فایل رمزنگاری‌شده.
        val legacy = plain.getString(KEY_DEVICE_TOKEN, null)
        if (!legacy.isNullOrBlank()) {
            val token = legacy.trim()
            secure.edit().putString(KEY_DEVICE_TOKEN, token).apply()
            plain.edit().remove(KEY_DEVICE_TOKEN).apply()
            return token
        }
        return ""
    }

    /** دریافت خودکار هنگام بازشدن اپ و دوره‌ای؛ پیش‌فرض روشن، ولی فقط وقتی آدرس و توکن ست باشند فعال است. */
    fun syncEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SYNC_ENABLED, true)

    /** ارسال یادداشت‌ها و وظیفه‌های موجودِ بدون remote_id به سرور؛ پیش‌فرض خاموش (opt-in صریح کاربر). */
    fun uploadExistingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_UPLOAD_EXISTING, false)

    fun isConfigured(context: Context): Boolean =
        serverUrl(context).isNotBlank() && deviceToken(context).isNotBlank()

    fun lastSyncAt(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SYNC_AT, 0L)

    fun save(
        context: Context,
        serverUrl: String,
        deviceToken: String,
        syncEnabled: Boolean,
        uploadExistingEnabled: Boolean
    ) {
        val url = serverUrl.trim().trimEnd('/')
        if (validateServerUrl(url) != null) return
        val app = context.applicationContext
        val token = deviceToken.trim()
        val secure = securePrefsOrNull(app)
        val plainEdit = prefs(app).edit()
            .putString(KEY_SERVER_URL, url)
            .putBoolean(KEY_SYNC_ENABLED, syncEnabled)
            .putBoolean(KEY_UPLOAD_EXISTING, uploadExistingEnabled)
        if (secure != null) {
            secure.edit().putString(KEY_DEVICE_TOKEN, token).apply()
            plainEdit.remove(KEY_DEVICE_TOKEN)
        } else {
            plainEdit.putString(KEY_DEVICE_TOKEN, token)
        }
        plainEdit.apply()
    }

    fun markSynced(context: Context) {
        prefs(context).edit()
            .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
            .apply()
    }
}
