package com.sayalighate.camera.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.OrientationEventListener
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sayalighate.camera.model.GridType
import com.sayalighate.camera.model.Sensors
import kotlin.math.abs

private const val GOLDEN_SMALL = 0.382f
private const val GOLDEN_LARGE = 0.618f
private const val THIRD = 1f / 3f
private const val LINE_ALPHA = 0.45f
private const val LEVEL_OK_DEGREES = 1.5f
private const val LEVEL_SMOOTHING = 0.15f
private const val LEVEL_HALF_WIDTH = 0.16f

@Composable
fun GridOverlay(
    type: GridType,
    modifier: Modifier = Modifier,
) {
    if (type == GridType.OFF) return
    Canvas(modifier) {
        val (a, b) = if (type == GridType.THIRDS) THIRD to 2 * THIRD else GOLDEN_SMALL to GOLDEN_LARGE
        val color = Color.White.copy(alpha = LINE_ALPHA)
        for (f in listOf(a, b)) {
            drawLine(color, Offset(size.width * f, 0f), Offset(size.width * f, size.height), strokeWidth = 1.dp.toPx())
            drawLine(color, Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1.dp.toPx())
        }
    }
}

/** Horizon line that turns amber when the phone is level. Reads the sensor only while composed. */
@Composable
fun LevelOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val roll = rememberRoll()
    Canvas(modifier) {
        val level = abs(roll.floatValue) < LEVEL_OK_DEGREES
        val color = if (level) Amber else Color.White.copy(alpha = LINE_ALPHA * 2)
        val center = Offset(size.width / 2, size.height / 2)
        val half = size.width * LEVEL_HALF_WIDTH
        rotate(degrees = -roll.floatValue, pivot = center) {
            drawLine(
                color,
                Offset(center.x - half, center.y),
                Offset(center.x + half, center.y),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
}

@Composable
private fun rememberRoll(): MutableFloatState {
    val context = LocalContext.current
    val roll = remember { mutableFloatStateOf(0f) }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val next = Sensors.rollDegrees(event.values[0], event.values[1])
                    roll.floatValue = Sensors.smooth(roll.floatValue, next, LEVEL_SMOOTHING)
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int,
                ) = Unit
            }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }
    return roll
}

@Composable
fun FocusRing(
    modifier: Modifier = Modifier,
    color: Color = Amber,
) {
    Box(modifier.size(64.dp).border(2.dp, color, CircleShape))
}

/** Reports the Surface rotation for the current device orientation so saved media is upright. */
@Composable
fun OrientationEffect(onRotation: (Int) -> Unit) {
    val context = LocalContext.current
    DisposableEffect(context) {
        val listener =
            object : OrientationEventListener(context) {
                override fun onOrientationChanged(orientation: Int) {
                    Sensors.surfaceRotation(orientation)?.let(onRotation)
                }
            }
        if (listener.canDetectOrientation()) listener.enable()
        onDispose { listener.disable() }
    }
}
