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
}
