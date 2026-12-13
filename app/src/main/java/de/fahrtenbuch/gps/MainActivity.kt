package de.fahrtenbuch.gps

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : Activity() {

    private lateinit var kmView: TextView
    private lateinit var accuracyView: TextView
    private lateinit var statusView: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button

    private val gpsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val km = intent?.getDoubleExtra("km", 0.0) ?: 0.0
            val accuracy = intent?.getFloatExtra("accuracy", 0f) ?: 0f

            kmView.text = String.format("%.2f km", km)
            accuracyView.text = "${accuracy.toInt()} m"

            statusView.text = "GPS активен"
            statusView.setBackgroundColor(
                Color.rgb(220, 250, 230)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(createInterface())
    }

    override fun onStart() {
        super.onStart()

        ContextCompat.registerReceiver(
            this,
            gpsReceiver,
            IntentFilter("de.fahrtenbuch.gps.UPDATE"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        unregisterReceiver(gpsReceiver)
        super.onStop()
    }

    private fun createInterface(): ScrollView {

        val scroll = ScrollView(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 48)
        }

        scroll.addView(root)

        fun label(textValue: String): TextView {
            return TextView(this).apply {
                text = textValue
                textSize = 15f
                setPadding(0, 18, 0, 5)
            }
        }

        fun field(hintValue: String): EditText {
            return EditText(this).apply {
                hint = hintValue
                minHeight = 52
            }
        }

        root.addView(
            TextView(this).apply {
                text = "Fahrtenbuch GPS"
                textSize = 27f
                setTextColor(Color.rgb(23, 32, 51))
            }
        )

        root.addView(label("Страна"))

        root.addView(
            Spinner(this).apply {
                adapter = ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    listOf(
                        "Deutschland",
                        "EU / EWR / Schweiz",
                        "Anderes Land"
                    )
                )
            }
        )

        root.addView(label("Тип перевозки"))

        root.addView(
            Spinner(this).apply {
                adapter = ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    listOf(
                        "Nationaler Güterverkehr",
                        "Grenzüberschreitend",
                        "Kabotage",
                        "Privat"
                    )
                )
            }
        )

        root.addView(label("Водитель"))
        root.addView(field("Имя и фамилия"))

        root.addView(label("Kennzeichen"))
        root.addView(field("GT-AB 1234"))

        statusView = TextView(this).apply {
            text = "GPS не запущен"
            textSize = 18f
            setPadding(20, 20, 20, 20)
        }

        root.addView(statusView)

        root.addView(label("GPS километраж"))

        kmView = TextView(this).apply {
            text = "0.00 km"
            textSize = 34f
        }

        root.addView(kmView)

        root.addView(label("Точность GPS"))

        accuracyView = TextView(this).apply {
            text = "—"
            textSize = 26f
        }

        root.addView(accuracyView)

        startButton = Button(this).apply {
            text = "НАЧАТЬ GPS РЕЙС"
            setOnClickListener {
                startGps()
            }
        }

        root.addView(startButton)

        stopButton = Button(this).apply {
            text = "ОСТАНОВИТЬ РЕЙС"
            isEnabled = false

            setOnClickListener {
                stopService(
                    Intent(
                        this@MainActivity,
                        GpsService::class.java
                    )
                )

                isEnabled = false
                startButton.isEnabled = true
                statusView.text = "Рейс завершён"
            }
        }

        root.addView(stopButton)

        root.addView(label("Одометр начало, km"))
        root.addView(field("0"))

        root.addView(label("Одометр конец, km"))
        root.addView(field("0"))

        root.addView(
            TextView(this).apply {
                text =
                    "GPS-пробег рекомендуется сверять с одометром."
                setPadding(0, 24, 0, 0)
            }
        )

        return scroll
    }

    private fun startGps() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                41
            )

            return
        }

        ContextCompat.startForegroundService(
            this,
            Intent(
                this,
                GpsService::class.java
            )
        )

        startButton.isEnabled = false
        stopButton.isEnabled = true
        statusView.text = "Запуск GPS…"
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (
            requestCode == 41 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startGps()
        } else {
            statusView.text = "Нет разрешения GPS"
        }
    }
}
