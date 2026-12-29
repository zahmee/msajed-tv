package com.msajed.tv.domain

import org.junit.Assert.*
import org.junit.Test

class ClockTrustTest {
    private val anchor = ClockAnchor(1_800_000_000_000, 10_000, 12)
    @Test fun acceptsMonotonicProgressIncludingSleep() {
        assertTrue(ClockTrust.trusted(anchor.wallMillis + 86_400_000, anchor.elapsedMillis + 86_400_000, 12, anchor))
    }
    @Test fun requiresConfirmationWithoutIndependentTime() {
        assertFalse(ClockTrust.trusted(anchor.wallMillis, 10_000, 12, null))
    }
    @Test fun rebootInvalidatesConfirmationEvenInSameYear() {
        assertFalse(ClockTrust.trusted(anchor.wallMillis, 20_000, 13, anchor))
    }
    @Test fun forwardAndBackwardJumpsAreRejected() {
        for (jump in listOf(-3_600_000L, 3_600_000L)) {
            assertFalse(ClockTrust.trusted(anchor.wallMillis + jump, 10_000, 12, anchor))
        }
    }
    @Test fun independentTimeCanValidateWithoutSavedAnchor() {
        assertTrue(ClockTrust.trusted(anchor.wallMillis, 10_000, 13, null, anchor.wallMillis + 500))
    }
    @Test fun independentTimeOverridesIncorrectManualConfirmation() {
        assertFalse(ClockTrust.trusted(anchor.wallMillis, 10_000, 12, anchor, anchor.wallMillis + 3_600_000))
    }
    @Test fun unavailableBootCounterAndElapsedRollbackAreRejected() {
        assertFalse(ClockTrust.trusted(anchor.wallMillis, 10_000, -1, anchor.copy(bootCount = -1)))
        assertFalse(ClockTrust.trusted(anchor.wallMillis, 9_000, 12, anchor))
    }

    // Last good moment: boot 12, uptime 5 h. Power cut, then boot 13 with 2 min of uptime.
    private val lastGood = ClockAnchor(1_800_000_000_000, 5 * 3_600_000L, 12)
    private val hour = 3_600_000L
    private fun afterReboot(wall: Long) =
        ClockTrust.trusted(wall, elapsedMillis = 120_000, bootCount = 13, anchor = null, lastGood = lastGood)

    @Test fun rtcClockResumesAfterPowerCutWithoutConfirmation() {
        assertTrue(afterReboot(lastGood.wallMillis + 3 * hour))
    }
    @Test fun resetClockAfterPowerCutNeedsConfirmation() {
        assertFalse(afterReboot(lastGood.wallMillis - 48 * hour))
    }
    @Test fun clockRestoredToShutdownTimeNeedsConfirmation() {
        // Less time passed than this boot's own uptime: the clock did not run while off.
        assertFalse(afterReboot(lastGood.wallMillis + 30_000))
    }
    @Test fun outageLongerThanAWeekNeedsConfirmation() {
        assertFalse(afterReboot(lastGood.wallMillis + 8 * 24 * hour))
    }
    @Test fun appRestartWithinTheSameBootKeepsTrust() {
        assertTrue(ClockTrust.trusted(lastGood.wallMillis + hour, lastGood.elapsedMillis + hour, 12, null, lastGood = lastGood))
        assertTrue(ClockTrust.trusted(lastGood.wallMillis + hour, lastGood.elapsedMillis + hour, -1, null,
            lastGood = lastGood.copy(bootCount = -1)))
    }
    @Test fun clockChangedWithinTheSameBootNeedsConfirmation() {
        assertFalse(ClockTrust.trusted(lastGood.wallMillis + 3 * hour, lastGood.elapsedMillis + hour, 12, null, lastGood = lastGood))
    }
    @Test fun networkTimeStillOverridesLastGood() {
        val wall = lastGood.wallMillis + 3 * hour
        assertFalse(ClockTrust.trusted(wall, 120_000, 13, null, networkMillis = wall + hour, lastGood = lastGood))
    }
}
