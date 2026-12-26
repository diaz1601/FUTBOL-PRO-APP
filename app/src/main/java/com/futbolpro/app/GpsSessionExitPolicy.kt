package com.futbolpro.app

internal object GpsSessionExitPolicy {
    fun shouldPersist(isTracking: Boolean, alreadySaved: Boolean): Boolean =
        isTracking && !alreadySaved
}
