package com.example.ui.camera

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.LensBlur
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.YarolisCyan
import com.example.ui.theme.YarolisRose
import com.example.ui.theme.YarolisSuccess
import com.example.ui.theme.YarolisWarning
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

@Composable
fun TopPerimeterBar(
    state: CameraUiState,
    onFlashClick: () -> Unit,
    onNightClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onResolutionClick: () -> Unit,
    onCleanModeClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "flashGlow")
    val autoGlow by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "autoGlow"
    )
    val onGlow by infinite.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onGlow"
    )

    val flashColor = when (state.flashMode) {
        FlashMode.AUTO -> MaterialTheme.colorScheme.primary
        FlashMode.ON -> MaterialTheme.colorScheme.secondary
        FlashMode.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val flashIcon = when (state.flashMode) {
        FlashMode.AUTO -> Icons.Outlined.FlashAuto
        FlashMode.ON -> Icons.Outlined.FlashOn
        FlashMode.OFF -> Icons.Outlined.FlashOff
    }
    val flashBorderAlpha = when (state.flashMode) {
        FlashMode.AUTO -> autoGlow
        FlashMode.ON -> onGlow
        FlashMode.OFF -> 0.6f
    }
    val flashCd = stringResource(R.string.cd_flash_toggle)
    val nightCd = stringResource(R.string.cd_night_mode)
    val settingsCd = stringResource(R.string.cd_quick_settings)
    val resCd = stringResource(R.string.cd_resolution)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Pill Cluster (collapses cleanly in Clean Viewfinder mode)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!state.isCleanViewfinder) {
                // Flash Toggle Pill
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f))
                        .border(
                            width = 1.dp,
                            color = if (state.flashMode == FlashMode.OFF) {
                                MaterialTheme.colorScheme.outlineVariant
                            } else {
                                flashColor.copy(alpha = flashBorderAlpha)
                            },
                            shape = CircleShape
                        )
                        .clickable(onClick = onFlashClick)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .semantics { contentDescription = flashCd }
                        .testTag("flash_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = flashIcon,
                            contentDescription = null,
                            tint = flashColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = state.flashMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = flashColor,
                            maxLines = 1
                        )
                    }
                }

                // Night Mode Pill
                HeaderCircleButton(
                    icon = if (state.isNightMode) Icons.Rounded.Bedtime else Icons.Outlined.Bedtime,
                    contentDescription = nightCd,
                    isActive = state.isNightMode,
                    onClick = onNightClick,
                    testTag = "night_mode_button"
                )

                // Quick Settings Pill
                HeaderCircleButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = settingsCd,
                    isActive = state.activePanel == ActivePanel.SETTINGS,
                    onClick = onSettingsClick,
                    testTag = "quick_settings_button"
                )
            } else {
                Spacer(modifier = Modifier.width(36.dp))
            }
        }

        // Centered Editorial Wordmark Shell
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    ambientColor = YarolisCyan.copy(alpha = 0.3f),
                    spotColor = YarolisRose.copy(alpha = 0.25f)
                )
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            YarolisCyan.copy(alpha = 0.14f),
                            Color.Transparent,
                            YarolisRose.copy(alpha = 0.14f)
                        )
                    )
                )
                .border(1.dp, YarolisCyan.copy(alpha = 0.28f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                        append(stringResource(R.string.brand_wordmark_prefix))
                    }
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.secondary,
                            fontStyle = FontStyle.Italic
                        )
                    ) {
                        append(stringResource(R.string.brand_wordmark_suffix))
                    }
                },
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 20.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right Pill Cluster: 4K Resolution + Clean Mode Toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!state.isCleanViewfinder) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onResolutionClick)
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                        .semantics { contentDescription = resCd }
                        .testTag("resolution_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                                .padding(horizontal = 2.5.dp, vertical = 0.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (!state.activeMode.isVideoLike && state.highResTarget != HighResTarget.NATIVE) {
                                    "SR"
                                } else "4K",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = state.resolutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            HeaderCircleButton(
                icon = if (state.isCleanViewfinder) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = stringResource(R.string.cd_clean_mode),
                isActive = state.isCleanViewfinder,
                onClick = onCleanModeClick,
                testTag = "clean_mode_button"
            )
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f)
    }
    val border = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val tint = if (isActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun StudioLightOverlay(
    effect: StudioLightEffect,
    angle: StudioLightAngle,
    intensity: Int,
    modifier: Modifier = Modifier
) {
    val alpha = (intensity / 100f).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    Canvas(modifier = modifier.fillMaxSize().alpha(alpha)) {
        val cx = size.width * angle.centerXFraction
        val cy = size.height * 0.38f
        val maxR = size.maxDimension * 0.65f
        when (effect) {
            StudioLightEffect.NATURAL -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFEBE0E3).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(cx, size.height * 0.40f),
                        radius = maxR * 0.85f
                    )
                )
            }
            StudioLightEffect.CONTOUR -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            YarolisRose.copy(alpha = 0.24f),
                            Color.Transparent,
                            YarolisCyan.copy(alpha = 0.20f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height * 0.65f)
                    )
                )
            }
            StudioLightEffect.HALO -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            YarolisRose.copy(alpha = 0.30f),
                            YarolisCyan.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, size.height * 0.35f),
                        radius = maxR
                    )
                )
            }
            StudioLightEffect.RING -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            YarolisCyan.copy(alpha = 0.18f),
                            YarolisRose.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = maxR * 0.90f
                    )
                )
            }
        }
    }
}

