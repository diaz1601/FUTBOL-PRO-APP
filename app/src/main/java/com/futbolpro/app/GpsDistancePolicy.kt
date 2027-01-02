package com.futbolpro.app

internal object GpsDistancePolicy {
    fun preferredProviders(fineLocationGranted: Boolean): List<String> =
        if (fineLocationGranted) listOf("gps", "network") else listOf("network")

    private const val MAX_ACCURACY_METERS = 35f
    private const val MAX_SPEED_METERS_PER_SECOND = 12f
    private const val MIN_ELAPSED_MILLIS = 250L

    fun acceptedSegmentMeters(
        previousAccuracyMeters: Float,
        currentAccuracyMeters: Float,
        distanceMeters: Float,
        elapsedMillis: Long
    ): Float {
        if (!previousAccuracyMeters.isFinite() || !currentAccuracyMeters.isFinite() ||
            !distanceMeters.isFinite() || previousAccuracyMeters < 0f || currentAccuracyMeters < 0f ||
            previousAccuracyMeters >= MAX_ACCURACY_METERS || currentAccuracyMeters >= MAX_ACCURACY_METERS ||
            distanceMeters <= 0f || elapsedMillis < MIN_ELAPSED_MILLIS
        ) return 0f

        val speed = distanceMeters / (elapsedMillis / 1000f)
        return if (speed <= MAX_SPEED_METERS_PER_SECOND) distanceMeters else 0f
    }
}
