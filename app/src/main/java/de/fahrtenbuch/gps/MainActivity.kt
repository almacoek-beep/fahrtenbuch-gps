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
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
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

    private val drivingTimeManager = DrivingTimeManager()

    private lateinit var kmView: TextView
    private lateinit var accuracyView: TextView
    private lateinit var gpsStatusView: TextView

    private lateinit var drivingTimeView: TextView
    private lateinit var continuousDrivingView: TextView
    private lateinit var weekDrivingView: TextView
    private lateinit var fortnightDrivingView: TextView

    private lateinit var legalStatusView: TextView
    private lateinit var legalMessageView: TextView
    private lateinit var activityView: TextView

    private lateinit var startButton: Button
    private lateinit var pauseButton: Button
    private lateinit var workButton: Button
    private lateinit var driveButton: Button
    private lateinit var stopButton: Button

    private val handler =
        Handler(Looper.getMainLooper())

    private var tripRunning = false

    private var currentMode =
        WorkMode.STOPPED

    private var lastTimerUpdate =
        0L

    private var accumulatedSeconds =
        0L

    private enum class WorkMode {
        STOPPED,
        DRIVING,
        BREAK,
        OTHER_WORK
    }

    private val timerRunnable =
        object : Runnable {

            override fun run() {

                if (tripRunning) {
                    updateTimer()
                    handler.postDelayed(
                        this,
                        1000L
                    )
                }
            }
        }

    private val gpsReceiver =
        object : BroadcastReceiver() {

            override fun onReceive(
                context: Context?,
                intent: Intent?
            ) {

                val km =
                    intent?.getDoubleExtra(
                        "km",
                        0.0
                    ) ?: 0.0

                val accuracy =
                    intent?.getFloatExtra(
                        "accuracy",
                        0f
                    ) ?: 0f

                kmView.text =
                    String.format(
                        "%.2f km",
                        km
                    )

                accuracyView.text =
                    "${accuracy.toInt()} m"

                gpsStatusView.text =
                    "GPS активен"

                gpsStatusView.setBackgroundColor(
                    Color.rgb(
                        220,
                        250,
                        230
                    )
                )
            }
        }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(
            savedInstanceState
        )

        setContentView(
            createInterface()
        )

        updateDrivingStatus()
    }

    override fun onStart() {

        super.onStart()

        ContextCompat.registerReceiver(
            this,
            gpsReceiver,
            IntentFilter(
                "de.fahrtenbuch.gps.UPDATE"
            ),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {

        try {
            unregisterReceiver(
                gpsReceiver
            )
        } catch (_: Exception) {
        }

        super.onStop()
    }

    private fun createInterface(): ScrollView {

        val scroll =
            ScrollView(this)

        val root =
            LinearLayout(this).apply {

                orientation =
                    LinearLayout.VERTICAL

                setPadding(
                    28,
                    28,
                    28,
                    60
                )
            }

        scroll.addView(root)

        fun label(
            textValue: String
        ): TextView {

            return TextView(this).apply {

                text = textValue
                textSize = 15f

                setPadding(
                    0,
                    18,
                    0,
                    5
                )
            }
        }

        fun field(
            hintValue: String
        ): EditText {

            return EditText(this).apply {

                hint = hintValue
                minHeight = 52
            }
        }

        fun sectionTitle(
            textValue: String
        ): TextView {

            return TextView(this).apply {

                text = textValue
                textSize = 20f

                setTextColor(
                    Color.rgb(
                        23,
                        32,
                        51
                    )
                )

                setPadding(
                    0,
                    30,
                    0,
                    10
                )
            }
        }

        root.addView(
            TextView(this).apply {

                text =
                    "Fahrtenbuch GPS"

                textSize = 28f

                setTextColor(
                    Color.rgb(
                        18,
                        103,
                        214
                    )
                )

                gravity =
                    Gravity.CENTER_HORIZONTAL
            }
        )

        root.addView(
            sectionTitle(
                "Рейс"
            )
        )

        root.addView(
            label(
                "Страна"
            )
        )

        root.addView(
            Spinner(this).apply {

                adapter =
                    ArrayAdapter(
                        this@MainActivity,
                        android.R.layout
                            .simple_spinner_dropdown_item,
                        listOf(
                            "Deutschland",
                            "EU / EWR / Schweiz",
                            "Anderes Land"
                        )
                    )
            }
        )

        root.addView(
            label(
                "Тип перевозки"
            )
        )

        root.addView(
            Spinner(this).apply {

                adapter =
                    ArrayAdapter(
                        this@MainActivity,
                        android.R.layout
                            .simple_spinner_dropdown_item,
                        listOf(
                            "Nationaler Güterverkehr",
                            "Grenzüberschreitend",
                            "Kabotage",
                            "Privat",
                            "Sonderfall"
                        )
                    )
            }
        )

        root.addView(
            label(
                "Водитель"
            )
        )

        root.addView(
            field(
                "Имя и фамилия"
            )
        )

        root.addView(
            label(
                "Kennzeichen"
            )
        )

        root.addView(
            field(
                "GT-AB 1234"
            )
        )

        root.addView(
            sectionTitle(
                "GPS"
            )
        )

        gpsStatusView =
            TextView(this).apply {

                text =
                    "GPS не запущен"

                textSize = 18f

                setPadding(
                    20,
                    20,
                    20,
                    20
                )

                setBackgroundColor(
                    Color.rgb(
                        255,
                        243,
                        205
                    )
                )
            }

        root.addView(
            gpsStatusView
        )

        root.addView(
            label(
                "GPS километраж"
            )
        )

        kmView =
            TextView(this).apply {

                text =
                    "0.00 km"

                textSize = 34f
            }

        root.addView(
            kmView
        )

        root.addView(
            label(
                "Точность GPS"
            )
        )

        accuracyView =
            TextView(this).apply {

                text = "—"
                textSize = 24f
            }

        root.addView(
            accuracyView
        )

        root.addView(
            sectionTitle(
                "Контроль режима"
            )
        )

        activityView =
            TextView(this).apply {

                text =
                    "Режим: рейс не начат"

                textSize = 18f

                setPadding(
                    15,
                    15,
                    15,
                    15
                )
            }

        root.addView(
            activityView
        )

        root.addView(
            label(
                "Lenkzeit сегодня"
            )
        )

        drivingTimeView =
            TextView(this).apply {

                text = "0:00"
                textSize = 28f
            }

        root.addView(
            drivingTimeView
        )

        root.addView(
            label(
                "Вождение с последнего перерыва"
            )
        )

        continuousDrivingView =
            TextView(this).apply {

                text = "0:00"
                textSize = 28f
            }

        root.addView(
            continuousDrivingView
        )

        root.addView(
            label(
                "Lenkzeit этой недели"
            )
        )

        weekDrivingView =
            TextView(this).apply {

                text = "0:00 / 56:00"
                textSize = 20f
            }

        root.addView(
            weekDrivingView
        )

        root.addView(
            label(
                "Lenkzeit за две недели"
            )
        )

        fortnightDrivingView =
            TextView(this).apply {

                text = "0:00 / 90:00"
                textSize = 20f
            }

        root.addView(
            fortnightDrivingView
        )

        legalStatusView =
            TextView(this).apply {

                text = "ЗЕЛЁНЫЙ"

                textSize = 21f

                setPadding(
                    20,
                    20,
                    20,
                    20
                )
            }

        root.addView(
            legalStatusView
        )

        legalMessageView =
            TextView(this).apply {

                text =
                    "Контроль готов."

                textSize = 16f

                setPadding(
                    10,
                    12,
                    10,
                    24
                )
            }

        root.addView(
            legalMessageView
        )

        startButton =
            Button(this).apply {

                text =
                    "НАЧАТЬ GPS РЕЙС"

                setOnClickListener {

                    startGps()
                }
            }

        root.addView(
            startButton
        )

        pauseButton =
            Button(this).apply {

                text =
                    "ПАУЗА"

                isEnabled = false

                setOnClickListener {

                    changeMode(
                        WorkMode.BREAK
                    )
                }
            }

        root.addView(
            pauseButton
        )

        workButton =
            Button(this).apply {

                text =
                    "ДРУГАЯ РАБОТА"

                isEnabled = false

                setOnClickListener {

                    changeMode(
                        WorkMode.OTHER_WORK
                    )
                }
            }

        root.addView(
            workButton
        )

        driveButton =
            Button(this).apply {

                text =
                    "ПРОДОЛЖИТЬ ВОЖДЕНИЕ"

                isEnabled = false

                setOnClickListener {

                    changeMode(
                        WorkMode.DRIVING
                    )
                }
            }

        root.addView(
            driveButton
        )

        stopButton =
            Button(this).apply {

                text =
                    "ОСТАНОВИТЬ РЕЙС"

                isEnabled = false

                setOnClickListener {

                    stopTrip()
                }
            }

        root.addView(
            stopButton
        )

        root.addView(
            sectionTitle(
                "Одометр"
            )
        )

        root.addView(
            label(
                "Одометр начало, km"
            )
        )

        root.addView(
            field(
                "0"
            )
        )

        root.addView(
            label(
                "Одометр конец, km"
            )
        )

        root.addView(
            field(
                "0"
            )
        )

        root.addView(
            TextView(this).apply {

                text =
                    "GPS-пробег рекомендуется сверять с одометром. " +
                    "Контроль режима является предупреждающей функцией."

                setPadding(
                    0,
                    28,
                    0,
                    20
                )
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

        tripRunning = true

        currentMode =
            WorkMode.DRIVING

        accumulatedSeconds = 0L

        lastTimerUpdate =
            SystemClock.elapsedRealtime()

        handler.removeCallbacks(
            timerRunnable
        )

        handler.post(
            timerRunnable
        )

        startButton.isEnabled = false
        stopButton.isEnabled = true
        pauseButton.isEnabled = true
        workButton.isEnabled = true
        driveButton.isEnabled = false

        gpsStatusView.text =
            "Запуск GPS…"

        activityView.text =
            "Режим: вождение"

        updateDrivingStatus()
    }

    private fun stopTrip() {

        updateTimer()

        tripRunning = false

        handler.removeCallbacks(
            timerRunnable
        )

        stopService(
            Intent(
                this,
                GpsService::class.java
            )
        )

        currentMode =
            WorkMode.STOPPED

        startButton.isEnabled = true
        stopButton.isEnabled = false
        pauseButton.isEnabled = false
        workButton.isEnabled = false
        driveButton.isEnabled = false

        gpsStatusView.text =
            "Рейс завершён"

        activityView.text =
            "Режим: рейс завершён"

        updateDrivingStatus()
    }

    private fun changeMode(
        newMode: WorkMode
    ) {

        if (!tripRunning) {
            return
        }

        updateTimer()

        currentMode =
            newMode

        accumulatedSeconds = 0L

        lastTimerUpdate =
            SystemClock.elapsedRealtime()

        when (newMode) {

            WorkMode.DRIVING -> {

                activityView.text =
                    "Режим: вождение"

                driveButton.isEnabled =
                    false

                pauseButton.isEnabled =
                    true

                workButton.isEnabled =
                    true
            }

            WorkMode.BREAK -> {

                activityView.text =
                    "Режим: пауза"

                driveButton.isEnabled =
                    true

                pauseButton.isEnabled =
                    false

                workButton.isEnabled =
                    true
            }

            WorkMode.OTHER_WORK -> {

                activityView.text =
                    "Режим: другая работа"

                driveButton.isEnabled =
                    true

                pauseButton.isEnabled =
                    true

                workButton.isEnabled =
                    false
            }

            WorkMode.STOPPED -> {
            }
        }

        updateDrivingStatus()
    }

    private fun updateTimer() {

        if (!tripRunning) {
            return
        }

        val now =
            SystemClock.elapsedRealtime()

        if (lastTimerUpdate == 0L) {

            lastTimerUpdate = now
            return
        }

        val elapsedMilliseconds =
            now - lastTimerUpdate

        lastTimerUpdate = now

        accumulatedSeconds +=
            elapsedMilliseconds / 1000L

        val completeMinutes =
            (accumulatedSeconds / 60L)
                .toInt()

        if (completeMinutes <= 0) {
            return
        }

        accumulatedSeconds -=
            completeMinutes * 60L

        when (currentMode) {

            WorkMode.DRIVING -> {

                drivingTimeManager.addDriving(
                    completeMinutes
                )
            }

            WorkMode.BREAK -> {

                drivingTimeManager.addBreak(
                    completeMinutes
                )
            }

            WorkMode.OTHER_WORK -> {
                // Другая работа не увеличивает Lenkzeit.
            }

            WorkMode.STOPPED -> {
            }
        }

        updateDrivingStatus()
    }

    private fun updateDrivingStatus() {

        val status =
            drivingTimeManager.getStatus()

        drivingTimeView.text =
            drivingTimeManager.formatMinutes(
                status.dailyDrivingMinutes
            )

        continuousDrivingView.text =
            drivingTimeManager.formatMinutes(
                status.continuousDrivingMinutes
            )

        weekDrivingView.text =
            drivingTimeManager.formatMinutes(
                status.weeklyDrivingMinutes
            ) + " / 56:00"

        fortnightDrivingView.text =
            drivingTimeManager.formatMinutes(
                status.fortnightDrivingMinutes
            ) + " / 90:00"

        legalMessageView.text =
            status.messages.joinToString(
                separator = "\n"
            )

        when (status.level) {

            StatusLevel.GREEN -> {

                legalStatusView.text =
                    "ЗЕЛЁНЫЙ: режим в норме"

                legalStatusView.setBackgroundColor(
                    Color.rgb(
                        220,
                        250,
                        230
                    )
                )

                legalStatusView.setTextColor(
                    Color.rgb(
                        8,
                        116,
                        67
                    )
                )
   
