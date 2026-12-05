package nl.fittrackpro.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject

class ActivityTrackingService : Service() {
    private lateinit var locationManager: LocationManager
    private var listener: LocationListener? = null
    private var lastLocation: Location? = null
    private var distanceMeters = 0f
    private var paused = false
    private var activityType = "Activiteit"
    private var elapsedBeforeCurrentRun = 0L
    private var segmentStartedAt = 0L
    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerTick = object : Runnable {
        override fun run() {
            if (prefs.getBoolean(KEY_ACTIVE, false) && !paused) {
                prefs.edit().putLong(KEY_ELAPSED, currentElapsedSeconds()).apply()
                timerHandler.postDelayed(this, 1000L)
            }
        }
    }

    private val prefs by lazy { getSharedPreferences(PREFS, MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP, ACTION_STOP_AND_SAVE -> {
                stopTracking(saveToHistory = intent.action == ACTION_STOP_AND_SAVE)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                if (prefs.getBoolean(KEY_ACTIVE, false)) {
                    elapsedBeforeCurrentRun = currentElapsedSeconds()
                    paused = true
                    prefs.edit().putBoolean(KEY_PAUSED, true)
                        .putLong(KEY_ELAPSED, elapsedBeforeCurrentRun)
                        .putLong(KEY_SEGMENT_START, 0L).apply()
                    removeLocationUpdates()
                    updateNotification("Activiteit gepauzeerd")
                }
            }
            ACTION_RESUME -> {
                if (prefs.getBoolean(KEY_ACTIVE, false)) {
                    paused = false
                    segmentStartedAt = System.currentTimeMillis()
                    prefs.edit().putBoolean(KEY_PAUSED, false)
                        .putLong(KEY_SEGMENT_START, segmentStartedAt).apply()
                    startTimerTicker()
                    startLocationUpdates()
                    updateNotification("GPS-activiteit loopt · $activityType")
                }
            }
            ACTION_START -> startNewTracking(intent.getStringExtra(EXTRA_TYPE) ?: "Activiteit")
            null -> restoreTrackingIfActive()
            else -> restoreTrackingIfActive()
        }
        return if (prefs.getBoolean(KEY_ACTIVE, false)) START_STICKY else START_NOT_STICKY
    }

