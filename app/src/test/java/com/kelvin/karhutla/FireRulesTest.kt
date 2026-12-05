package com.kelvin.karhutla

import org.junit.Assert.*
import org.junit.Test

class FireRulesTest {
    @Test fun validatesLatitudeLongitude() {
        assertTrue(FireRules.validCoordinates(5.18, 97.14))
        assertFalse(FireRules.validCoordinates(90.1, 97.14))
        assertFalse(FireRules.validCoordinates(5.18, -180.1))
    }
    @Test fun usesTerritorialCoverageBeforeOfficeDistance() {
        val tiny=Agency(1,"Lhokseumawe Demo","", "",5.18,97.14,5.08,5.29,97.02,97.29)
        val large=Agency(2,"Aceh Utara Demo","", "",5.11,97.01,4.8,5.42,96.78,97.39)
        assertEquals(1L, FireRules.agencyCandidate(5.18,97.14,listOf(large,tiny))?.id)
        assertEquals(2L, FireRules.agencyCandidate(4.92,97.20,listOf(large,tiny))?.id)
        assertNull(FireRules.agencyCandidate(-7.0,120.0,listOf(large,tiny)))
    }
    @Test fun enforcesStatusProgression() {
        assertTrue(FireRules.validStatusUpdate(FireRules.PENDING,FireRules.VERIFIED))
        assertTrue(FireRules.validStatusUpdate(FireRules.ASSIGNED,FireRules.IN_PROGRESS))
        assertFalse(FireRules.validStatusUpdate(FireRules.PENDING,FireRules.DONE))
        assertFalse(FireRules.validStatusUpdate(FireRules.DONE,FireRules.PENDING))
    }
}
