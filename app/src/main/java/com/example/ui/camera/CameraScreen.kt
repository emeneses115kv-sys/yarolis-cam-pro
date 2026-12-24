package com.example.ui.camera

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.MediaStore
import android.view.Display
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.cloud.CloudSyncOverlay
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: CameraViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isInspection = LocalInspectionMode.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setCameraPermissionGranted(granted)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setAudioPermissionGranted(granted)
    }

    LaunchedEffect(Unit) {
        if (!isInspection) {
            val camGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            val audGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.setCameraPermissionGranted(camGranted)
            viewModel.setAudioPermissionGranted(audGranted)
            viewModel.attachPreferences(context)
            viewModel.refreshGallery(context)
        }
    }

    // Real Accelerometer Virtual Horizon with DisplayManager rotation remapping
    DisposableEffect(context, isInspection) {
        if (isInspection) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0
                val rawX = event.values[0]
                val rawY = event.values[1]
                val (gx, gy) = when (rotation) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }
                val angleDeg = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()
                viewModel.updateHorizonTilt(angleDeg)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    // CameraX use-case holders
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var cameraAvailable by remember { mutableStateOf(true) }

    // Apply continuous pinch/chip zoom to CameraX
    LaunchedEffect(activeCamera, state.continuousZoomRatio) {
        runCatching {
            val cam = activeCamera ?: return@LaunchedEffect
            val zoomState = cam.cameraInfo.zoomState.value
            val minZ = zoomState?.minZoomRatio ?: 1f
            val maxZ = zoomState?.maxZoomRatio ?: 4f
            cam.cameraControl.setZoomRatio(state.continuousZoomRatio.coerceIn(minZ, maxZ))
        }
    }

    // Real Camera2 Interop: maximum quality ISP engines + manual controls for BOTH Lateral & Frontal
    LaunchedEffect(
        activeCamera,
        state.manualSupport,
        state.isMaxQualityEnginesEnabled,
        state.isNightMode,
        state.proIsoSlider,
        state.proShutterIndex,
        state.proWbKelvin,
        state.focusMode,
        state.manualFocusNormalized,
        state.activePanel
    ) {
        val cam = activeCamera ?: return@LaunchedEffect
        val isManualActive = state.activePanel == ActivePanel.MANUAL_CONTROLS ||
            state.activeMode == CameraMode.PRO ||
            state.focusMode == FocusMode.MANUAL ||
            state.proIsoSlider != 100 ||
            state.proShutterIndex != 4 ||
            state.proWbKelvin != 5500

        Camera2InteropHelper.applyCaptureRequestOptions(
            camera = cam,
            support = state.manualSupport,
            enableMaxQualityEngines = state.isMaxQualityEnginesEnabled,
            isHdrOrNight = state.isNightMode || state.resolutionBadge.contains("HDR"),
            applyManualOverrides = isManualActive,
            iso = state.proIsoSlider,
            shutterIndex = state.proShutterIndex,
            wbKelvin = state.proWbKelvin,
            isManualFocus = state.focusMode == FocusMode.MANUAL,
            focusNormalized = state.manualFocusNormalized
        )
    }

    // Back handler closes active overlay panel before exiting
    BackHandler(
        enabled = state.activePanel != ActivePanel.NONE &&
            !state.isPreviewModalOpen &&
            !state.isGalleryOpen &&
            !state.isCloudSyncOpen
    ) {
        viewModel.closePanel()
    }

    // Shutter flash animation
    val shutterFlashAlpha = remember { Animatable(0f) }
    LaunchedEffect(state.shutterFlashNonce) {
        if (state.shutterFlashNonce > 0L) {
            shutterFlashAlpha.snapTo(0.45f)
            shutterFlashAlpha.animateTo(0f, tween(180))
        }
    }

    val frontFlashAlpha by animateFloatAsState(
        targetValue = state.frontFlashIntensity,
        animationSpec = tween(140),
        label = "frontFlashAlpha"
    )

    // Combined ColorMatrix — includes all active beauty subsystems & any explicitly chosen effect
    val hasActiveEffect = state.hasActiveVisualEffect()
    val viewfinderFilter = remember(
        hasActiveEffect,
        state.filterPreset,
        state.artStyle,
        state.landscapeScene,
        state.isGoldenHourEnabled,
        state.sceneMode,
        state.isBeautyMasterEnabled,
        state.skinSmooth,
        state.selfieLight,
        state.skinGlow,
        state.eyeClarity,
        state.faceContour,
        state.naturalBlush,
        state.proWhiteBalance,
        state.proWbKelvin,
        state.proIsoSlider,
        state.proShutterIndex,
        state.proEffect
    ) {
        if (hasActiveEffect) buildCombinedColorMatrix(state).toComposeColorFilter() else null
    }

    val visualZoomScale by animateFloatAsState(
        targetValue = (state.continuousZoomRatio.coerceIn(0.8f, 3.0f) * 1.03f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "zoomScale"
    )

    // Draggable Floating Mode Bar state
    var isModeBarDetached by remember { mutableStateOf(false) }
    var isModeBarVertical by remember { mutableStateOf(false) }
    var modeBarOffsetX by remember { mutableFloatStateOf(0f) }
    var modeBarOffsetY by remember { mutableFloatStateOf(0f) }

    // Draggable Movable Effects Strip vertical offset state
    var effectsStripOffsetY by remember { mutableFloatStateOf(0f) }
    var isEffectsStripDetached by remember { mutableStateOf(false) }

    // Draggable Dual PiP Companion View position
    var pipOffsetX by remember { mutableFloatStateOf(24f) }
    var pipOffsetY by remember { mutableFloatStateOf(160f) }

    val density = LocalDensity.current

    fun decodeImageProxyToBitmap(image: ImageProxy): Bitmap? {
        return runCatching {
            val buffer = image.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val rotation = image.imageInfo.rotationDegrees
            if (rotation == 0) raw
            else {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            }
        }.getOrNull()
    }

    fun executePhotoCapture(isRapid: Boolean) {
        val ic = imageCaptureRef
        if (state.hasCameraPermission && cameraAvailable && ic != null && !isRapid) {
            ic.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val fullResBitmap = decodeImageProxyToBitmap(image)
                        image.close()
                        val fallback = if (fullResBitmap == null) {
                            runCatching { previewViewRef?.bitmap }.getOrNull()
                        } else null
                        viewModel.performCapture(
                            context = context,
                            isRapid = false,
                            capturedBitmap = fullResBitmap ?: fallback
                        )
                    }

                    override fun onError(exception: ImageCaptureException) {
                        val fallback = runCatching { previewViewRef?.bitmap }.getOrNull()
                        viewModel.performCapture(
                            context = context,
                            isRapid = false,
                            capturedBitmap = fallback
                        )
                    }
                }
            )
        } else {
            val grabbedBitmap: Bitmap? = if (state.hasCameraPermission && cameraAvailable) {
                runCatching { previewViewRef?.bitmap }.getOrNull()
            } else {
                null
            }
            viewModel.performCapture(
                context = context,
                isRapid = isRapid,
                capturedBitmap = grabbedBitmap
            )
        }
    }

    fun toggleRealVideoRecording() {
        val existing = activeRecording
        if (existing != null) {
            existing.stop()
            activeRecording = null
            viewModel.stopRecordingTimer()
            return
        }

        val vc = videoCaptureRef
        if (state.hasCameraPermission && cameraAvailable && vc != null) {
            if (!state.hasAudioPermission) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            val fileName = "YarolisVid_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/YarolisCamPro")
                }
            }
            val outputOptions = MediaStoreOutputOptions.Builder(
                context.contentResolver,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            ).setContentValues(values).build()

            runCatching {
                val pending = vc.output.prepareRecording(context, outputOptions)
                val prepared = if (state.hasAudioPermission) pending.withAudioEnabled() else pending
                activeRecording = prepared.start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> viewModel.startRecordingTimer()
                        is VideoRecordEvent.Finalize -> {
                            activeRecording = null
                            if (!event.hasError()) {
                                viewModel.onVideoRecorded(context, event.outputResults.outputUri, fileName)
                            } else {
                                viewModel.stopRecordingTimer()
                                viewModel.showToast("Error al grabar video")
                            }
                        }
                    }
                }
            }.onFailure {
                viewModel.showToast("No se pudo iniciar grabación")
            }
        } else {
            if (state.isRecordingVideo) {
                viewModel.stopRecordingTimer()
                viewModel.showToast("Grabación simulada (sin cámara activa)")
            } else {
                viewModel.startRecordingTimer()
                viewModel.showToast("Grabando vista previa · ${state.resolutionBadge}")
            }
        }
    }

    fun handleShutterPress(isRapid: Boolean) {
        if (state.countdownSeconds > 0) {
            viewModel.cancelCountdown()
            return
        }
        if (state.activeMode.isVideoLike && !isRapid) {
            toggleRealVideoRecording()
            return
        }
        if (state.timerMode != TimerMode.OFF && !isRapid) {
            viewModel.startCountdown(state.timerMode.seconds) {
                executePhotoCapture(isRapid = false)
            }
        } else {
            executePhotoCapture(isRapid = isRapid)
        }
    }

    // Bind CameraX with maximum resolution & all hardware ISP engines whenever lens/ratio/flash/video res changes
    LaunchedEffect(
        state.hasCameraPermission,
        state.selectedLensChoice,
        state.aspectRatio,
        state.flashMode,
        state.videoResolution,
        previewViewRef
    ) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!state.hasCameraPermission || isInspection) return@LaunchedEffect

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                val discoveredLenses = Camera2InteropHelper.discoverLenses(provider)
                viewModel.updateAvailableLenses(discoveredLenses)

                val selector = Camera2InteropHelper.buildCameraSelectorForLens(
                    choice = state.selectedLensChoice,
                    lenses = discoveredLenses
                )

                val aspectStrategy = when (state.aspectRatio) {
                    AspectRatioMode.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                    else -> AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                }

                // Maximum available sensor resolution for BOTH Preview & ImageCapture
                val maxResSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(aspectStrategy)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(maxResSelector)
                    .build()
                    .also { it.surfaceProvider = pv.surfaceProvider }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setJpegQuality(100)
                    .setResolutionSelector(maxResSelector)
                    .setFlashMode(
                        when (state.flashMode) {
                            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
                            FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
                        }
                    )
                    .build()
                imageCaptureRef = imageCapture

                val preferredQualities = when (state.videoResolution) {
                    VideoResolution.ULTRA_8K -> listOf(Quality.HIGHEST, Quality.UHD, Quality.FHD, Quality.HD, Quality.SD)
                    VideoResolution.UHD_60 -> listOf(Quality.UHD, Quality.FHD, Quality.HD, Quality.SD)
                    VideoResolution.FHD_1080 -> listOf(Quality.FHD, Quality.HD, Quality.SD)
                    VideoResolution.ECO_720 -> listOf(Quality.HD, Quality.SD)
                }
                val qualitySelector = QualitySelector.fromOrderedList(
                    preferredQualities,
                    FallbackStrategy.higherQualityOrLowerThan(Quality.FHD)
                )
                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()
                val videoCapture = VideoCapture.withOutput(recorder)
                videoCaptureRef = videoCapture

                provider.unbindAll()
                val cam = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture,
                    videoCapture
                )
                cameraAvailable = true
                activeCamera = cam
                viewModel.updateManualSupport(Camera2InteropHelper.inspectManualSupport(cam))
            }.onFailure {
                cameraAvailable = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    val rootFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.isGalleryOpen, state.isPreviewModalOpen, state.isCloudSyncOpen) {
        if (!state.isGalleryOpen && !state.isPreviewModalOpen && !state.isCloudSyncOpen) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || state.isGalleryOpen || state.isCloudSyncOpen) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Spacebar, Key.Enter, Key.NumPadEnter -> {
                        if (!state.isPreviewModalOpen) {
                            handleShutterPress(isRapid = false)
                            true
                        } else false
                    }
                    Key.Escape -> {
                        when {
                            state.countdownSeconds > 0 -> { viewModel.cancelCountdown(); true }
                            state.isPreviewModalOpen -> { viewModel.closePreviewModal(); true }
                            state.activePanel != ActivePanel.NONE -> { viewModel.closePanel(); true }
                            else -> false
                        }
                    }
                    Key.G -> {
                        if (!state.isPreviewModalOpen) {
                            viewModel.openGallery(context)
                            true
                        } else false
                    }
                    Key.F -> {
                        if (!state.isPreviewModalOpen) {
                            viewModel.flipCamera()
                            true
                        } else false
                    }
                    Key.E -> {
                        if (!state.isPreviewModalOpen) {
                            viewModel.toggleEffectsStrip()
                            true
                        } else false
                    }
                    Key.C -> {
                        if (!state.isPreviewModalOpen) {
                            viewModel.toggleCleanViewfinder()
                            true
                        } else false
                    }
                    Key.V -> {
                        if (!state.isPreviewModalOpen) {
                            val views = DynamicViewMode.entries
                            val next = views[(views.indexOf(state.dynamicViewMode) + 1) % views.size]
                            viewModel.selectDynamicView(next)
                            true
                        } else false
                    }
                    Key.Equals, Key.Plus, Key.NumPadAdd -> {
                        if (!state.isPreviewModalOpen) {
                            viewModel.updateContinuousZoom((state.continuousZoomRatio + 0.2f).coerceAtMost(6f))
                            true
                        } else false
                    }
                    Key.Minus, Key.NumPadSubtract -> {
                        if (!state.isPreviewModalOpen) {
                            viewModel.updateContinuousZoom((state.continuousZoomRatio - 0.2f).coerceAtLeast(0.8f))
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        val shellWidthPx = with(density) { maxWidth.toPx() }
        val shellHeightPx = with(density) { maxHeight.toPx() }

        // 1. FULL-BLEED VIEWFINDER STAGE (strictly unfiltered/pure until user picks an effect)
        Box(modifier = Modifier.fillMaxSize()) {
            if (state.hasCameraPermission && cameraAvailable && !isInspection) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            previewViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val mirrorX = if (state.isFrontCamera && state.isMirrorSelfie) -1f else 1f
                            scaleX = mirrorX
                        }
                )
            } else {
                val previewPainter = if (isInspection) {
                    painterResource(R.drawable.img_viewfinder_portrait)
                } else null
                AsyncImage(
                    model = R.drawable.img_viewfinder_portrait,
                    contentDescription = stringResource(R.string.cd_viewfinder_preview),
                    placeholder = previewPainter,
                    error = previewPainter,
                    colorFilter = viewfinderFilter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val mirrorX = if (state.isFrontCamera && state.isMirrorSelfie) -1f else 1f
                            scaleX = mirrorX * visualZoomScale
                            scaleY = visualZoomScale
                        }
                )
            }

            // Aspect Ratio Matte Framing Overlay
            AspectRatioFrameOverlay(mode = state.aspectRatio)

            // High-contrast top & bottom gradient scrims
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f),
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.58f),
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            // Virtual Studio Lighting Overlay (ONLY drawn when user sets intensity > 0)
            if (state.studioLightIntensity > 0) {
                StudioLightOverlay(
                    effect = state.studioLightEffect,
                    angle = state.studioLightAngle,
                    intensity = state.studioLightIntensity
                )
            }

            // Depth of Field Blur / Vignette Overlay (ONLY drawn when user activates portrait DoF)
            if (state.isDofActive && state.portraitBlur > 0) {
                DepthOfFieldOverlay(
                    isActive = state.isDofActive,
                    target = state.dofTarget,
                    aperture = state.portraitAperture,
                    blurLevel = state.portraitBlur
                )
            }

            // Optional 3x3 Rule-of-Thirds Grid
            if (state.isGridEnabled) {
                RuleOfThirdsGrid()
            }

            // Tactile Shutter Flash Overlay
            if (shutterFlashAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = shutterFlashAlpha.value))
                )
            }

            // Front-Facing Screen Flash Illumination Ring Overlay
            if (frontFlashAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = frontFlashAlpha * 0.82f))
                        .border(8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = frontFlashAlpha))
                )
            }
        }

        // 2. FOREGROUND CONTROLS SHELL
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Floating Perimeter Bar (with Clean Mode toggle)
            TopPerimeterBar(
                state = state,
                onFlashClick = viewModel::cycleFlash,
                onNightClick = viewModel::toggleNightMode,
                onSettingsClick = { viewModel.togglePanel(ActivePanel.SETTINGS) },
                onResolutionClick = viewModel::cycleResolutionBadge,
                onCleanModeClick = viewModel::toggleCleanViewfinder
            )

            // Middle Interactive Viewfinder Stage (Pinch-to-Zoom & Tap-to-Focus Metering)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(state.hasCameraPermission, cameraAvailable) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                viewModel.updateContinuousZoom(state.continuousZoomRatio * zoom)
                            }
                        }
                    }
                    .pointerInput(state.hasCameraPermission, cameraAvailable) {
                        detectTapGestures { tapOffset ->
                            viewModel.onViewfinderTap(tapOffset)
                            val pv = previewViewRef
                            val cam = activeCamera
                            if (state.hasCameraPermission && cameraAvailable && pv != null && cam != null) {
                                runCatching {
                                    val point = pv.meteringPointFactory.createPoint(tapOffset.x, tapOffset.y)
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                    ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                                    cam.cameraControl.startFocusAndMetering(action)
                                }
                            }
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                // Status Toasts, Night Banner, Permission Pill, Recording Timer & Histogram
                StatusBannersStack(
                    state = state,
                    onRequestCameraPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                // Virtual Horizon & Eye-AF Focus Corner Brackets
                val isManualFocus = state.focusMode == FocusMode.MANUAL
                val isManualPanelOpen = state.activePanel == ActivePanel.MANUAL_CONTROLS ||
                    (state.activePanel == ActivePanel.MODE_OPTIONS && state.activeMode == CameraMode.PRO)
                val reticleBadge = when {
                    isManualFocus -> "MF · ${formatFocusDistance(state.manualFocusNormalized)}"
                    isManualPanelOpen -> "ISO ${state.proIsoSlider} · ${state.proShutter} · ${state.proWbKelvin}K"
                    else -> null
                }
                if (!state.isCleanViewfinder || isManualFocus) {
                    VirtualHorizonAndReticle(
                        tiltDegrees = state.horizonTiltDegrees,
                        focusPulseNonce = state.focusPulseNonce,
                        focusBadgeText = reticleBadge,
                        isManualFocus = isManualFocus,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Left-Side Manual Controls Quick Access Pill (minimizable)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !state.isCleanViewfinder && !state.isSideRailsMinimized,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    ManualControlsQuickPill(
                        isOpen = state.activePanel == ActivePanel.MANUAL_CONTROLS,
                        isManualFocusActive = isManualFocus,
                        isoValue = state.proIsoSlider,
                        shutterLabel = state.proShutter,
                        wbKelvin = state.proWbKelvin,
                        focusDistance = formatFocusDistance(state.manualFocusNormalized),
                        onClick = { viewModel.togglePanel(ActivePanel.MANUAL_CONTROLS) }
                    )
                }

                // Right-Side Floating Quick Tools Rail + Minimize/Restore Chip
                androidx.compose.animation.AnimatedVisibility(
                    visible = !state.isCleanViewfinder && !state.isSideRailsMinimized,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickToolsRail(
                            state = state,
                            onRapidCapture = { handleShutterPress(isRapid = true) },
                            onToggleBeauty = { viewModel.togglePanel(ActivePanel.BEAUTY) },
                            onToggleStudioLight = { viewModel.togglePanel(ActivePanel.STUDIO_LIGHT) },
                            onToggleGoldenHour = viewModel::toggleGoldenHour,
                            onToggleDof = { viewModel.togglePanel(ActivePanel.MODE_OPTIONS) },
                            onToggleFilters = {
                                if (state.activePanel == ActivePanel.FILTERS) {
                                    viewModel.closePanel()
                                } else {
                                    viewModel.closePanel()
                                    viewModel.toggleEffectsStrip()
                                }
                            },
                            onToggleEmoji = { viewModel.togglePanel(ActivePanel.EMOJI) }
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), CircleShape)
                                .clickable(onClick = viewModel::toggleSideRailsMinimized)
                                .semantics { contentDescription = "Minimizar barras laterales" }
                                .testTag("minimize_side_rails_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Compact Restore Handle when side rails are minimized
                androidx.compose.animation.AnimatedVisibility(
                    visible = !state.isCleanViewfinder && state.isSideRailsMinimized,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                            .clickable(onClick = viewModel::toggleSideRailsMinimized)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .semantics { contentDescription = "Mostrar barras laterales" }
                            .testTag("restore_side_rails_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Pro",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }

                // Live Inserted Emoji Stickers Stage
                EmojiStickerStage(
                    stickers = state.emojiStickers,
                    onRemoveAt = viewModel::removeEmojiAt,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 6.dp)
                )
            }

            // Bottom Control Deck (reorganized cleanly)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Active Minimizable Sub-Panel
                AnimatedVisibility(
                    visible = state.activePanel != ActivePanel.NONE && !state.isCleanViewfinder,
                    enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 4 }),
                    exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it / 4 })
                ) {
                    when (state.activePanel) {
                        ActivePanel.SETTINGS -> QuickSettingsPanel(state, viewModel)
                        ActivePanel.FOCUS_SCENE -> FocusScenePanel(state, viewModel)
                        ActivePanel.FILTERS -> FiltersPanel(state, viewModel)
                        ActivePanel.EMOJI -> EmojiPanel(viewModel)
                        ActivePanel.STUDIO_LIGHT -> StudioLightPanel(state, viewModel)
                        ActivePanel.BEAUTY -> BeautyPanel(state, viewModel)
                        ActivePanel.MODE_OPTIONS -> ModeOptionsPanel(state, viewModel)
                        ActivePanel.MANUAL_CONTROLS -> ManualControlsPanel(state, viewModel)
                        ActivePanel.MORE_MODES -> MoreModesDrawerPanel(state, viewModel)
                        ActivePanel.NONE -> Unit
                    }
                }

                // Movable & Reorderable Thumbnail Strip for ALL 18 Effects (Home Slot)
                if (!isEffectsStripDetached && state.isEffectsStripVisible && state.activePanel == ActivePanel.NONE && !state.isCleanViewfinder && !state.areBottomBarsMinimized) {
                    MovableEffectsStrip(
                        effects = state.effectOrder,
                        activeEffect = state.activeUnifiedEffect,
                        previewBitmap = state.effectsPreviewBitmap,
                        onSelectEffect = viewModel::selectUnifiedEffect,
                        onMoveEffect = viewModel::moveEffect,
                        onResetOrder = viewModel::resetEffectOrder,
                        onCollapse = viewModel::toggleEffectsStrip,
                        onStripDragDelta = { dy ->
                            isEffectsStripDetached = true
                            effectsStripOffsetY = (shellHeightPx - with(density) { 360.dp.toPx() } + dy)
                                .coerceIn(with(density) { 80.dp.toPx() }, shellHeightPx - with(density) { 210.dp.toPx() })
                        },
                        onStripDragEnd = {},
                        onStripResetPosition = {
                            isEffectsStripDetached = false
                            effectsStripOffsetY = 0f
                        }
                    )
                }

                // Minimizable Toggle Pill for Bottom Control Bars + Quick Reopen Capture Chip
                if (!state.isCleanViewfinder) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f))
                                .border(
                                    1.dp,
                                    if (state.areBottomBarsMinimized) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    CircleShape
                                )
                                .clickable(onClick = viewModel::toggleBottomBarsMinimized)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .semantics {
                                    contentDescription = if (state.areBottomBarsMinimized) "Mostrar barras" else "Minimizar barras"
                                }
                                .testTag("toggle_bottom_bars_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (state.areBottomBarsMinimized) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (state.areBottomBarsMinimized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (state.areBottomBarsMinimized) "Mostrar controles" else "Minimizar barras",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.areBottomBarsMinimized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (state.latestCapture != null) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                                    .clickable(onClick = viewModel::openPreviewModal)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .semantics { contentDescription = "Abrir última captura para zoom, color y 4K" }
                                    .testTag("reopen_capture_review_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Zoom · 4K",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Dedicated Dynamic View Selector + Optional Lateral/Frontal Bar (hidden by default) + Zoom
                AnimatedVisibility(visible = !state.isCleanViewfinder && !state.areBottomBarsMinimized) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DynamicZoomControl(
                            state = state,
                            onExpand = viewModel::expandZoom,
                            onSelectZoom = viewModel::selectZoom
                        )
                        DynamicViewSelectorBar(
                            activeView = state.dynamicViewMode,
                            onSelectView = viewModel::selectDynamicView
                        )
                        if (state.isLensBarVisible) {
                            LensSelectorBar(
                                state = state,
                                onSelectLens = viewModel::selectLensChoice
                            )
                        }
                    }
                }

                // Home Slot for Floating Mode Bar (also minimizable)
                if (!isModeBarDetached && !state.isCleanViewfinder && !state.areBottomBarsMinimized) {
                    FloatingModeBar(
                        state = state,
                        isVertical = false,
                        onSelectMode = viewModel::selectCameraMode,
                        onToggleMore = { viewModel.togglePanel(ActivePanel.MORE_MODES) },
                        onDragDelta = { dx, dy ->
                            isModeBarDetached = true
                            modeBarOffsetX = with(density) { 16.dp.toPx() } + dx
                            modeBarOffsetY = (shellHeightPx - with(density) { 210.dp.toPx() }) + dy
                        },
                        onDragEnd = {},
                        onResetHome = {
                            isModeBarDetached = false
                            isModeBarVertical = false
                        }
                    )
                }

                // Primary Shutter Dock (thumbnail opens In-App Gallery & Editor!)
                PrimaryShutterDock(
                    state = state,
                    onGalleryClick = { viewModel.openGallery(context) },
                    onShutterClick = { handleShutterPress(isRapid = false) },
                    onFlipClick = viewModel::flipCamera
                )
            }
        }

        // 3. DETACHED DRAGGABLE MOVABLE EFFECTS STRIP (repositioned vertically anywhere on viewfinder)
        if (isEffectsStripDetached && state.isEffectsStripVisible && state.activePanel == ActivePanel.NONE && !state.isCleanViewfinder && !state.areBottomBarsMinimized) {
            val minTop = with(density) { 78.dp.toPx() }
            val maxTop = (shellHeightPx - with(density) { 220.dp.toPx() }).coerceAtLeast(minTop)
            val clampedY = effectsStripOffsetY.coerceIn(minTop, maxTop)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, clampedY.roundToInt()) }
                    .padding(horizontal = 12.dp)
            ) {
                MovableEffectsStrip(
                    effects = state.effectOrder,
                    activeEffect = state.activeUnifiedEffect,
                    previewBitmap = state.effectsPreviewBitmap,
                    onSelectEffect = viewModel::selectUnifiedEffect,
                    onMoveEffect = viewModel::moveEffect,
                    onResetOrder = viewModel::resetEffectOrder,
                    onCollapse = {
                        isEffectsStripDetached = false
                        viewModel.toggleEffectsStrip()
                    },
                    onStripDragDelta = { dy ->
                        effectsStripOffsetY = (effectsStripOffsetY + dy).coerceIn(minTop, maxTop)
                    },
                    onStripDragEnd = {
                        if (effectsStripOffsetY > shellHeightPx - with(density) { 310.dp.toPx() }) {
                            isEffectsStripDetached = false
                            effectsStripOffsetY = 0f
                        }
                    },
                    onStripResetPosition = {
                        isEffectsStripDetached = false
                        effectsStripOffsetY = 0f
                    }
                )
            }
        }

        // 4. DETACHED DRAGGABLE FLOATING MODE BAR
        if (isModeBarDetached && !state.isCleanViewfinder && !state.areBottomBarsMinimized) {
            val edgeMargin = with(density) { 12.dp.toPx() }
            val minTop = with(density) { 76.dp.toPx() }
            val maxTop = (shellHeightPx - with(density) { 180.dp.toPx() }).coerceAtLeast(minTop)
            val clampedX = modeBarOffsetX.coerceIn(edgeMargin, (shellWidthPx - with(density) { 120.dp.toPx() }).coerceAtLeast(edgeMargin))
            val clampedY = modeBarOffsetY.coerceIn(minTop, maxTop)

            FloatingModeBar(
                state = state,
                isVertical = isModeBarVertical,
                onSelectMode = viewModel::selectCameraMode,
                onToggleMore = { viewModel.togglePanel(ActivePanel.MORE_MODES) },
                onDragDelta = { dx, dy ->
                    modeBarOffsetX += dx
                    modeBarOffsetY += dy
                    val nearSide = modeBarOffsetX < shellWidthPx * 0.24f || modeBarOffsetX > shellWidthPx * 0.62f
                    isModeBarVertical = nearSide
                },
                onDragEnd = {
                    val nearLeft = modeBarOffsetX < shellWidthPx * 0.28f
                    val nearRight = modeBarOffsetX > shellWidthPx * 0.60f
                    if (nearLeft || nearRight) {
                        isModeBarVertical = true
                        modeBarOffsetX = if (nearLeft) edgeMargin else (shellWidthPx - with(density) { 126.dp.toPx() }).coerceAtLeast(edgeMargin)
                    } else if (modeBarOffsetY > shellHeightPx - with(density) { 260.dp.toPx() }) {
                        isModeBarDetached = false
                        isModeBarVertical = false
                    } else {
                        isModeBarVertical = false
                    }
                },
                onResetHome = {
                    isModeBarDetached = false
                    isModeBarVertical = false
                },
                modifier = Modifier
                    .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                    .then(
                        if (!isModeBarVertical) Modifier.widthIn(max = 360.dp)
                        else Modifier.widthIn(max = 122.dp)
                    )
            )
        }

        // 4B. DRAGGABLE DUAL PiP COMPANION VIEW (when DynamicViewMode.DUAL_PIP is active)
        if (state.dynamicViewMode == DynamicViewMode.DUAL_PIP && !state.isGalleryOpen && !state.isPreviewModalOpen && !state.isCloudSyncOpen) {
            val minX = with(density) { 12.dp.toPx() }
            val maxX = (shellWidthPx - with(density) { 116.dp.toPx() }).coerceAtLeast(minX)
            val minY = with(density) { 78.dp.toPx() }
            val maxY = (shellHeightPx - with(density) { 300.dp.toPx() }).coerceAtLeast(minY)
            val clampedPipX = pipOffsetX.coerceIn(minX, maxX)
            val clampedPipY = pipOffsetY.coerceIn(minY, maxY)

            DualPipCompanionCard(
                state = state,
                onSwapCamera = viewModel::flipCamera,
                onDragDelta = { dx, dy ->
                    pipOffsetX = (pipOffsetX + dx).coerceIn(minX, maxX)
                    pipOffsetY = (pipOffsetY + dy).coerceIn(minY, maxY)
                },
                modifier = Modifier.offset { IntOffset(clampedPipX.roundToInt(), clampedPipY.roundToInt()) }
            )
        }

        // 5. COUNTDOWN TIMER OVERLAY
        CountdownTimerOverlay(
            secondsRemaining = state.countdownSeconds,
            onCancel = viewModel::cancelCountdown
        )

        // 6. CAPTURE PREVIEW & REVIEW MODAL
        AnimatedVisibility(
            visible = state.isPreviewModalOpen && state.latestCapture != null && !state.isGalleryOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            state.latestCapture?.let { capture ->
                CapturePreviewModal(
                    state = state,
                    capture = capture,
                    onClose = viewModel::closePreviewModal,
                    onApplyErase = viewModel::applyAiErase,
                    onUndoErase = viewModel::undoAiErase,
                    onSelectColorPreset = viewModel::selectPostColorPreset,
                    onUpdateEnhancements = viewModel::updatePostEnhancements,
                    onSelectUltraDef = viewModel::selectPostUltraDef,
                    onResetEnhancements = viewModel::resetPostEnhancements,
                    onDelete = viewModel::deleteLatestCapture,
                    onSave = { viewModel.saveLatestCaptureToGallery(context) }
                )
            }
        }

        // 7. IN-APP GALLERY & MULTI-PHOTO EDITOR
        AnimatedVisibility(
            visible = state.isGalleryOpen,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            GalleryOverlay(
                state = state,
                viewModel = viewModel
            )
        }

        // 8. FIREBASE CLOUD SYNC & GOOGLE SIGN-IN OVERLAY
        AnimatedVisibility(
            visible = state.isCloudSyncOpen,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            CloudSyncOverlay(
                cameraState = state,
                onClose = viewModel::closeCloudSync,
                onApplyPreset = viewModel::applyCloudPreset,
                onApplyCloudPreferences = viewModel::applyCloudPreferences,
                onShowMessage = viewModel::showToast
            )
        }
    }
}
