package com.msajed.tv.data

import com.msajed.tv.domain.Geo

/**
 * Bundled offline city list (city-centre coordinates).
 * Fine-tune per mosque with the per-prayer minute adjustments in settings.
 */
data class City(val name: String, val latitude: Double, val longitude: Double)

object Cities {
    val saudi = listOf(
        City("مكة المكرمة", 21.4225, 39.8262),
        City("المدينة المنورة", 24.4672, 39.6111),
        City("الرياض", 24.7136, 46.6753),
        City("جدة", 21.5433, 39.1728),
        City("الدمام", 26.4207, 50.0888),
        City("الخبر", 26.2172, 50.1971),
        City("الظهران", 26.2361, 50.0393),
        City("القطيف", 26.5650, 50.0119),
        City("الجبيل", 27.0174, 49.6225),
        City("الأحساء", 25.3833, 49.5864),
        City("الطائف", 21.2703, 40.4158),
        City("رابغ", 22.7986, 39.0349),
        City("ينبع", 24.0895, 38.0618),
        City("القنفذة", 19.1264, 41.0789),
        City("تبوك", 28.3835, 36.5662),
        City("بريدة", 26.3260, 43.9750),
        City("عنيزة", 26.0840, 43.9935),
        City("حائل", 27.5114, 41.7208),
        City("أبها", 18.2164, 42.5053),
        City("خميس مشيط", 18.3000, 42.7333),
        City("جازان", 16.8892, 42.5511),
        City("نجران", 17.4917, 44.1322),
        City("الباحة", 20.0129, 41.4677),
        City("عرعر", 30.9753, 41.0381),
        City("سكاكا", 29.9697, 40.2064),
        City("حفر الباطن", 28.4328, 45.9708),
    )

    fun byName(name: String): City? = saudi.firstOrNull { it.name == name }

    /** Closest bundled city and its distance in km — shown to confirm custom coordinates. */
    fun nearest(latitude: Double, longitude: Double): Pair<City, Double> =
        saudi.map { it to Geo.distanceKm(latitude, longitude, it.latitude, it.longitude) }
            .minBy { it.second }
}
