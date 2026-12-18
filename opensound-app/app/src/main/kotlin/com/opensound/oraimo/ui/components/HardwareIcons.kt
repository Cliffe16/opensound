package com.opensound.oraimo.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.R
import com.opensound.oraimo.protocol.DeviceVisualType
import com.opensound.oraimo.ui.theme.CanvasDark
import com.opensound.oraimo.ui.theme.InkPrimary
import com.opensound.oraimo.ui.theme.OraimoLime

fun productDrawableRes(visualType: DeviceVisualType): Int = when (visualType) {
    DeviceVisualType.FREEPODS_3C -> R.drawable.device_freepods_3c
    DeviceVisualType.OPENSNAP_N2 -> R.drawable.device_opensnap_n2
    DeviceVisualType.OPENSNAP_CLIP -> R.drawable.device_opensnap_clip
    DeviceVisualType.SPACEPODS -> R.drawable.device_spacepods
    DeviceVisualType.SPACEBUDS -> R.drawable.device_spacebuds
    DeviceVisualType.SPACEBUDS_2 -> R.drawable.device_spacebuds_2
    DeviceVisualType.SPACEBUDS_NEO -> R.drawable.device_spacebuds_neo
    DeviceVisualType.HEADPHONES -> R.drawable.device_headphones
    DeviceVisualType.NECKBAND -> R.drawable.device_neckband
    DeviceVisualType.SPEAKER -> R.drawable.device_speaker
}

/**
 * Brand mark matching the OpenSound adaptive launcher icon:
 * open-aperture electric lime ring with three minimalist acoustic bars.
 */
