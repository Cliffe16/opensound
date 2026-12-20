package com.opensound.oraimo.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val rawFreqs = remember(state.profile, state.eqState.freqsHz) {
        if (state.eqState.freqsHz.size >= activeCount) {
            state.eqState.freqsHz.take(activeCount)
        } else {
            state.profile.eqFrequenciesHz
        }
    }
    val freqLabels = remember(rawFreqs) {
        rawFreqs.map { hz ->
            if (hz >= 1000) {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()}k" else String.format("%.1fk", khz)
            } else {
                "$hz"
            }
        }
    }

    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var localBands by remember {
        mutableStateOf(List(activeCount) { i -> state.eqState.bands.getOrElse(i) { 0 }.coerceIn(-10, 10) })
    }
    var activePresetId by remember { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val latestBands by rememberUpdatedState(localBands)

    LaunchedEffect(state.eqState.modeIndex, state.eqState.bands) {
        if (draggingIndex == null) {
            localBands = List(activeCount) { i -> state.eqState.bands.getOrElse(i) { 0 }.coerceIn(-10, 10) }
            activePresetId = builtIns.firstOrNull { it.modeIndex == state.eqState.modeIndex }?.id
        }
    }

    val activeTitle = remember(activePresetId, builtIns, customPresets) {
        builtIns.firstOrNull { it.id == activePresetId }?.name
            ?: customPresets.firstOrNull { it.id == activePresetId }?.name
            ?: "Custom"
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
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Built-in preset pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(builtIns, key = { it.id }) { preset ->
                    val selected = activePresetId == preset.id ||
                        (activePresetId == null && state.eqState.modeIndex == preset.modeIndex)
                    EqPresetPill(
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
                        val bg by animateColorAsState(
                            targetValue = if (selected) colors.accent else colors.pill,
                            animationSpec = tween(150),
                            label = "custom_bg"
                        )
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(bg)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activePresetId = preset.id
                                    localBands = List(activeCount) { i ->
                                        preset.bands.getOrElse(i) { 0 }.coerceIn(-10, 10)
                                    }
                                    onApplyPreset(preset)
                                }
                                .padding(start = 14.dp, end = 8.dp),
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

            // Signature Interactive Vertical Graphic EQ Deck
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(26.dp),
                color = colors.deck
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Live deck header + active band readout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary
                        )
                        val activeIdx = draggingIndex
                        if (activeIdx != null && activeIdx in localBands.indices) {
                            val db = localBands[activeIdx]
                            val sign = if (db > 0) "+" else ""
                            val hz = rawFreqs.getOrElse(activeIdx) { 0 }
                            val hzText = if (hz >= 1000) {
                                val k = hz / 1000f
                                if (k % 1f == 0f) "${k.toInt()} kHz" else String.format("%.1f kHz", k)
                            } else {
                                "$hz Hz"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.accentSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$hzText  $sign$db dB",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = colors.accent
                                )
                            }
                        } else {
                            Text(
                                text = "Drag bands to tune",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Interactive touch-drag vertical fader canvas
                    VerticalGraphicEqCanvas(
                        bands = localBands,
                        draggingIndex = draggingIndex,
                        onBandChange = { idx, db ->
                            draggingIndex = idx
                            activePresetId = "custom"
                            if (idx in latestBands.indices && latestBands[idx] != db) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val updated = latestBands.toMutableList()
                                updated[idx] = db
                                localBands = updated
                            }
                        },
                        onDragFinished = {
                            draggingIndex = null
                            val padded = List(10) { i -> latestBands.getOrElse(i) { 0 } }
                            onApplyCustomBands(padded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Frequency & live dB footer aligned with each rail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        localBands.forEachIndexed { idx, db ->
                            val isActive = draggingIndex == idx
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (db > 0) "+$db" else "$db",
                                    fontSize = 11.sp,
                                    fontWeight = if (isActive || db != 0) FontWeight.SemiBold else FontWeight.Medium,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = when {
                                        isActive -> colors.accent
                                        db != 0 -> colors.inkPrimary
                                        else -> colors.inkMuted
                                    },
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = freqLabels.getOrElse(idx) { "" },
                                    fontSize = 11.sp,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActive) colors.inkPrimary else colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.deck,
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
private fun EqPresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.pill,
        animationSpec = tween(150),
        label = "eq_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.inkSecondary,
        animationSpec = tween(150),
        label = "eq_pill_fg"
    )
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg
        )
    }
}

@Composable
private fun VerticalGraphicEqCanvas(
    bands: List<Int>,
    draggingIndex: Int?,
    onBandChange: (Int, Int) -> Unit,
    onDragFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val count = bands.size.coerceAtLeast(2)
    val latestOnBandChange by rememberUpdatedState(onBandChange)
    val latestOnDragFinished by rememberUpdatedState(onDragFinished)

    val displayValues = bands.mapIndexed { idx, db ->
        val animated by animateFloatAsState(
            targetValue = db.coerceIn(-10, 10).toFloat(),
            animationSpec = tween(
                durationMillis = if (draggingIndex == idx) 30 else 180,
                easing = FastOutSlowInEasing
            ),
            label = "v_eq_$idx"
        )
        animated
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Slim left dB reference scale
        Column(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight()
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Text("+10", fontSize = 10.sp, color = colors.inkMuted, style = MaterialTheme.typography.labelMedium)
            Text("0", fontSize = 10.sp, color = colors.inkSecondary, style = MaterialTheme.typography.labelMedium)
            Text("-10", fontSize = 10.sp, color = colors.inkMuted, style = MaterialTheme.typography.labelMedium)
        }

        // Interactive multi-band vertical fader field
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(count) {
                    val padY = 14.dp.toPx()
                    fun applyPointer(pos: Offset) {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val usableH = (h - padY * 2f).coerceAtLeast(1f)
                        val colW = w / count
                        val idx = (pos.x / colW).toInt().coerceIn(0, count - 1)
                        val norm = (1f - ((pos.y - padY) / usableH)).coerceIn(0f, 1f)
                        val db = (norm * 20f - 10f).roundToInt().coerceIn(-10, 10)
                        latestOnBandChange(idx, db)
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        applyPointer(down.position)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.pressed }
                            if (change == null) {
                                latestOnDragFinished()
                                break
                            }
                            change.consume()
                            applyPointer(change.position)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padY = 14.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(1f)
            val midY = padY + usableH / 2f

            // Horizontal reference hairlines (+10, +5, 0, -5, -10)
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = padY + frac * usableH
                val isZero = frac == 0.5f
                drawLine(
                    color = if (isZero) colors.inkMuted.copy(alpha = 0.45f) else colors.hairline,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (isZero) 1.dp.toPx() else 0.75.dp.toPx()
                )
            }

            val colW = w / count
            val points = displayValues.mapIndexed { i, db ->
                val x = colW * i + colW / 2f
                val norm = (db + 10f) / 20f
                val y = padY + (1f - norm) * usableH
                Offset(x, y)
            }

            // Vertical hairline rails + active stems from 0 dB
            points.forEachIndexed { idx, pt ->
                val isActive = draggingIndex == idx
                drawLine(
                    color = if (isActive) colors.accent.copy(alpha = 0.35f) else colors.hairline,
                    start = Offset(pt.x, padY),
                    end = Offset(pt.x, h - padY),
                    strokeWidth = if (isActive) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = if (isActive) colors.accent else colors.accent.copy(alpha = 0.50f),
                    start = Offset(pt.x, midY),
                    end = Offset(pt.x, pt.y),
                    strokeWidth = if (isActive) 3.dp.toPx() else 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Smooth cubic Bezier spline connecting every fader thumb
            val curve = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fill = Path().apply {
                addPath(curve)
                lineTo(points.last().x, h - padY)
                lineTo(points.first().x, h - padY)
                close()
            }

            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.22f), Color.Transparent),
                    startY = padY,
                    endY = h - padY
                )
            )

            drawPath(
                path = curve,
                color = colors.accent,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Precision circular fader thumbs
            points.forEachIndexed { idx, pt ->
                val isActive = draggingIndex == idx
                if (isActive) {
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.24f),
                        radius = 14.dp.toPx(),
                        center = pt
                    )
                }
                drawCircle(
                    color = colors.deck,
                    radius = if (isActive) 8.5.dp.toPx() else 6.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = colors.accent,
                    radius = if (isActive) 6.dp.toPx() else 4.2.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}
