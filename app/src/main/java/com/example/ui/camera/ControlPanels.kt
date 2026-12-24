package com.example.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.AmpStories
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Camera
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LensBlur
import androidx.compose.material.icons.outlined.MacroOff
import androidx.compose.material.icons.outlined.Panorama
import androidx.compose.material.icons.outlined.Portrait
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.YarolisSuccess
import com.example.ui.theme.YarolisWarning

/**
 * Double-bezel glassmorphic container matching Stitch HTML panel architecture.
 */
@Composable
private fun DoubleBezelPanel(
    icon: ImageVector,
    title: String,
    badge: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primary,
    onMinimize: () -> Unit,
    headerExtra: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .padding(5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(19.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    RoundedCornerShape(19.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!badge.isNullOrEmpty()) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    headerExtra?.invoke()
                    MinimizeIconButton(onClick = onMinimize)
                }
            }
            content()
        }
    }
}

@Composable
private fun MinimizeIconButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Minimizar panel" }
            .testTag("panel_minimize_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SettingToggleChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val border = if (enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }
    val textColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val stateColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (enabled) "Sí" else "No",
            style = MaterialTheme.typography.labelSmall,
            color = stateColor
        )
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    labelWidthDp: Int = 66
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = labelWidthDp.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = 0f..100f,
            modifier = Modifier
                .weight(1f)
                .height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
            )
        )
        Text(
            text = "$value%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 34.dp)
        )
    }
}

