package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Live sensor-backed Qibla compass using Accelerometer + Magnetometer
 * with DisplayManager rotation remapping (API 24-37+) and calibration guidance.
 */
@Composable
fun QiblaCompassCard(
    qiblaBearingDegrees: Double,
    cityName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var azimuthDegrees by remember { mutableFloatStateOf(0f) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var hasSensors by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val displayManager = context.getSystemService(DisplayManager::class.java)

        if (accel == null || magnet == null) {
            hasSensors = false
            onDispose {}
        } else {
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasMagnet = false
            val rotMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientation = FloatArray(3)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val alpha = 0.85f
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        for (i in 0..2) gravity[i] = alpha * gravity[i] + (1 - alpha) * event.values[i]
                        hasGravity = true
                    } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        for (i in 0..2) geomagnetic[i] = alpha * geomagnetic[i] + (1 - alpha) * event.values[i]
                        hasMagnet = true
                    }
                    if (hasGravity && hasMagnet && SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) {
                        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                        when (rotation) {
                            Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(rotMatrix, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix)
                            Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(rotMatrix, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix)
                            Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(rotMatrix, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix)
                            else -> rotMatrix.copyInto(remappedMatrix)
                        }
                        SensorManager.getOrientation(remappedMatrix, orientation)
                        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        azimuthDegrees = deg
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                    if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        sensorAccuracy = accuracy
                    }
                }
            }

            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val relativeQibla = ((qiblaBearingDegrees.toFloat() - azimuthDegrees) + 360f) % 360f
    val animatedNeedle by animateFloatAsState(targetValue = relativeQibla, label = "qibla_needle")
    val isAligned = abs(((relativeQibla + 180f) % 360f) - 180f) < 8f

    val dialColor = MaterialTheme.colorScheme.outline
    val qiblaColor = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val northColor = MaterialTheme.colorScheme.onSurfaceVariant

    LiquidGlassCard(goldBorder = isAligned, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = "بوصلة القبلة", tint = qiblaColor)
                Text(
                    text = "بوصلة القبلة التفاعلية ($cityName)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${qiblaBearingDegrees.roundToInt()}°",
                style = MaterialTheme.typography.titleMedium,
                color = qiblaColor,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 8f

                drawCircle(color = dialColor, radius = radius, center = center, style = Stroke(width = 3f))
                drawCircle(color = qiblaColor, radius = radius - 12f, center = center, style = Stroke(width = 1f))

                // North tick (relative to device heading)
                rotate(degrees = -azimuthDegrees, pivot = center) {
                    drawLine(
                        color = northColor,
                        start = Offset(center.x, center.y - radius + 6f),
                        end = Offset(center.x, center.y - radius + 24f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }

                // Qibla needle
                rotate(degrees = animatedNeedle, pivot = center) {
                    drawLine(
                        color = qiblaColor,
                        start = center,
                        end = Offset(center.x, center.y - radius + 14f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = qiblaColor,
                        radius = 10f,
                        center = Offset(center.x, center.y - radius + 14f)
                    )
                }
                drawCircle(color = qiblaColor, radius = 8f, center = center)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        !hasSensors -> "هذا الجهاز لا يحتوي على مستشعر بوصلة. اتجاه القبلة من الشمال: ${qiblaBearingDegrees.roundToInt()}°."
                        isAligned -> "أنت الآن موجّه نحو الكعبة المشرفة بإذن الله!"
                        else -> "أدر الهاتف أفقياً بعيداً عن المعادن حتى يشير المؤشر الذهبي للأعلى."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "اتجاه الجهاز: ${azimuthDegrees.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (hasSensors && sensorAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "المعايرة منخفضة: حرّك الهاتف في الهواء على شكل الرقم (8) لتحسين دقة البوصلة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }
    }
}