@Composable
fun OpenSoundBrandMark(modifier: Modifier = Modifier.size(34.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.088f
        val pad = stroke * 1.15f
        val arcSize = Size(w - pad * 2f, h - pad * 2f)

        drawArc(
            color = OraimoLime,
            startAngle = -30f,
            sweepAngle = 315f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Aperture dot
        drawCircle(
            color = Color(0xFFA6FF59),
            radius = stroke * 0.56f,
            center = Offset(w * 0.77f, h * 0.23f)
        )
        // Acoustic bars
        val barStroke = w * 0.082f
        drawLine(
            color = InkPrimary,
            start = Offset(w * 0.35f, h * 0.41f),
            end = Offset(w * 0.35f, h * 0.59f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = OraimoLime,
            start = Offset(w * 0.50f, h * 0.33f),
            end = Offset(w * 0.50f, h * 0.67f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = InkPrimary,
            start = Offset(w * 0.65f, h * 0.41f),
            end = Offset(w * 0.65f, h * 0.59f),
            strokeWidth = barStroke,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Studio-lit product hero render with a subtle dark radial edge blend so the artwork
 * sits natively inside the dark obsidian canvas with zero harsh box edges.
 */
@Composable
fun DeviceProductArtwork(
    visualType: DeviceVisualType,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    blendColor: Color = CanvasDark
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(blendColor),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = productDrawableRes(visualType)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.68f to Color.Transparent,
                            1.0f to blendColor.copy(alpha = 0.72f)
                        )
                    )
                )
        )
    }
}

/**
 * Compact glowing EQ frequency response sparkline for the Device Home Equalizer card.
 */
@Composable
fun MiniEqSparkline(
    bands: List<Int>,
    modifier: Modifier = Modifier.size(width = 64.dp, height = 26.dp)
) {
    val safe = if (bands.size >= 2) bands else listOf(0, 0, 0, 0, 0, 0, 0)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 4.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val stepX = w / (safe.size - 1).coerceAtLeast(1)

        val pts = safe.mapIndexed { i, db ->
            val norm = (db.coerceIn(-10, 10) + 10f) / 20f
            Offset(i * stepX, padY + (1f - norm) * usableH)
        }

        val curve = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        drawPath(
            path = curve,
            color = OraimoLime,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Subtle animated 3-bar indicator showing an actively audio-connected device.
 */
@Composable
fun LiveAudioWaveBars(
    color: Color = OraimoLime,
    modifier: Modifier = Modifier.size(width = 16.dp, height = 14.dp)
) {
    val transition = rememberInfiniteTransition(label = "audio_wave")
    val b1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    Canvas(modifier = modifier) {
        val barW = size.width * 0.18f
        val heights = floatArrayOf(b1, b2, b3)
        val xs = floatArrayOf(size.width * 0.18f, size.width * 0.50f, size.width * 0.82f)
        for (i in 0..2) {
            val h = size.height * heights[i]
            val top = (size.height - h) / 2f
            drawLine(
                color = color,
                start = Offset(xs[i], top),
                end = Offset(xs[i], top + h),
                strokeWidth = barW,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Crisp geometric silhouette icon for a Left or Right earbud, adapting to stemmed
 * in-ear buds vs curved open-ear cuff/hook buds.
 */
@Composable
fun EarbudSideIcon(
    isLeft: Boolean,
    tint: Color = InkPrimary,
    isOpenEar: Boolean = false,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.095f

        if (isOpenEar) {
            // Open-ear hook/cuff silhouette (curved arch + outer vertical bar + inner acoustic pad)
            val barX = if (isLeft) w * 0.28f else w * 0.72f
            val padX = if (isLeft) w * 0.68f else w * 0.32f

            // Outer vertical pill bar
            drawLine(
                color = tint,
                start = Offset(barX, h * 0.26f),
                end = Offset(barX, h * 0.78f),
                strokeWidth = stroke * 1.35f,
                cap = StrokeCap.Round
            )
            // Top connecting arch
            drawArc(
                color = tint,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.28f, h * 0.12f),
                size = Size(w * 0.44f, h * 0.30f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Inner ergonomic acoustic pad
            drawCircle(
                color = tint,
                radius = w * 0.16f,
                center = Offset(padX, h * 0.62f),
                style = Stroke(width = stroke)
            )
        } else {
            val headCenterX = if (isLeft) w * 0.44f else w * 0.56f
            val tipCenterX = if (isLeft) w * 0.24f else w * 0.76f
            val stemX = if (isLeft) w * 0.55f else w * 0.45f

            drawCircle(
                color = tint,
                radius = w * 0.22f,
                center = Offset(headCenterX, h * 0.34f),
                style = Stroke(width = stroke)
            )
            drawCircle(
                color = tint,
                radius = w * 0.09f,
                center = Offset(tipCenterX, h * 0.34f)
            )
            drawLine(
                color = tint,
                start = Offset(stemX, h * 0.50f),
                end = Offset(stemX, h * 0.86f),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Crisp geometric silhouette icon for a charging case.
 */
@Composable
fun ChargingCaseIcon(
    tint: Color = InkPrimary,
    accent: Color = OraimoLime,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val inset = w * 0.14f

        drawRoundRect(
            color = tint,
            topLeft = Offset(inset, h * 0.18f),
            size = Size(w - inset * 2, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint.copy(alpha = 0.7f),
            start = Offset(inset + stroke * 0.5f, h * 0.44f),
            end = Offset(w - inset - stroke * 0.5f, h * 0.44f),
            strokeWidth = stroke * 0.75f
        )
        drawCircle(
            color = accent,
            radius = w * 0.06f,
            center = Offset(w * 0.5f, h * 0.62f)
        )
    }
}

/**
 * Clean minimal battery gauge bar with semantic color.
 */
@Composable
fun BatteryLevelBar(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val fill = (percent.coerceIn(0, 100)) / 100f
    val barColor = when {
        percent <= 15 -> Color(0xFFFF6B6B)
        percent <= 35 -> Color(0xFFF5B642)
        else -> OraimoLime
    }
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = Color(0xFF283142),
            size = size,
            cornerRadius = radius
        )
        if (fill > 0f) {
            drawRoundRect(
                color = barColor,
                size = Size(size.width * fill, size.height),
                cornerRadius = radius
            )
        }
    }
}