@Composable
fun DepthOfFieldOverlay(
    isActive: Boolean,
    target: DofTarget,
    aperture: String,
    blurLevel: Int,
    modifier: Modifier = Modifier
) {
    if (!isActive || blurLevel <= 0) return
    val factor = when (aperture) {
        "f/1.4" -> 1.0f
        "f/1.8" -> 0.82f
        "f/2.8" -> 0.58f
        else -> 0.36f
    }
    val strength = ((blurLevel / 100f) * factor * 0.52f).coerceIn(0f, 0.58f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val vignetteColor = Color(0xFF0B0E15)
        if (target == DofTarget.BACKGROUND) {
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.32f to Color.Transparent,
                        0.72f to vignetteColor.copy(alpha = strength * 0.65f),
                        1.0f to vignetteColor.copy(alpha = strength)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.maxDimension * 0.68f
                )
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.48f to Color.Transparent,
                        0.76f to vignetteColor.copy(alpha = strength * 0.68f),
                        1.0f to vignetteColor.copy(alpha = strength * 1.1f)
                    )
                )
            )
        }
    }
}

@Composable
fun RuleOfThirdsGrid(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val strokeColor = Color(0xFFE0E2EC).copy(alpha = 0.16f)
        val w = size.width
        val h = size.height
        for (i in 1..2) {
            val x = w * i / 3f
            drawLine(strokeColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
            val y = h * i / 3f
            drawLine(strokeColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
    }
}

@Composable
fun VirtualHorizonAndReticle(
    tiltDegrees: Float,
    focusPulseNonce: Long,
    focusBadgeText: String? = null,
    isManualFocus: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(focusPulseNonce) {
        if (focusPulseNonce > 0L) {
            scale.snapTo(1.12f)
            scale.animateTo(0.95f, tween(130, easing = FastOutSlowInEasing))
            scale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 420f))
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Split-center Virtual Horizon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(0.80f)
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .width(184.dp)
                    .graphicsLayer { rotationZ = tiltDegrees }
            ) {
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(1.5.dp)
                        .background(
                            if (tiltDegrees == 0f) YarolisSuccess.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            RoundedCornerShape(1.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(1.5.dp)
                        .background(
                            if (tiltDegrees == 0f) YarolisSuccess.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            RoundedCornerShape(1.dp)
                        )
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f))
            )
        }

        // Minimalist Eye-AF Corner Brackets
        val bracketColor = if (isManualFocus) {
            YarolisWarning.copy(alpha = 0.90f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
        }
        Box(
            modifier = Modifier
                .size(144.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val len = 14.dp.toPx()
                val stroke = 1.6.dp.toPx()
                val r = 4.dp.toPx()
                val w = size.width
                val h = size.height
                // Top-left
                drawPath(
                    Path().apply {
                        moveTo(0f, len)
                        lineTo(0f, r)
                        quadraticTo(0f, 0f, r, 0f)
                        lineTo(len, 0f)
                    },
                    bracketColor,
                    style = Stroke(stroke)
                )
                // Top-right
                drawPath(
                    Path().apply {
                        moveTo(w - len, 0f)
                        lineTo(w - r, 0f)
                        quadraticTo(w, 0f, w, r)
                        lineTo(w, len)
                    },
                    bracketColor,
                    style = Stroke(stroke)
                )
                // Bottom-left
                drawPath(
                    Path().apply {
                        moveTo(0f, h - len)
                        lineTo(0f, h - r)
                        quadraticTo(0f, h, r, h)
                        lineTo(len, h)
                    },
                    bracketColor,
                    style = Stroke(stroke)
                )
                // Bottom-right
                drawPath(
                    Path().apply {
                        moveTo(w - len, h)
                        lineTo(w - r, h)
                        quadraticTo(w, h, w, h - r)
                        lineTo(w, h - len)
                    },
                    bracketColor,
                    style = Stroke(stroke)
                )
            }
            if (!focusBadgeText.isNullOrEmpty()) {
                Text(
                    text = focusBadgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isManualFocus) YarolisWarning else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun ManualControlsQuickPill(
    isOpen: Boolean,
    isManualFocusActive: Boolean,
    isoValue: Int,
    shutterLabel: String,
    wbKelvin: Int,
    focusDistance: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when {
        isOpen -> MaterialTheme.colorScheme.onPrimary
        isManualFocusActive -> YarolisWarning
        else -> MaterialTheme.colorScheme.primary
    }
    val bg = if (isOpen) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f)
    }
    val border = when {
        isOpen -> MaterialTheme.colorScheme.primary
        isManualFocusActive -> YarolisWarning.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 8.dp)
            .semantics { contentDescription = "Abrir controles manuales ISO, obturador, blancos y enfoque" }
            .testTag("manual_controls_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "M",
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Text(
            text = "$isoValue",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
            color = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = shutterLabel.removeSuffix("s"),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
            color = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${wbKelvin / 1000}.${(wbKelvin % 1000) / 100}K",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
            color = if (isOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = focusDistance,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
            color = if (isOpen) MaterialTheme.colorScheme.onPrimary else if (isManualFocusActive) YarolisWarning else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun QuickToolsRail(
    state: CameraUiState,
    onRapidCapture: () -> Unit,
    onToggleBeauty: () -> Unit,
    onToggleStudioLight: () -> Unit,
    onToggleGoldenHour: () -> Unit,
    onToggleDof: () -> Unit,
    onToggleFilters: () -> Unit,
    onToggleEmoji: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.82f), CircleShape)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        RailIconButton(
            icon = Icons.Outlined.Bolt,
            contentDescription = stringResource(R.string.cd_rapid_capture),
            isHighlighted = false,
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
            iconTint = MaterialTheme.colorScheme.secondary,
            onClick = onRapidCapture,
            testTag = "rapid_capture_button"
        )
        RailIconButton(
            icon = Icons.Outlined.AutoAwesome,
            contentDescription = stringResource(R.string.cd_beauty_toggle),
            isHighlighted = state.activePanel == ActivePanel.BEAUTY,
            containerColor = if (state.isBeautyMasterEnabled && state.activePanel != ActivePanel.BEAUTY) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
            } else null,
            borderColor = if (state.isBeautyMasterEnabled && state.activePanel != ActivePanel.BEAUTY) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
            } else null,
            iconTint = if (state.isBeautyMasterEnabled && state.activePanel != ActivePanel.BEAUTY) {
                MaterialTheme.colorScheme.secondary
            } else null,
            onClick = onToggleBeauty,
            testTag = "beauty_toggle_button"
        )
        RailIconButton(
            icon = Icons.Outlined.Flare,
            contentDescription = stringResource(R.string.cd_studio_light_toggle),
            isHighlighted = state.activePanel == ActivePanel.STUDIO_LIGHT,
            onClick = onToggleStudioLight,
            testTag = "studio_light_toggle_button"
        )
        RailIconButton(
            icon = Icons.Outlined.WbTwilight,
            contentDescription = stringResource(R.string.cd_golden_hour),
            isHighlighted = false,
            containerColor = if (state.isGoldenHourEnabled) YarolisWarning.copy(alpha = 0.22f) else null,
            borderColor = if (state.isGoldenHourEnabled) YarolisWarning else null,
            iconTint = if (state.isGoldenHourEnabled) YarolisWarning else null,
            onClick = onToggleGoldenHour,
            testTag = "golden_hour_button"
        )
        RailIconButton(
            icon = Icons.Outlined.LensBlur,
            contentDescription = stringResource(R.string.cd_dof_toggle),
            isHighlighted = state.activePanel == ActivePanel.MODE_OPTIONS && state.activeMode != CameraMode.PRO,
            onClick = onToggleDof,
            testTag = "dof_toggle_button"
        )
        RailIconButton(
            icon = Icons.Outlined.FilterVintage,
            contentDescription = stringResource(R.string.cd_filter_toggle),
            isHighlighted = state.isEffectsStripVisible || state.activePanel == ActivePanel.FILTERS,
            onClick = onToggleFilters,
            testTag = "filter_toggle_button"
        )
        RailIconButton(
            icon = Icons.Outlined.Mood,
            contentDescription = stringResource(R.string.cd_emoji_toggle),
            isHighlighted = state.activePanel == ActivePanel.EMOJI,
            onClick = onToggleEmoji,
            testTag = "emoji_toggle_button"
        )
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    contentDescription: String,
    isHighlighted: Boolean,
    containerColor: Color? = null,
    borderColor: Color? = null,
    iconTint: Color? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = containerColor ?: if (isHighlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
    }
    val border = borderColor ?: if (isHighlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val tint = iconTint ?: if (isHighlighted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun StatusBannersStack(
    state: CameraUiState,
    onRequestCameraPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedVisibility(
            visible = state.isProcessingHighRes,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .testTag("high_res_processing_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Procesando ${state.highResTarget.label} con motores HD…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        AnimatedVisibility(
            visible = state.isRecordingVideo,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            val mins = state.recordingSeconds / 60
            val secs = state.recordingSeconds % 60
            val recText = String.format(java.util.Locale.US, "REC · %d:%02d", mins, secs)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF450A0A).copy(alpha = 0.92f))
                    .border(1.dp, Color(0xFFF87171), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .testTag("recording_timer_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FiberManualRecord,
                    contentDescription = null,
                    tint = Color(0xFFF87171),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = recText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        AnimatedVisibility(
            visible = !state.hasCameraPermission && !state.isCleanViewfinder,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.82f),
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.48f), CircleShape)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onRequestCameraPermission)
                    .semantics { contentDescription = "Activar cámara en vivo" }
                    .testTag("enable_camera_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_enable_camera),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.isNightMode,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.label_night_banner).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.95f),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.62f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = state.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        AnimatedVisibility(
            visible = state.isHistogramEnabled,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier.align(Alignment.Start)
        ) {
            HistogramOverlayCard(state = state)
        }
    }
}

@Composable
private fun HistogramOverlayCard(state: CameraUiState) {
    val isoVal = state.proIsoSlider.coerceAtLeast(50)
    val isoShift = (ln(isoVal / 100.0) / ln(2.0)).toFloat() * 0.35f
    val shutterShift = (state.proShutterIndex - 4) * 0.22f
    val nightShift = if (state.isNightMode) 0.4f else 0f
    val ev = (isoShift + shutterShift + nightShift - 0.1f).coerceIn(-2.0f, 2.0f)
    val evText = "${if (ev >= 0f) "+" else ""}${String.format(java.util.Locale.US, "%.1f", ev)} EV"

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.width(114.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_histogram).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = evText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Canvas(
            modifier = Modifier
                .size(width = 114.dp, height = 36.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            val w = size.width
            val h = size.height
            val gridColor = Color(0xFF849396).copy(alpha = 0.24f)
            listOf(0.25f, 0.5f, 0.75f).forEach { p ->
                val x = w * p
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
            }
            val centerShift = ev * 12f * (w / 112f)
            val fillPath = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w) {
                    val nx = x - centerShift
                    val s = exp(-((nx - w * 0.28f) / (18f * w / 112f)).pow(2)) * 0.78f
                    val m = exp(-((nx - w * 0.54f) / (22f * w / 112f)).pow(2)) * 0.92f
                    val hi = exp(-((nx - w * 0.80f) / (14f * w / 112f)).pow(2)) * 0.48f
                    val v = (s + m + hi).coerceAtMost(0.95f)
                    lineTo(x, h - v * (h - 4.dp.toPx()))
                    x += 2.dp.toPx()
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        YarolisCyan.copy(alpha = 0.26f),
                        Color(0xFFE0E2EC).copy(alpha = 0.30f),
                        YarolisRose.copy(alpha = 0.34f)
                    )
                )
            )
            drawPath(
                path = fillPath,
                color = YarolisCyan,
                style = Stroke(width = 1.25.dp.toPx())
            )
        }
    }
}

