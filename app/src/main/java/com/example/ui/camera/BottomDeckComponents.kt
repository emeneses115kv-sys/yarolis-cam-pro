package com.example.ui.camera

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CameraFront
import androidx.compose.material.icons.outlined.CameraRear
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Crop169
import androidx.compose.material.icons.outlined.CropPortrait
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.FlipCameraIos
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.YarolisCyan
import com.example.ui.theme.YarolisDanger
import com.example.ui.theme.YarolisRose
import com.example.ui.theme.YarolisSuccess

/**
 * Sleek animated selector bar to dynamically switch between 7 viewfinder layouts:
 * Full, 3:4 Portrait, 16:9 Cinema, 1:1 Square, Dual PiP Companion, Studio Grid, and Clean.
 */
@Composable
fun DynamicViewSelectorBar(
    activeView: DynamicViewMode,
    onSelectView: (DynamicViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), CircleShape)
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("dynamic_view_selector_bar"),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DynamicViewMode.entries.forEach { mode ->
            val selected = mode == activeView
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                label = "viewPillBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onSecondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "viewPillFg"
            )
            val icon = when (mode) {
                DynamicViewMode.FULL -> Icons.Outlined.Fullscreen
                DynamicViewMode.PORTRAIT_3_4 -> Icons.Outlined.CropPortrait
                DynamicViewMode.CINEMA_16_9 -> Icons.Outlined.Crop169
                DynamicViewMode.SQUARE_1_1 -> Icons.Outlined.CropSquare
                DynamicViewMode.DUAL_PIP -> Icons.Outlined.PictureInPictureAlt
                DynamicViewMode.STUDIO_GRID -> Icons.Outlined.GridOn
                DynamicViewMode.CLEAN -> Icons.Outlined.VisibilityOff
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onSelectView(mode) }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .semantics { contentDescription = "Vista ${mode.label}" }
                    .testTag("view_mode_${mode.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = mode.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Dedicated quick-switch pill bar for selecting between Rear ("Trasera"),
 * Side/Aux ("Lateral"), and Front ("Frontal") cameras — each configured
 * for maximum sensor resolution with all supported hardware ISP engines.
 */
@Composable
fun LensSelectorBar(
    state: CameraUiState,
    onSelectLens: (CameraLensChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    val distinctBackAndSide = remember(state.availableLenses) {
        val back = state.availableLenses.firstOrNull { it.choice == CameraLensChoice.BACK }
        val side = state.availableLenses.firstOrNull { it.choice == CameraLensChoice.SIDE_AUX }
        back != null && side != null && back.id != side.id
    }
    val visibleChoices = if (distinctBackAndSide) {
        listOf(CameraLensChoice.BACK, CameraLensChoice.SIDE_AUX, CameraLensChoice.FRONT)
    } else {
        listOf(CameraLensChoice.SIDE_AUX, CameraLensChoice.FRONT)
    }

    val backCd = stringResource(R.string.cd_lens_back)
    val lateralCd = stringResource(R.string.cd_lens_lateral)
    val frontCd = stringResource(R.string.cd_lens_front)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleChoices.forEach { choice ->
            val selected = state.selectedLensChoice == choice ||
                (!distinctBackAndSide && choice == CameraLensChoice.SIDE_AUX && state.selectedLensChoice == CameraLensChoice.BACK)
            val lensMeta = state.availableLenses.firstOrNull { it.choice == choice }
            val mpLabel = when {
                lensMeta?.isUltraHighResNative == true -> lensMeta.megapixelsLabel
                state.highResTarget != HighResTarget.NATIVE -> state.highResTarget.badge
                lensMeta != null -> lensMeta.megapixelsLabel
                else -> "MÁX"
            }
            val cd = when (choice) {
                CameraLensChoice.BACK -> backCd
                CameraLensChoice.SIDE_AUX -> lateralCd
                CameraLensChoice.FRONT -> frontCd
            }
            val icon = when (choice) {
                CameraLensChoice.BACK -> Icons.Outlined.CameraRear
                CameraLensChoice.SIDE_AUX -> Icons.Outlined.Cameraswitch
                CameraLensChoice.FRONT -> Icons.Outlined.CameraFront
            }
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                label = "lensPillBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "lensPillFg"
            )

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onSelectLens(choice) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .semantics { contentDescription = cd }
                    .testTag("lens_button_${choice.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = choice.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = mpLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    } else {
                        YarolisSuccess.copy(alpha = 0.90f)
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun DynamicZoomControl(
    state: CameraUiState,
    onExpand: () -> Unit,
    onSelectZoom: (ZoomOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val zoomCd = stringResource(R.string.cd_zoom_mini)
    AnimatedContent(
        targetState = state.isZoomExpanded,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "zoomToggle",
        modifier = modifier
    ) { expanded ->
        if (!expanded) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.68f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f),
                        CircleShape
                    )
                    .clickable(onClick = onExpand)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = zoomCd }
                    .testTag("zoom_mini_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ZoomIn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZoomOption.entries.forEach { opt ->
                        val selected = state.zoomOption == opt
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { onSelectZoom(opt) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("zoom_${opt.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                val modeDesc = if (state.isFrontCamera) {
                    when {
                        state.zoomOption.multiplier < 1f -> "Selfie Amplia ↑ 4K"
                        state.zoomOption.multiplier >= 2f -> "Primer Plano ↑ 4K"
                        state.zoomOption.multiplier >= 1.5f -> "Retrato ↑ UHD"
                        state.isHrMotorEnabled -> "Escala Auto ↑ 4K"
                        else -> "Selfie HD"
                    }
                } else {
                    when {
                        state.zoomOption.multiplier >= 2f -> "Teleobjetivo Sin Pérdida"
                        state.zoomOption.multiplier < 1f -> "Ultra Gran Angular 4K"
                        else -> "Óptica 4K Pro"
                    }
                }
                val zoomDisplay = String.format(java.util.Locale.US, "%.1f×", state.continuousZoomRatio)
                Text(
                    text = "$zoomDisplay · ${state.zoomOption.focalMm} · $modeDesc",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingModeBar(
    state: CameraUiState,
    isVertical: Boolean,
    onSelectMode: (CameraMode) -> Unit,
    onToggleMore: () -> Unit,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
    onResetHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moreCd = stringResource(R.string.cd_more_modes)
    val shape = if (isVertical) RoundedCornerShape(20.dp) else CircleShape
    val containerMod = modifier
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.56f))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f), shape)
        .pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = onDragEnd,
                onDragCancel = onDragEnd,
                onDrag = { change, dragAmount ->
                    change.consume()
                    onDragDelta(dragAmount.x, dragAmount.y)
                }
            )
        }
        .padding(horizontal = 8.dp, vertical = 5.dp)

    if (isVertical) {
        Column(
            modifier = containerMod,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.DragIndicator,
                contentDescription = "Arrastra para mover barra de modos",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = 90f }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onResetHome() })
                    }
            )
            CameraMode.coreModes.forEach { mode ->
                ModeTabChip(
                    label = mode.shortLabel,
                    selected = state.activeMode == mode,
                    onClick = { onSelectMode(mode) }
                )
            }
            if (!state.activeMode.isCore) {
                ModeTabChip(
                    label = state.activeMode.shortLabel,
                    selected = true,
                    onClick = onToggleMore
                )
            }
            MoreModesChip(
                isOpen = state.activePanel == ActivePanel.MORE_MODES,
                contentDescription = moreCd,
                onClick = onToggleMore
            )
        }
    } else {
        Row(
            modifier = containerMod.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Outlined.DragIndicator,
                contentDescription = "Arrastra para mover barra de modos",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(18.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onResetHome() })
                    }
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CameraMode.coreModes.forEach { mode ->
                    ModeTabChip(
                        label = mode.shortLabel,
                        selected = state.activeMode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
                if (!state.activeMode.isCore) {
                    ModeTabChip(
                        label = state.activeMode.shortLabel,
                        selected = true,
                        onClick = onToggleMore
                    )
                }
            }
            MoreModesChip(
                isOpen = state.activePanel == ActivePanel.MORE_MODES,
                contentDescription = moreCd,
                onClick = onToggleMore
            )
        }
    }
}

