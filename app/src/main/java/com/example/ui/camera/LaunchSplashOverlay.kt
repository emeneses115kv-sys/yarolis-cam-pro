package com.example.ui.camera

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.YarolisChampagne
import com.example.ui.theme.YarolisCyan
import com.example.ui.theme.YarolisRose
import com.example.ui.theme.YarolisSurfaceLowest
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fast, flagship camera-aperture launch intro overlay (~2.15s total).
 *
 * Sequence:
 * 1. Camera aperture logo snaps in with rotating optical focus ticks & corner AF brackets.
 * 2. "Yaroli Cam Pro" fades in delicately beneath the logo with an animated multi-color metallic
 *    shimmer (chrome silver, electric cyan, champagne gold, and rose magenta) + anamorphic flare.
 * 3. Precision 6-blade iris rings & subtle shutter flash open cleanly right into the live viewfinder.
 */
@Composable
fun LaunchSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoRotation = remember { Animatable(-24f) }
    val focusRingRotation = remember { Animatable(0f) }
    val bracketsAlpha = remember { Animatable(0f) }

    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(22f) }
    val metallicShimmer = remember { Animatable(-0.5f) }
    val flareProgress = remember { Animatable(0f) }

    val subtitleAlpha = remember { Animatable(0f) }
    val shutterFlash = remember { Animatable(0f) }
    val exitZoom = remember { Animatable(1f) }
    val containerAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            // Phase 1: Camera aperture logo snaps into focus (0ms - 520ms)
            launch {
                logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            }
            launch {
                logoScale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            }
            launch {
                logoRotation.animateTo(0f, tween(560, easing = FastOutSlowInEasing))
            }
            launch {
                focusRingRotation.animateTo(140f, tween(1950, easing = LinearEasing))
            }
            launch {
                delay(180L)
                bracketsAlpha.animateTo(0.85f, tween(280, easing = FastOutSlowInEasing))
            }

            // Phase 2: "Yaroli Cam Pro" fades in softly with metallic multi-color sheen (340ms - 1500ms)
            launch {
                delay(340L)
                titleAlpha.animateTo(0.95f, tween(460, easing = FastOutSlowInEasing))
            }
            launch {
                delay(340L)
                titleOffsetY.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
            }
            launch {
                delay(420L)
                metallicShimmer.animateTo(1.55f, tween(980, easing = FastOutSlowInEasing))
            }
            launch {
                delay(480L)
                flareProgress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
            }
            launch {
                delay(620L)
                subtitleAlpha.animateTo(0.76f, tween(340, easing = FastOutSlowInEasing))
            }
        }

        // Brief crystal-clear pause so the metallic brand mark is unmistakably appreciated
        delay(180L)

        // Phase 3: Optical shutter snap + smooth iris reveal directly into live viewfinder
        coroutineScope {
            launch {
                shutterFlash.animateTo(0.24f, tween(75, easing = FastOutSlowInEasing))
                shutterFlash.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
            }
            launch {
                exitZoom.animateTo(1.16f, tween(380, easing = FastOutSlowInEasing))
            }
            launch {
                delay(40L)
                containerAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
            }
        }
        onFinished()
    }

    val metallicColors = remember {
        listOf(
            Color(0xFF9EAAB8), // Brushed gunmetal
            Color(0xFFF3F8FF), // Chrome highlight
            YarolisCyan,       // Optical electric cyan
            Color(0xFFFFFFFF), // Specular flash
            YarolisChampagne,  // Champagne gold
            YarolisRose,       // Luxury rose magenta
            Color(0xFF9EAAB8)  // Brushed gunmetal
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = containerAlpha.value
                scaleX = exitZoom.value
                scaleY = exitZoom.value
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF131926),
                        YarolisSurfaceLowest,
                        Color(0xFF05070B)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("launch_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient camera viewfinder reticle & optical iris rings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = bracketsAlpha.value }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f - 46.dp.toPx()

            // Soft cyan/rose ambient glow behind aperture logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        YarolisCyan.copy(alpha = 0.14f),
                        YarolisRose.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = 190.dp.toPx()
                ),
                radius = 190.dp.toPx(),
                center = Offset(cx, cy)
            )

            // Rotating precision optical lens tick ring
            val ringRadius = 92.dp.toPx()
            rotate(degrees = focusRingRotation.value, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            YarolisCyan.copy(alpha = 0.72f),
                            YarolisChampagne.copy(alpha = 0.45f),
                            YarolisRose.copy(alpha = 0.72f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(cx - ringRadius, cy - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )

                val tickCount = 24
                for (i in 0 until tickCount) {
                    val angleRad = Math.toRadians(i * (360.0 / tickCount))
                    val innerR = if (i % 3 == 0) 97.dp.toPx() else 100.dp.toPx()
                    val outerR = 104.dp.toPx()
                    val start = Offset(
                        cx + (innerR * cos(angleRad)).toFloat(),
                        cy + (innerR * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        cx + (outerR * cos(angleRad)).toFloat(),
                        cy + (outerR * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = if (i % 6 == 0) YarolisCyan.copy(alpha = 0.65f)
                        else Color.White.copy(alpha = 0.22f),
                        start = start,
                        end = end,
                        strokeWidth = if (i % 6 == 0) 1.6.dp.toPx() else 0.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Camera autofocus corner brackets framing the launch stage
            val padX = 34.dp.toPx()
            val padY = 64.dp.toPx()
            val arm = 22.dp.toPx()
            val bracketStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            val bracketColor = Color(0xFFD8E5F2).copy(alpha = 0.42f)

            val corners = listOf(
                Path().apply {
                    moveTo(padX, padY + arm)
                    lineTo(padX, padY)
                    lineTo(padX + arm, padY)
                },
                Path().apply {
                    moveTo(w - padX - arm, padY)
                    lineTo(w - padX, padY)
                    lineTo(w - padX, padY + arm)
                },
                Path().apply {
                    moveTo(padX, h - padY - arm)
                    lineTo(padX, h - padY)
                    lineTo(padX + arm, h - padY)
                },
                Path().apply {
                    moveTo(w - padX - arm, h - padY)
                    lineTo(w - padX, h - padY)
                    lineTo(w - padX, h - padY - arm)
                }
            )
            corners.forEach { path ->
                drawPath(path = path, color = bracketColor, style = bracketStroke)
            }

            // Sweeping horizontal anamorphic optical flare streak across logo bottom
            val flare = flareProgress.value
            if (flare > 0.01f && flare < 0.99f) {
                val flareAlpha = sin(flare * Math.PI).toFloat() * 0.65f
                val flareCenterX = w * (0.15f + 0.70f * flare)
                val flareY = cy + 84.dp.toPx()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            YarolisCyan.copy(alpha = flareAlpha),
                            Color.White.copy(alpha = flareAlpha * 0.95f),
                            YarolisRose.copy(alpha = flareAlpha),
                            Color.Transparent
                        ),
                        startX = flareCenterX - 110.dp.toPx(),
                        endX = flareCenterX + 110.dp.toPx()
                    ),
                    start = Offset(flareCenterX - 110.dp.toPx(), flareY),
                    end = Offset(flareCenterX + 110.dp.toPx(), flareY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Center Brand Stack: Aperture Logo -> Metallic Shimmer "Yaroli Cam Pro" -> Pro Optics Tag
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        rotationZ = logoRotation.value
                    }
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_app_icon_fg),
                    contentDescription = "Logotipo Yaroli Cam Pro",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Animated Multi-Color Metallic Gradient Wordmark
            val shimmerShift = metallicShimmer.value
            val metallicBrush = Brush.linearGradient(
                colors = metallicColors,
                start = Offset(x = -240f + shimmerShift * 780f, y = 0f),
                end = Offset(x = 240f + shimmerShift * 780f, y = 90f)
            )

            Text(
                text = "Yaroli Cam Pro",
                style = TextStyle(
                    brush = metallicBrush,
                    fontFamily = InstrumentSerifFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    fontSize = 36.sp,
                    letterSpacing = 1.1.sp,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = titleOffsetY.value
                    }
                    .testTag("launch_splash_title")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "4K · 8K · 50MP+ PRO OPTICS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 2.6.sp,
                    color = Color(0xFFD0DFEC)
                ),
                modifier = Modifier.graphicsLayer { alpha = subtitleAlpha.value }
            )

            Spacer(modifier = Modifier.height(48.dp))
        }

        // Optical Shutter Release Flash leading straight into the live camera viewfinder
        if (shutterFlash.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = shutterFlash.value),
                                YarolisCyan.copy(alpha = shutterFlash.value * 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}
