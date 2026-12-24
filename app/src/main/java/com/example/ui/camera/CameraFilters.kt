package com.example.ui.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds an Android ColorMatrix matching the combined active camera filters,
 * beauty tone, scene mood, golden hour, white balance, and pro effects.
 */
fun buildCombinedColorMatrix(
    state: CameraUiState,
    extraErasePolish: Boolean = false
): ColorMatrix {
    val result = ColorMatrix()

    fun concatSaturation(sat: Float) {
        if (sat == 1f) return
        val m = ColorMatrix()
        m.setSaturation(sat)
        result.postConcat(m)
    }

    fun concatContrastAndBrightness(contrast: Float, brightness: Float) {
        if (contrast == 1f && brightness == 1f) return
        val t = (1f - contrast) * 127.5f + (brightness - 1f) * 255f * 0.65f
        val m = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(m)
    }

    fun concatSepia(amount: Float) {
        if (amount <= 0f) return
        val inv = 1f - amount
        val m = ColorMatrix(
            floatArrayOf(
                inv + 0.393f * amount, 0.769f * amount, 0.189f * amount, 0f, 0f,
                0.349f * amount, inv + 0.686f * amount, 0.168f * amount, 0f, 0f,
                0.272f * amount, 0.534f * amount, inv + 0.131f * amount, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(m)
    }

    fun concatTintShift(warm: Float = 0f, cool: Float = 0f, green: Float = 0f, magenta: Float = 0f) {
        if (warm == 0f && cool == 0f && green == 0f && magenta == 0f) return
        val r = 1f + warm * 0.18f - cool * 0.10f + magenta * 0.22f
        val g = 1f + warm * 0.04f + green * 0.20f - magenta * 0.10f
        val b = 1f - warm * 0.14f + cool * 0.22f + magenta * 0.24f
        val m = ColorMatrix(
            floatArrayOf(
                r, 0f, 0f, 0f, 0f,
                0f, g, 0f, 0f, 0f,
                0f, 0f, b, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(m)
    }

    // 1. Primary Filter
    val f = state.filterPreset
    concatSepia(f.sepia)
    concatSaturation(f.saturation)
    concatContrastAndBrightness(f.contrast, f.brightness)
    concatTintShift(warm = f.warmShift, cool = f.coolShift)

    // 2. Art Style
    val a = state.artStyle
    if (a != ArtStyle.NONE) {
        concatSepia(a.sepia)
        concatSaturation(a.saturation)
        concatContrastAndBrightness(a.contrast, a.brightness)
        concatTintShift(magenta = a.magentaPop)
    }

    // 3. Landscape Scene
    val l = state.landscapeScene
    if (l != LandscapeScene.AUTO) {
        concatSepia(l.sepia)
        concatSaturation(l.saturation)
        concatContrastAndBrightness(l.contrast, l.brightness)
        concatTintShift(cool = l.coolShift, green = l.greenBoost)
    }

    // 4. Full Beauty Mode Suite (all 6 subsystems when master beauty is enabled)
    if (state.isBeautyMasterEnabled) {
        val smoothFrac = state.skinSmooth / 100f
        val lightFrac = state.selfieLight / 100f
        val glowFrac = state.skinGlow / 100f
        val clarityFrac = state.eyeClarity / 100f
        val contourFrac = state.faceContour / 100f
        val blushFrac = state.naturalBlush / 100f

        if (smoothFrac > 0f || lightFrac > 0f || glowFrac > 0f || clarityFrac > 0f || contourFrac > 0f || blushFrac > 0f) {
            // Soft smoothing balanced against eye/feature clarity & subtle contour definition
            val contrast = (1f - smoothFrac * 0.055f + clarityFrac * 0.045f + contourFrac * 0.035f).coerceIn(0.92f, 1.12f)
            val brightness = (1f + lightFrac * 0.085f + glowFrac * 0.045f).coerceIn(1f, 1.15f)
            val saturation = (1f + lightFrac * 0.05f + clarityFrac * 0.04f + blushFrac * 0.08f).coerceIn(1f, 1.22f)
            concatSaturation(saturation)
            concatContrastAndBrightness(contrast, brightness)

            // Soft luminous glow + healthy natural blush warmth
            if (glowFrac > 0f || blushFrac > 0f) {
                concatTintShift(
                    warm = glowFrac * 0.14f + blushFrac * 0.18f,
                    magenta = blushFrac * 0.10f
                )
            }
        }
    }

    // 5. Golden Hour preset
    if (state.isGoldenHourEnabled) {
        concatSepia(0.24f)
        concatSaturation(1.22f)
        concatContrastAndBrightness(0.96f, 1.05f)
        concatTintShift(warm = 0.12f)
    }

    // 6. Scene Mode tone
    when (state.sceneMode) {
        SceneMode.PORTRAIT -> Unit
        SceneMode.NIGHT_GLAM -> concatContrastAndBrightness(1.12f, 0.95f)
        SceneMode.GOLDEN_HOUR -> {
            concatSepia(0.16f)
            concatSaturation(1.15f)
        }
        SceneMode.STUDIO -> concatContrastAndBrightness(1.10f, 1.03f)
    }

    // 7. Pro White Balance (Kelvin slider + presets), Exposure (ISO/Shutter), & Effect
    val wb = state.proWhiteBalance
    val kelvinDelta = ((state.proWbKelvin - 5500f) / 3000f).coerceIn(-1f, 1f)
    if (kelvinDelta != 0f || wb != ProWhiteBalance.AUTO) {
        if (wb != ProWhiteBalance.AUTO) {
            concatSaturation(wb.saturation)
            concatContrastAndBrightness(1f, wb.brightness)
        }
        if (kelvinDelta > 0f) {
            concatTintShift(warm = kelvinDelta * 0.85f)
        } else if (kelvinDelta < 0f) {
            concatTintShift(cool = (-kelvinDelta) * 0.85f)
        }
    }

    // Subtle real-time exposure brightness response from ISO & shutter sliders
    val isoEv = (kotlin.math.ln(state.proIsoSlider.coerceAtLeast(50) / 100.0) / kotlin.math.ln(2.0)).toFloat() * 0.04f
    val shutterEv = ((state.proShutterIndex - 4) * 0.018f)
    val exposureBrightness = (1f + isoEv + shutterEv).coerceIn(0.84f, 1.24f)
    if (kotlin.math.abs(exposureBrightness - 1f) > 0.005f) {
        concatContrastAndBrightness(1f, exposureBrightness)
    }

    val fx = state.proEffect
    if (fx != ProEffect.STANDARD) {
        concatSepia(fx.sepia)
        concatSaturation(fx.saturation)
        concatContrastAndBrightness(fx.contrast, 1f)
    }

    // 8. Smart Erase Preview Polish (no forced color tint on pure captures)
    if (extraErasePolish) {
        concatContrastAndBrightness(1.04f, 1.02f)
    }

    return result
}

fun buildUnifiedEffectColorFilter(effect: UnifiedEffect): ColorFilter? {
    if (effect == UnifiedEffect.ORIGINAL) return null
    val state = when (effect) {
        UnifiedEffect.ORIGINAL -> CameraUiState()
        UnifiedEffect.ROSE_SEDA -> CameraUiState(filterPreset = FilterPreset.ROSE_SEDA)
        UnifiedEffect.CHAMPAGNE -> CameraUiState(filterPreset = FilterPreset.CHAMPAGNE)
        UnifiedEffect.NOIR -> CameraUiState(filterPreset = FilterPreset.NOIR)
        UnifiedEffect.TERCIOPELO -> CameraUiState(filterPreset = FilterPreset.TERCIOPELO)
        UnifiedEffect.ENSUENO -> CameraUiState(filterPreset = FilterPreset.ENSUENO)
        UnifiedEffect.PAISAJE -> CameraUiState(filterPreset = FilterPreset.PAISAJE)
        UnifiedEffect.GOLDEN_HOUR -> CameraUiState(isGoldenHourEnabled = true)
        UnifiedEffect.PRO_VIVID -> CameraUiState(proEffect = ProEffect.VIVID)
        UnifiedEffect.PRO_CINEMA -> CameraUiState(proEffect = ProEffect.CINEMA)
        UnifiedEffect.PRO_MONO -> CameraUiState(proEffect = ProEffect.MONO)
        UnifiedEffect.WATERCOLOR -> CameraUiState(artStyle = ArtStyle.WATERCOLOR)
        UnifiedEffect.OIL -> CameraUiState(artStyle = ArtStyle.OIL)
        UnifiedEffect.SKETCH -> CameraUiState(artStyle = ArtStyle.SKETCH)
        UnifiedEffect.NEON_POP -> CameraUiState(artStyle = ArtStyle.NEON_POP)
        UnifiedEffect.VEGETATION -> CameraUiState(landscapeScene = LandscapeScene.VEGETATION)
        UnifiedEffect.MOUNTAIN -> CameraUiState(landscapeScene = LandscapeScene.MOUNTAIN)
        UnifiedEffect.BEACH -> CameraUiState(landscapeScene = LandscapeScene.BEACH)
    }
    return buildCombinedColorMatrix(state).toComposeColorFilter()
}

fun buildPreviewColorMatrix(filterPreset: FilterPreset): ColorFilter {
    val result = ColorMatrix()
    if (filterPreset.sepia > 0f) {
        val amount = filterPreset.sepia
        val inv = 1f - amount
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    inv + 0.393f * amount, 0.769f * amount, 0.189f * amount, 0f, 0f,
                    0.349f * amount, inv + 0.686f * amount, 0.168f * amount, 0f, 0f,
                    0.272f * amount, 0.534f * amount, inv + 0.131f * amount, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    if (filterPreset.saturation != 1f) {
        val sat = ColorMatrix()
        sat.setSaturation(filterPreset.saturation)
        result.postConcat(sat)
    }
    if (filterPreset.contrast != 1f || filterPreset.brightness != 1f) {
        val c = filterPreset.contrast
        val t = (1f - c) * 127.5f + (filterPreset.brightness - 1f) * 255f * 0.65f
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    return ColorFilter.colorMatrix(ComposeColorMatrix(result.array))
}

fun ColorMatrix.toComposeColorFilter(): ColorFilter {
    return ColorFilter.colorMatrix(ComposeColorMatrix(this.array))
}

/**
 * Color enhancement matrix applied strictly after capture (in Preview Modal & saved file).
 * Keeps preview and exported JPEG 100% identical.
 */
fun buildPostEnhanceColorMatrix(
    enhancements: PostCaptureEnhancements,
    extraErasePolish: Boolean = false
): ColorMatrix {
    val result = ColorMatrix()

    // 1. Vibrance / Saturation boost (0..100 -> 1.0..1.72)
    val vibFrac = (enhancements.vibrance / 100f).coerceIn(0f, 1f)
    if (vibFrac > 0f) {
        val sat = ColorMatrix().apply { setSaturation(1f + vibFrac * 0.72f) }
        result.postConcat(sat)
    }

    // 2. Contrast + Clarity micro-contrast + Brightness
    val contrastBoost = (enhancements.contrast / 100f).coerceIn(0f, 1f) * 0.36f +
        (enhancements.clarity / 100f).coerceIn(0f, 1f) * 0.14f +
        if (extraErasePolish) 0.04f else 0f
    val c = 1f + contrastBoost
    val brightnessOffset = (enhancements.brightness / 40f).coerceIn(-1f, 1f) * 32f +
        if (extraErasePolish) 5f else 0f
    if (c != 1f || brightnessOffset != 0f) {
        val t = (1f - c) * 127.5f + brightnessOffset
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    // 3. Warmth / Cool balance (-50..+50)
    val warmFrac = (enhancements.warmth / 50f).coerceIn(-1f, 1f)
    if (warmFrac != 0f) {
        val r = (1f + warmFrac * 0.14f).coerceIn(0.84f, 1.18f)
        val g = (1f + warmFrac * 0.03f).coerceIn(0.94f, 1.06f)
        val b = (1f - warmFrac * 0.14f).coerceIn(0.82f, 1.18f)
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    r, 0f, 0f, 0f, 0f,
                    0f, g, 0f, 0f, 0f,
                    0f, 0f, b, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    return result
}

fun renderFilteredBitmap(
    source: Bitmap,
    colorMatrix: ColorMatrix,
    mirrorHorizontal: Boolean
): Bitmap {
    val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(colorMatrix)
    }
    val matrix = Matrix()
    if (mirrorHorizontal) {
        matrix.postScale(-1f, 1f, source.width / 2f, source.height / 2f)
    }
    canvas.drawBitmap(source, matrix, paint)
    return output
}

suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    displayName: String = "YarolisCam_${System.currentTimeMillis()}.jpg"
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/YarolisCamPro")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return@withContext false
        resolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
        } ?: return@withContext false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        }
        true
    }.getOrDefault(false)
}
