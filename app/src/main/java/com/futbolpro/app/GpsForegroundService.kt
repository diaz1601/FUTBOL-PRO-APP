package com.futbolpro.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class GpsForegroundService : Service() {
    private lateinit var locationManager: LocationManager
    private var listener: LocationListener? = null
    private var previous: Location? = null
    private var meters = 0f
    private lateinit var sensorManager: SensorManager
    private var stepListener: SensorEventListener? = null
    private var stepBaseline: Float? = null

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                saveSession()
                stopTracking()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                if (!prefs.getBoolean(KEY_ACTIVE, false)) {
                    meters = 0f
                    previous = null
                    prefs.edit().putFloat(KEY_METERS, 0f).putBoolean(KEY_ACTIVE, true).putInt(KEY_STEPS, 0).apply()
                } else {
                    meters = prefs.getFloat(KEY_METERS, 0f)
                }
                startAsForeground()
                beginLocationUpdates()
                // Location setup can stop the service when permissions or providers are unavailable.
                // Do not register the step sensor after that shutdown path.
                if (prefs.getBoolean(KEY_ACTIVE, false)) beginStepUpdates()
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("FUTBOL PRO · GPS activo")
            .setContentText("Registrando tu recorrido de entrenamiento.")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun beginLocationUpdates() {
        if (listener != null) return
        val fine = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            saveSession()
            stopTracking()
            stopSelf()
            return
        }
        val provider = GpsDistancePolicy.preferredProviders(fine)
            .map { if (it == "gps") LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER }
            .firstOrNull { runCatching { locationManager.isProviderEnabled(it) }.getOrDefault(false) }
        if (provider == null) {
            saveSession()
            stopTracking()
            stopSelf()
            return
        }
        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                previous?.let { old ->
                    val elapsedMillis = (location.elapsedRealtimeNanos - old.elapsedRealtimeNanos) / 1_000_000L
                    meters += GpsDistancePolicy.acceptedSegmentMeters(
                        previousAccuracyMeters = old.accuracy,
                        currentAccuracyMeters = location.accuracy,
                        distanceMeters = old.distanceTo(location),
                        elapsedMillis = elapsedMillis
                    )
                }
                previous = location
                getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putFloat(KEY_METERS, meters).putLong(KEY_UPDATED, System.currentTimeMillis()).apply()
            }
            @Deprecated("Deprecated")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        try {
            locationManager.requestLocationUpdates(provider, 2000L, 2f, locationListener)
            listener = locationListener
        } catch (_: Exception) {
            saveSession()
            stopTracking()
            stopSelf()
        }
    }

    private fun beginStepUpdates() {
        if (stepListener != null) return
        if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) return
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val total = event.values.firstOrNull() ?: return
                val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val baseline = stepBaseline ?: (total - prefs.getInt(KEY_STEPS, 0)).also { stepBaseline = it }
                val steps = (total - baseline).toInt().coerceAtLeast(0)
                prefs.edit().putInt(KEY_STEPS, steps).putLong(KEY_UPDATED, System.currentTimeMillis()).apply()
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)) stepListener = listener
    }

    private fun stopStepUpdates() {
        stepListener?.let { sensorManager.unregisterListener(it) }
        stepListener = null
        stepBaseline = null
    }

    private fun saveSession() {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return
        val now = System.currentTimeMillis()
        val steps = prefs.getInt(KEY_STEPS, 0)
        val distance = prefs.getFloat(KEY_METERS, meters)
        // Avoid adding an empty history entry when tracking never actually started.
        if (steps <= 0 && distance <= 0f) {
            prefs.edit().putBoolean(KEY_ACTIVE, false).putInt(KEY_STEPS, 0).apply()
            return
        }
        val old = (prefs.getString(KEY_HISTORY, "") ?: "").lines().filter { it.isNotBlank() }
        val history = (listOf("$now|$steps|${distance.toInt()}") + old).take(20)
        prefs.edit().putFloat("gps_last_session_meters", distance)
            .putInt("gps_last_session_steps", steps)
            .putLong("gps_last_session_at", now)
            .putString(KEY_HISTORY, history.joinToString("\n"))
            .putBoolean(KEY_ACTIVE, false).putInt(KEY_STEPS, 0).apply()
    }

    @Suppress("DEPRECATION")
    private fun stopTracking() {
        stopStepUpdates()
        listener?.let { runCatching { locationManager.removeUpdates(it) } }
        listener = null
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ACTIVE, false).apply()
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
    }

    override fun onDestroy() {
        // Persist an active session if Android destroys the service normally
        // without the explicit stop action. A process kill may skip onDestroy.
        saveSession()
        stopStepUpdates()
        listener?.let { runCatching { locationManager.removeUpdates(it) } }
        listener = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Seguimiento GPS", NotificationManager.IMPORTANCE_LOW))
        }
    }

    companion object {
        const val ACTION_START = "com.futbolpro.app.GPS_START"
        const val ACTION_STOP = "com.futbolpro.app.GPS_STOP"
        const val PREFS = "futbol_pro"
        const val KEY_ACTIVE = "gps_service_active"
        const val KEY_METERS = "gps_live_meters"
        const val KEY_UPDATED = "gps_live_updated"
        const val KEY_STEPS = "gps_live_steps"
        const val KEY_HISTORY = "gps_activity_history"
        private const val CHANNEL_ID = "futbol_pro_gps_tracking"
        private const val NOTIFICATION_ID = 4201
    }
}
