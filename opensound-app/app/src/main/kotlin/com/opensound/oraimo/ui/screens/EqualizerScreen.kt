package com.opensound.oraimo.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.protocol.DeviceState
import com.opensound.oraimo.protocol.EqPreset
import com.opensound.oraimo.protocol.OraimoDeviceCatalog
import com.opensound.oraimo.ui.theme.AppTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    state: DeviceState,
    customPresets: List<EqPreset>,
    onBack: () -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onApplyCustomBands: (List<Int>) -> Unit,
    onSaveCustomPreset: (String, List<Int>) -> Unit,
    onDeleteCustomPreset: (String) -> Unit
) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    val activeCount = state.profile.activeEqBandCount
    val builtIns = remember(state.profile) { OraimoDeviceCatalog.builtInEqPresets(state.profile) }
    val freqLabels = remember(state.profile, state.eqState.freqsHz) {
        val raw = if (state.eqState.freqsHz.size >= activeCount) {
            state.eqState.freqsHz.take(activeCount)
        } else {
            state.profile.eqFrequenciesHz
        }
        raw.map { hz ->
            if (hz >= 1000) {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()}k" else String.format("%.1fk", khz)
            } else {
                "$hz"
            }
        }
    }

    var isDragging by remember { mutableStateOf(false) }
    var localBands by remember {
        mutableStateOf(List(activeCount) { i -> state.eqState.bands.getOrElse(i) { 0 }.coerceIn(-10, 10) })
    }
    var activePresetId by remember { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.eqState.modeIndex, state.eqState.bands) {
        if (!isDragging) {
            localBands = List(activeCount) { i -> state.eqState.bands.getOrElse(i) { 0 }.coerceIn(-10, 10) }
            activePresetId = builtIns.firstOrNull { it.modeIndex == state.eqState.modeIndex }?.id
        }
    }

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.canvas,
                    titleContentColor = colors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.inkPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary
                    )
                },
                actions = {
                    TextButton(onClick = { showSaveDialog = true }) {
                        Text("Save", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(
                        onClick = {
                            localBands = List(activeCount) { 0 }
                            activePresetId = "flat"
                            onApplyPreset(EqPreset("flat", "Flat", 0, List(10) { 0 }))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset",
                            tint = colors.inkSecondary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Acoustic response monitor
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.height(118.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("+10", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        Text("0", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        Text("-10", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    EqResponseCurveCanvas(
                        bands = localBands,
                        modifier = Modifier
                            .weight(1f)
                            .height(118.dp)
                    )
                }
            }

            // Preset pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(builtIns, key = { it.id }) { preset ->
                    val selected = activePresetId == preset.id ||
                        (activePresetId == null && state.eqState.modeIndex == preset.modeIndex)
                    PresetChip(
                        label = preset.name,
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activePresetId = preset.id
                            localBands = List(activeCount) { i ->
                                preset.bands.getOrElse(i) { 0 }.coerceIn(-10, 10)
                            }
                            onApplyPreset(preset)
                        }
                    )
                }
            }

            if (customPresets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(customPresets, key = { it.id }) { preset ->
                        val selected = activePresetId == preset.id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) colors.accent else colors.surface,
                            border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    activePresetId = preset.id
                                    localBands = List(activeCount) { i ->
                                        preset.bands.getOrElse(i) { 0 }.coerceIn(-10, 10)
                                    }
                                    onApplyPreset(preset)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.onAccent else colors.inkPrimary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Delete",
                                    tint = if (selected) colors.onAccent.copy(alpha = 0.75f) else colors.inkMuted,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteCustomPreset(preset.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Band sliders
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    localBands.forEachIndexed { index, db ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabels.getOrElse(index) { "" },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary,
                                modifier = Modifier.width(40.dp)
                            )
                            Slider(
                                value = db.toFloat(),
                                onValueChange = { v ->
                                    isDragging = true
                                    activePresetId = "custom"
                                    val rounded = v.roundToInt().coerceIn(-10, 10)
                                    if (rounded != localBands[index]) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val updated = localBands.toMutableList()
                                        updated[index] = rounded
                                        localBands = updated
                                    }
                                },
                                onValueChangeFinished = {
                                    isDragging = false
                                    val padded = List(10) { i -> localBands.getOrElse(i) { 0 } }
                                    onApplyCustomBands(padded)
                                },
                                valueRange = -10f..10f,
                                steps = 19,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accent,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = colors.surfaceSubtle,
                                    activeTickColor = Color.Transparent,
                                    inactiveTickColor = Color.Transparent
                                )
                            )
                            Text(
                                text = if (db > 0) "+$db" else "$db",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (db == 0) colors.inkMuted else colors.inkPrimary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(34.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.surface,
            title = { Text("Save preset", color = colors.inkPrimary) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(22) },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetName.isNotBlank()) {
                            val padded = List(10) { i -> localBands.getOrElse(i) { 0 } }
                            onSaveCustomPreset(presetName, padded)
                            showSaveDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.accent else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onAccent else colors.inkPrimary
            )
        }
    }
}

@Composable
fun EqResponseCurveCanvas(
    bands: List<Int>,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val safeBands = if (bands.size >= 2) bands else listOf(0, 0, 0, 0, 0, 0, 0)
    val animatedBands = safeBands.mapIndexed { idx, db ->
        val animated by animateFloatAsState(
            targetValue = db.coerceIn(-10, 10).toFloat(),
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            label = "eq_band_$idx"
        )
        animated
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 10.dp.toPx()
        val usableH = h - padY * 2f
        val midY = h / 2f

        drawLine(
            color = colors.divider.copy(alpha = 0.6f),
            start = Offset(0f, padY),
            end = Offset(w, padY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = colors.divider,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = colors.divider.copy(alpha = 0.6f),
            start = Offset(0f, h - padY),
            end = Offset(w, h - padY),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = w / (animatedBands.size - 1).coerceAtLeast(1)
        val points = animatedBands.mapIndexed { i, db ->
            val norm = (db + 10f) / 20f
            Offset(i * stepX, padY + (1f - norm) * usableH)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(colors.accent.copy(alpha = 0.24f), Color.Transparent),
                startY = padY,
                endY = h
            )
        )

        drawPath(
            path = curvePath,
            color = colors.accent,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = colors.surface, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = colors.accent, radius = 2.8.dp.toPx(), center = pt)
        }
    }
}
