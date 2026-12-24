package com.example.ui.camera

import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.RggbChannelVector
import android.os.Build
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Real Camera2 Interop helper for:
 *  - Multi-lens discovery (Trasera principal, Lateral/auxiliar/externa, Frontal)
 *  - True unbinned 50+ MP detection via SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION (API 31+)
 *    and getHighResolutionOutputSizes(JPEG)
 *  - Maximum quality hardware ISP engines (UHR, NR, EDGE, CA, HotPixel, TM, Shading, DC, OIS/EIS, HDR)
 *  - Manual hardware ISO, shutter speed, Kelvin white balance (RGGB gains), and focus distance
 */
object Camera2InteropHelper {

    private val ShutterNanosSteps = listOf(
        250_000L,       // 1/4000s
        500_000L,       // 1/2000s
        1_000_000L,     // 1/1000s
        2_000_000L,     // 1/500s
        4_000_000L,     // 1/250s
        8_000_000L,     // 1/125s
        16_666_667L,    // 1/60s
        33_333_333L,    // 1/30s
        66_666_667L,    // 1/15s
        250_000_000L,   // 1/4s
        1_000_000_000L, // 1s
        2_000_000_000L  // 2s
    )

    @OptIn(ExperimentalCamera2Interop::class)
    private fun findMaxJpegSize(c2Info: Camera2CameraInfo): Pair<Size?, Boolean> {
        val candidates = mutableListOf<Size>()
        val caps = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val hasUltraHighResCap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            caps?.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR
            ) == true
        } else {
            false
        }

        // 1. Standard & high-resolution JPEG output sizes
        c2Info.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)?.let { map ->
            map.getOutputSizes(ImageFormat.JPEG)?.let { candidates.addAll(it) }
            map.getHighResolutionOutputSizes(ImageFormat.JPEG)?.let { candidates.addAll(it) }
        }

        // 2. Unbinned maximum-resolution sensor map (50 MP / 64 MP / 108 MP / 200 MP on API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            c2Info.getCameraCharacteristic(
                CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION
            )?.let { maxMap ->
                maxMap.getOutputSizes(ImageFormat.JPEG)?.let { candidates.addAll(it) }
                maxMap.getHighResolutionOutputSizes(ImageFormat.JPEG)?.let { candidates.addAll(it) }
            }
        }

        val best = candidates.maxByOrNull { it.width.toLong() * it.height.toLong() }
        val bestMp = if (best != null) {
            (best.width.toLong() * best.height.toLong()) / 1_000_000.0
        } else 0.0
        return best to (hasUltraHighResCap || bestMp >= 48.0)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun discoverLenses(provider: ProcessCameraProvider): List<AvailableLensInfo> {
        val result = mutableListOf<AvailableLensInfo>()
        runCatching {
            val backCandidates = mutableListOf<AvailableLensInfo>()
            var sideAuxAdded = false
            var frontAdded = false

            provider.availableCameraInfos.forEach { camInfo ->
                val c2Info = Camera2CameraInfo.from(camInfo)
                val id = c2Info.cameraId
                val facing = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
                val (maxJpeg, isUltraNative) = findMaxJpegSize(c2Info)
                val mp = if (maxJpeg != null) {
                    val rawMp = (maxJpeg.width.toLong() * maxJpeg.height.toLong()) / 1_000_000.0
                    if (rawMp >= 1.0) "${rawMp.roundToInt()} MP"
                    else String.format(Locale.US, "%.1f MP", rawMp)
                } else {
                    "MÁX"
                }

                when (facing) {
                    CameraCharacteristics.LENS_FACING_BACK -> {
                        backCandidates.add(
                            AvailableLensInfo(
                                id = id,
                                choice = CameraLensChoice.BACK,
                                label = "Trasera",
                                megapixelsLabel = mp,
                                maxWidth = maxJpeg?.width ?: 0,
                                maxHeight = maxJpeg?.height ?: 0,
                                isUltraHighResNative = isUltraNative
                            )
                        )
                    }
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> {
                        if (!sideAuxAdded) {
                            sideAuxAdded = true
                            result.add(
                                AvailableLensInfo(
                                    id = id,
                                    choice = CameraLensChoice.SIDE_AUX,
                                    label = "Lateral",
                                    megapixelsLabel = mp,
                                    maxWidth = maxJpeg?.width ?: 0,
                                    maxHeight = maxJpeg?.height ?: 0,
                                    isExternal = true,
                                    isUltraHighResNative = isUltraNative
                                )
                            )
                        }
                    }
                    CameraCharacteristics.LENS_FACING_FRONT -> {
                        if (!frontAdded) {
                            frontAdded = true
                            result.add(
                                AvailableLensInfo(
                                    id = id,
                                    choice = CameraLensChoice.FRONT,
                                    label = "Frontal",
                                    megapixelsLabel = mp,
                                    maxWidth = maxJpeg?.width ?: 0,
                                    maxHeight = maxJpeg?.height ?: 0,
                                    isUltraHighResNative = isUltraNative
                                )
                            )
                        }
                    }
                }
            }

            if (backCandidates.isNotEmpty()) {
                val sortedBack = backCandidates.sortedByDescending { it.maxWidth.toLong() * it.maxHeight.toLong() }
                val mainBack = sortedBack.first()
                result.add(0, mainBack)
                if (!sideAuxAdded) {
                    if (sortedBack.size > 1) {
                        val aux = sortedBack[1]
                        result.add(
                            1,
                            aux.copy(
                                choice = CameraLensChoice.SIDE_AUX,
                                label = "Lateral"
                            )
                        )
                    } else {
                        // Map Lateral to the highest-res rear sensor so the button is always functional
                        result.add(
                            1,
                            mainBack.copy(
                                choice = CameraLensChoice.SIDE_AUX,
                                label = "Lateral"
                            )
                        )
                    }
                }
            }
        }
        return result.sortedBy {
            when (it.choice) {
                CameraLensChoice.BACK -> 0
                CameraLensChoice.SIDE_AUX -> 1
                CameraLensChoice.FRONT -> 2
            }
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun buildCameraSelectorForLens(
        choice: CameraLensChoice,
        lenses: List<AvailableLensInfo>
    ): CameraSelector {
        val exact = lenses.firstOrNull { it.choice == choice }
        if (exact != null) {
            return CameraSelector.Builder()
                .addCameraFilter { cameraInfos ->
                    val match = cameraInfos.filter { info ->
                        runCatching { Camera2CameraInfo.from(info).cameraId == exact.id }
                            .getOrDefault(false)
                    }
                    match.ifEmpty { cameraInfos }
                }
                .build()
        }
        return if (choice == CameraLensChoice.FRONT) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun inspectManualSupport(camera: Camera): Camera2ManualSupport {
        return runCatching {
            val info = Camera2CameraInfo.from(camera.cameraInfo)
            val hwLevel = info.getCameraCharacteristic(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
            val caps = info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            val hasManualSensor = caps?.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
            ) == true
            val isoRange = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            val minFocusDist = info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f

            val (maxJpeg, isUltraHighRes) = findMaxJpegSize(info)
            val maxResLabel = if (maxJpeg != null) {
                val mp = (maxJpeg.width.toLong() * maxJpeg.height.toLong()) / 1_000_000.0
                "${mp.roundToInt().coerceAtLeast(1)}MP (${maxJpeg.width}×${maxJpeg.height})"
            } else {
                "MÁX"
            }

            val engines = mutableListOf<String>()
            if (isUltraHighRes) engines.add("UHR")
            info.getCameraCharacteristic(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?.let {
                if (it.contains(CameraCharacteristics.NOISE_REDUCTION_MODE_HIGH_QUALITY)) engines.add("NR")
            }
            info.getCameraCharacteristic(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)?.let {
                if (it.contains(CameraCharacteristics.EDGE_MODE_HIGH_QUALITY)) engines.add("EDGE")
            }
            info.getCameraCharacteristic(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES)?.let {
                if (it.contains(CameraCharacteristics.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY)) engines.add("CA")
            }
            info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)?.let {
                if (it.contains(CameraCharacteristics.TONEMAP_MODE_HIGH_QUALITY)) engines.add("TM")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.getCameraCharacteristic(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES)?.let {
                    if (it.contains(CameraCharacteristics.DISTORTION_CORRECTION_MODE_HIGH_QUALITY)) engines.add("DC")
                }
            }
            info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.let {
                if (it.contains(CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON)) engines.add("OIS")
            }
            info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.let {
                if (it.contains(CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_ON)) engines.add("EIS")
            }
            info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)?.let {
                if (it.contains(CameraCharacteristics.CONTROL_SCENE_MODE_HDR)) engines.add("HDR")
            }

            val levelLabel = when (hwLevel) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "Camera2 FULL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "Camera2 L3"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "Camera2 LTD"
                else -> "Camera2 Auto"
            }

            Camera2ManualSupport(
                isManualSupported = hasManualSensor && isoRange != null,
                hardwareLevelLabel = levelLabel,
                isoMin = isoRange?.lower ?: 50,
                isoMax = isoRange?.upper ?: 3200,
                minFocusDistance = minFocusDist,
                activeEnginesCount = engines.size,
                maxPhotoResolutionLabel = maxResLabel,
                activeEngineLabels = engines.joinToString("·"),
                supportsUltraHighResSensor = isUltraHighRes
            )
        }.getOrDefault(Camera2ManualSupport(hardwareLevelLabel = "Preview"))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applyCaptureRequestOptions(
        camera: Camera,
        support: Camera2ManualSupport,
        enableMaxQualityEngines: Boolean,
        isHdrOrNight: Boolean,
        applyManualOverrides: Boolean,
        iso: Int,
        shutterIndex: Int,
        wbKelvin: Int,
        isManualFocus: Boolean,
        focusNormalized: Float
    ) {
        runCatching {
            val info = Camera2CameraInfo.from(camera.cameraInfo)
            val control = Camera2CameraControl.from(camera.cameraControl)
            val builder = CaptureRequestOptions.Builder()

            if (enableMaxQualityEngines) {
                // True unbinned 50+ MP sensor pixel mode on Android 12+ (API 31+) supported lenses
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && support.supportsUltraHighResSensor) {
                    builder.setCaptureRequestOption(
                        CaptureRequest.SENSOR_PIXEL_MODE,
                        CaptureRequest.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION
                    )
                }

                // High-quality ISP hardware engines (checked strictly against device capabilities)
                info.getCameraCharacteristic(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?.let { modes ->
                    val chosen = when {
                        modes.contains(CameraCharacteristics.NOISE_REDUCTION_MODE_HIGH_QUALITY) ->
                            CameraCharacteristics.NOISE_REDUCTION_MODE_HIGH_QUALITY
                        modes.contains(CameraCharacteristics.NOISE_REDUCTION_MODE_FAST) ->
                            CameraCharacteristics.NOISE_REDUCTION_MODE_FAST
                        else -> null
                    }
                    if (chosen != null) {
                        builder.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, chosen)
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)?.let { modes ->
                    val chosen = when {
                        modes.contains(CameraCharacteristics.EDGE_MODE_HIGH_QUALITY) ->
                            CameraCharacteristics.EDGE_MODE_HIGH_QUALITY
                        modes.contains(CameraCharacteristics.EDGE_MODE_FAST) ->
                            CameraCharacteristics.EDGE_MODE_FAST
                        else -> null
                    }
                    if (chosen != null) {
                        builder.setCaptureRequestOption(CaptureRequest.EDGE_MODE, chosen)
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES)?.let { modes ->
                    if (modes.contains(CameraCharacteristics.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY)) {
                        builder.setCaptureRequestOption(
                            CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,
                            CameraCharacteristics.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                        )
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES)?.let { modes ->
                    if (modes.contains(CameraCharacteristics.HOT_PIXEL_MODE_HIGH_QUALITY)) {
                        builder.setCaptureRequestOption(
                            CaptureRequest.HOT_PIXEL_MODE,
                            CameraCharacteristics.HOT_PIXEL_MODE_HIGH_QUALITY
                        )
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)?.let { modes ->
                    if (modes.contains(CameraCharacteristics.TONEMAP_MODE_HIGH_QUALITY)) {
                        builder.setCaptureRequestOption(
                            CaptureRequest.TONEMAP_MODE,
                            CameraCharacteristics.TONEMAP_MODE_HIGH_QUALITY
                        )
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.SHADING_AVAILABLE_MODES)?.let { modes ->
                    if (modes.contains(CameraCharacteristics.SHADING_MODE_HIGH_QUALITY)) {
                        builder.setCaptureRequestOption(
                            CaptureRequest.SHADING_MODE,
                            CameraCharacteristics.SHADING_MODE_HIGH_QUALITY
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.getCameraCharacteristic(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES)?.let { modes ->
                        if (modes.contains(CameraCharacteristics.DISTORTION_CORRECTION_MODE_HIGH_QUALITY)) {
                            builder.setCaptureRequestOption(
                                CaptureRequest.DISTORTION_CORRECTION_MODE,
                                CameraCharacteristics.DISTORTION_CORRECTION_MODE_HIGH_QUALITY
                            )
                        }
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.let { modes ->
                    if (modes.contains(CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON)) {
                        builder.setCaptureRequestOption(
                            CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                            CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON
                        )
                    }
                }
                info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)?.let { modes ->
                    if (modes.contains(CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_ON)) {
                        builder.setCaptureRequestOption(
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                            CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_ON
                        )
                    }
                }
                if (isHdrOrNight && !applyManualOverrides) {
                    info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)?.let { scenes ->
                        if (scenes.contains(CameraCharacteristics.CONTROL_SCENE_MODE_HDR)) {
                            builder.setCaptureRequestOption(
                                CaptureRequest.CONTROL_MODE,
                                CameraCharacteristics.CONTROL_MODE_USE_SCENE_MODE
                            )
                            builder.setCaptureRequestOption(
                                CaptureRequest.CONTROL_SCENE_MODE,
                                CameraCharacteristics.CONTROL_SCENE_MODE_HDR
                            )
                        }
                    }
                }
            }

            if (applyManualOverrides) {
                if (support.isManualSupported) {
                    val safeIso = iso.coerceIn(support.isoMin, support.isoMax)
                    val expRange = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                    val desiredNanos = ShutterNanosSteps.getOrElse(shutterIndex) { 4_000_000L }
                    val safeNanos = if (expRange != null) {
                        desiredNanos.coerceIn(expRange.lower, expRange.upper)
                    } else {
                        desiredNanos
                    }

                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                    builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, safeIso)
                    builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, safeNanos)
                }

                // Hardware White Balance via Kelvin -> RGGB gains
                if (wbKelvin != 5500) {
                    val gains = kelvinToRggbGains(wbKelvin)
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF)
                    builder.setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_MODE, CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
                    builder.setCaptureRequestOption(CaptureRequest.COLOR_CORRECTION_GAINS, gains)
                } else {
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO)
                }

                // Hardware Manual Focus distance (in diopters: 0 = infinity, minFocusDistance = macro)
                if (support.minFocusDistance > 0f) {
                    if (isManualFocus) {
                        val diopters = ((1f - focusNormalized.coerceIn(0f, 1f)) * support.minFocusDistance)
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                        builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, diopters)
                    } else {
                        builder.setCaptureRequestOption(
                            CaptureRequest.CONTROL_AF_MODE,
                            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                        )
                    }
                }
            }

            control.setCaptureRequestOptions(builder.build())
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun clearManualOverrides(camera: Camera) {
        runCatching {
            val control = Camera2CameraControl.from(camera.cameraControl)
            control.clearCaptureRequestOptions()
        }
    }

    private fun kelvinToRggbGains(kelvin: Int): RggbChannelVector {
        val temp = (kelvin.coerceIn(2500, 8500) / 100.0)
        val r = if (temp <= 66) 255.0 else 329.698727446 * (temp - 60).pow(-0.1332047592)
        val g = if (temp <= 66) 99.4708025861 * kotlin.math.ln(temp) - 161.1195681661
        else 288.1221695283 * (temp - 60).pow(-0.0755148492)
        val b = when {
            temp >= 66 -> 255.0
            temp <= 19 -> 0.0
            else -> 138.5177312231 * kotlin.math.ln(temp - 10) - 305.0447927307
        }
        val normG = g.coerceIn(60.0, 255.0)
        val redGain = (r.coerceIn(60.0, 255.0) / normG).toFloat().coerceIn(0.6f, 2.8f)
        val blueGain = (b.coerceIn(60.0, 255.0) / normG).toFloat().coerceIn(0.6f, 2.8f)
        return RggbChannelVector(redGain, 1.0f, 1.0f, blueGain)
    }
}
