package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

object CafeFormatters {
    private val pesoFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "PH")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    fun formatPeso(amount: Double): String {
        val formatted = pesoFormat.format(amount)
        return if (formatted.startsWith("PHP")) formatted.replace("PHP", "₱").trim() else formatted
    }

    fun formatDateDisplay(isoDate: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.US)
            val date = parser.parse(isoDate)
            if (date != null) formatter.format(date) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatEpochDateTime(millis: Long): String {
        if (millis <= 0L) return "Not scheduled"
        val formatter = SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.US)
        return formatter.format(Date(millis))
    }

    fun formatTimestamp(ts: com.google.firebase.Timestamp?): String {
        if (ts == null) return "Just now"
        val formatter = SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.US)
        return formatter.format(ts.toDate())
    }

    fun computeEventEpochMillis(isoDate: String, timeSlot: String): Long {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US)
            parser.isLenient = false
            parser.parse("$isoDate $timeSlot")?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun computeLockId(branchId: String, isoDate: String, timeSlot: String): String {
        val cleanSlot = timeSlot.replace(":", "").replace(" ", "_").lowercase(Locale.US)
        return "${branchId}_${isoDate}_${cleanSlot}"
    }

    fun todayIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun futureIsoDate(daysAhead: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun daysUntilEvent(eventEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = eventEpochMillis - nowMillis
        return diff / (24L * 60L * 60L * 1000L)
    }

    fun hoursUntilDeadline(deadlineMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = deadlineMillis - nowMillis
        return diff / (60L * 60L * 1000L)
    }

    @DrawableRes
    fun drawableForKey(key: String): Int = when (key) {
        "welcome_cafe" -> R.drawable.img_welcome_cafe
        "branch_venue" -> R.drawable.img_branch_venue
        "corporate_event" -> R.drawable.img_corporate_event
        "pkg_bilao_3_999" -> R.drawable.pkg_bilao_3_999
        "pkg_trays_5_1799" -> R.drawable.pkg_trays_5_1799
        "pkg_trays_6_2199" -> R.drawable.pkg_trays_6_2199
        "pkg_trays_7_2699" -> R.drawable.pkg_trays_7_2699
        "pkg_trays_8_2999" -> R.drawable.pkg_trays_8_2999
        "pkg_trays_10_2999" -> R.drawable.pkg_trays_10_2999
        "pkg_bilao_6_3499" -> R.drawable.pkg_bilao_6_3499
        "pkg_trays_10_3500" -> R.drawable.pkg_trays_10_3500
        "pkg_letchon_belly_3999" -> R.drawable.pkg_letchon_belly_3999
        "pkg_bilao_8_4499" -> R.drawable.pkg_bilao_8_4499
        "pkg_xl_trays_5799" -> R.drawable.pkg_xl_trays_5799
        "pkg_trays_15_cake_6500" -> R.drawable.pkg_trays_15_cake_6500
        "pkg_food_trays_6_7199" -> R.drawable.pkg_food_trays_6_7199
        "pkg_bilao_12_8500" -> R.drawable.pkg_bilao_12_8500
        "pkg_xl_letchon_9999" -> R.drawable.pkg_xl_letchon_9999
        "pkg_letchon_buo_16_14999" -> R.drawable.pkg_letchon_buo_16_14999
        "pkg_letchon_buo_32_24999" -> R.drawable.pkg_letchon_buo_32_24999
        else -> R.drawable.img_event_package
    }

    fun encodeReceiptUriToBase64(context: Context, uri: Uri): String? {
        return try {
            val rawStream = context.contentResolver.openInputStream(uri) ?: return null
            val original = rawStream.use { BitmapFactory.decodeStream(it) } ?: return null
            val maxDim = max(original.width, original.height)
            val scaled = if (maxDim > 960) {
                val ratio = 960f / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            var quality = 78
            val out = ByteArrayOutputStream()
            do {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                quality -= 12
            } while (out.size() > 210_000 && quality >= 30)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun shareTextReport(context: Context, title: String, content: String, fileName: String) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            file.writeText(content)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
            }
            context.startActivity(Intent.createChooser(shareIntent, title))
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
            }
            context.startActivity(Intent.createChooser(fallback, title))
        }
    }
}
