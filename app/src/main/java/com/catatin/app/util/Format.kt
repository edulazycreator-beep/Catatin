package com.catatin.app.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val idLocale = Locale("id", "ID")

/** 2450000 -> "Rp2.450.000" */
fun formatMoney(amount: Long, symbol: String): String {
    val digits = abs(amount).toString().reversed().chunked(3).joinToString(".").reversed()
    return (if (amount < 0) "-" else "") + symbol + digits
}

fun today(): Long = LocalDate.now().toEpochDay()

private val shortFmt = DateTimeFormatter.ofPattern("d MMM", idLocale)
private val longFmt = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)

fun formatDay(epochDay: Long): String {
    val d = LocalDate.ofEpochDay(epochDay)
    return if (d.year == LocalDate.now().year) d.format(shortFmt) else d.format(longFmt)
}

/** "hari ini", "kemarin", "5 hari lalu", atau tanggal. */
fun relativeDay(epochDay: Long): String {
    val diff = today() - epochDay
    return when {
        diff == 0L -> "hari ini"
        diff == 1L -> "kemarin"
        diff in 2..30 -> "$diff hari lalu"
        else -> formatDay(epochDay)
    }
}

/** Keterangan jatuh tempo, misalnya "Lewat 5 hari" atau "Tempo besok". */
fun dueLabel(due: Long): String {
    val diff = due - today()
    return when {
        diff < 0 -> "Lewat ${-diff} hari"
        diff == 0L -> "Jatuh tempo hari ini"
        diff == 1L -> "Tempo besok"
        else -> "Tempo ${formatDay(due)}"
    }
}

fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

/** Ubah nomor lokal ke format internasional untuk wa.me. "0812-3456" -> "628123456". */
fun normalizePhone(phone: String, countryCode: String): String {
    val digits = phone.filter { it.isDigit() }
    return when {
        digits.startsWith("0") -> countryCode + digits.drop(1)
        digits.startsWith(countryCode) -> digits
        else -> countryCode + digits
    }
}
