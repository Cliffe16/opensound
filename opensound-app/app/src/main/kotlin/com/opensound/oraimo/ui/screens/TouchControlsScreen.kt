package com.opensound.oraimo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.protocol.*
import com.opensound.oraimo.ui.components.EarbudSideIcon
import com.opensound.oraimo.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouchControlsScreen(
    state: DeviceState,
    onBack: () -> Unit,
    onUpdateGesture: (EarSide, TapAction, KeyFunction) -> Unit,
    onApplyQuickPreset: (EarSide, String) -> Unit
) {
    val colors = AppTheme.colors
    var selectedSide by remember { mutableStateOf(EarSide.LEFT) }
    var editingAction by remember { mutableStateOf<TapAction?>(null) }

    val availableActions = remember(state.profile.supportsLongPress) {
        buildList {
            add(TapAction.SINGLE_TAP)
            add(TapAction.DOUBLE_TAP)
            add(TapAction.TRIPLE_TAP)
            if (state.profile.supportsLongPress) add(TapAction.LONG_PRESS)
        }
    }

    val availableFunctions = remember(state.features.anc, state.features.gameMode) {
        buildList {
            add(KeyFunction.PLAY_PAUSE)
            add(KeyFunction.NEXT_TRACK)
            add(KeyFunction.PREV_TRACK)
            add(KeyFunction.VOLUME_UP)
            add(KeyFunction.VOLUME_DOWN)
            add(KeyFunction.VOICE_ASSISTANT)
            if (state.features.anc) add(KeyFunction.NOISE_CONTROL)
            if (state.features.gameMode) add(KeyFunction.GAME_MODE)
            add(KeyFunction.NONE)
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
                        text = "Touch controls",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary
                    )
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
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(EarSide.LEFT, EarSide.RIGHT).forEach { side ->
                        val active = selectedSide == side
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (active) colors.accent else Color.Transparent)
                                .clickable { selectedSide = side },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EarbudSideIcon(
                                isLeft = side == EarSide.LEFT,
                                tint = if (active) colors.onAccent else colors.inkSecondary,
                                isOpenEar = state.profile.formFactor == DeviceFormFactor.OPEN_EAR,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = side.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.onAccent else colors.inkSecondary
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    availableActions.forEachIndexed { idx, action ->
                        val currentFn = state.keyGestures
                            .firstOrNull { it.side == selectedSide && it.action == action }
                            ?.function ?: KeyFunction.NONE
                        val assigned = currentFn != KeyFunction.NONE

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingAction = action }
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TapPatternBadge(action = action, active = assigned)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = currentFn.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (assigned) colors.accent else colors.inkMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.inkMuted
                            )
                        }

                        if (idx < availableActions.lastIndex) {
                            HorizontalDivider(
                                color = colors.divider,
                                modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("music" to "Music", "volume" to "Volume", "off" to "Off").forEach { (key, label) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onApplyQuickPreset(selectedSide, key) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = colors.inkSecondary)
                        }
                    }
                }
            }
        }
    }

    val actionToEdit = editingAction
    if (actionToEdit != null) {
        val currentFn = state.keyGestures
            .firstOrNull { it.side == selectedSide && it.action == actionToEdit }
            ?.function ?: KeyFunction.NONE

        ModalBottomSheet(
            onDismissRequest = { editingAction = null },
            containerColor = colors.surface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.divider) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${selectedSide.label}: ${actionToEdit.label}",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
                availableFunctions.forEach { fn ->
                    val selected = fn == currentFn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.accentSoft else Color.Transparent)
                            .clickable {
                                onUpdateGesture(selectedSide, actionToEdit, fn)
                                editingAction = null
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = fn.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.accent else colors.inkPrimary
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.accent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun TapPatternBadge(action: TapAction, active: Boolean) {
    val colors = AppTheme.colors
    val dotColor = if (active) colors.accent else colors.inkSecondary
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) colors.accentSoft else colors.surfaceSubtle),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val cy = size.height / 2f
            when (action) {
                TapAction.SINGLE_TAP -> {
                    drawCircle(color = dotColor, radius = 3.2.dp.toPx(), center = Offset(size.width / 2f, cy))
                }
                TapAction.DOUBLE_TAP -> {
                    drawCircle(color = dotColor, radius = 2.6.dp.toPx(), center = Offset(size.width * 0.30f, cy))
                    drawCircle(color = dotColor, radius = 2.6.dp.toPx(), center = Offset(size.width * 0.70f, cy))
                }
                TapAction.TRIPLE_TAP -> {
                    drawCircle(color = dotColor, radius = 2.1.dp.toPx(), center = Offset(size.width * 0.18f, cy))
                    drawCircle(color = dotColor, radius = 2.1.dp.toPx(), center = Offset(size.width * 0.50f, cy))
                    drawCircle(color = dotColor, radius = 2.1.dp.toPx(), center = Offset(size.width * 0.82f, cy))
                }
                TapAction.LONG_PRESS -> {
                    drawCircle(
                        color = dotColor,
                        radius = 6.dp.toPx(),
                        center = Offset(size.width / 2f, cy),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawCircle(color = dotColor, radius = 2.2.dp.toPx(), center = Offset(size.width / 2f, cy))
                }
            }
        }
    }
}
