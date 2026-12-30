package com.msajed.tv.domain

/** The thirteen regions, in the order of the numbers in `places_sa.tsv`. */
enum class Region(val arabic: String) {
    RIYADH("الرياض"),
    MAKKAH("مكة المكرمة"),
    MADINAH("المدينة المنورة"),
    QASSIM("القصيم"),
    EASTERN("الشرقية"),
    ASIR("عسير"),
    TABUK("تبوك"),
    HAIL("حائل"),
    NORTHERN_BORDERS("الحدود الشمالية"),
    JAZAN("جازان"),
    NAJRAN("نجران"),
    BAHA("الباحة"),
    JOUF("الجوف"),
}

enum class PlaceKind(val code: String) {
    /** Seat of a governorate or a region. */
    GOVERNORATE("g"),
    TOWN("t"),
    VILLAGE("v"),
    /** A district of a city, see [Place.city]. */
    DISTRICT("d"),
}

class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val region: Region,
    val kind: PlaceKind,
    /** For a district only. */
    val city: String? = null,
    aliases: List<String> = emptyList(),
) {
    /** What the display shows: «الحي، المدينة» for a district. */
    val label: String get() = if (city != null) "$name، $city" else name
    val isMain: Boolean get() = kind == PlaceKind.GOVERNORATE || kind == PlaceKind.TOWN

    internal val names: List<String> = (listOf(name) + aliases).map(Places::searchKey)
    internal val words: List<String> = (names + listOfNotNull(city?.let(Places::searchKey))).flatMap { it.split(' ') }

    fun distanceKm(lat: Double, lng: Double): Double = Geo.distanceKm(lat, lng, latitude, longitude)
}

/**
 * The offline list of Saudi places, built by `tools/build_places.py`. Used to pick the mosque's
 * place and to name a position that was typed or detected.
 */
class Places(val all: List<Place>) {
    val main: List<Place> = all.filter { it.isMain }

    fun inRegion(region: Region, kinds: Set<PlaceKind>): List<Place> =
        all.filter { it.region == region && it.kind in kinds }

    /** The main place closest to a position, and its distance in km. */
    fun nearestMain(latitude: Double, longitude: Double, except: Place? = null): Pair<Place, Double>? =
        main.filter { it !== except }.map { it to it.distanceKm(latitude, longitude) }.minByOrNull { it.second }

    /**
     * Best matches first: the exact name, then names that begin with [query], then places where
     * every typed word begins a word of the name or the city («نرجس الرياض»), then any containing it.
     */
    fun search(query: String, limit: Int = 100): List<Place> {
        val q = searchKey(query)
        if (q.isEmpty()) return emptyList()
        val typed = q.split(' ')
        fun rank(p: Place): Int? = when {
            p.names.any { it == q } -> 0
            p.names.any { it.startsWith(q) } -> 1
            typed.all { t -> p.words.any { it.startsWith(t) } } -> 2
            p.names.any { q in it } -> 3
            else -> null
        }
        return all.mapNotNull { p -> rank(p)?.let { p to it } }
            .sortedWith(compareBy({ it.second }, { it.first.kind }, { it.first.name.length }))
            .take(limit).map { it.first }
    }

    /**
     * Names a position, or null when no listed place is near enough to be honest about. [precise]
     * is false for a detected position: Android blurs a coarse fix by a km or two, which is enough
     * to name the wrong district, so only the town is named.
     */
    fun nameAt(latitude: Double, longitude: Double, precise: Boolean): Place? {
        val near = all.map { it to it.distanceKm(latitude, longitude) }
            .filter { it.second <= REACH_KM || (it.first.name in CITY_REACH_KM && it.first.isMain) }
            .sortedBy { it.second }
        val settled = near.filter { it.first.kind != PlaceKind.DISTRICT }
        if (precise) {
            near.firstOrNull()?.let { (p, km) -> if (p.kind == PlaceKind.DISTRICT && km <= CLOSE_KM) return p }
        }
        settled.firstOrNull { it.first.isMain && it.second <= CLOSE_KM }?.let { return it.first }
        if (precise) settled.firstOrNull()?.let { (p, km) -> if (km <= VILLAGE_KM) return p }
        settled.firstOrNull { (p, km) -> p.isMain && km <= (CITY_REACH_KM[p.name] ?: 0.0) }?.let { return it.first }
        return settled.firstOrNull()?.takeIf { it.second <= REACH_KM }?.first
    }

    companion object {
        private const val REACH_KM = 15.0
        private const val CLOSE_KM = 3.0
        private const val VILLAGE_KM = 1.5

        /** Cities wide enough that a mosque far from the centre is still in them. */
        private val CITY_REACH_KM = mapOf(
            "الرياض" to 35.0, "جدة" to 30.0, "مكة المكرمة" to 18.0, "المدينة المنورة" to 18.0, "الدمام" to 12.0,
            "الطائف" to 12.0, "تبوك" to 15.0, "بريدة" to 12.0, "حائل" to 12.0, "الخبر" to 10.0, "الأحساء" to 6.0,
            "الخرج" to 10.0, "أبها" to 7.0, "خميس مشيط" to 10.0, "نجران" to 10.0, "جازان" to 8.0, "الجبيل" to 10.0,
        )

        /** Skips lines it cannot read rather than failing: a missing village is better than no list. */
        fun parse(lines: Sequence<String>): Places = Places(lines.mapNotNull(::parseLine).toList())

        private fun parseLine(line: String): Place? {
            val f = line.split('\t')
            if (f.size < 6) return null
            val kind = PlaceKind.entries.firstOrNull { it.code == f[4] } ?: return null
            val district = kind == PlaceKind.DISTRICT
            return Place(
                name = f[2],
                latitude = f[0].toDoubleOrNull() ?: return null,
                longitude = f[1].toDoubleOrNull() ?: return null,
                region = Region.entries.getOrNull(f[3].toIntOrNull() ?: return null) ?: return null,
                kind = kind,
                city = f[5].takeIf { district && it.isNotEmpty() },
                aliases = if (district) emptyList() else f[5].split(',').filter { it.isNotBlank() },
            )
        }

        /** Spelling-insensitive: no vowel marks, hamza forms, «ال», or ة/ه and ى/ي differences. */
        fun searchKey(text: String): String {
            val plain = buildString {
                for (c in text) when (c) {
                    in '\u064B'..'\u0652', '\u0670', '\u0640', 'ء' -> Unit
                    'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                    'ة' -> append('ه')
                    'ى', 'ئ' -> append('ي')
                    'ؤ' -> append('و')
                    in '٠'..'٩' -> append('0' + (c - '٠'))
                    else -> append(if (c.isLetterOrDigit()) c else ' ')
                }
            }
            return plain.split(' ').map { it.removePrefix("ال") }.filter { it.isNotEmpty() }.joinToString(" ")
        }
    }
}
