package com.msajed.tv.domain

import com.msajed.tv.data.Cities
import org.junit.Assert.assertEquals
import org.junit.Test

class GeoTest {

    private val jeddah = CoordinateInput.Valid(21.5433, 39.1728)

    @Test fun plainNumbers() = assertEquals(jeddah, Geo.parseCoordinates("21.5433", "39.1728"))

    @Test fun roundsToFourDecimals() =
        assertEquals(jeddah, Geo.parseCoordinates("21.543301", "39.172799"))

    @Test fun arabicDigitsAndDecimalSign() =
        assertEquals(jeddah, Geo.parseCoordinates("٢١٫٥٤٣٣", "٣٩٫١٧٢٨"))

    @Test fun bothNumbersInOneField() =
        assertEquals(jeddah, Geo.parseCoordinates("21.5433, 39.1728", ""))

    @Test fun swappedFieldsAreFixed() = assertEquals(jeddah, Geo.parseCoordinates("39.1728", "21.5433"))

    @Test fun decimalComma() = assertEquals(jeddah, Geo.parseCoordinates("21,5433", "39,1728"))

    @Test fun strayTrailingSeparator() = assertEquals(jeddah, Geo.parseCoordinates("21.5433,", " 39.1728 "))

    @Test fun pairInFirstFieldIgnoresSecond() =
        assertEquals(jeddah, Geo.parseCoordinates("21.5433 39.1728", "42.7333"))

    @Test fun rejectsBadInput() {
        assertEquals(CoordinateInput.Invalid, Geo.parseCoordinates("21.5", ""))
        assertEquals(CoordinateInput.Invalid, Geo.parseCoordinates("abc", "39.1"))
        assertEquals(CoordinateInput.OutsideSaudi, Geo.parseCoordinates("30.0444", "31.2357")) // Cairo
    }

    @Test fun detectedFixIsNotSwapped() {
        // (40, 20) is in Europe; swapped it would land in Saudi — a real fix must not be "fixed".
        assertEquals(CoordinateInput.OutsideSaudi, Geo.check(40.0, 20.0))
    }

    @Test fun nearestCity() {
        val (city, km) = Cities.nearest(21.49, 39.19) // south Jeddah
        assertEquals("جدة", city.name)
        assertEquals(6.0, km, 1.5)
    }
}
