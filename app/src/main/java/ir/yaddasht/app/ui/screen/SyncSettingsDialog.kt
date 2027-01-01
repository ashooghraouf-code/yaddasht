package ir.yaddasht.app.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yaddasht.app.util.ClipboardToNote
import ir.yaddasht.app.util.SyncManager
import ir.yaddasht.app.util.SyncSettings
import ir.yaddasht.app.util.SyncWorker
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * تنظیمات اتصال به سرور سینک:
 * آدرس Worker، توکن دستگاه (که کاربر خودش وارد می‌کند و در ریپو نیست)،
 * دریافت خودکار، و سوییچ آپلود موجودها که پیش‌فرض خاموش است.
 */
@Composable
fun SyncSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(SyncSettings.serverUrl(context)) }
    var token by remember { mutableStateOf(SyncSettings.deviceToken(context)) }
    var autoSync by remember { mutableStateOf(SyncSettings.syncEnabled(context)) }
    var uploadExisting by remember { mutableStateOf(SyncSettings.uploadExistingEnabled(context)) }
    var clipAuto by remember { mutableStateOf(ClipboardToNote.isEnabled(context)) }
    var busy by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var status by remember {
        mutableStateOf(
            SyncSettings.lastSyncAt(context).let { at ->
                if (at > 0L) {
                    "آخرین همگام‌سازی: " +
                        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(at))
                } else {
                    ""
                }
            }
        )
    }

    fun persistAndSchedule() {
        SyncSettings.save(context, serverUrl, token, autoSync, uploadExisting)
        if (SyncSettings.isConfigured(context)) {
            try {
                SyncWorker.enqueuePeriodic(context)
            } catch (_: Exception) {
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تنظیمات و همگام‌سازی ☁️") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "آدرس Cloudflare Worker و توکن دستگاهی که روی سرور گذاشتی را وارد کن. " +
                        "توکن فقط روی همین گوشی ذخیره می‌شود؛ آن را در ریپو یا چت نگذار.",
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = {
                        serverUrl = it
                        urlError = null
                    },
                    label = { Text("آدرس سرور") },
                    placeholder = { Text("https://yaddasht-sync.…workers.dev") },
                    singleLine = true,
                    isError = urlError != null,
                    modifier = Modifier.fillMaxWidth()
                )

                val urlErr = urlError
                if (urlErr != null) {
                    Text(
                        urlErr,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("توکن دستگاه (DEVICE_TOKEN)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                    Text(
                        "دریافت خودکار هنگام بازشدن اپ و به‌صورت دوره‌ای",
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = uploadExisting,
                        onCheckedChange = { uploadExisting = it }
                    )
                    Text(
                        "آپلود یادداشت‌ها و وظیفه‌های موجود روی گوشی (پیش‌فرض خاموش)",
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = clipAuto,
                        onCheckedChange = { on ->
                            clipAuto = on
                            ClipboardToNote.setEnabled(context, on)
                            if (on) {
                                scope.launch {
                                    ClipboardToNote.captureIfNeeded(context)
                                }
                            }
                        }
                    )
                    Text(
                        "کپی خودکار در یادداشت: هر متنی که در گوشی کپی کنی، وقتی وارد چراغ راه شوی " +
                            "به‌صورت یادداشت جدید ذخیره می‌شود. (اندروید ۱۰ به بعد اجازه خواندن " +
                            "کلیپ‌بورد در پس‌زمینه را نمی‌دهد.)",
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (status.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(status, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val err = SyncSettings.validateServerUrl(serverUrl)
                    if (err != null) {
                        urlError = err
                    } else {
                        urlError = null
                        persistAndSchedule()
                        onDismiss()
                    }
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        val err = SyncSettings.validateServerUrl(serverUrl)
                        if (err != null) {
                            urlError = err
                        } else {
                            urlError = null
                            busy = true
                            persistAndSchedule()
                            scope.launch {
                                try {
                                    val result = SyncManager.syncNow(context)
                                    status = if (result.skipped) {
                                        "تنظیمات کامل نیست یا همگام‌سازی خودکار خاموش است."
                                    } else {
                                        "انجام شد: ${result.downloadedNotes} یادداشت و " +
                                            "${result.downloadedTasks} وظیفه دریافت شد" +
                                            if (result.uploaded > 0) "، ${result.uploaded} مورد آپلود شد." else "."
                                    }
                                } catch (e: Exception) {
                                    status = "خطا در همگام‌سازی: ${e.message ?: "نامشخص"}"
                                }
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(if (busy) "در حال همگام‌سازی…" else "همگام‌سازی حالا")
                }
                TextButton(onClick = onDismiss) {
                    Text("بستن")
                }
            }
        }
    )
}
