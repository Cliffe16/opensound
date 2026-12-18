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
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.unit.sp
import com.opensound.oraimo.protocol.DeviceState
import com.opensound.oraimo.protocol.EqPreset
import com.opensound.oraimo.protocol.OraimoDeviceCatalog
import com.opensound.oraimo.ui.theme.*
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

    // Track dragging cleanly so incoming hardware echoes NEVER snap a slider out from under the user's thumb
    var isDragging by remember { mutableStateOf(false) }
    var localBands by remember {
        mutableStateOf(List(activeCount) { i -> state.eqState.bands.getOrElse(i) { 0 }.coerceIn(-10, 10) })
    }
    var activePresetId by remember { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    // Sync from device ONLY when user is not actively dragging a slider
    LaunchedEffect(state.eqState.modeIndex, state.eqState.bands) {
        if (!isDragging) {
            localBands = List(activeCount) { i -> state.eqState.bands.getOrElse(i) { 0 }.coerceIn(-10, 10) }
            val matchedBuiltIn = builtIns.firstOrNull { it.modeIndex == state.eqState.modeIndex }
            activePresetId = matchedBuiltIn?.id
        }
    }

    Scaffold(
        containerColor = CanvasDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CanvasDark,
                    titleContentColor = InkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val flat = List(10) { 0 }
                            localBands = List(activeCount) { 0 }
                            activePresetId = "flat"
                            onApplyPreset(EqPreset("flat", "Flat", 0, flat))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset to flat",
                            tint = InkSecondary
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Smooth visual EQ frequency response curve
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentEqName(state.eqState.modeIndex, builtIns, customPresets, activePresetId),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "-10 dB to +10 dB",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    EqResponseCurveCanvas(
                        bands = localBands,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    )
                }
            }

            // Sound preset selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sound presets",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(builtIns, key = { it.id }) { preset ->
                        val selected = activePresetId == preset.id ||
                            (activePresetId == null && state.eqState.modeIndex == preset.modeIndex)
                        PresetPill(
                            label = preset.name,
                            selected = selected,
                            onClick = {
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
                                color = if (selected) OraimoLime else SurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) OraimoLime else HairlineBorder
                                ),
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
                                        color = if (selected) OnLimeInk else InkPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Delete preset",
                                        tint = if (selected) OnLimeInk.copy(alpha = 0.7f) else InkMuted,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable { onDeleteCustomPreset(preset.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom band tuning sliders (updates hardware cleanly on release — zero glitches!)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fine-tune bands",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        TextButton(onClick = { showSaveDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = OraimoLime,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save preset", color = OraimoLime)
                        }
                    }

                    localBands.forEachIndexed { index, db ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabels.getOrElse(index) { "" },
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                modifier = Modifier.width(44.dp)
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
                                    thumbColor = OraimoLime,
                                    activeTrackColor = OraimoLime,
                                    inactiveTrackColor = SurfaceSoft,
                                    activeTickColor = Color.Transparent,
                                    inactiveTickColor = Color.Transparent
                                )
                            )
                            Text(
                                text = if (db > 0) "+$db" else "$db",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (db == 0) InkMuted else InkPrimary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(34.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Save custom preset", color = InkPrimary) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(22) },
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g. Deep Bass") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OraimoLime,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    )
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
                    colors = ButtonDefaults.buttonColors(containerColor = OraimoLime, contentColor = OnLimeInk)
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

private fun currentEqName(
    modeIndex: Int,
    builtIns: List<EqPreset>,
    customs: List<EqPreset>,
    activePresetId: String?
): String {
    if (activePresetId != null) {
        builtIns.firstOrNull { it.id == activePresetId }?.let { return it.name }
        customs.firstOrNull { it.id == activePresetId }?.let { return it.name }
        if (activePresetId == "custom") return "Custom"
    }
    return builtIns.firstOrNull { it.modeIndex == modeIndex }?.name ?: "Custom"
}

@Composable
private fun PresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) OraimoLime else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) OraimoLime else HairlineBorder),
        modifier = Modifier
            .height(40.dp)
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
                color = if (selected) OnLimeInk else InkPrimary
            )
        }
    }
}

@Composable
fun EqResponseCurveCanvas(
    bands: List<Int>,
    modifier: Modifier = Modifier
) {
    val safeBands = if (bands.size >= 2) bands else listOf(0, 0, 0, 0, 0, 0, 0)
    val animatedBands = safeBands.mapIndexed { idx, db ->
        val animated by animateFloatAsState(
            targetValue = db.coerceIn(-10, 10).toFloat(),
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "eq_band_$idx"
        )
        animated
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 14.dp.toPx()
        val usableH = h - padY * 2f
        val midY = h / 2f

        // Subtle reference gridlines (+10, 0, -10)
        drawLine(
            color = HairlineBorder.copy(alpha = 0.55f),
            start = Offset(0f, padY),
            end = Offset(w, padY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = HairlineBorder,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = HairlineBorder.copy(alpha = 0.55f),
            start = Offset(0f, h - padY),
            end = Offset(w, h - padY),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = w / (animatedBands.size - 1).coerceAtLeast(1)
        val points = animatedBands.mapIndexed { i, db ->
            val norm = (db + 10f) / 20f
            Offset(
                x = i * stepX,
                y = padY + (1f - norm) * usableH
            )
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
                colors = listOf(OraimoLime.copy(alpha = 0.24f), Color.Transparent),
                startY = padY,
                endY = h
            )
        )

        drawPath(
            path = curvePath,
            color = OraimoLime,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = CanvasDark, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = OraimoLime, radius = 3.dp.toPx(), center = pt)
        }
    }
}
