package com.msajed.tv.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** Result of reading coordinates typed with the remote. */
sealed interface CoordinateInput {
    data class Valid(val latitude: Double, val longitude: Double) : CoordinateInput
    /** Not two numbers. */
    data object Invalid : CoordinateInput
    /** Numbers, but not in Saudi Arabia (the app is fixed to Asia/Riyadh and Umm al-Qura). */
    data object OutsideSaudi : CoordinateInput
}

object Geo {

    /**
     * Lenient parsing for TV keyboards: Arabic-Indic digits, the Arabic decimal sign, a decimal
     * comma ("21,5433"), and both numbers typed into the first field ("21.5433, 39.1728" as Google
     * Maps shows them) are accepted. Swapped latitude/longitude is fixed silently — the Saudi
     * ranges don't overlap.
     */
    fun parseCoordinates(latText: String, lngText: String): CoordinateInput {
        val first = numbersIn(latText) ?: return CoordinateInput.Invalid
        val (a, b) = when (first.size) {
            2 -> first
            1 -> listOf(first[0], numbersIn(lngText)?.singleOrNull() ?: return CoordinateInput.Invalid)
            else -> return CoordinateInput.Invalid
        }
        return if (!isInSaudi(a, b) && isInSaudi(b, a)) check(b, a) else check(a, b)
    }

    /** Validates a fix (typed or detected) and rounds it. */
    fun check(lat: Double, lng: Double): CoordinateInput =
        if (isInSaudi(lat, lng)) CoordinateInput.Valid(round4(lat), round4(lng)) else CoordinateInput.OutsideSaudi

    /** Bounding box of the Kingdom (loose; only catches typos and swapped fields). */
    fun isInSaudi(lat: Double, lng: Double): Boolean = lat in 16.0..32.5 && lng in 34.0..56.0

    /** Great-circle distance (haversine). */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * 6371.0 * asin(sqrt(a))
    }

    /** ~11 m — far finer than prayer times need. */
    private fun round4(x: Double) = (x * 10_000).roundToLong() / 10_000.0

    /** Numbers in one field; null if anything isn't a number. */
    private fun numbersIn(text: String): List<Double>? {
        val s = normalize(text).trim(' ', ',', '،')
        if (s.isEmpty()) return emptyList()
        // A single comma with no dot or space is a decimal comma; otherwise commas separate numbers.
        if ('.' !in s && ' ' !in s && s.count { it == ',' } == 1) {
            return s.replace(',', '.').toDoubleOrNull()?.let(::listOf)
        }
        return s.split(Regex("[\\s,،]+")).map { it.toDoubleOrNull() ?: return null }
    }

    private fun normalize(s: String) = s.map {
        when (it) {
            in '٠'..'٩' -> '0' + (it - '٠')
            in '۰'..'۹' -> '0' + (it - '۰')
            '٫' -> '.'
            else -> it
        }
    }.joinToString("")
}
