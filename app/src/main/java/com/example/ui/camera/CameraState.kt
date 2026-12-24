package com.example.ui.camera

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset

enum class FlashMode(val label: String, val toast: String) {
    AUTO("Auto", "Flash: Auto"),
    ON("Sí", "Flash: Activado"),
    OFF("No", "Flash: Desactivado")
}

enum class FocusMode(val label: String, val statusLabel: String, val shortLabel: String) {
    EYE_AF("Ojos AF", "AF-C · Ojos", "AF-C"),
    AUTO("Auto", "AF-S · Auto", "AF-S"),
    MACRO("Macro", "AF · Macro", "Macro"),
    MANUAL("Manual", "MF · 0,45m", "MF")
}

enum class SceneMode(val label: String, val fullName: String) {
    PORTRAIT("Retrato", "Retrato"),
    NIGHT_GLAM("Noche", "Noche Glam"),
    GOLDEN_HOUR("Dorado", "Hora Dorada"),
    STUDIO("Estudio", "Estudio")
}

enum class ActivePanel {
    NONE,
    SETTINGS,
    FOCUS_SCENE,
    FILTERS,
    EMOJI,
    STUDIO_LIGHT,
    BEAUTY,
    MODE_OPTIONS,
    MANUAL_CONTROLS,
    MORE_MODES
}

enum class AspectRatioMode(val label: String, val ratio: Float?) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f),
    FULL("Full", null)
}

enum class TimerMode(val label: String, val seconds: Int) {
    OFF("No", 0),
    SEC_3("3s", 3),
    SEC_10("10s", 10)
}

enum class DynamicViewMode(val label: String, val shortLabel: String) {
    FULL("Completa", "Full"),
    PORTRAIT_3_4("Retrato 3:4", "3:4"),
    CINEMA_16_9("Cine 16:9", "16:9"),
    SQUARE_1_1("Cuadrada 1:1", "1:1"),
    DUAL_PIP("Doble Vista", "Doble"),
    STUDIO_GRID("Estudio Pro", "Estudio"),
    CLEAN("Limpia", "Limpia")
}

enum class MediaType { PHOTO, VIDEO }

enum class GalleryFilterTab(val label: String) {
    ALL("Todos"),
    PHOTOS("Fotos"),
    VIDEOS("Videos")
}

enum class CameraLensChoice(val label: String, val shortLabel: String) {
    BACK("Trasera", "Trasera"),
    SIDE_AUX("Lateral", "Lateral"),
    FRONT("Frontal", "Frontal")
}

enum class HighResTarget(val label: String, val badge: String, val targetMp: Int) {
    NATIVE("Nativo", "MAX", 0),
    MP_50("50+ MP", "50MP", 52),
    MP_64("64 MP", "64MP", 64),
    MP_108("108 MP", "108MP", 108)
}

enum class UltraDefinitionMode(val label: String, val badge: String, val targetLongEdgePx: Int, val sharpenBoost: Float) {
    NATIVE("Original", "STD", 0, 0f),
    UHD_4K("4K UHD", "4K", 3840, 0.22f),
    ULTRA_6K("6K Ultra", "6K", 5120, 0.30f),
    ULTRA_8K("8K Ultra", "8K", 7680, 0.38f)
}

enum class PostColorPreset(
    val label: String,
    val vibrance: Int,
    val contrast: Int,
    val clarity: Int,
    val warmth: Int,
    val brightness: Int
) {
    ORIGINAL("Original", 0, 0, 0, 0, 0),
    VIVID("Vívido", 58, 22, 24, 6, 4),
    HDR_COLOR("HDR Color", 48, 36, 42, 4, 8),
    CINE_4K("Cine 4K", 28, 32, 30, 14, -2),
    ULTRA_CRISP("Ultra Nítido", 34, 28, 72, 0, 4)
}

@Immutable
data class PostCaptureEnhancements(
    val preset: PostColorPreset = PostColorPreset.ORIGINAL,
    val vibrance: Int = 0,       // 0..100
    val contrast: Int = 0,       // 0..100
    val clarity: Int = 0,        // 0..100 (edge/micro-detail sharpen on save + contrast boost)
    val warmth: Int = 0,         // -50..+50
    val brightness: Int = 0,     // -40..+40
    val ultraDefMode: UltraDefinitionMode = UltraDefinitionMode.NATIVE
) {
    val hasChanges: Boolean
        get() = vibrance != 0 || contrast != 0 || clarity != 0 || warmth != 0 ||
            brightness != 0 || ultraDefMode != UltraDefinitionMode.NATIVE
}

