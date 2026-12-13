package de.fahrtenbuch.gps

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat

class GpsService : Service(), LocationListener {

    private lateinit var locationManager: LocationManager

    private var lastLocation: Location? = null
    private var totalMeters = 0.0

    override fun onCreate() {
        super.onCreate()

        locationManager =
            getSystemService(LOCATION_SERVICE) as LocationManager

        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        val notification =
            NotificationCompat.Builder(this, "gps")
                .setContentTitle("Fahrtenbuch GPS")
                .setContentText("GPS рейс активен")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build()

        startForeground(7, notification)

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                2000L,
                3f,
                this
            )
        }

        return START_STICKY
    }

    override fun onLocationChanged(location: Location) {

        val previous = lastLocation

        if (
            location.accuracy <= 80f &&
            previous != null
        ) {

            val distance =
                previous.distanceTo(location)

            val timeDifference =
                (location.time - previous.time)
                    .coerceAtLeast(1L)

            val speedKmh =
                (distance / timeDifference) * 3600f

            if (
                distance >= 3f &&
                speedKmh <= 180f
            ) {
                totalMeters += distance
            }
        }

        if (location.accuracy <= 80f) {
            lastLocation = location
        }

        val updateIntent =
            Intent("de.fahrtenbuch.gps.UPDATE").apply {

                setPackage(packageName)

                putExtra(
                    "km",
                    totalMeters / 1000.0
                )

                putExtra(
                    "accuracy",
                    location.accuracy
                )
            }

        sendBroadcast(updateIntent)
    }

    override fun onDestroy() {

        locationManager.removeUpdates(this)

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel =
                NotificationChannel(
                    "gps",
                    "GPS tracking",
                    NotificationManager.IMPORTANCE_LOW
                )

            val manager =
                getSystemService(
                    NOTIFICATION_SERVICE
                ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }
}
