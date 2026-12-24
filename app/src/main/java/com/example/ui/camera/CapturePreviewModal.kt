package com.example.ui.camera

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.YarolisDanger
import com.example.ui.theme.YarolisSuccess
import java.util.Locale

private enum class PreviewToolTab(val label: String) {
    COLOR("Color"),
    ULTRA_4K("4K / Ultra"),
    AI_ERASE("IA")
}

private val PreviewZoomSteps = listOf(1f, 2f, 4f, 8f)

@Composable
fun CapturePreviewModal(
    state: CameraUiState,
    capture: CapturedPhoto,
    onClose: () -> Unit,
    onApplyErase: (AiEraseTarget) -> Unit,
    onUndoErase: () -> Unit,
    onSelectColorPreset: (PostColorPreset) -> Unit,
    onUpdateEnhancements: ((PostCaptureEnhancements) -> PostCaptureEnhancements) -> Unit,
    onSelectUltraDef: (UltraDefinitionMode) -> Unit,
    onResetEnhancements: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit
) {
    BackHandler(onBack = onClose)

    val enhancements = state.postEnhancements
    var activeTab by remember { mutableStateOf(PreviewToolTab.COLOR) }
    var isControlsMinimized by remember { mutableStateOf(false) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    // Post-capture interactive Zoom & Pan state (1x .. 8x)
    var zoomScale by remember(capture.id) { mutableFloatStateOf(1f) }
    var panX by remember(capture.id) { mutableFloatStateOf(0f) }
    var panY by remember(capture.id) { mutableFloatStateOf(0f) }
    val smoothScale by animateFloatAsState(targetValue = zoomScale, label = "previewZoom")

    val combinedFilter = remember(enhancements, capture.appliedEraseTarget, isComparingOriginal) {
        if (isComparingOriginal) {
            null
        } else {
            val hasErase = capture.appliedEraseTarget != null
            val hasColor = enhancements.vibrance != 0 || enhancements.contrast != 0 ||
                enhancements.clarity != 0 || enhancements.warmth != 0 || enhancements.brightness != 0
            if (hasColor || hasErase) {
                buildPostEnhanceColorMatrix(
                    enhancements = enhancements,
                    extraErasePolish = hasErase
                ).toComposeColorFilter()
            } else {
                null
            }
        }
    }

    val closeCd = stringResource(R.string.cd_close_preview)
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.title_preview_modal),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = capture.metaSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (enhancements.hasChanges || capture.appliedEraseTarget != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (isComparingOriginal) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .border(
                                1.dp,
                                if (isComparingOriginal) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                            .clickable { isComparingOriginal = !isComparingOriginal }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .semantics { contentDescription = "Comparar original y mejora" }
                            .testTag("compare_preview_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Compare,
                                contentDescription = null,
                                tint = if (isComparingOriginal) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isComparingOriginal) "Original" else "Comparar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isComparingOriginal) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onClose)
                        .semantics { contentDescription = closeCd }
                        .testTag("close_preview_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Captured Image Frame with Interactive Pinch-to-Zoom, Double-Tap & Pan
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        ) {
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }

            fun clampPan(x: Float, y: Float, scale: Float): Pair<Float, Float> {
                val limitX = ((scale - 1f) * maxW * 0.5f).coerceAtLeast(0f)
                val limitY = ((scale - 1f) * maxH * 0.5f).coerceAtLeast(0f)
                return x.coerceIn(-limitX, limitX) to y.coerceIn(-limitY, limitY)
            }

            if (capture.bitmap != null) {
                Image(
                    bitmap = capture.bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_captured_preview),
                    colorFilter = combinedFilter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(capture.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    val nextZoom = when {
                                        zoomScale < 1.8f -> 2.5f
                                        zoomScale < 3.6f -> 4f
                                        else -> 1f
                                    }
                                    zoomScale = nextZoom
                                    val (cx, cy) = clampPan(panX, panY, nextZoom)
                                    panX = if (nextZoom == 1f) 0f else cx
                                    panY = if (nextZoom == 1f) 0f else cy
                                }
                            )
                        }
                        .pointerInput(capture.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextZoom = (zoomScale * zoom).coerceIn(1f, 8f)
                                zoomScale = nextZoom
                                if (nextZoom > 1f) {
                                    val (cx, cy) = clampPan(panX + pan.x, panY + pan.y, nextZoom)
                                    panX = cx
                                    panY = cy
                                } else {
                                    panX = 0f
                                    panY = 0f
                                }
                            }
                        }
                        .graphicsLayer {
                            val mirror = if (capture.isMirrored) -1f else 1f
                            scaleX = mirror * smoothScale
                            scaleY = smoothScale
                            translationX = panX
                            translationY = panY
                        }
                )
            }

            // Top-Left Active Enhancement Badges
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = enhancements.ultraDefMode != UltraDefinitionMode.NATIVE && !isComparingOriginal,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f))
                            .border(1.dp, YarolisSuccess.copy(alpha = 0.70f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HighQuality,
                            contentDescription = null,
                            tint = YarolisSuccess,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${enhancements.ultraDefMode.label} al guardar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = capture.appliedEraseTarget != null && !isComparingOriginal,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "IA · ${capture.appliedEraseTarget?.label.orEmpty()} eliminado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Bottom Floating Post-Capture Zoom Bar (1x, 2x, 4x, 8x + live factor)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.86f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), CircleShape)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("post_capture_zoom_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ZoomIn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(14.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.1f×", zoomScale),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 2.dp)
                )
                PreviewZoomSteps.forEach { step ->
                    val selected = kotlin.math.abs(zoomScale - step) < 0.25f
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .clickable {
                                zoomScale = step
                                if (step == 1f) {
                                    panX = 0f
                                    panY = 0f
                                } else {
                                    val (cx, cy) = clampPan(panX, panY, step)
                                    panX = cx
                                    panY = cy
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("preview_zoom_${step.toInt()}x"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${step.toInt()}×",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Minimizable Enhancement Sheet (Color Boost | 4K/Ultra Def | IA Erase)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tab Bar + Minimize Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PreviewToolTab.entries.forEach { tab ->
                        val selected = activeTab == tab && !isControlsMinimized
                        val icon = when (tab) {
                            PreviewToolTab.COLOR -> Icons.Outlined.Palette
                            PreviewToolTab.ULTRA_4K -> Icons.Outlined.HighQuality
                            PreviewToolTab.AI_ERASE -> Icons.Outlined.AutoFixHigh
                        }
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    activeTab = tab
                                    isControlsMinimized = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("preview_tab_${tab.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { isControlsMinimized = !isControlsMinimized }
                        .semantics {
                            contentDescription = if (isControlsMinimized) "Expandir herramientas" else "Minimizar herramientas"
                        }
                        .testTag("toggle_preview_tools_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isControlsMinimized) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = !isControlsMinimized) {
                when (activeTab) {
                    PreviewToolTab.COLOR -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    PostColorPreset.entries.forEach { preset ->
                                        val selected = enhancements.preset == preset
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.secondary
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                                .clickable { onSelectColorPreset(preset) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                                .testTag("post_preset_${preset.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onSecondary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (enhancements.hasChanges) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestartAlt,
                                        contentDescription = "Restablecer color",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(20.dp)
                                            .clickable(onClick = onResetEnhancements)
                                    )
                                }
                            }

                            CompactPostSlider(
                                label = "Color",
                                value = enhancements.vibrance.toFloat(),
                                range = 0f..100f,
                                valueText = "+${enhancements.vibrance}%",
                                onChange = { v -> onUpdateEnhancements { it.copy(vibrance = v.toInt()) } }
                            )
                            CompactPostSlider(
                                label = "Contraste",
                                value = enhancements.contrast.toFloat(),
                                range = 0f..100f,
                                valueText = "+${enhancements.contrast}%",
                                onChange = { v -> onUpdateEnhancements { it.copy(contrast = v.toInt()) } }
                            )
                            CompactPostSlider(
                                label = "Nitidez",
                                value = enhancements.clarity.toFloat(),
                                range = 0f..100f,
                                valueText = "+${enhancements.clarity}%",
                                onChange = { v -> onUpdateEnhancements { it.copy(clarity = v.toInt()) } }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactPostSlider(
                                    label = "Brillo",
                                    value = enhancements.brightness.toFloat(),
                                    range = -40f..40f,
                                    valueText = if (enhancements.brightness >= 0) "+${enhancements.brightness}" else "${enhancements.brightness}",
                                    onChange = { v -> onUpdateEnhancements { it.copy(brightness = v.toInt()) } },
                                    modifier = Modifier.weight(1f),
                                    labelWidth = 42
                                )
                                CompactPostSlider(
                                    label = "Calidez",
                                    value = enhancements.warmth.toFloat(),
                                    range = -50f..50f,
                                    valueText = if (enhancements.warmth >= 0) "+${enhancements.warmth}" else "${enhancements.warmth}",
                                    onChange = { v -> onUpdateEnhancements { it.copy(warmth = v.toInt()) } },
                                    modifier = Modifier.weight(1f),
                                    labelWidth = 46
                                )
                            }
                        }
                    }

                    PreviewToolTab.ULTRA_4K -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UltraDefinitionMode.entries.forEach { mode ->
                                    val selected = enhancements.ultraDefMode == mode
                                    Column(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSelectUltraDef(mode) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("ultra_def_${mode.name.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (mode.targetLongEdgePx == 0) "Sin escala"
                                            else "${mode.targetLongEdgePx}px + nítido",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Reescala progresiva + filtro de nitidez real al guardar en galería (protección de memoria activa).",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    PreviewToolTab.AI_ERASE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiEraseTarget.entries.forEach { target ->
                                    val selected = capture.appliedEraseTarget == target
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant,
                                                CircleShape
                                            )
                                            .clickable { onApplyErase(target) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("erase_${target.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = target.chipLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (capture.appliedEraseTarget != null) {
                                Text(
                                    text = stringResource(R.string.action_undo),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onUndoErase)
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDelete,
                enabled = !state.isSavingEnhancedCapture,
                shape = CircleShape,
                border = BorderStroke(1.dp, YarolisDanger.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = YarolisDanger),
                modifier = Modifier
                    .weight(0.85f)
                    .minimumInteractiveComponentSize()
                    .testTag("delete_capture_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_delete),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onSave,
                enabled = !state.isSavingEnhancedCapture,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1.35f)
                    .minimumInteractiveComponentSize()
                    .testTag("save_capture_button")
            ) {
                if (state.isSavingEnhancedCapture) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Procesando…",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val saveText = when {
                        enhancements.ultraDefMode != UltraDefinitionMode.NATIVE ->
                            "Guardar ${enhancements.ultraDefMode.badge}"
                        enhancements.hasChanges || capture.appliedEraseTarget != null ->
                            "Guardar mejora"
                        else -> stringResource(R.string.action_save_gallery)
                    }
                    Text(
                        text = saveText,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPostSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    labelWidth: Int = 58
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.widthIn(min = labelWidth.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .height(26.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
            )
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 32.dp)
        )
    }
}