@Immutable
data class AvailableLensInfo(
    val id: String,
    val choice: CameraLensChoice,
    val label: String,
    val megapixelsLabel: String,
    val maxWidth: Int = 0,
    val maxHeight: Int = 0,
    val isExternal: Boolean = false,
    val isUltraHighResNative: Boolean = false
)

@Immutable
data class Camera2ManualSupport(
    val isManualSupported: Boolean = false,
    val hardwareLevelLabel: String = "Preview",
    val isoMin: Int = 50,
    val isoMax: Int = 3200,
    val minFocusDistance: Float = 0f,
    val activeEnginesCount: Int = 0,
    val maxPhotoResolutionLabel: String = "",
    val activeEngineLabels: String = "",
    val supportsUltraHighResSensor: Boolean = false
)

@Immutable
data class GalleryItem(
    val id: Long,
    val uri: Uri? = null,
    val bitmap: Bitmap? = null,
    val displayName: String,
    val mediaType: MediaType = MediaType.PHOTO,
    val dateAddedSeconds: Long = System.currentTimeMillis() / 1000L,
    val durationMs: Long = 0L,
    val metaSummary: String = ""
)

@Immutable
data class EditorAdjustments(
    val filterPreset: FilterPreset = FilterPreset.ORIGINAL,
    val brightness: Float = 0f,     // -0.4f..+0.4f
    val contrast: Float = 1f,       // 0.6f..1.6f
    val saturation: Float = 1f,     // 0f..2f
    val warmth: Float = 0f,         // -1f..+1f
    val vignette: Float = 0f,       // 0f..0.75f
    val rotationDegrees: Float = 0f,
    val isMirrored: Boolean = false,
    val appliedEraseTarget: AiEraseTarget? = null
)

enum class CameraMode(
    val id: String,
    val shortLabel: String,
    val isCore: Boolean = false,
    val isVideoLike: Boolean = false,
    val specialLabel: String? = null,
    val specialOptions: List<String> = emptyList()
) {
    SELFIE("SELFIE", "Selfie", isCore = true),
    PHOTO_4K("FOTO 4K", "Foto 4K", isCore = true),
    VIDEO_4K("VIDEO 4K", "Video 4K", isCore = true, isVideoLike = true),
    PRO("PROFESIONAL", "Profesional", isCore = true),
    PORTRAIT("RETRATO", "Retrato"),
    MULTIVIDEO(
        "MULTIVIDEO", "Multivideo", isVideoLike = true,
        specialLabel = "Diseño", specialOptions = listOf("Doble Vista", "PiP", "Dividida")
    ),
    SLOW_MO(
        "CÁMARA LENTA", "Cám. Lenta", isVideoLike = true,
        specialLabel = "Velocidad", specialOptions = listOf("120 FPS", "240 FPS", "960 FPS")
    ),
    PANORAMA(
        "PANORÁMICA", "Panorámica",
        specialLabel = "Ángulo", specialOptions = listOf("180°", "360°", "Vertical")
    ),
    TIMELAPSE(
        "TIME-LAPSE", "Time-lapse", isVideoLike = true,
        specialLabel = "Intervalo", specialOptions = listOf("5×", "15×", "30×", "60×")
    ),
    STICKERS("STICKERS", "Stickers"),
    SUPER_MACRO(
        "SUPER MACRO", "Super Macro",
        specialLabel = "Distancia", specialOptions = listOf("0.03m AF", "0.05m", "Fijo")
    ),
    HI_RES(
        "ALTA RESOLUCIÓN", "Alta Res",
        specialLabel = "Sensor", specialOptions = listOf("108 MP", "50 MP", "RAW+JPG")
    ),
    STORY(
        "HISTORIA", "Historia", isVideoLike = true,
        specialLabel = "Duración", specialOptions = listOf("15s", "30s", "60s")
    ),
    DOC_SCAN(
        "ESCÁNER DOCS", "Escáner Docs",
        specialLabel = "Mejora", specialOptions = listOf("Auto Borde", "B&N Nítido", "Color HD")
    );

    companion object {
        val coreModes = entries.filter { it.isCore }
        val drawerModes = entries.filter { !it.isCore }
    }
}

