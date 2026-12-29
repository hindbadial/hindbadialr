package `in`.co.dnk.hindacc.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    /**
     * Indian comma grouping: 1,23,456.00 (optionally suffixed with Dr / Cr).
     */
    fun formatINR(value: Double, includeDrCr: Boolean = false): String {
        val absVal = abs(value)
        val fixed = String.format(Locale.US, "%.2f", absVal)
        val dotIdx = fixed.indexOf('.')
        val intPart = fixed.substring(0, dotIdx)
        val decPart = fixed.substring(dotIdx + 1)

        val formattedInt = if (intPart.length > 3) {
            val last3 = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val sb = StringBuilder()
            var count = 0
            for (i in rest.length - 1 downTo 0) {
                sb.append(rest[i])
                count++
                if (count == 2 && i != 0) {
                    sb.append(',')
                    count = 0
                }
            }
            "${sb.reverse()},$last3"
        } else {
            intPart
        }

        val numStr = "$formattedInt.$decPart"
        if (!includeDrCr) return numStr
        if (absVal < 0.005) return "$numStr —"
        return "$numStr ${if (value >= 0) "Dr" else "Cr"}"
    }

    fun drCrLabel(signedValue: Double): String = if (signedValue < 0.0) "Cr" else "Dr"

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun defaultVoucherDate(fystart: String): String {
        val today = todayIso()
        return if (fystart.isNotBlank() && today < fystart) fystart else today
    }

    fun formatDateDisplay(iso: String): String {
        val clean = iso.take(10)
        val parts = clean.split('-')
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else iso
    }

    fun millisToIso(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(Date(millis))

    fun isoToMillis(iso: String): Long? = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.parse(iso.take(10))?.time
    } catch (_: Exception) {
        null
    }
}