@Composable
fun EmojiStickerStage(
    stickers: List<String>,
    onRemoveAt: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (stickers.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stickers.forEachIndexed { idx, emoji ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onRemoveAt(idx) }
                    )
                    .semantics { contentDescription = "Quitar sticker $emoji" },
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun AspectRatioFrameOverlay(
    mode: AspectRatioMode,
    modifier: Modifier = Modifier
) {
    val targetRatio = mode.ratio ?: return
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val currentRatio = w / h
        val matte = Color(0xFF06080D).copy(alpha = 0.78f)
        if (targetRatio > currentRatio) {
            val frameH = w / targetRatio
            val barH = ((h - frameH) / 2f).coerceAtLeast(0f)
            drawRect(matte, Offset.Zero, Size(w, barH))
            drawRect(matte, Offset(0f, h - barH), Size(w, barH))
        } else {
            val frameW = h * targetRatio
            val barW = ((w - frameW) / 2f).coerceAtLeast(0f)
            drawRect(matte, Offset.Zero, Size(barW, h))
            drawRect(matte, Offset(w - barW, 0f), Size(barW, h))
        }
    }
}

@Composable
fun CountdownTimerOverlay(
    secondsRemaining: Int,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (secondsRemaining <= 0) return
    val scale = remember { Animatable(1.3f) }
    LaunchedEffect(secondsRemaining) {
        scale.snapTo(1.3f)
        scale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 360f))
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel
            )
            .testTag("countdown_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = secondsRemaining.toString(),
                fontFamily = InstrumentSerifFontFamily,
                fontSize = 112.sp,
                color = YarolisCyan,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
            )
            Text(
                text = "Toca para cancelar",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Draggable Picture-in-Picture companion viewfinder card shown in DUAL_PIP mode.
 * Displays the alternate camera perspective (Frontal <-> Lateral) with 1-tap swap.
 */
@Composable
fun DualPipCompanionCard(
    state: CameraUiState,
    onSwapCamera: () -> Unit,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val companionLabel = if (state.isFrontCamera) "Lateral" else "Frontal"
    Box(
        modifier = modifier
            .size(width = 104.dp, height = 144.dp)
            .shadow(14.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(listOf(YarolisCyan, YarolisRose)),
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDelta(dragAmount.x, dragAmount.y)
                }
            }
            .clickable(onClick = onSwapCamera)
            .semantics { contentDescription = "Vista secundaria $companionLabel · Toca para intercambiar" }
            .testTag("dual_pip_companion_card")
    ) {
        if (state.effectsPreviewBitmap != null) {
            Image(
                bitmap = state.effectsPreviewBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (!state.isFrontCamera) -1f else 1f
                    }
            )
        } else {
            Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.img_viewfinder_portrait),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (!state.isFrontCamera) -1f else 1f
                    }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$companionLabel · ⇄",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}
