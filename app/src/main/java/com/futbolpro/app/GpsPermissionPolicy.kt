package com.futbolpro.app

internal object GpsPermissionPolicy {
    fun shouldRequestStepPermission(
        sensorAvailable: Boolean,
        permissionGranted: Boolean,
        permissionAlreadyRequested: Boolean,
        apiLevel: Int
    ): Boolean =
        sensorAvailable && apiLevel >= 29 && !permissionGranted && !permissionAlreadyRequested
}
