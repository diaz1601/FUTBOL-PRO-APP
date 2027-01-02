package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class GpsSessionExitPolicyTest {
    @Test
    fun savesActiveSessionWhenScreenOrAppStops() {
        assertEquals(true, GpsSessionExitPolicy.shouldPersist(isTracking = true, alreadySaved = false))
    }

    @Test
    fun doesNotSaveWhenNotTracking() {
        assertEquals(false, GpsSessionExitPolicy.shouldPersist(isTracking = false, alreadySaved = false))
    }

    @Test
    fun doesNotSaveSessionTwiceAfterStop() {
        assertEquals(false, GpsSessionExitPolicy.shouldPersist(isTracking = true, alreadySaved = true))
    }
}
