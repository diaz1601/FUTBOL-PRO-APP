package com.futbolpro.app

import org.junit.Assert.assertEquals
import org.junit.Test

class GpsPermissionPolicyTest {
    @Test
    fun stepPermissionIsRequestedOnlyWhenSensorIsAvailable() {
        assertEquals(
            false,
            GpsPermissionPolicy.shouldRequestStepPermission(
                sensorAvailable = false,
                permissionGranted = false,
                permissionAlreadyRequested = false,
                apiLevel = 35
            )
        )
    }

    @Test
    fun deniedStepPermissionDoesNotBlockGpsOnFutureSessions() {
        assertEquals(
            false,
            GpsPermissionPolicy.shouldRequestStepPermission(
                sensorAvailable = true,
                permissionGranted = false,
                permissionAlreadyRequested = true,
                apiLevel = 35
            )
        )
    }

    @Test
    fun requestsStepPermissionWhenSupportedAndNotYetGrantedOrRequested() {
        assertEquals(
            true,
            GpsPermissionPolicy.shouldRequestStepPermission(
                sensorAvailable = true,
                permissionGranted = false,
                permissionAlreadyRequested = false,
                apiLevel = 29
            )
        )
    }

    @Test
    fun doesNotRequestStepPermissionWhenAlreadyGranted() {
        assertEquals(
            false,
            GpsPermissionPolicy.shouldRequestStepPermission(
                sensorAvailable = true,
                permissionGranted = true,
                permissionAlreadyRequested = false,
                apiLevel = 35
            )
        )
    }
}