enum class FilterPreset(
    val displayName: String,
    val shortLabel: String,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val brightness: Float = 1f,
    val sepia: Float = 0f,
    val warmShift: Float = 0f,
    val coolShift: Float = 0f
) {
    ORIGINAL("Original", "Natural"),
    ROSE_SEDA("Rosé Seda", "Rosé", saturation = 1.22f, contrast = 1.02f, brightness = 1.04f, sepia = 0.16f, warmShift = 0.08f),
    CHAMPAGNE("Champán", "Oro", saturation = 1.05f, contrast = 1.06f, brightness = 1.05f, sepia = 0.28f, warmShift = 0.12f),
    NOIR("Noir", "Noir", saturation = 0f, contrast = 1.18f, brightness = 0.96f),
    TERCIOPELO("Terciopelo", "Velo", saturation = 1.25f, contrast = 1.15f, brightness = 0.95f),
    ENSUENO("Ensueño", "Sueño", saturation = 1.12f, contrast = 0.92f, brightness = 1.08f, warmShift = 0.05f),
    PAISAJE("Paisaje", "Paisaje", saturation = 1.48f, contrast = 1.08f, brightness = 1.03f, coolShift = 0.06f)
}

enum class ArtStyle(
    val label: String,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val brightness: Float = 1f,
    val sepia: Float = 0f,
    val magentaPop: Float = 0f
) {
    NONE("Ninguno"),
    WATERCOLOR("Acuarela", saturation = 1.45f, contrast = 0.90f, brightness = 1.07f),
    OIL("Óleo", saturation = 1.38f, contrast = 1.26f, sepia = 0.12f),
    SKETCH("Boceto", saturation = 0f, contrast = 1.75f, brightness = 1.10f),
    NEON_POP("Neón Pop", saturation = 1.65f, contrast = 1.22f, magentaPop = 0.16f)
}

enum class LandscapeScene(
    val label: String,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val brightness: Float = 1f,
    val sepia: Float = 0f,
    val coolShift: Float = 0f,
    val greenBoost: Float = 0f
) {
    AUTO("Auto"),
    VEGETATION("Vegetación", saturation = 1.32f, contrast = 1.05f, greenBoost = 0.12f),
    MOUNTAIN("Montaña", saturation = 1.24f, contrast = 1.14f, sepia = 0.18f),
    BEACH("Playa", saturation = 1.38f, brightness = 1.04f, coolShift = 0.14f)
}

enum class StudioLightEffect(val label: String, val fullName: String) {
    NATURAL("Natural", "Natural"),
    RING("Aro Luz", "Aro de Luz"),
    CONTOUR("Contorno", "Contorno"),
    HALO("Halo", "Halo")
}

enum class StudioLightAngle(val label: String, val fullLabel: String, val isOptimal: Boolean, val centerXFraction: Float) {
    LEFT("-15° Izq", "-15° Izq.", false, 0.30f),
    CENTER("+15° Óptimo", "+15° Óptimo", true, 0.50f),
    RIGHT("+25° Der", "+25° Der.", false, 0.70f)
}

enum class BeautyPreset(
    val label: String,
    val smooth: Int,
    val light: Int,
    val glow: Int,
    val eyeClarity: Int,
    val contour: Int,
    val blush: Int
) {
    NATURAL("Natural", 40, 42, 35, 45, 25, 22),
    SEDA("Seda", 65, 64, 58, 66, 48, 38),
    DORADO("Dorado", 75, 76, 72, 68, 54, 48),
    GLAM_PRO("Glam Pro", 85, 80, 78, 82, 68, 56)
}

enum class DofTarget(val label: String) {
    BACKGROUND("Fondo"),
    FOREGROUND("Primer Plano")
}

enum class ZoomOption(val multiplier: Float, val label: String, val focalMm: String) {
    WIDE(0.8f, "0.8×", "20mm"),
    NORMAL(1.0f, "1×", "24mm"),
    PORTRAIT(1.5f, "1.5×", "35mm"),
    TELE(2.0f, "2×", "50mm")
}