@Composable
fun QuickSettingsPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    DoubleBezelPanel(
        icon = Icons.Outlined.Tune,
        title = stringResource(R.string.label_quick_settings),
        onMinimize = viewModel::closePanel
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable { viewModel.openCloudSync() }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("open_cloud_sync_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Nube Firebase · Cuenta Google",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Abrir",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SettingToggleChip("Cuadrícula 3×3", state.isGridEnabled, viewModel::toggleGrid, Modifier.weight(1f))
                SettingToggleChip("4K HEVC", state.isHevcEnabled, viewModel::toggleHevc, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SettingToggleChip("Motores MÁX", state.isMaxQualityEnginesEnabled, viewModel::toggleMaxQualityEngines, Modifier.weight(1f))
                SettingToggleChip("Selfie espejo", state.isMirrorSelfie, viewModel::toggleMirrorSelfie, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SettingToggleChip("Sinc. Sistema", state.isSysSyncEnabled, viewModel::toggleSysSync, Modifier.weight(1f))
                SettingToggleChip("Borrado IA", state.isSmartEraseEnabled, viewModel::toggleSmartErase, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SettingToggleChip("Histograma", state.isHistogramEnabled, viewModel::toggleHistogram, Modifier.weight(1f))
                SettingToggleChip(
                    label = if (state.isLensBarVisible) "Barra Lat./Front." else "Lat./Front. ocultos",
                    enabled = state.isLensBarVisible,
                    onClick = viewModel::toggleLensBarVisibility,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SettingToggleChip(
                    label = if (state.areBottomBarsMinimized) "Mostrar inferiores" else "Minim. inferiores",
                    enabled = state.areBottomBarsMinimized,
                    onClick = viewModel::toggleBottomBarsMinimized,
                    modifier = Modifier.weight(1f)
                )
                SettingToggleChip(
                    label = if (state.isSideRailsMinimized) "Mostrar laterales" else "Minim. laterales",
                    enabled = state.isSideRailsMinimized,
                    onClick = viewModel::toggleSideRailsMinimized,
                    modifier = Modifier.weight(1f)
                )
            }
            // Internal camera lens switcher (keeps Lateral / Frontal inside the app even when bar is hidden)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Lente",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    CameraLensChoice.entries.forEach { choice ->
                        OptionPill(
                            label = choice.shortLabel,
                            selected = state.selectedLensChoice == choice,
                            onClick = { viewModel.selectLensChoice(choice) },
                            testTag = "internal_lens_${choice.name.lowercase()}"
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable { viewModel.togglePanel(ActivePanel.FOCUS_SCENE) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Enfoque: ${state.focusMode.shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = state.sceneMode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Motor",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    HighResTarget.entries.forEach { target ->
                        OptionPill(
                            label = target.label,
                            selected = state.highResTarget == target,
                            onClick = { viewModel.selectHighResTarget(target) },
                            testTag = "high_res_${target.name.lowercase()}"
                        )
                    }
                }
            }

            if (state.manualSupport.maxPhotoResolutionLabel.isNotBlank() || state.manualSupport.activeEngineLabels.isNotBlank()) {
                val nativeTag = if (state.manualSupport.supportsUltraHighResSensor) "Nativo 50+ MP" else "Sensor"
                val enginesTag = state.manualSupport.activeEngineLabels.ifBlank { "Estándar" }
                Text(
                    text = "${state.selectedLensChoice.label} · $nativeTag: ${state.manualSupport.maxPhotoResolutionLabel} · Motores: $enginesTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Foto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    PhotoResolution.entries.forEach { res ->
                        OptionPill(
                            label = res.label,
                            selected = state.photoResolution == res,
                            onClick = { viewModel.selectPhotoResolution(res) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Video",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    VideoResolution.entries.forEach { res ->
                        OptionPill(
                            label = res.label,
                            selected = state.videoResolution == res,
                            onClick = { viewModel.selectVideoResolution(res) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Ratio",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    AspectRatioMode.entries.forEach { ar ->
                        OptionPill(
                            label = ar.label,
                            selected = state.aspectRatio == ar,
                            onClick = { viewModel.selectAspectRatio(ar) },
                            testTag = "ratio_${ar.name.lowercase()}"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Timer",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    TimerMode.entries.forEach { tm ->
                        OptionPill(
                            label = tm.label,
                            selected = state.timerMode == tm,
                            onClick = { viewModel.selectTimerMode(tm) },
                            testTag = "timer_${tm.name.lowercase()}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FocusScenePanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    DoubleBezelPanel(
        icon = Icons.Outlined.CenterFocusStrong,
        title = "Enfoque y escena",
        onMinimize = viewModel::closePanel
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Enfoque", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(50.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                FocusMode.entries.forEach { mode ->
                    OptionPill(
                        label = mode.label,
                        selected = state.focusMode == mode,
                        onClick = { viewModel.selectFocusMode(mode) }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Escena", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(50.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                SceneMode.entries.forEach { mode ->
                    OptionPill(
                        label = mode.label,
                        selected = state.sceneMode == mode,
                        onClick = { viewModel.selectSceneMode(mode) }
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ManualFloatSliderRow(
            label = "Enfoque MF",
            valueText = formatFocusDistance(state.manualFocusNormalized),
            value = state.manualFocusNormalized,
            valueRange = 0f..1f,
            accentColor = if (state.focusMode == FocusMode.MANUAL) YarolisWarning else MaterialTheme.colorScheme.primary,
            onValueChange = viewModel::setManualFocus,
            testTag = "focus_panel_mf_slider"
        )
    }
}

@Composable
private fun ManualFloatSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onValueChange: (Float) -> Unit,
    labelWidthDp: Int = 72,
    valueWidthDp: Int = 54,
    showKelvinGradient: Boolean = false,
    testTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = labelWidthDp.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            if (showKelvinGradient) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF60B7FF), // Cool 2500K tungsten comp
                                    Color(0xFFE0E2EC), // Neutral 5500K daylight
                                    Color(0xFFFFB454)  // Warm 8500K golden
                                )
                            )
                        )
                )
            }
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .let { if (testTag != null) it.testTag(testTag) else it },
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = if (showKelvinGradient) Color.Transparent else accentColor,
                    inactiveTrackColor = if (showKelvinGradient) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                )
            )
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.widthIn(min = valueWidthDp.dp)
        )
    }
}

@Composable
fun ManualControlsPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    val focusDist = formatFocusDistance(state.manualFocusNormalized)
    DoubleBezelPanel(
        icon = Icons.Outlined.Tune,
        title = "Manual Pro",
        badge = "· ${state.manualSupport.hardwareLevelLabel}",
        onMinimize = viewModel::closePanel,
        headerExtra = {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = viewModel::resetManualControls)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .semantics { contentDescription = "Restablecer controles manuales a automático" }
                    .testTag("manual_reset_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Auto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    ) {
        ManualSlidersGroup(
            state = state,
            viewModel = viewModel,
            focusDistText = focusDist
        )
    }
}

@Composable
private fun ManualSlidersGroup(
    state: CameraUiState,
    viewModel: CameraViewModel,
    focusDistText: String = formatFocusDistance(state.manualFocusNormalized)
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ManualFloatSliderRow(
            label = "ISO",
            valueText = "ISO ${state.proIsoSlider}",
            value = state.proIsoSlider.toFloat(),
            valueRange = 50f..3200f,
            accentColor = MaterialTheme.colorScheme.primary,
            onValueChange = { viewModel.setProIsoSlider(it.toInt()) },
            valueWidthDp = 58,
            testTag = "manual_iso_slider"
        )
        ManualFloatSliderRow(
            label = "Obturador",
            valueText = state.proShutter,
            value = state.proShutterIndex.toFloat(),
            valueRange = 0f..ShutterSpeedSteps.lastIndex.toFloat(),
            accentColor = MaterialTheme.colorScheme.primary,
            onValueChange = { viewModel.setProShutterIndex(kotlin.math.round(it).toInt()) },
            valueWidthDp = 58,
            testTag = "manual_shutter_slider"
        )
        ManualFloatSliderRow(
            label = "Blancos",
            valueText = "${state.proWbKelvin}K",
            value = state.proWbKelvin.toFloat(),
            valueRange = 2500f..8500f,
            accentColor = MaterialTheme.colorScheme.onSurface,
            onValueChange = { viewModel.setProWbKelvin(it.toInt()) },
            valueWidthDp = 58,
            showKelvinGradient = true,
            testTag = "manual_wb_slider"
        )
        ManualFloatSliderRow(
            label = "Enfoque MF",
            valueText = focusDistText,
            value = state.manualFocusNormalized,
            valueRange = 0f..1f,
            accentColor = if (state.focusMode == FocusMode.MANUAL) YarolisWarning else MaterialTheme.colorScheme.secondary,
            onValueChange = viewModel::setManualFocus,
            valueWidthDp = 58,
            testTag = "manual_focus_slider"
        )
    }
}

@Composable
fun FiltersPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    val activeFilterBadge = if (state.artStyle != ArtStyle.NONE) {
        "· ${state.filterPreset.displayName} + ${state.artStyle.label}"
    } else {
        "· ${state.filterPreset.displayName}"
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_viewfinder_portrait)
    } else null

    DoubleBezelPanel(
        icon = Icons.Outlined.FilterVintage,
        title = stringResource(R.string.label_filters),
        badge = activeFilterBadge,
        onMinimize = viewModel::closePanel
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPreset.entries.forEach { preset ->
                val selected = state.filterPreset == preset
                val filterColor = remember(preset) { buildPreviewColorMatrix(preset) }
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.selectFilter(preset) }
                        .padding(5.dp)
                        .testTag("filter_${preset.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_viewfinder_portrait,
                        contentDescription = "Vista previa filtro ${preset.displayName}",
                        placeholder = previewPainter,
                        error = previewPainter,
                        colorFilter = filterColor,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = preset.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.label_art_style),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ArtStyle.entries.forEach { style ->
                    OptionPill(
                        label = style.label,
                        selected = state.artStyle == style,
                        onClick = { viewModel.selectArtStyle(style) }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.label_landscape_ai),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LandscapeScene.entries.forEach { scene ->
                    OptionPill(
                        label = scene.label,
                        selected = state.landscapeScene == scene,
                        onClick = { viewModel.selectLandscapeScene(scene) }
                    )
                }
            }
        }
    }
}

