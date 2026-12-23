package com.example.shalatku

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme
import com.example.shalatku.ui.theme.UiiBlue
import com.example.shalatku.ui.theme.UiiBlueContainerLight
import com.example.shalatku.ui.theme.UiiGold
import com.example.shalatku.ui.theme.UiiGray
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * @author      masjohncook
 * @status      Development
 *
 * Own bottom-nav tab (feature request: "Kiblah should have a compass image... own menu
 * in the bottom"). [direction] is the Qibla bearing in degrees from true North, loaded
 * once via AlAdhan's free Qibla API (see PrayerRepository.getQiblaDirection) -- it does
 * not change as the phone moves, only as the phone *rotates*, which [rememberDeviceHeading]
 * tracks live from the device's rotation-vector sensor.
 *
 * How the needle math works: the whole compass face (the N/E/S/W labels and the Qibla
 * arrow, which is drawn at a FIXED angle of [direction] on that face) is rotated by
 * `-heading` degrees. That single rotation is what keeps N pointing at true north and
 * the arrow pointing at the real Qibla bearing in physical space as the user turns the
 * phone, without the arrow's own angle ever needing to be recomputed per frame.
 */
@Composable
fun QiblaScreen(
    direction: Double?,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val heading = rememberDeviceHeading()
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Qibla Finder", style = MaterialTheme.typography.headlineMedium)
        if (direction != null) {
            Text("${direction.roundToInt()}\u00B0 from true North", style = MaterialTheme.typography.bodyLarge)
        } else if (errorMessage != null) {
            // The shared errorMessage may describe the schedule, so say what is missing here.
            ErrorCard(
                message = "The Qibla direction isn't available yet.",
                modifier = Modifier.padding(top = 12.dp),
                detail = errorMessage,
                onRetry = onRetry
            )
        } else {
            Text("Loading direction...", style = MaterialTheme.typography.bodyLarge)
        }
        // weight, not fillMaxSize: the compass must leave room for the hint below it.
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CompassFace(qiblaDirection = direction, deviceHeading = heading)
        }
        Text(
            "Hold the phone flat. The arrow points toward the Qibla once the compass " +
                "sensor has a reading.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Draws the compass face: tick marks, N/E/S/W labels and the Qibla arrow, rotated as a
 * whole by `-deviceHeading` so it stays earth-fixed as the phone turns.
 *
 * The dial is light in both themes, like a physical compass, so the UII-blue arrow keeps
 * its contrast in dark mode. Sizes are fractions of the radius, which keeps the arrow
 * clear of the labels at every bearing and on every screen density.
 *
 * @param qiblaDirection Qibla bearing in degrees from true North, or null while unknown
 * (no arrow is drawn then, rather than one pointing at a made-up bearing).
 * @param deviceHeading current device heading in degrees from magnetic North.
 */
@Composable
private fun CompassFace(qiblaDirection: Double?, deviceHeading: Float, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val description = if (qiblaDirection != null) {
        "Compass. Qibla is ${qiblaDirection.roundToInt()} degrees from North"
    } else {
        "Compass. Qibla direction not available yet"
    }
    Box(
        modifier
            .sizeIn(maxWidth = 280.dp, maxHeight = 280.dp)
            .aspectRatio(1f)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        // Rotating the whole face by -heading is the one piece of math described in
        // QiblaScreen's doc comment above; everything drawn inside is at a fixed angle.
        Canvas(Modifier.fillMaxSize().rotate(-deviceHeading)) {
            val ringWidth = 4.dp.toPx()
            val radius = (size.minDimension - ringWidth) / 2f
            drawCircle(color = UiiBlueContainerLight, radius = radius)
            drawCircle(color = UiiBlue, radius = radius, style = Stroke(width = ringWidth))

            for (angle in 0 until 360 step 30) {
                val isCardinal = angle % 90 == 0
                drawLine(
                    color = if (isCardinal) UiiBlue else UiiGray,
                    start = pointAt(angle.toDouble(), radius * if (isCardinal) 0.89f else 0.93f),
                    end = pointAt(angle.toDouble(), radius),
                    strokeWidth = (if (isCardinal) 3.dp else 1.5.dp).toPx()
                )
            }

            listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0).forEach { (label, angle) ->
                val measured = textMeasurer.measure(
                    label,
                    TextStyle(
                        color = if (label == "N") UiiBlue else UiiGray,
                        // Tied to the dial, not the font scale, so labels can never overlap the arrow.
                        fontSize = (radius * 0.16f).toSp(),
                        fontWeight = FontWeight.Bold
                    )
                )
                val labelCenter = pointAt(angle, radius * 0.76f)
                drawText(
                    measured,
                    topLeft = labelCenter - Offset(measured.size.width / 2f, measured.size.height / 2f)
                )
            }

            if (qiblaDirection != null) {
                val headBase = pointAt(qiblaDirection, radius * 0.44f)
                drawLine(
                    color = UiiBlue,
                    start = center,
                    end = headBase,
                    strokeWidth = 6.dp.toPx()
                )
                // Arrowhead: the tip plus two corners either side of the shaft's end.
                val tip = pointAt(qiblaDirection, radius * 0.63f)
                val halfWidth = pointAt(qiblaDirection + 90.0, radius * 0.1f) - center
                drawPath(
                    Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(headBase.x + halfWidth.x, headBase.y + halfWidth.y)
                        lineTo(headBase.x - halfWidth.x, headBase.y - halfWidth.y)
                        close()
                    },
                    color = UiiBlue
                )
            }
            drawCircle(color = UiiBlue, radius = 9.dp.toPx())
            drawCircle(color = UiiGold, radius = 4.dp.toPx())
        }
    }
}

/**
 * The point [distance] px from the canvas centre at compass angle [degrees]. Subtracting
 * 90 makes 0 degrees point up (north) instead of right, as plain trigonometry would.
 */
private fun DrawScope.pointAt(degrees: Double, distance: Float): Offset {
    val rad = Math.toRadians(degrees - 90.0)
    return center + Offset(distance * cos(rad).toFloat(), distance * sin(rad).toFloat())
}

/** Live device heading (0-360, degrees from magnetic North) from the rotation-vector sensor. */
@Composable
private fun rememberDeviceHeading(): Float {
    val context = LocalContext.current
    var heading by remember { mutableFloatStateOf(0f) }
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                heading = (degrees + 360f) % 360f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }
    return heading
}

/** Preview of [QiblaScreen] with a fixed sample Qibla direction. */
@Preview(showBackground = true)
@Composable
fun QiblaScreenPreview() {
    ShalatkuTheme {
        QiblaScreen(direction = 295.4)
    }
}