enum class PhotoResolution(val label: String, val fullName: String, val badge: String) {
    ULTRA_8K("8K Ultra", "8K Ultra Def", "8K UHD"),
    UHD_4K("4K UHD", "4K UHD", "4K HDR"),
    HD_24MP("HD 24MP", "HD 24MP", "HD 24MP"),
    ECO_12MP("12MP Eco", "12MP Eco", "12MP Eco")
}

enum class VideoResolution(val label: String, val fullName: String, val badge: String) {
    ULTRA_8K("8K Ultra", "8K Ultra HD", "8K UHD"),
    UHD_60("4K 60", "4K 60fps", "4K 60"),
    FHD_1080("1080p HD", "1080p HD", "1080p"),
    ECO_720("720p Eco", "720p Eco", "720p Eco")
}

enum class ProWhiteBalance(val label: String, val fullName: String, val warmShift: Float = 0f, val brightness: Float = 1f, val saturation: Float = 1f) {
    AUTO("Auto", "Auto"),
    DAYLIGHT("Día", "Luz Día", brightness = 1.03f, saturation = 1.06f),
    CLOUDY("Nublado", "Nublado", warmShift = 0.08f, saturation = 1.08f),
    TUNGSTEN("Cálido", "Tungsteno", warmShift = 0.14f, saturation = 1.10f)
}

enum class ProEffect(val label: String, val saturation: Float = 1f, val contrast: Float = 1f, val sepia: Float = 0f) {
    STANDARD("Estándar"),
    VIVID("Vívido", saturation = 1.32f, contrast = 1.08f),
    CINEMA("Cine", contrast = 1.16f, sepia = 0.14f),
    MONO("Mono", saturation = 0f, contrast = 1.15f)
}

enum class AiEraseTarget(val chipLabel: String, val label: String) {
    REFLECTION("Quitar reflejo", "Reflejo"),
    BACKGROUND("Limpiar fondo", "Fondo"),
    OBJECT("Borrar objeto", "Objeto")
}

enum class UnifiedEffectCategory(val label: String) {
    NONE("Base"),
    COLOR("Color"),
    ART("Arte"),
    LANDSCAPE("Paisaje"),
    PRO("Pro"),
    MOOD("Luz")
}

enum class UnifiedEffect(
    val shortLabel: String,
    val displayName: String,
    val category: UnifiedEffectCategory
) {
    ORIGINAL("Original", "Sin efecto", UnifiedEffectCategory.NONE),
    ROSE_SEDA("Rosé", "Rosé Seda", UnifiedEffectCategory.COLOR),
    CHAMPAGNE("Oro", "Champán", UnifiedEffectCategory.COLOR),
    NOIR("Noir", "Noir", UnifiedEffectCategory.COLOR),
    TERCIOPELO("Velo", "Terciopelo", UnifiedEffectCategory.COLOR),
    ENSUENO("Sueño", "Ensueño", UnifiedEffectCategory.COLOR),
    PAISAJE("Paisaje", "Paisaje", UnifiedEffectCategory.COLOR),
    GOLDEN_HOUR("Dorado", "Hora Dorada", UnifiedEffectCategory.MOOD),
    PRO_VIVID("Vívido", "Pro Vívido", UnifiedEffectCategory.PRO),
    PRO_CINEMA("Cine", "Pro Cine", UnifiedEffectCategory.PRO),
    PRO_MONO("Mono", "Pro Mono", UnifiedEffectCategory.PRO),
    WATERCOLOR("Acuarela", "Acuarela", UnifiedEffectCategory.ART),
    OIL("Óleo", "Óleo", UnifiedEffectCategory.ART),
    SKETCH("Boceto", "Boceto", UnifiedEffectCategory.ART),
    NEON_POP("Neón Pop", "Neón Pop", UnifiedEffectCategory.ART),
    VEGETATION("Verde", "Vegetación", UnifiedEffectCategory.LANDSCAPE),
    MOUNTAIN("Montaña", "Montaña", UnifiedEffectCategory.LANDSCAPE),
    BEACH("Playa", "Playa", UnifiedEffectCategory.LANDSCAPE)
}

