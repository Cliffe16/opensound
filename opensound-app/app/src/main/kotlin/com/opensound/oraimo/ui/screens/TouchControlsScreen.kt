package com.opensound.oraimo.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.protocol.*
import com.opensound.oraimo.ui.components.EarbudSideIcon
import com.opensound.oraimo.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouchControlsScreen(
    state: DeviceState,
    onBack: () -> Unit,
    onUpdateGesture: (EarSide, TapAction, KeyFunction) -> Unit,
    onApplyQuickPreset: (EarSide, String) -> Unit
) {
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
                        text = "Touch controls",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Left / Right segmented switcher
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(EarSide.LEFT, EarSide.RIGHT).forEach { side ->
                        val active = selectedSide == side
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) OraimoLime else SurfaceCard)
                                .clickable { selectedSide = side },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EarbudSideIcon(
                                isLeft = side == EarSide.LEFT,
                                tint = if (active) OnLimeInk else InkSecondary,
                                isOpenEar = state.profile.formFactor == DeviceFormFactor.OPEN_EAR,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${side.label} earbud",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) OnLimeInk else InkSecondary
                            )
                        }
                    }
                }
            }

            // Quick setups
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick setup",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        "music" to "Music",
                        "volume" to "Volume",
                        "off" to "Turn off"
                    ).forEach { (key, label) ->
                        OutlinedButton(
                            onClick = { onApplyQuickPreset(selectedSide, key) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(label, color = InkPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Gesture rows
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    availableActions.forEachIndexed { idx, action ->
                        val currentFn = state.keyGestures
                            .firstOrNull { it.side == selectedSide && it.action == action }
                            ?.function ?: KeyFunction.NONE

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingAction = action }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentFn.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (currentFn == KeyFunction.NONE) InkMuted else OraimoLime
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = InkMuted
                                )
                            }
                        }

                        if (idx < availableActions.lastIndex) {
                            HorizontalDivider(
                                color = HairlineBorder,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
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
            containerColor = SurfaceCard,
            dragHandle = { BottomSheetDefaults.DragHandle(color = HairlineBorder) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${selectedSide.label} earbud — ${actionToEdit.label.lowercase()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                availableFunctions.forEach { fn ->
                    val selected = fn == currentFn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) OraimoLimeSoft else CanvasDark.copy(alpha = 0f))
                            .clickable {
                                onUpdateGesture(selectedSide, actionToEdit, fn)
                                editingAction = null
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = fn.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) OraimoLime else InkPrimary
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = OraimoLime
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
