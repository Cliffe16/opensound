package com.opensound.oraimo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
    cornerRadius: Dp = 20.dp
) {
    val colors = AppTheme.colors
    val backdrop = colors.artworkBackdrop

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backdrop),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = productDrawableRes(visualType)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (colors.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to colors.canvas.copy(alpha = 0.65f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun MiniEqSparkline(
    bands: List<Int>,
    modifier: Modifier = Modifier.size(width = 52.dp, height = 20.dp)
) {
    val lineColor = AppTheme.colors.accent
    val safe = if (bands.size >= 2) bands else listOf(0, 0, 0, 0, 0, 0, 0)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 3.dp.toPx()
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
            color = lineColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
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

@Composable
fun BatteryLevelBar(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val fill = (percent.coerceIn(0, 100)) / 100f
    val barColor = when {
        percent <= 15 -> colors.danger
        percent <= 35 -> colors.warning
        else -> colors.accent
    }
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = colors.surfaceSubtle,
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
