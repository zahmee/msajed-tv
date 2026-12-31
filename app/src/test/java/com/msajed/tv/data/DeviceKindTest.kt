package com.msajed.tv.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceKindTest {
    @Test fun phonesAndComputersGetTheirOwnScreens() {
        assertTrue(DeviceKind.isHandheld(television = false, touch = true, computer = false))
        assertTrue(DeviceKind.isHandheld(television = false, touch = false, computer = true))
    }

    @Test fun everyTelevisionAndBoxStaysADisplay() {
        assertFalse(DeviceKind.isHandheld(television = true, touch = false, computer = false))
        assertFalse(DeviceKind.isHandheld(television = true, touch = true, computer = false))
        assertFalse("a box without the TV software", DeviceKind.isHandheld(television = false, touch = false, computer = false))
    }
}
