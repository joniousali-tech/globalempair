package com.example.ui

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object EmpireFormatters {
    private val usdFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 2
        }

    fun money(amount: Double, currencySymbol: String = "$"): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val absVal = abs(safe)
        val sign = if (safe < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000.0 -> "$sign$currencySymbol${String.format(Locale.US, "%.2f", absVal / 1_000_000_000.0)}B"
            absVal >= 1_000_000.0 -> "$sign$currencySymbol${String.format(Locale.US, "%.2f", absVal / 1_000_000.0)}M"
            absVal >= 10_000.0 -> "$sign$currencySymbol${String.format(Locale.US, "%,.0f", absVal)}"
            else -> "$sign$currencySymbol${String.format(Locale.US, "%,.2f", absVal)}"
        }
    }

    fun fullUsd(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        return usdFormat.format(safe)
    }

    fun pct(rate: Double): String {
        val safe = if (rate.isFinite()) rate else 0.0
        return "${String.format(Locale.US, "%.2f", safe * 100.0)}%"
    }

    fun signedPct(pctValue: Double): String {
        val safe = if (pctValue.isFinite()) pctValue else 0.0
        val prefix = if (safe >= 0.0) "+" else ""
        return "$prefix${String.format(Locale.US, "%.2f", safe)}%"
    }

    fun decimal(value: Double, decimals: Int = 2): String {
        val safe = if (value.isFinite()) value else 0.0
        return String.format(Locale.US, "%.${decimals.coerceIn(0, 6)}f", safe)
    }

    /**
     * Converts Persian/Arabic numerals and decimal separators to standard ASCII so
     * numeric TextFields parse cleanly regardless of system keyboard language.
     */
    fun normalizeAsciiDigits(input: String, allowDecimal: Boolean = true): String {
        val sb = StringBuilder(input.length)
        var dotSeen = false
        for (ch in input) {
            val mapped = when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                '٬' -> null // Arabic thousands separator
                '٫', ',', '،', '.' -> if (allowDecimal) '.' else null
                in '0'..'9' -> ch
                else -> null
            }
            if (mapped != null) {
                if (mapped == '.') {
                    if (!dotSeen) {
                        dotSeen = true
                        sb.append('.')
                    }
                } else {
                    sb.append(mapped)
                }
            }
        }
        return sb.toString()
    }
}
