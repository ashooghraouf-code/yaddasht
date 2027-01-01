package ir.yaddasht.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * مشخصات ویرایش عکس؛ همهٔ عملیات روی کپی انجام می‌شود و فایل مبدأ دست‌نخورده می‌ماند.
 *
 * - [cropAspect] نسبت آمادهٔ برش است (مثلاً 1f برای ۱:۱) و قاب با مرکز
 *   ([cropCenterX] ،[cropCenterY]) در بازهٔ ۰ تا ۱ روی عکس جابه‌جا می‌شود.
 * - اگر [useFreeCrop] روشن باشد، برش آزاد با کسرهای [freeCropWidthFraction] و
 *   [freeCropHeightFraction] از عرض/ارتفاع عکس و همان مرکز ساخته می‌شود.
 * - [targetWidth] / [targetHeight] اندازهٔ دلخواه خروجی است؛ اگر فقط یکی داده شود،
 *   ضلع دیگر متناسب حفظ می‌شود. اگر هیچ‌کدام داده نشوند، [maxDimension] (بیشینهٔ ضلع،
 *   بدون بزرگ‌نمایی) اعمال می‌شود و ۰ یعنی اندازهٔ اصلی.
 */
data class ImageEditSpec(
    val rotationDegrees: Int = 0,
    val cropAspect: Float? = null,
    val cropCenterX: Float = 0.5f,
    val cropCenterY: Float = 0.5f,
    val cropScale: Float = 1f,
    val useFreeCrop: Boolean = false,
    val freeCropWidthFraction: Float = 1f,
    val freeCropHeightFraction: Float = 1f,
    val maxDimension: Int = 0,
    val targetWidth: Int = 0,
    val targetHeight: Int = 0
) {
    val isCropActive: Boolean
        get() = useFreeCrop || (cropAspect != null && cropAspect > 0f && !cropAspect.isNaN())
}

object ImageEditHelper {

    private const val DECODE_MAX_DIM = 3000

    /** رقم‌های فارسی و عربی را به لاتین تبدیل می‌کند تا پارس عددی روی هر کیبوردی کار کند. */
    fun normalizeDigits(input: String): String = input.map { ch ->
        when (ch) {
            in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
            in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
            else -> ch
        }
    }.joinToString("")

