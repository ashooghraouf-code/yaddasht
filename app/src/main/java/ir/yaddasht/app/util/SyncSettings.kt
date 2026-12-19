package ir.yaddasht.app.util

import android.content.Context
import android.content.SharedPreferences

/**
 * تنظیمات اتصال به سرور سینک (Cloudflare Worker).
 *
 * توکن دستگاه فقط روی گوشی کاربر و در SharedPreferences خصوصی اپ ذخیره می‌شود؛
 * هیچ توکن واقعی داخل ریپو یا APK هاردکد نیست. کاربر خودش آن را در
 * تنظیمات «همگام‌سازی سرور» وارد می‌کند.
 */
object SyncSettings {

    private const val PREF = "sync_settings"
    private const val KEY_SERVER_URL = "server_url"
    private const val KEY_DEVICE_TOKEN = "device_token"
    private const val KEY_SYNC_ENABLED = "sync_enabled"
    private const val KEY_UPLOAD_EXISTING = "upload_existing"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun serverUrl(context: Context): String =
        (prefs(context).getString(KEY_SERVER_URL, "") ?: "").trim().trimEnd('/')

    fun deviceToken(context: Context): String =
        (prefs(context).getString(KEY_DEVICE_TOKEN, "") ?: "").trim()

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
        prefs(context).edit()
            .putString(KEY_SERVER_URL, serverUrl.trim().trimEnd('/'))
            .putString(KEY_DEVICE_TOKEN, deviceToken.trim())
            .putBoolean(KEY_SYNC_ENABLED, syncEnabled)
            .putBoolean(KEY_UPLOAD_EXISTING, uploadExistingEnabled)
            .apply()
    }

    fun markSynced(context: Context) {
        prefs(context).edit()
            .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
            .apply()
    }
}