    private fun startNewTracking(type: String) {
        removeLocationUpdates()
        activityType = type
        distanceMeters = 0f
        paused = false
        lastLocation = null
        elapsedBeforeCurrentRun = 0L
        segmentStartedAt = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_ELAPSED, 0L)
            .putLong(KEY_SEGMENT_START, segmentStartedAt)
            .putBoolean(KEY_ACTIVE, true)
            .putBoolean(KEY_PAUSED, false)
            .putString(KEY_TYPE, type)
            .putFloat(KEY_DISTANCE, 0f)
            .putString(KEY_ROUTE, "[]")
            .putBoolean("background_tracking_finished", false)
            .remove(KEY_LAST_FIX)
            .apply()
        enterForeground("GPS-registratie actief · $activityType")
        startTimerTicker()
        startLocationUpdates()
    }

    private fun restoreTrackingIfActive() {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return
        activityType = prefs.getString(KEY_TYPE, "Activiteit") ?: "Activiteit"
        distanceMeters = prefs.getFloat(KEY_DISTANCE, 0f)
        paused = prefs.getBoolean(KEY_PAUSED, false)
        elapsedBeforeCurrentRun = prefs.getLong(KEY_ELAPSED, 0L)
        segmentStartedAt = prefs.getLong(KEY_SEGMENT_START, 0L)
        if (!paused && segmentStartedAt == 0L) {
            segmentStartedAt = System.currentTimeMillis()
            prefs.edit().putLong(KEY_SEGMENT_START, segmentStartedAt).apply()
        }
        restoreLastLocation()
        enterForeground(if (paused) "Activiteit gepauzeerd" else "GPS-activiteit hersteld · $activityType")
        if (!paused) {
            startTimerTicker()
            startLocationUpdates()
        }
    }

    private fun restoreLastLocation() {
        val route = readRoute()
        if (route.length() == 0) return
        val point = route.optJSONObject(route.length() - 1) ?: return
        val location = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = point.optDouble("latitude")
            longitude = point.optDouble("longitude")
            accuracy = point.optDouble("accuracy", 100f.toDouble()).toFloat()
            time = point.optLong("time")
        }
        lastLocation = location
    }

    private fun enterForeground(message: String) {
        val notification = buildNotification(message)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startLocationUpdates() {
        if (paused || !prefs.getBoolean(KEY_ACTIVE, false)) return
        removeLocationUpdates()
        val callback = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (location.accuracy <= 35f) {
                    val previous = lastLocation
                    if (previous != null) {
                        val segment = previous.distanceTo(location)
                        if (segment in 1f..100f) distanceMeters += segment
                    }
                    lastLocation = location
                    val route = readRoute()
                    route.put(JSONObject()
                        .put("latitude", location.latitude)
                        .put("longitude", location.longitude)
                        .put("accuracy", location.accuracy.toDouble())
                        .put("time", location.time))
                    while (route.length() > 5000) route.remove(0)
                    prefs.edit()
                        .putFloat(KEY_DISTANCE, distanceMeters)
                        .putFloat("background_speed_kmh", (location.speed * 3.6f).coerceAtLeast(0f))
                        .putString(KEY_ROUTE, route.toString())
                        .putLong(KEY_LAST_FIX, location.time)
                        .putFloat("background_latitude", location.latitude.toFloat())
                        .putFloat("background_longitude", location.longitude.toFloat())
                        .apply()
                }
            }
        }
        listener = callback
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 2f, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            updateNotification("Locatietoestemming ontbreekt")
            stopTracking()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } catch (_: Exception) {
            updateNotification("GPS tijdelijk niet beschikbaar")
        }
    }

    private fun startTimerTicker() {
        timerHandler.removeCallbacks(timerTick)
        if (!paused && prefs.getBoolean(KEY_ACTIVE, false)) timerHandler.postDelayed(timerTick, 1000L)
    }

    private fun currentElapsedSeconds(): Long {
        val runningMillis = if (!paused && segmentStartedAt > 0L) {
            (System.currentTimeMillis() - segmentStartedAt).coerceAtLeast(0L)
        } else 0L
        return elapsedBeforeCurrentRun + runningMillis / 1000L
    }

    private fun readRoute(): JSONArray =
        try { JSONArray(prefs.getString(KEY_ROUTE, "[]") ?: "[]") } catch (_: Exception) { JSONArray() }

    private fun removeLocationUpdates() {
        listener?.let { locationManager.removeUpdates(it) }
        listener = null
    }

    private fun stopTracking(saveToHistory: Boolean = false) {
        removeLocationUpdates()
        timerHandler.removeCallbacks(timerTick)
        val finalElapsed = currentElapsedSeconds()
        val finalDistance = prefs.getFloat(KEY_DISTANCE, distanceMeters)
        val route = readRoute()
        if (saveToHistory && (finalElapsed > 0L || finalDistance > 0f || route.length() > 0)) {
            val historyPrefs = getSharedPreferences("fittrack_activity", MODE_PRIVATE)
            val history = try {
                JSONArray(historyPrefs.getString("activity_history", "[]") ?: "[]")
            } catch (_: Exception) {
                JSONArray()
            }
            history.put(JSONObject()
                .put("date", System.currentTimeMillis())
                .put("type", activityType)
                .put("distanceMeters", finalDistance.toDouble())
                .put("durationSeconds", finalElapsed.toInt())
                .put("routePoints", route))
            while (history.length() > 50) history.remove(0)
            historyPrefs.edit().putString("activity_history", history.toString()).apply()
        }
        prefs.edit()
            .putFloat(KEY_DISTANCE, finalDistance)
            .putLong(KEY_ELAPSED, finalElapsed)
            .putLong(KEY_SEGMENT_START, 0L)
            .putBoolean(KEY_ACTIVE, false)
            .putBoolean(KEY_PAUSED, false)
            .putBoolean("background_tracking_finished", true)
            .apply()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Activiteit volgen", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(message: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("FitTrack Pro")
            .setContentText(message)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                android.R.drawable.ic_media_pause,
                if (paused) "Hervatten" else "Pauzeren",
                serviceActionPendingIntent(if (paused) ACTION_RESUME else ACTION_PAUSE, if (paused) 2 else 1)
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stoppen",
                serviceActionPendingIntent(ACTION_STOP_AND_SAVE, 3)
            )
            .build()

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, ActivityTrackingService::class.java).setAction(action)
        return PendingIntent.getService(
            this, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onDestroy() {
        timerHandler.removeCallbacks(timerTick)
        removeLocationUpdates()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "nl.fittrackpro.app.action.START_TRACKING"
        const val ACTION_STOP = "nl.fittrackpro.app.action.STOP_TRACKING"
        const val ACTION_STOP_AND_SAVE = "nl.fittrackpro.app.action.STOP_AND_SAVE_TRACKING"
        const val ACTION_PAUSE = "nl.fittrackpro.app.action.PAUSE_TRACKING"
        const val ACTION_RESUME = "nl.fittrackpro.app.action.RESUME_TRACKING"
        const val EXTRA_TYPE = "activity_type"
        private const val CHANNEL_ID = "fittrack_activity"
        private const val NOTIFICATION_ID = 4102
        private const val PREFS = "fittrack_activity_service"
        private const val KEY_ACTIVE = "background_tracking_active"
        private const val KEY_PAUSED = "background_tracking_paused"
        private const val KEY_TYPE = "background_activity_type"
        private const val KEY_DISTANCE = "background_distance_meters"
        private const val KEY_ELAPSED = "background_elapsed_seconds"
        private const val KEY_SEGMENT_START = "background_segment_start_ms"
        private const val KEY_ROUTE = "background_route_points"
        private const val KEY_LAST_FIX = "background_last_fix"
    }
}