@Composable
fun EmojiPanel(
    viewModel: CameraViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.label_emoji).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            AvailableEmojis.forEach { emoji ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                        .clickable { viewModel.addEmoji(emoji) }
                        .semantics { contentDescription = "Insertar emoji $emoji" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 15.sp)
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.action_clear),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = viewModel::clearEmojis)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
            MinimizeIconButton(onClick = viewModel::closePanel)
        }
    }
}

@Composable
fun StudioLightPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    val isOptimal = state.studioLightAngle.isOptimal
    DoubleBezelPanel(
        icon = Icons.Outlined.Flare,
        title = stringResource(R.string.label_studio_light),
        badge = if (isOptimal) "· Óptimo" else "· Ajustar",
        badgeColor = if (isOptimal) YarolisSuccess else YarolisWarning,
        onMinimize = viewModel::closePanel
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Efecto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(46.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                StudioLightEffect.entries.forEach { eff ->
                    OptionPill(
                        label = eff.label,
                        selected = state.studioLightEffect == eff,
                        onClick = { viewModel.selectStudioLightEffect(eff) }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Ángulo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(46.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                StudioLightAngle.entries.forEach { ang ->
                    OptionPill(
                        label = ang.label,
                        selected = state.studioLightAngle == ang,
                        onClick = { viewModel.selectStudioLightAngle(ang) }
                    )
                }
            }
        }
        LabeledSliderRow(
            label = "Potencia",
            value = state.studioLightIntensity,
            onValueChange = viewModel::setStudioLightIntensity,
            labelWidthDp = 58
        )
    }
}

@Composable
fun BeautyPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    DoubleBezelPanel(
        icon = Icons.Outlined.AutoAwesome,
        title = "Belleza Total IA",
        badge = if (state.isBeautyMasterEnabled) "· Activa" else "· Off",
        badgeColor = if (state.isBeautyMasterEnabled) YarolisSuccess else MaterialTheme.colorScheme.outline,
        onMinimize = viewModel::closePanel,
        headerExtra = {
            OptionPill(
                label = if (state.isBeautyMasterEnabled) "ON" else "OFF",
                selected = state.isBeautyMasterEnabled,
                onClick = viewModel::toggleBeautyMaster,
                testTag = "beauty_master_toggle"
            )
        }
    ) {
        // 4 Instant Beauty Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BeautyPreset.entries.forEach { preset ->
                OptionPill(
                    label = preset.label,
                    selected = state.isBeautyMasterEnabled && state.beautyPreset == preset,
                    onClick = { viewModel.selectBeautyPreset(preset) },
                    testTag = "beauty_preset_${preset.name.lowercase()}"
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // All 6 Beauty Subsystems
        LabeledSliderRow("Suavizado", state.skinSmooth, viewModel::setSkinSmooth, labelWidthDp = 76)
        LabeledSliderRow("Luz facial", state.selfieLight, viewModel::setSelfieLight, labelWidthDp = 76)
        LabeledSliderRow("Resplandor", state.skinGlow, viewModel::setSkinGlow, labelWidthDp = 76)
        LabeledSliderRow("Ojos/Nitidez", state.eyeClarity, viewModel::setEyeClarity, labelWidthDp = 76)
        LabeledSliderRow("Contorno", state.faceContour, viewModel::setFaceContour, labelWidthDp = 76)
        LabeledSliderRow("Rubor", state.naturalBlush, viewModel::setNaturalBlush, labelWidthDp = 76)

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Companion Beauty Systems (Studio Ring Light & Portrait Bokeh)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingToggleChip(
                label = "Luz Estudio",
                enabled = state.studioLightIntensity > 0,
                onClick = viewModel::toggleQuickStudioLight,
                modifier = Modifier.weight(1f)
            )
            SettingToggleChip(
                label = "Bokeh Retrato",
                enabled = state.isDofActive && state.portraitBlur > 0,
                onClick = viewModel::toggleQuickDof,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ModeOptionsPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    val mode = state.activeMode
    when {
        mode == CameraMode.PRO -> {
            DoubleBezelPanel(
                icon = Icons.Outlined.Camera,
                title = "Modo Profesional",
                badge = "· ${state.proAperture} · ${state.proWbKelvin}K",
                onMinimize = viewModel::closePanel,
                headerExtra = {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = viewModel::resetManualControls)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .semantics { contentDescription = "Restablecer controles manuales a automático" },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auto",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            ) {
                ManualSlidersGroup(
                    state = state,
                    viewModel = viewModel
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                LabeledChipsRow("Apertura", ProApertures, state.proAperture, viewModel::selectProAperture)
                LabeledChipsRow("ISO", ProIsoValues, state.proIso, viewModel::selectProIso)
                LabeledChipsRow("Obturador", ProShutterValues.map { it.removeSuffix("s") }, state.proShutter.removeSuffix("s")) {
                    viewModel.selectProShutter(if (it.endsWith("s")) it else "${it}s")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Blancos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        ProWhiteBalance.entries.forEach { wb ->
                            OptionPill(wb.label, state.proWhiteBalance == wb, { viewModel.selectProWhiteBalance(wb) })
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Efectos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        ProEffect.entries.forEach { fx ->
                            OptionPill(fx.label, state.proEffect == fx, { viewModel.selectProEffect(fx) })
                        }
                    }
                }
            }
        }
        mode.specialOptions.isNotEmpty() -> {
            DoubleBezelPanel(
                icon = iconForMode(mode),
                title = mode.shortLabel,
                badge = "· ${state.activeSpecialOption}",
                onMinimize = viewModel::closePanel
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = mode.specialLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        mode.specialOptions.forEach { opt ->
                            OptionPill(
                                label = opt,
                                selected = state.activeSpecialOption == opt,
                                onClick = { viewModel.selectSpecialOption(opt) }
                            )
                        }
                    }
                }
            }
        }
        else -> {
            DoubleBezelPanel(
                icon = Icons.Outlined.LensBlur,
                title = "Profundidad · Retrato",
                badge = "· ${state.dofTarget.label} · ${state.portraitAperture}",
                onMinimize = viewModel::closePanel
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Plano", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DofTarget.entries.forEach { t ->
                            OptionPill(t.label, state.dofTarget == t, { viewModel.selectDofTarget(t) })
                        }
                    }
                }
                LabeledChipsRow("Bokeh", PortraitApertures, state.portraitAperture, viewModel::selectPortraitAperture)
                LabeledSliderRow(
                    label = "Desenfoque",
                    value = state.portraitBlur,
                    onValueChange = viewModel::setPortraitBlur,
                    labelWidthDp = 72
                )
            }
        }
    }
}