@Composable
private fun ModeTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        label = "modeTabBg"
    )
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else Color.Transparent,
        label = "modeTabBorder"
    )
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "modeTabFg"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MoreModesChip(
    isOpen: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val bg = if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.60f)
    val border = if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
    val fg = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val iconTint = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag("modes_more_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Apps,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = stringResource(R.string.label_mode_more),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun PrimaryShutterDock(
    state: CameraUiState,
    onGalleryClick: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val innerSize by animateDpAsState(
        targetValue = if (state.activeMode.isVideoLike) 34.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "shutterInnerSize"
    )
    val innerCorner by animateDpAsState(
        targetValue = if (state.activeMode.isVideoLike && state.isRecordingVideo) 10.dp else 32.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "shutterInnerCorner"
    )
    val innerColor by animateColorAsState(
        targetValue = if (state.activeMode.isVideoLike) YarolisDanger else MaterialTheme.colorScheme.onSurface,
        label = "shutterInnerColor"
    )
    val galleryCd = stringResource(R.string.cd_recent_capture)
    val shutterCd = if (state.activeMode.isVideoLike) {
        stringResource(R.string.cd_shutter_video)
    } else {
        stringResource(R.string.cd_shutter_photo)
    }
    val flipCd = stringResource(R.string.cd_flip_camera)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Enlarged 56.dp Gallery Thumbnail Button
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onGalleryClick)
                .padding(4.dp)
                .semantics { contentDescription = galleryCd }
                .testTag("gallery_thumbnail_button"),
            contentAlignment = Alignment.Center
        ) {
            val capture = state.latestCapture
            if (capture?.bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = capture.bitmap.asImageBitmap(),
                    contentDescription = "Miniatura de captura reciente",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (state.hasPendingReview) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                )
            }
        }

        // Center: Prominent 80.dp Dual-Neon Pro Shutter
        Box(
            modifier = Modifier
                .size(80.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = YarolisCyan.copy(alpha = 0.35f),
                    spotColor = YarolisRose.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f))
                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(onClick = onShutterClick)
                .semantics { contentDescription = shutterCd }
                .testTag("shutter_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(RoundedCornerShape(innerCorner))
                    .background(innerColor)
                    .border(2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.82f), RoundedCornerShape(innerCorner))
            )
        }

        // Right: Enlarged 56.dp Front / Rear Camera Switch
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f))
                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onFlipClick)
                .semantics { contentDescription = flipCd }
                .testTag("flip_camera_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.FlipCameraIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