@Immutable
data class CapturedPhoto(
    val id: Long,
    val uri: Uri? = null,
    val bitmap: Bitmap? = null,
    val metaSummary: String,
    val isMirrored: Boolean,
    val appliedEraseTarget: AiEraseTarget? = null,
    val isSavedToGallery: Boolean = false
)

@Immutable
data class CameraUiState(
    val hasCameraPermission: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val isFrontCamera: Boolean = false,
    val selectedLensChoice: CameraLensChoice = CameraLensChoice.BACK,
    val availableLenses: List<AvailableLensInfo> = emptyList(),
    val activeCameraId: String? = null,
    val isMaxQualityEnginesEnabled: Boolean = true,
    val highResTarget: HighResTarget = HighResTarget.MP_50,
    val isProcessingHighRes: Boolean = false,
    val flashMode: FlashMode = FlashMode.AUTO,
    val isNightMode: Boolean = false,
    val resolutionBadge: String = "50MP+",
    val activeMode: CameraMode = CameraMode.PHOTO_4K,
    val activeSpecialOption: String = "",
    val activePanel: ActivePanel = ActivePanel.NONE,
    val isZoomExpanded: Boolean = false,
    val zoomOption: ZoomOption = ZoomOption.NORMAL,
    val continuousZoomRatio: Float = 1.0f,

    // Framing, Dynamic View, Timer, Minimizable Bars & Clean Viewfinder
    val dynamicViewMode: DynamicViewMode = DynamicViewMode.FULL,
    val aspectRatio: AspectRatioMode = AspectRatioMode.FULL,
    val timerMode: TimerMode = TimerMode.OFF,
    val countdownSeconds: Int = 0,
    val isCleanViewfinder: Boolean = false,
    val isLensBarVisible: Boolean = false, // Hidden by default — Lateral/Frontal remain internal inside app
    val areBottomBarsMinimized: Boolean = false,
    val isSideRailsMinimized: Boolean = false,
    val tapFocusPoint: Offset? = null,
    val manualSupport: Camera2ManualSupport = Camera2ManualSupport(),

    // Quick settings switches
    val isGridEnabled: Boolean = false,
    val isHevcEnabled: Boolean = true,
    val isHrMotorEnabled: Boolean = true,
    val isMirrorSelfie: Boolean = true,
    val isSysSyncEnabled: Boolean = true,
    val isSmartEraseEnabled: Boolean = true,
    val isHistogramEnabled: Boolean = false,
    val photoResolution: PhotoResolution = PhotoResolution.UHD_4K,
    val videoResolution: VideoResolution = VideoResolution.UHD_60,

    // Focus & Scene
    val focusMode: FocusMode = FocusMode.EYE_AF,
    val sceneMode: SceneMode = SceneMode.PORTRAIT,

    // Filters & Styles (ALL OFF by default until user explicitly picks one)
    val filterPreset: FilterPreset = FilterPreset.ORIGINAL,
    val artStyle: ArtStyle = ArtStyle.NONE,
    val landscapeScene: LandscapeScene = LandscapeScene.AUTO,
    val isGoldenHourEnabled: Boolean = false,
    val activeUnifiedEffect: UnifiedEffect = UnifiedEffect.ORIGINAL,
    val effectOrder: List<UnifiedEffect> = UnifiedEffect.entries,
    val isEffectsStripVisible: Boolean = true,
    val effectsPreviewBitmap: Bitmap? = null,

    // Studio Lighting (ACTIVATED by default as part of full beauty system)
    val studioLightEffect: StudioLightEffect = StudioLightEffect.RING,
    val studioLightAngle: StudioLightAngle = StudioLightAngle.CENTER,
    val studioLightIntensity: Int = 52,

    // Beauty Mode Suite (ALL subsystems ACTIVATED by default)
    val isBeautyMasterEnabled: Boolean = true,
    val beautyPreset: BeautyPreset = BeautyPreset.SEDA,
    val skinSmooth: Int = 65,
    val selfieLight: Int = 64,
    val skinGlow: Int = 58,
    val eyeClarity: Int = 66,
    val faceContour: Int = 48,
    val naturalBlush: Int = 38,

    // Portrait Depth of Field (ACTIVATED by default for studio portrait separation)
    val isDofActive: Boolean = true,
    val dofTarget: DofTarget = DofTarget.BACKGROUND,
    val portraitAperture: String = "f/1.8",
    val portraitBlur: Int = 42,

    // Pro Controls & Continuous Manual Sliders
    val proAperture: String = "f/2.0",
    val proIso: String = "100",
    val proIsoSlider: Int = 100,
    val proShutter: String = "1/250s",
    val proShutterIndex: Int = 4,
    val proWhiteBalance: ProWhiteBalance = ProWhiteBalance.AUTO,
    val proWbKelvin: Int = 5500,
    val manualFocusNormalized: Float = 0.45f,
    val proEffect: ProEffect = ProEffect.STANDARD,

    // Stickers
    val emojiStickers: List<String> = emptyList(),

    // Sensors & Feedback
    val horizonTiltDegrees: Float = 0f,
    val toastMessage: String? = null,
    val isRecordingVideo: Boolean = false,
    val recordingSeconds: Int = 0,
    val focusPulseNonce: Long = 0L,
    val shutterFlashNonce: Long = 0L,
    val frontFlashIntensity: Float = 0f,
    val frontFlashNonce: Long = 0L,

    // Capture, Preview Modal & In-App Gallery/Editor
    val latestCapture: CapturedPhoto? = null,
    val hasPendingReview: Boolean = false,
    val isPreviewModalOpen: Boolean = false,
    val postEnhancements: PostCaptureEnhancements = PostCaptureEnhancements(),
    val isSavingEnhancedCapture: Boolean = false,
    val isGalleryOpen: Boolean = false,
    val galleryFilter: GalleryFilterTab = GalleryFilterTab.ALL,
    val galleryItems: List<GalleryItem> = emptyList(),
    val selectedEditorItem: GalleryItem? = null,
    val editorAdjustments: EditorAdjustments = EditorAdjustments(),
    val isSavingEditorCopy: Boolean = false,
    val geminiAnalysisState: GeminiUiState = GeminiUiState.Idle,
    val isCloudSyncOpen: Boolean = false
)