    /** چرخش ثبت‌شده در EXIF فایل (۰، ۹۰، ۱۸۰ یا ۲۷۰)؛ برای پیش‌نمایش و اصلاح جهت. */
    fun orientationDegrees(source: File): Int {
        return try {
            val exif = ExifInterface(source.absolutePath)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }

    /** ابعاد عکس پس از اصلاح جهت EXIF (قبل از چرخش دستی کاربر)؛ در خطا (۰،۰). */
    fun sourceDimensions(source: File): Pair<Int, Int> {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w <= 0 || h <= 0) {
                0 to 0
            } else if (orientationDegrees(source) % 180 != 0) {
                h to w
            } else {
                w to h
            }
        } catch (e: Exception) {
            0 to 0
        }
    }

    /** ابعاد واقعی یک فایل تصویری بدون خواندن کامل آن؛ در خطا (۰،۰). */
    fun fileDimensions(file: File): Pair<Int, Int> {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            bounds.outWidth to bounds.outHeight
        } catch (e: Exception) {
            0 to 0
        }
    }

    /**
     * نسخهٔ نرمال‌شدهٔ عکس (با جهت درست EXIF) برای پیش‌نمایش زنده با بیشینهٔ ضلع
     * [maxDim] برمی‌گرداند؛ در خطا null. مالکیت بیت‌مپ برگشتی با صدازننده است.
     */
    fun loadNormalizedBitmap(source: File, maxDim: Int): Bitmap? {
        if (!source.exists() || source.length() == 0L) return null
        return try {
            val bmp = decodeSampled(source, maxDim) ?: return null
            val fixed = rotate(bmp, orientationDegrees(source))
            if (fixed !== bmp) bmp.recycle()
            fixed
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** چرخش بیت‌مپ برای پیش‌نمایش؛ اگر چرخش صفر باشد همان بیت‌مپ برمی‌گردد. */
    fun rotateForPreview(bitmap: Bitmap, degrees: Int): Bitmap = rotate(bitmap, degrees)

    /**
     * مستطیل برش روی عکسی با ابعاد [srcW]×[srcH] (پس از چرخش) بر اساس مشخصات؛
     * هم پیش‌نمایش و هم خروجی نهایی از همین تابع استفاده می‌کنند تا دقیقاً یکی باشند.
     */
    fun computeCropRect(srcW: Int, srcH: Int, spec: ImageEditSpec): Rect {
        if (srcW <= 0 || srcH <= 0) return Rect(0, 0, 0, 0)
        if (!spec.isCropActive) return Rect(0, 0, srcW, srcH)

        val cw: Int
        val ch: Int
        if (spec.useFreeCrop) {
            cw = (srcW * spec.freeCropWidthFraction.coerceIn(0.05f, 1f)).roundToInt()
            ch = (srcH * spec.freeCropHeightFraction.coerceIn(0.05f, 1f)).roundToInt()
        } else {
            val aspect = spec.cropAspect ?: return Rect(0, 0, srcW, srcH)
            val current = srcW.toFloat() / srcH.toFloat()
            if (current > aspect) {
                ch = srcH
                cw = (srcH * aspect).roundToInt()
            } else {
                cw = srcW
                ch = (srcW / aspect).roundToInt()
            }
        }
        if (!spec.useFreeCrop) {
            val s = spec.cropScale.coerceIn(0.05f, 1f)
            cw = (cw * s).roundToInt().coerceIn(1, srcW)
            ch = (ch * s).roundToInt().coerceIn(1, srcH)
        }
        val width = cw.coerceIn(1, srcW)
        val height = ch.coerceIn(1, srcH)
        val cx = spec.cropCenterX.coerceIn(0f, 1f)
        val cy = spec.cropCenterY.coerceIn(0f, 1f)
        val x = (srcW * cx - width / 2f).roundToInt().coerceIn(0, srcW - width)
        val y = (srcH * cy - height / 2f).roundToInt().coerceIn(0, srcH - height)
        return Rect(x, y, x + width, y + height)
    }

    /** ابعاد خروجی پس از برش و تغییر اندازه، برای نمایش زنده به کاربر. */
    fun outputDimensions(srcW: Int, srcH: Int, spec: ImageEditSpec): Pair<Int, Int> {
        if (srcW <= 0 || srcH <= 0) return 0 to 0
        val crop = computeCropRect(srcW, srcH, spec)
        return resizedDimensions(crop.width(), crop.height(), spec)
    }

    private fun resizedDimensions(w: Int, h: Int, spec: ImageEditSpec): Pair<Int, Int> {
        if (w <= 0 || h <= 0) return 0 to 0
        val tw = spec.targetWidth
        val th = spec.targetHeight
        if (tw > 0 && th > 0) return tw to th
        if (tw > 0) {
            return tw to max(1, (h.toFloat() * tw.toFloat() / w.toFloat()).roundToInt())
        }
        if (th > 0) {
            return max(1, (w.toFloat() * th.toFloat() / h.toFloat()).roundToInt()) to th
        }
        if (spec.maxDimension > 0) {
            val largest = max(w, h)
            if (largest > spec.maxDimension) {
                val scale = spec.maxDimension.toFloat() / largest.toFloat()
                return max(1, (w * scale).roundToInt()) to max(1, (h * scale).roundToInt())
            }
        }
        return w to h
    }

    /**
     * عکس را از فایل مبدأ می‌خواند، ویرایش را روی کپی اعمال می‌کند و نتیجه را فقط
     * پس از encode و ذخیرهٔ موفق به‌صورت فایل جدید برمی‌گرداند.
     * در صورت هر خطایی null برمی‌گردد و هیچ فایل ناقصی باقی نمی‌گذارد؛
     * فایل مبدأ هرگز تغییر نمی‌کند و هیچ رکوردی در دیتابیس دست‌کاری نمی‌شود.
     */
    fun applyEdit(source: File, spec: ImageEditSpec, destDir: File): File? {
        if (!source.exists() || source.length() == 0L) return null
        destDir.mkdirs()
        val stamp = System.currentTimeMillis()
        val tmp = File(destDir, "edit_$stamp.tmp.jpg")
        val dest = File(destDir, "edit_$stamp.jpg")
        var bitmap: Bitmap? = null
        var out: FileOutputStream? = null
        var result: File? = null
        try {
            val decodeCap = max(DECODE_MAX_DIM, max(spec.targetWidth, max(spec.targetHeight, spec.maxDimension))).coerceAtMost(4096)
            var bmp: Bitmap = decodeSampled(source, decodeCap) ?: return null
            bitmap = bmp

            val exifFixed = rotate(bmp, orientationDegrees(source))
            if (exifFixed !== bmp) bmp.recycle()
            bmp = exifFixed
            bitmap = bmp

            val rotated = rotate(bmp, spec.rotationDegrees)
            if (rotated !== bmp) bmp.recycle()
            bmp = rotated
            bitmap = bmp

            if (spec.isCropActive) {
                val rect = computeCropRect(bmp.width, bmp.height, spec)
                if (rect.width() > 0 && rect.height() > 0 &&
                    (rect.left > 0 || rect.top > 0 || rect.width() != bmp.width || rect.height() != bmp.height)
                ) {
                    val cropped = Bitmap.createBitmap(bmp, rect.left, rect.top, rect.width(), rect.height())
                    if (cropped !== bmp) bmp.recycle()
                    bmp = cropped
                    bitmap = bmp
                }
            }

            val target = resizedDimensions(bmp.width, bmp.height, spec)
            if (target.first > 0 && target.second > 0 &&
                (target.first != bmp.width || target.second != bmp.height)
            ) {
                val resized = Bitmap.createScaledBitmap(bmp, target.first, target.second, true)
                if (resized !== bmp) bmp.recycle()
                bmp = resized
                bitmap = bmp
            }

            val flat = flatten(bmp)
            if (flat !== bmp) bmp.recycle()
            bmp = flat
            bitmap = bmp

            out = FileOutputStream(tmp)
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)) return null
            out.flush()
            out.close()
            out = null

            if (!tmp.exists() || tmp.length() == 0L) return null
            val saved = if (tmp.renameTo(dest)) dest else {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
                dest
            }
            if (saved.exists() && saved.length() > 0) {
                result = saved
            } else {
                saved.delete()
            }
        } catch (e: OutOfMemoryError) {
            result = null
        } catch (e: Exception) {
            result = null
        } finally {
            try {
                out?.close()
            } catch (_: Exception) {
            }
            try {
                bitmap?.recycle()
            } catch (_: Exception) {
            }
            if (tmp.exists()) tmp.delete()
        }
        return result
    }

    private fun decodeSampled(source: File, targetMax: Int): Bitmap? {
        var maxDim = targetMax
        repeat(4) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(source.absolutePath, bounds)
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    var sample = 1
                    var w = bounds.outWidth
                    var h = bounds.outHeight
                    while (max(w, h) > maxDim) {
                        sample *= 2
                        w /= 2
                        h /= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    return BitmapFactory.decodeFile(source.absolutePath, opts)
                }
                return null
            } catch (e: OutOfMemoryError) {
                maxDim /= 2
            }
        }
        return null
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return bitmap
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun centerCropToAspect(bitmap: Bitmap, aspect: Float): Bitmap {
        if (aspect.isNaN() || aspect.isInfinite() || aspect == 0f) return bitmap
        val w = bitmap.width
        val h = bitmap.height
        val current = w.toFloat() / h.toFloat()
        if (abs(current - aspect) < 0.01f) return bitmap
        var cw = w
        var ch = h
        if (current > aspect) {
            cw = (h * aspect).roundToInt().coerceIn(1, w)
        } else {
            ch = (w / aspect).roundToInt().coerceIn(1, h)
        }
        val x = (w - cw) / 2
        val y = (h - ch) / 2
        return Bitmap.createBitmap(bitmap, x, y, cw, ch)
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (maxDimension <= 0 || largest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / largest.toFloat()
        val nw = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val nh = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }

    /** برای JPEG، شفافیت را روی پس‌زمینهٔ سفید مسطح می‌کند. */
    private fun flatten(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }
}
