package com.opensound.oraimo.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    val haptics = LocalHapticFeedback.current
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
                .padding(bottom = 24.dp)
        ) {
            // Spring-animated Left / Right sliding capsule
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.pill)
                    .padding(4.dp)
            ) {
                val halfWidth = maxWidth / 2
                val thumbOffset by animateDpAsState(
                    targetValue = if (selectedSide == EarSide.LEFT) 0.dp else halfWidth,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "side_thumb"
                )
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(halfWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accent)
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    listOf(EarSide.LEFT, EarSide.RIGHT).forEach { side ->
                        val active = selectedSide == side
                        val fg by animateColorAsState(
                            targetValue = if (active) colors.onAccent else colors.inkSecondary,
                            animationSpec = tween(150),
                            label = "side_fg"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSide = side
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EarbudSideIcon(
                                isLeft = side == EarSide.LEFT,
                                tint = fg,
                                isOpenEar = state.profile.formFactor == DeviceFormFactor.OPEN_EAR,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = side.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clean hairline gesture rows
            availableActions.forEachIndexed { idx, action ->
                val currentFn = state.keyGestures
                    .firstOrNull { it.side == selectedSide && it.action == action }
                    ?.function ?: KeyFunction.NONE
                val assigned = currentFn != KeyFunction.NONE

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingAction = action }
                        .padding(horizontal = 24.dp, vertical = 17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TapPatternIcon(action = action, active = assigned)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = currentFn.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (assigned) FontWeight.Medium else FontWeight.Normal,
                        color = if (assigned) colors.accent else colors.inkMuted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (idx < availableActions.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.hairline,
                        modifier = Modifier.padding(start = 62.dp, end = 24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Quick presets",
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkMuted,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("music" to "Music", "volume" to "Volume", "off" to "Off").forEach { (key, label) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.pill)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyQuickPreset(selectedSide, key)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkPrimary
                        )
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
            containerColor = colors.deck,
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.hairline) }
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
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
private fun TapPatternIcon(action: TapAction, active: Boolean) {
    val colors = AppTheme.colors
    val dotColor = if (active) colors.accent else colors.inkSecondary
    Canvas(modifier = Modifier.size(22.dp)) {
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
                drawCircle(color = dotColor, radius = 2.2.dp.toPx(), center = Offset(size.width * 0.16f, cy))
                drawCircle(color = dotColor, radius = 2.2.dp.toPx(), center = Offset(size.width * 0.50f, cy))
                drawCircle(color = dotColor, radius = 2.2.dp.toPx(), center = Offset(size.width * 0.84f, cy))
            }
            TapAction.LONG_PRESS -> {
                drawCircle(
                    color = dotColor,
                    radius = 6.5.dp.toPx(),
                    center = Offset(size.width / 2f, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(color = dotColor, radius = 2.4.dp.toPx(), center = Offset(size.width / 2f, cy))
            }
        }
    }
}
