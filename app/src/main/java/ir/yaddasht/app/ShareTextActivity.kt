package ir.yaddasht.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import ir.yaddasht.app.util.ClipboardToNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * گیرندهٔ «ذخیره در چراغ راه» در منوی اشتراک‌گذاری اپ‌های دیگر (ACTION_SEND برای متن).
 * متنِ به‌اشتراک‌گذاشته‌شده (و عنوان، اگر فرستنده گذاشته باشد) را به‌صورت یادداشت جدید
 * ذخیره می‌کند و برمی‌گردد. متن خالی یا تکراریِ آخرین متن ثبت نمی‌شود.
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
}
