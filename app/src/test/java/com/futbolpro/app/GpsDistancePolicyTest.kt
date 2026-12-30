package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class GpsDistancePolicyTest {
    @Test
    fun approximateLocationUsesNetworkProviderOnly() {
        assertEquals(listOf("network"), GpsDistancePolicy.preferredProviders(false))
    }

    @Test
    fun preciseLocationPrefersGpsAndKeepsNetworkFallback() {
        assertEquals(listOf("gps", "network"), GpsDistancePolicy.preferredProviders(true))
    }

    @Test
    fun acceptsReasonableMovementWithAccurateLocations() {
        assertEquals(
            8f,
            GpsDistancePolicy.acceptedSegmentMeters(5f, 8f, 8f, 2_000L),
            0.001f
        )
    }

    @Test
    fun rejectsSegmentsWithPoorAccuracy() {
        assertEquals(
            0f,
            GpsDistancePolicy.acceptedSegmentMeters(36f, 8f, 8f, 2_000L),
            0.001f
        )
    }

    @Test
    fun rejectsImpossibleGpsJumps() {
        assertEquals(
            0f,
            GpsDistancePolicy.acceptedSegmentMeters(5f, 5f, 100f, 2_000L),
            0.001f
        )
    }

    @Test
    fun rejectsInvalidOrTooShortTimestamps() {
        assertEquals(
            0f,
            GpsDistancePolicy.acceptedSegmentMeters(5f, 5f, 2f, 100L),
            0.001f
        )
    }

    @Test
    fun rejectsNonFiniteMeasurements() {
        assertEquals(
            0f,
            GpsDistancePolicy.acceptedSegmentMeters(Float.NaN, 5f, 2f, 2_000L),
            0.001f
        )
    }
}
