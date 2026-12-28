package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.core.Amount

object AmountParser {
    private val pattern = Regex("""^\d+(?:[.,]\d{1,2})?$""")

    fun parse(text: String): Amount? {
        val normalized = text.trim().replace(" ", "").replace(',', '.')
        if (!pattern.matches(normalized)) return null
        val parts = normalized.split('.')
        val whole = parts[0].toLongOrNull() ?: return null
        val fraction = parts.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
        if (whole > (Long.MAX_VALUE - fraction) / 100L) return null
        val minorUnits = whole * 100L + fraction
        if (minorUnits <= 0L) return null
        return Amount(minorUnits)
    }

    fun format(minorUnits: Long): String {
        val absolute = if (minorUnits < 0) -minorUnits else minorUnits
        val whole = absolute / 100L
        val fraction = absolute % 100L
        val sign = if (minorUnits < 0) "-" else ""
        return "$sign$whole,${fraction.toString().padStart(2, '0')}"
    }
}
