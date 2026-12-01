package com.blackholelab.app.ui

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

object Formatters {

    fun formatSpin(spin: Double): String {
        return when {
            abs(spin) < 0.0005 -> "0.00"
            spin > 0.0 -> String.format(Locale.US, "+%.3f", spin).trimEnd('0').let {
                if (it.endsWith(".")) "${it}0" else if (it.substringAfter('.').length == 1) "${it}0" else it
            }
            else -> String.format(Locale.US, "%.3f", spin).trimEnd('0').let {
                if (it.endsWith(".")) "${it}0" else if (it.substringAfter('.').length == 1) "${it}0" else it
            }
        }
    }

    fun formatRg(rg: Double): String = String.format(Locale.US, "%.2f rg", rg)

    fun formatKm(km: Double): String {
        return when {
            km < 1_000.0 -> String.format(Locale.US, "%.1f km", km)
            km < 1_000_000.0 -> String.format(Locale.US, "%,.0f km", km)
            else -> {
                val exp = floor(log10(km)).toInt()
                val mantissa = km / 10.0.pow(exp)
                String.format(Locale.US, "%.2f × 10^%d km", mantissa, exp)
            }
        }
    }

    fun formatMassSolar(massSolar: Double): String {
        return when {
            massSolar < 100.0 -> String.format(Locale.US, "%.1f M☉", massSolar)
            massSolar < 10_000.0 -> String.format(Locale.US, "%,.0f M☉", massSolar)
            else -> {
                val exp = floor(log10(massSolar)).toInt()
                val mantissa = massSolar / 10.0.pow(exp)
                String.format(Locale.US, "%.2f × 10^%d M☉", mantissa, exp)
            }
        }
    }

    fun formatKelvin(kelvin: Double): String = String.format(Locale.US, "%,d K", kelvin.toInt())
}
