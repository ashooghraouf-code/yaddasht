package ir.yaddasht.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import ir.yaddasht.app.data.AppDatabase
import ir.yaddasht.app.data.Attachment
import ir.yaddasht.app.data.Note
import ir.yaddasht.app.util.AttachmentStore
import ir.yaddasht.app.util.ClipboardToNote
import ir.yaddasht.app.util.guessMimeType
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * گیرندهٔ «ذخیره در چراغ راه» در منوی اشتراک‌گذاری اپ‌های دیگر.
 * متن (ACTION_SEND برای text/plain) مثل قبل به یادداشت جدید تبدیل می‌شود.
 * عکس و ویدیو هم (SEND و SEND_MULTIPLE) همان لحظه، وقتی مجوز خواندنِ اینتنت برقرار است،
 * به‌صورت کپی خصوصی ذخیره و ضمیمهٔ یک یادداشت جدید می‌شوند؛ EXTRA_TEXT اگر باشد کپشنِ
 * همان یادداشت است. فایل اصلیِ برنامهٔ فرستنده دست نمی‌خورد.
 */
class ShareTextActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        val subject = intent?.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()?.trim().orEmpty()
        val text = when {
            sharedText.isBlank() -> subject
            subject.isNotBlank() && !sharedText.trimStart().startsWith(subject) ->
                "$subject\n\n${sharedText.trim()}"
            else -> sharedText.trim()
        }

        val sharedType = intent?.type?.lowercase().orEmpty()
        val isMediaType = sharedType.startsWith("image/") || sharedType.startsWith("video/")
        val mediaUris = if (isMediaType) streamUris(intent) else emptyList()

        if (mediaUris.isNotEmpty()) {
            // بازسازی فعالیت (مثلاً چرخش) نباید همین اشتراک را دوباره ثبت کند.
            if (savedInstanceState != null) {
                finish()
                return
            }
            lifecycleScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching { saveSharedMedia(mediaUris, text, sharedType) }
                        .getOrDefault(false)
                }
                Toast.makeText(
                    this@ShareTextActivity,
                    if (saved) "در چراغ راه ذخیره شد" else "ذخیره نشد",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
            return
        }

        if (isMediaType && text.isBlank()) {
            Toast.makeText(this, "فایل خوانده نشد", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (text.isBlank()) {
            Toast.makeText(this, "متنی برای ذخیره نیست", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        if (ClipboardToNote.isLastText(this, text)) {
            Toast.makeText(this, "قبلاً در چراغ راه ذخیره شده است", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { ClipboardToNote.saveTextAsNote(this@ShareTextActivity, text) }
                    .getOrDefault(false)
            }
            Toast.makeText(
                this@ShareTextActivity,
                if (saved) "در چراغ راه ذخیره شد" else "ذخیره نشد",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun streamUris(intent: Intent?): List<Uri> {
        val safeIntent = intent ?: return emptyList()
        val out = mutableListOf<Uri>()
        if (safeIntent.action == Intent.ACTION_SEND_MULTIPLE) {
            out.addAll(parcelableUriList(safeIntent, Intent.EXTRA_STREAM))
        } else {
            singleStreamUri(safeIntent, Intent.EXTRA_STREAM)?.let { out.add(it) }
        }
        if (out.isEmpty()) {
            safeIntent.data?.let { out.add(it) }
        }
        if (out.isEmpty()) {
            val clip = safeIntent.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i).uri?.let { uri -> if (!out.contains(uri)) out.add(uri) }
                }
            }
        }
        return out.distinct()
    }

    private fun singleStreamUri(intent: Intent, key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(key, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(key) as? Uri
        }
    }

    private fun parcelableUriList(intent: Intent, key: String): List<Uri> {
        val list: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableArrayListExtra(key, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(key)
        }
        return list.orEmpty()
    }

    /**
     * فایل‌های اشتراکی را همین حالا به فضای خصوصی برنامه کپی می‌کند و فقط بعد از موفقیتِ
     * کپی، یادداشت جدید و رکورد ضمیمه‌ها را می‌سازد؛ در خطا فایل‌های کپی‌شده پاک می‌شوند.
     */
    private suspend fun saveSharedMedia(
        uris: List<Uri>,
        caption: String,
        sharedType: String
    ): Boolean {
        val app = applicationContext
        val copied = mutableListOf<Pair<File, String>>()
        for (uri in uris) {
            val file = AttachmentStore.copyToPrivate(app, uri) ?: continue
            if (file.length() == 0L) {
                file.delete()
                continue
            }
            val resolved = app.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
                ?: guessMimeType(file.name)
            val mime = when {
                resolved.startsWith("image/") || resolved.startsWith("video/") -> resolved
                sharedType.startsWith("image/") || sharedType.startsWith("video/") -> sharedType
                else -> resolved
            }
            copied.add(file to mime)
        }
        if (copied.isEmpty()) return false

        val firstLine = caption.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(40)
        val title = firstLine ?: when {
            copied.all { it.second.startsWith("image/") } -> "عکس اشتراکی"
            copied.all { it.second.startsWith("video/") } -> "ویدیو اشتراکی"
            else -> "رسانهٔ اشتراکی"
        }

        val dao = AppDatabase.get(app).dao()
        val now = System.currentTimeMillis()
        return try {
            val noteId = dao.insert(
                Note(
                    title = title,
                    body = caption,
                    createdAt = now,
                    updatedAt = now
                )
            )
            for ((file, mime) in copied) {
                dao.insertAttachment(
                    Attachment(
                        noteId = noteId,
                        fileName = file.name,
                        filePath = file.absolutePath,
                        mimeType = mime,
                        isImage = mime.startsWith("image/")
                    )
                )
            }
            true
        } catch (e: Exception) {
            copied.forEach { it.first.delete() }
            false
        }
    }
}
