package com.example.ui.camera

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.R

/**
 * Movable & reorderable thumbnail strip containing ALL visual effects in one place.
 *
 * - Default image is strictly "Original" (zero effects applied until user taps one).
 * - Long-press & drag any thumbnail left/right to reorder effects (persisted via DataStore).
 * - Drag the top grip handle vertically to reposition the entire strip over the viewfinder.
 * - Double-tap the grip handle to snap back to its home position above the shutter dock.
 */
@Composable
fun MovableEffectsStrip(
    effects: List<UnifiedEffect>,
    activeEffect: UnifiedEffect,
    previewBitmap: Bitmap?,
    onSelectEffect: (UnifiedEffect) -> Unit,
    onMoveEffect: (fromIndex: Int, toIndex: Int) -> Unit,
    onResetOrder: () -> Unit,
    onCollapse: () -> Unit,
    onStripDragDelta: (dy: Float) -> Unit,
    onStripDragEnd: () -> Unit,
    onStripResetPosition: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val itemStepPx = remember(density) { with(density) { 68.dp.toPx() } } // 60dp card + 8dp spacing

    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val currentEffects by rememberUpdatedState(effects)

    val selectedIndex = effects.indexOf(activeEffect)
    val isOrderCustomized = effects != UnifiedEffect.entries
    val dragStripCd = stringResource(R.string.cd_drag_effects_strip)
    val resetOrderCd = stringResource(R.string.cd_reset_effect_order)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_viewfinder_portrait)
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("movable_effects_strip"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Header Bar with Drag Handle + Active Effect + Move Controls + Reset + Collapse
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = onStripDragEnd,
                        onDragCancel = onStripDragEnd,
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onStripDragDelta(dragAmount.y)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onStripResetPosition() })
                }
                .semantics { contentDescription = dragStripCd },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = 90f }
                )
                Icon(
                    imageVector = Icons.Outlined.FilterVintage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (activeEffect == UnifiedEffect.ORIGINAL) {
                        "EFECTOS · Original (Sin filtro)"
                    } else {
                        "EFECTOS · ${activeEffect.displayName}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeEffect == UnifiedEffect.ORIGINAL) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Quick move selected effect left/right (ideal for mouse/desktop & precision touch)
                if (selectedIndex > 0) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                            .clickable { onMoveEffect(selectedIndex, selectedIndex - 1) }
                            .semantics { contentDescription = "Mover efecto a la izquierda" }
                            .testTag("effect_move_left_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (selectedIndex in 0 until effects.lastIndex) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                            .clickable { onMoveEffect(selectedIndex, selectedIndex + 1) }
                            .semantics { contentDescription = "Mover efecto a la derecha" }
                            .testTag("effect_move_right_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (isOrderCustomized) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                            .clickable(onClick = onResetOrder)
                            .semantics { contentDescription = resetOrderCd }
                            .testTag("effect_reset_order_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                        .clickable(onClick = onCollapse)
                        .semantics { contentDescription = "Ocultar barra de efectos" }
                        .testTag("effects_strip_collapse_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Scrollable & Long-Press Drag-Reorderable Thumbnail Row
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = draggingIndex == -1,
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(
                items = effects,
                key = { _, effect -> effect.name }
            ) { index, effect ->
                val isSelected = effect == activeEffect
                val isDragging = draggingIndex == index
                val colorFilter = remember(effect) { buildUnifiedEffectColorFilter(effect) }
                val liftScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "effectThumbScale"
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        isDragging -> MaterialTheme.colorScheme.secondary
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
                    },
                    label = "effectThumbBorder"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "effectThumbLabel"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .zIndex(if (isDragging) 2f else 0f)
                        .graphicsLayer {
                            scaleX = liftScale
                            scaleY = liftScale
                            translationX = if (isDragging) dragOffsetX else 0f
                        }
                        .width(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                        )
                        .border(
                            width = if (isSelected || isDragging) 1.6.dp else 0.8.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .then(
                            if (isDragging) {
                                Modifier.shadow(10.dp, RoundedCornerShape(12.dp))
                            } else Modifier
                        )
                        .pointerInput(effect) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingIndex = currentEffects.indexOf(effect)
                                    dragOffsetX = 0f
                                },
                                onDragEnd = {
                                    draggingIndex = -1
                                    dragOffsetX = 0f
                                },
                                onDragCancel = {
                                    draggingIndex = -1
                                    dragOffsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (draggingIndex < 0) return@detectDragGesturesAfterLongPress
                                    dragOffsetX += dragAmount.x
                                    val shift = (dragOffsetX / itemStepPx).toInt()
                                    if (shift != 0) {
                                        val target = (draggingIndex + shift).coerceIn(0, currentEffects.lastIndex)
                                        if (target != draggingIndex) {
                                            onMoveEffect(draggingIndex, target)
                                            draggingIndex = target
                                            dragOffsetX -= shift * itemStepPx
                                        }
                                    }
                                }
                            )
                        }
                        .clickable { onSelectEffect(effect) }
                        .padding(4.dp)
                        .testTag("effect_thumb_${effect.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Miniatura efecto ${effect.displayName}",
                                colorFilter = colorFilter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = R.drawable.img_viewfinder_portrait,
                                contentDescription = "Miniatura efecto ${effect.displayName}",
                                placeholder = previewPainter,
                                error = previewPainter,
                                colorFilter = colorFilter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Category / Original mini badge
                        if (effect == UnifiedEffect.ORIGINAL) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.68f))
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "RAW",
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(1.dp, Color.Black.copy(alpha = 0.6f), CircleShape)
                            )
                        }
                    }

                    Text(
                        text = effect.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