@Composable
private fun LabeledChipsRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
        ) {
            options.forEach { opt ->
                OptionPill(opt, selected == opt, { onSelect(opt) })
            }
        }
    }
}

@Composable
fun MoreModesDrawerPanel(
    state: CameraUiState,
    viewModel: CameraViewModel
) {
    DoubleBezelPanel(
        icon = Icons.Outlined.Apps,
        title = stringResource(R.string.label_more_modes),
        onMinimize = viewModel::closePanel
    ) {
        val rows = CameraMode.drawerModes.chunked(4)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowModes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowModes.forEach { mode ->
                        val active = state.activeMode == mode
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                                )
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.selectCameraMode(mode) }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("drawer_mode_${mode.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = iconForMode(mode),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = mode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    repeat(4 - rowModes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun iconForMode(mode: CameraMode): ImageVector = when (mode) {
    CameraMode.PORTRAIT -> Icons.Outlined.Portrait
    CameraMode.MULTIVIDEO -> Icons.Outlined.ViewQuilt
    CameraMode.SLOW_MO -> Icons.Outlined.SlowMotionVideo
    CameraMode.PANORAMA -> Icons.Outlined.Panorama
    CameraMode.TIMELAPSE -> Icons.Outlined.Timelapse
    CameraMode.STICKERS -> Icons.Outlined.SentimentSatisfied
    CameraMode.SUPER_MACRO -> Icons.Outlined.MacroOff
    CameraMode.HI_RES -> Icons.Outlined.HighQuality
    CameraMode.STORY -> Icons.Outlined.AmpStories
    CameraMode.DOC_SCAN -> Icons.Outlined.DocumentScanner
    else -> Icons.Outlined.Camera
}
