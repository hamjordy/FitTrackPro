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

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                paused = true
                removeLocationUpdates()
                updateNotification("Activiteit gepauzeerd")
            }
            ACTION_RESUME -> {
                paused = false
                startLocationUpdates()
                updateNotification("GPS-activiteit loopt")
            }
            else -> {
                val type = intent?.getStringExtra(EXTRA_TYPE) ?: "Activiteit"
                distanceMeters = 0f
                lastLocation = null
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putFloat("background_distance_meters", 0f)
                    .putString("background_route_points", "[]")
                    .putBoolean("background_tracking_finished", false)
                    .apply()
                val notification = buildNotification("GPS-registratie actief · $type")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                startLocationUpdates()
            }
        }
        return START_STICKY
    }

    private fun startLocationUpdates() {
        if (paused) return
        removeLocationUpdates()
        val callback = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val previous = lastLocation
                if (previous != null) {
                    val segment = previous.distanceTo(location)
                    if (segment in 1f..100f && location.accuracy <= 35f) distanceMeters += segment
                }
                if (location.accuracy <= 35f) lastLocation = location
                val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
                val route = try { JSONArray(prefs.getString("background_route_points", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
                if (location.accuracy <= 35f) {
                    route.put(JSONObject()
                        .put("latitude", location.latitude)
                        .put("longitude", location.longitude)
                        .put("accuracy", location.accuracy.toDouble())
                        .put("time", location.time))
                }
                while (route.length() > 5000) route.remove(0)
                prefs.edit()
                    .putFloat("background_distance_meters", distanceMeters)
                    .putString("background_route_points", route.toString())
                    .putLong("background_last_fix", location.time)
                    .putFloat("background_latitude", location.latitude.toFloat())
                    .putFloat("background_longitude", location.longitude.toFloat())
                    .apply()
            }
        }
        listener = callback
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 2f, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            updateNotification("Locatietoestemming ontbreekt")
            stopSelf()
        } catch (_: Exception) {
            updateNotification("GPS tijdelijk niet beschikbaar")
        }
    }

    private fun removeLocationUpdates() {
        listener?.let { locationManager.removeUpdates(it) }
        listener = null
    }

    private fun stopTracking() {
        removeLocationUpdates()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putFloat("background_distance_meters", distanceMeters)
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
                serviceActionPendingIntent(ACTION_STOP, 3)
            )
            .build()

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, ActivityTrackingService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onDestroy() {
        removeLocationUpdates()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "nl.fittrackpro.app.action.STOP_TRACKING"
        const val ACTION_PAUSE = "nl.fittrackpro.app.action.PAUSE_TRACKING"
        const val ACTION_RESUME = "nl.fittrackpro.app.action.RESUME_TRACKING"
        const val EXTRA_TYPE = "activity_type"
        private const val CHANNEL_ID = "fittrack_activity"
        private const val NOTIFICATION_ID = 4102
        private const val PREFS = "fittrack_activity_service"
    }
}