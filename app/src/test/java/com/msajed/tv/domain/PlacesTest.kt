package com.msajed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The list that ships in the app; unit tests run in the module folder. */
internal fun bundledPlaces(): Places =
    File("src/main/assets/places_sa.tsv").bufferedReader(Charsets.UTF_8).useLines { Places.parse(it) }

class PlacesTest {

    private val places = bundledPlaces()
    private fun label(lat: Double, lng: Double, precise: Boolean = true) = places.nameAt(lat, lng, precise)?.label

    @Test fun everyLineIsReadAndInsideTheKingdom() {
        assertEquals(File("src/main/assets/places_sa.tsv").readLines().size, places.all.size)
        assertTrue(places.all.size > 4000)
        assertTrue(places.all.all { Geo.isInSaudi(it.latitude, it.longitude) && it.name.length > 1 })
        assertTrue(places.all.filter { it.kind == PlaceKind.DISTRICT }.all { it.city != null })
    }

    /** Screens saved with the first version hold these names and coordinates; they must not move. */
    @Test fun theFirstCitiesKeepTheirCoordinates() {
        val old = mapOf(
            "مكة المكرمة" to (21.4225 to 39.8262), "المدينة المنورة" to (24.4672 to 39.6111), "الرياض" to (24.7136 to 46.6753),
            "جدة" to (21.5433 to 39.1728), "الدمام" to (26.4207 to 50.0888), "الخبر" to (26.2172 to 50.1971),
            "الظهران" to (26.2361 to 50.0393), "القطيف" to (26.5650 to 50.0119), "الجبيل" to (27.0174 to 49.6225),
            "الأحساء" to (25.3833 to 49.5864), "الطائف" to (21.2703 to 40.4158), "رابغ" to (22.7986 to 39.0349),
            "ينبع" to (24.0895 to 38.0618), "القنفذة" to (19.1264 to 41.0789), "تبوك" to (28.3835 to 36.5662),
            "بريدة" to (26.3260 to 43.9750), "عنيزة" to (26.0840 to 43.9935), "حائل" to (27.5114 to 41.7208),
            "أبها" to (18.2164 to 42.5053), "خميس مشيط" to (18.3000 to 42.7333), "جازان" to (16.8892 to 42.5511),
            "نجران" to (17.4917 to 44.1322), "الباحة" to (20.0129 to 41.4677), "عرعر" to (30.9753 to 41.0381),
            "سكاكا" to (29.9697 to 40.2064), "حفر الباطن" to (28.4328 to 45.9708),
        )
        for ((name, at) in old) {
            val p = places.main.single { it.name == name }
            assertEquals(name, at, p.latitude to p.longitude)
        }
    }

    @Test fun everyRegionStartsWithItsGovernorates() {
        for (r in Region.entries) {
            val first = places.inRegion(r, PlaceKind.entries.toSet()).first()
            assertEquals(r.arabic, PlaceKind.GOVERNORATE, first.kind)
        }
        assertEquals("الرياض", places.inRegion(Region.RIYADH, setOf(PlaceKind.GOVERNORATE)).first().name)
    }

    @Test fun mainPlacesAreNotRepeated() {
        val repeated = places.main.groupBy { it.name to it.region }.filterValues { it.size > 1 }
        assertTrue("$repeated", repeated.isEmpty())
    }

    /** Official centres the first list lacked; one from each part of the Kingdom. */
    @Test fun officialCentresAreListedWhereTheyAre() {
        val some = mapOf(
            ("تندحة" to Region.ASIR) to (18.36 to 42.83), ("بللسمر" to Region.ASIR) to (18.78 to 42.25),
            ("السفانية" to Region.EASTERN) to (27.94 to 48.66), ("يبرين" to Region.EASTERN) to (23.26 to 48.98),
            ("الفرعين" to Region.ASIR) to (18.14 to 42.96), ("خب روضان" to Region.QASSIM) to (26.27 to 43.89),
            ("الشعراء" to Region.RIYADH) to (24.27 to 44.19), ("المظيلف" to Region.MAKKAH) to (19.54 to 41.06),
        )
        for ((key, at) in some) {
            val p = places.search(key.first).first { it.name == key.first && it.region == key.second }
            assertEquals(key.first, at.first, p.latitude, .03)
            assertEquals(key.first, at.second, p.longitude, .03)
        }
    }

    /** The phone list had these under the neighbouring region; the official list of centres decides. */
    @Test fun borderVillagesAreInTheirOfficialRegion() {
        fun regions(name: String) = places.all.filter { it.name == name }.map { it.region }
        assertEquals(listOf(Region.MAKKAH), regions("الغافة"))
        assertTrue(Region.QASSIM in regions("سامودة") && Region.RIYADH !in regions("سامودة"))
    }

    @Test fun searchIgnoresSpellingDifferences() {
        fun first(q: String) = places.search(q).first().name
        assertEquals("أبها", first("ابها"))
        assertEquals("الدوادمي", first("دوادمى"))
        assertEquals("جدة", first("جده"))
        assertEquals("رفحاء", first("رفحا"))
        assertEquals("جازان", first("جيزان"))
        assertEquals("الأفلاج", first("ليلى"))
        assertEquals("النرجس، الرياض", places.search("نرجس الرياض").first().label)
        assertTrue(places.search("   ").isEmpty())
        assertTrue(places.search("ال").isEmpty())
        assertTrue(places.search("قققق").isEmpty())
    }

    @Test fun namesAPosition() {
        assertEquals("النرجس، الرياض", label(24.9186, 46.6257))
        assertEquals("الرياض", label(24.9186, 46.6257, precise = false)) // a blurred fix can't tell the district
        assertEquals("الدوادمي", label(24.51, 44.40))
        assertEquals("المدينة المنورة", label(24.53, 39.66))
        assertNull(label(19.5, 52.0)) // the Empty Quarter
    }
}
