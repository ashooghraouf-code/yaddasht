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
 * گیرندهٔ «کپی در چراغ راه» در منوی انتخاب متنِ اپ‌های دیگر (ACTION_PROCESS_TEXT).
 * متن انتخاب‌شده را به‌صورت یادداشت جدید ذخیره می‌کند و برمی‌گردد.
 */
class ProcessTextActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        if (text.isBlank()) {
            Toast.makeText(this, "متنی انتخاب نشده است", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { ClipboardToNote.saveTextAsNote(this@ProcessTextActivity, text) }
                    .getOrDefault(false)
            }
            Toast.makeText(
                this@ProcessTextActivity,
                if (saved) "در چراغ راه ذخیره شد" else "ذخیره نشد",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }
}
