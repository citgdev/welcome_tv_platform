package com.citg.welcome.ui

import java.text.NumberFormat
import java.util.Locale

/**
 * Amounts read "₱ 4,500.00" everywhere (plan section 5).
 *
 * Fixed to en-PH grouping rather than the box's locale: a box set to another
 * language must still show a Philippine peso bill the same way.
 */
private val pesoFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

fun formatPeso(amount: Double): String = "₱ ${pesoFormat.format(amount)}"

/** Payments show as "− ₱ 5,000.00". */
fun formatPesoSigned(amount: Double, isPayment: Boolean): String =
    if (isPayment) "− ${formatPeso(kotlin.math.abs(amount))}" else formatPeso(amount)