fun CameraUiState.hasActiveVisualEffect(): Boolean {
    val beautyActive = isBeautyMasterEnabled && (
        skinSmooth > 0 || selfieLight > 0 || skinGlow > 0 ||
            eyeClarity > 0 || faceContour > 0 || naturalBlush > 0
        )
    return filterPreset != FilterPreset.ORIGINAL ||
        artStyle != ArtStyle.NONE ||
        landscapeScene != LandscapeScene.AUTO ||
        isGoldenHourEnabled ||
        sceneMode != SceneMode.PORTRAIT ||
        beautyActive ||
        proWhiteBalance != ProWhiteBalance.AUTO ||
        proWbKelvin != 5500 ||
        proIsoSlider != 100 ||
        proShutterIndex != 4 ||
        proEffect != ProEffect.STANDARD
}

val AvailableEmojis = listOf("✨", "💋", "🥂", "🌸", "🦋", "💎", "🌙")
val ResolutionCycle = listOf("HDR", "60 FPS", "30 FPS")
val PortraitApertures = listOf("f/1.4", "f/1.8", "f/2.8", "f/4.0")
val ProApertures = listOf("f/1.4", "f/2.0", "f/2.8", "f/5.6", "f/8.0")
val ProIsoValues = listOf("100", "200", "400", "800", "1600")
val ProShutterValues = listOf("1/1000s", "1/250s", "1/60s", "1/15s", "1s")
val ShutterSpeedSteps = listOf(
    "1/4000s", "1/2000s", "1/1000s", "1/500s",
    "1/250s", "1/125s", "1/60s", "1/30s",
    "1/15s", "1/4s", "1s", "2s"
)

fun formatFocusDistance(normalized: Float): String {
    val clamped = normalized.coerceIn(0f, 1f)
    return if (clamped >= 0.96f) {
        "∞"
    } else {
        // Exponential curve gives fine control at macro/portrait distances
        val meters = 0.05f + clamped * clamped * 5.95f
        String.format(java.util.Locale.US, "%.2fm", meters)
    }
}

fun kelvinForWhiteBalancePreset(wb: ProWhiteBalance): Int = when (wb) {
    ProWhiteBalance.AUTO -> 5500
    ProWhiteBalance.DAYLIGHT -> 5600
    ProWhiteBalance.CLOUDY -> 6500
    ProWhiteBalance.TUNGSTEN -> 3200
}
