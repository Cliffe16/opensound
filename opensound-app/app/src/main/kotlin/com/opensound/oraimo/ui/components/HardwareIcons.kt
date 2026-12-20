package com.opensound.oraimo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opensound.oraimo.R
import com.opensound.oraimo.protocol.DeviceVisualType
import com.opensound.oraimo.ui.theme.AppTheme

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

@Composable
fun DeviceProductArtwork(
    visualType: DeviceVisualType,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    blendToCanvas: Boolean = true
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val shadowMod = if (!colors.isDark && blendToCanvas) {
        Modifier.shadow(
            elevation = 16.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.16f)
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(colors.artworkBackdrop),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = productDrawableRes(visualType)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (colors.isDark && blendToCanvas) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.62f to Color.Transparent,
                                1.0f to colors.canvas
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Sleek custom compact toggle switch (46x26dp, spring thumb slide — replaces clunky Material Switch).
 */
@Composable
fun SleekToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.pill,
        animationSpec = tween(180),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb"
    )

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) colors.onAccent else Color.White)
        )
    }
}

/**
 * Circular precision battery gauge ring with hardware-matched icon and large tabular percentage.
 */
@Composable
fun BatteryRingGauge(
    label: String,
    percent: Int,
    charging: Boolean,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val animatedSweep by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "ring_sweep"
    )
    val ringColor = when {
        percent <= 15 -> colors.danger
        percent <= 30 -> colors.warning
        else -> colors.accent
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 3.2.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = colors.pill,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            icon()
            if (charging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Charging",
                    tint = colors.accent,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.canvas)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = colors.inkPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary
            )
        }
    }
}

/**
 * Live smooth animated EQ curve for the Home acoustic dock.
 */
@Composable
fun SmoothEqCurve(
    bands: List<Int>,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val safe = if (bands.size >= 2) bands else listOf(0, 0, 0, 0, 0, 0, 0)
    val animatedBands = safe.mapIndexed { idx, db ->
        val animated by animateFloatAsState(
            targetValue = db.coerceIn(-10, 10).toFloat(),
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "home_eq_$idx"
        )
        animated
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 8.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val midY = h / 2f

        drawLine(
            color = colors.hairline,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = w / (animatedBands.size - 1).coerceAtLeast(1)
        val pts = animatedBands.mapIndexed { i, db ->
            val norm = (db + 10f) / 20f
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

        val fill = Path().apply {
            addPath(curve)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(colors.accent.copy(alpha = 0.22f), Color.Transparent),
                startY = padY,
                endY = h
            )
        )
        drawPath(
            path = curve,
            color = colors.accent,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun EarbudSideIcon(
    isLeft: Boolean,
    tint: Color = AppTheme.colors.inkPrimary,
    isOpenEar: Boolean = false,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.095f

        if (isOpenEar) {
            val barX = if (isLeft) w * 0.28f else w * 0.72f
            val padX = if (isLeft) w * 0.68f else w * 0.32f
            drawLine(
                color = tint,
                start = Offset(barX, h * 0.26f),
                end = Offset(barX, h * 0.78f),
                strokeWidth = stroke * 1.35f,
                cap = StrokeCap.Round
            )
            drawArc(
                color = tint,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.28f, h * 0.12f),
                size = Size(w * 0.44f, h * 0.30f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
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

@Composable
fun ChargingCaseIcon(
    tint: Color = AppTheme.colors.inkPrimary,
    accent: Color = AppTheme.colors.accent,
    modifier: Modifier = Modifier.size(20.dp)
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
            color = tint.copy(alpha = 0.65f),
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
