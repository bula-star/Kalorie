package com.example.kalorie

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal class StepCounter {
    private var previous: Int? = null

    fun delta(reading: Int): Int {
        val last = previous
        previous = reading
        return if (last == null) 0 else (reading - last).coerceAtLeast(0)
    }
}

@Composable
fun StepCounterCard() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val hardware = remember(manager) {
        manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    }
    val accelerometer = remember(manager) { manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var useMotion by rememberSaveable { mutableStateOf(false) }
    val sensor = if (useMotion || hardware == null) accelerometer else hardware
    val motion = sensor?.type == Sensor.TYPE_ACCELEROMETER
    fun hasPermission() = Build.VERSION.SDK_INT < 29 ||
        context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    var allowed by remember { mutableStateOf(hasPermission()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var steps by rememberSaveable { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = it
        denied = !it
    }

    DisposableEffect(lifecycle, sensor, allowed) {
        var listener: SensorEventListener? = null
        fun stop() {
            listener?.let { manager.unregisterListener(it) }
            listener = null
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) stop()
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasPermission()
                allowed = granted
                if ((motion || granted) && sensor != null) {
                    val counter = StepCounter()
                    val detector = MotionStepDetector()
                    val callback = object : SensorEventListener {
                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                        override fun onSensorChanged(event: SensorEvent) {
                            if (listener !== this) return
                            val count = when (event.sensor.type) {
                                Sensor.TYPE_STEP_DETECTOR -> 1
                                Sensor.TYPE_STEP_COUNTER -> counter.delta(event.values[0].toInt())
                                else -> detector.sample(event.timestamp, event.values[0], event.values[1], event.values[2])
                            }
                            if (count > 0) steps += count
                        }
                    }
                    listener = callback
                    failed = try {
                        val rate = if (motion) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_NORMAL
                        !manager.registerListener(callback, sensor, rate)
                    } catch (_: SecurityException) {
                        true
                    }
                    if (failed && !motion && accelerometer != null) useMotion = true
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Kroki", style = MaterialTheme.typography.titleMedium)
            when {
                sensor == null -> Text("Brak czujnika kroków i akcelerometru.")
                !motion && !allowed -> {
                    Text(if (denied) "Aby liczyć kroki, zezwól na aktywność fizyczną w ustawieniach aplikacji."
                        else "Do liczenia kroków potrzebny jest dostęp do aktywności fizycznej.")
                    OutlinedButton(onClick = { request.launch(Manifest.permission.ACTIVITY_RECOGNITION) }) {
                        Text("Włącz licznik")
                    }
                }
                failed -> Text("Nie udało się uruchomić czujnika kroków.")
                else -> {
                    Text(steps.toString(), style = MaterialTheme.typography.headlineMedium)
                    if (motion) Text("Pomiar szacunkowy z akcelerometru.")
                    Text("Pomiar trwa tylko przy otwartym pulpicie. Zmiana ekranu kończy sesję.")
                }
            }
            if (hardware != null && accelerometer != null) {
                TextButton(onClick = { useMotion = !useMotion }) {
                    Text(if (motion) "Użyj czujnika kroków" else "Użyj akcelerometru")
                }
            }
        }
    }
}
