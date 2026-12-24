package com.example.ui.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    private var zoomHideJob: Job? = null
    private var frontFlashJob: Job? = null
    private var countdownJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var prefsAppContext: Context? = null
    private var hasLoadedPrefs = false

    fun attachPreferences(context: Context) {
        val appContext = context.applicationContext
        prefsAppContext = appContext
        if (hasLoadedPrefs) return
        hasLoadedPrefs = true
        viewModelScope.launch {
            val saved = CameraPreferences.settingsFlow(appContext).first()
            _uiState.update { state ->
                state.copy(
                    isGridEnabled = saved.isGridEnabled,
                    isHevcEnabled = saved.isHevcEnabled,
                    isHrMotorEnabled = saved.isHrMotorEnabled,
                    isMirrorSelfie = saved.isMirrorSelfie,
                    isSysSyncEnabled = saved.isSysSyncEnabled,
                    isSmartEraseEnabled = saved.isSmartEraseEnabled,
                    isHistogramEnabled = saved.isHistogramEnabled,
                    isCleanViewfinder = saved.isCleanViewfinder,
                    aspectRatio = saved.aspectRatio,
                    timerMode = saved.timerMode,
                    flashMode = saved.flashMode,
                    photoResolution = saved.photoResolution,
                    videoResolution = saved.videoResolution,
                    selectedLensChoice = saved.selectedLensChoice,
                    isFrontCamera = saved.selectedLensChoice == CameraLensChoice.FRONT,
                    isEffectsStripVisible = saved.isEffectsStripVisible,
                    effectOrder = saved.effectOrder,
                    highResTarget = saved.highResTarget,
                    dynamicViewMode = saved.dynamicViewMode,
                    isBeautyMasterEnabled = saved.isBeautyMasterEnabled,
                    isLensBarVisible = saved.isLensBarVisible,
                    areBottomBarsMinimized = saved.areBottomBarsMinimized,
                    isSideRailsMinimized = saved.isSideRailsMinimized,
                    resolutionBadge = if (state.activeMode.isVideoLike) {
                        saved.videoResolution.badge
                    } else if (saved.highResTarget != HighResTarget.NATIVE) {
                        saved.highResTarget.badge
                    } else {
                        saved.photoResolution.badge
                    }
                )
            }
        }
    }

    private fun persistSettings() {
        val ctx = prefsAppContext ?: return
        val snapshot = _uiState.value
        viewModelScope.launch {
            runCatching { CameraPreferences.save(ctx, snapshot) }
        }
    }

    fun setCameraPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasCameraPermission = granted) }
        if (!granted) {
            showToast("Permiso de cámara denegado · Modo vista previa")
        }
    }

    fun setAudioPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
    }

    fun updateManualSupport(support: Camera2ManualSupport) {
        _uiState.update { it.copy(manualSupport = support) }
    }

    fun updateAvailableLenses(lenses: List<AvailableLensInfo>) {
        _uiState.update { it.copy(availableLenses = lenses) }
    }

    fun toggleMaxQualityEngines() {
        val next = !_uiState.value.isMaxQualityEnginesEnabled
        _uiState.update { it.copy(isMaxQualityEnginesEnabled = next, isHrMotorEnabled = next) }
        showToast(
            if (next) "Máxima resolución y todos los motores activos"
            else "Modo estándar"
        )
        persistSettings()
    }

    fun selectHighResTarget(target: HighResTarget) {
        _uiState.update { state ->
            state.copy(
                highResTarget = target,
                isMaxQualityEnginesEnabled = if (target != HighResTarget.NATIVE) true else state.isMaxQualityEnginesEnabled,
                resolutionBadge = if (state.activeMode.isVideoLike) {
                    state.resolutionBadge
                } else {
                    target.badge
                }
            )
        }
        val msg = when (target) {
            HighResTarget.NATIVE -> "Resolución nativa del sensor"
            HighResTarget.MP_50 -> "Motor 50+ MP activo (Lateral y Frontal)"
            HighResTarget.MP_64 -> "Motor 64 MP activo (Lateral y Frontal)"
            HighResTarget.MP_108 -> "Motor 108 MP activo (Lateral y Frontal)"
        }
        showToast(msg)
        persistSettings()
    }

    fun toggleCleanViewfinder() {
        val next = !_uiState.value.isCleanViewfinder
        _uiState.update {
            it.copy(
                isCleanViewfinder = next,
                dynamicViewMode = if (next) DynamicViewMode.CLEAN else DynamicViewMode.FULL,
                activePanel = if (next) ActivePanel.NONE else it.activePanel
            )
        }
        showToast(if (next) "Vista limpia activada" else "Controles visibles")
        persistSettings()
    }

    fun toggleLensBarVisibility() {
        val next = !_uiState.value.isLensBarVisible
        _uiState.update { it.copy(isLensBarVisible = next) }
        showToast(
            if (next) "Barra Lateral / Frontal visible"
            else "Lateral y Frontal ocultos (cambio interno activo)"
        )
        persistSettings()
    }

    fun toggleBottomBarsMinimized() {
        val next = !_uiState.value.areBottomBarsMinimized
        _uiState.update {
            it.copy(
                areBottomBarsMinimized = next,
                activePanel = if (next) ActivePanel.NONE else it.activePanel
            )
        }
        showToast(if (next) "Barras inferiores minimizadas" else "Barras inferiores visibles")
        persistSettings()
    }

    fun toggleSideRailsMinimized() {
        val next = !_uiState.value.isSideRailsMinimized
        _uiState.update { it.copy(isSideRailsMinimized = next) }
        showToast(if (next) "Barras laterales minimizadas" else "Barras laterales visibles")
        persistSettings()
    }

    fun selectDynamicView(view: DynamicViewMode) {
        _uiState.update { state ->
            when (view) {
                DynamicViewMode.FULL -> state.copy(
                    dynamicViewMode = view,
                    aspectRatio = AspectRatioMode.FULL,
                    isCleanViewfinder = false
                )
                DynamicViewMode.PORTRAIT_3_4 -> state.copy(
                    dynamicViewMode = view,
                    aspectRatio = AspectRatioMode.RATIO_4_3,
                    isCleanViewfinder = false
                )
                DynamicViewMode.CINEMA_16_9 -> state.copy(
                    dynamicViewMode = view,
                    aspectRatio = AspectRatioMode.RATIO_16_9,
                    isCleanViewfinder = false
                )
                DynamicViewMode.SQUARE_1_1 -> state.copy(
                    dynamicViewMode = view,
                    aspectRatio = AspectRatioMode.RATIO_1_1,
                    isCleanViewfinder = false
                )
                DynamicViewMode.DUAL_PIP -> state.copy(
                    dynamicViewMode = view,
                    aspectRatio = AspectRatioMode.FULL,
                    isCleanViewfinder = false
                )
                DynamicViewMode.STUDIO_GRID -> state.copy(
                    dynamicViewMode = view,
                    aspectRatio = AspectRatioMode.FULL,
                    isGridEnabled = true,
                    isHistogramEnabled = true,
                    isCleanViewfinder = false
                )
                DynamicViewMode.CLEAN -> state.copy(
                    dynamicViewMode = view,
                    isCleanViewfinder = true,
                    activePanel = ActivePanel.NONE
                )
            }
        }
        showToast("Vista: ${view.label}")
        persistSettings()
    }

    fun cycleAspectRatio() {
        val all = AspectRatioMode.entries
        val next = all[(all.indexOf(_uiState.value.aspectRatio) + 1) % all.size]
        _uiState.update { it.copy(aspectRatio = next) }
        showToast("Proporción: ${next.label}")
        persistSettings()
    }

    fun selectAspectRatio(mode: AspectRatioMode) {
        _uiState.update { it.copy(aspectRatio = mode) }
        showToast("Proporción: ${mode.label}")
        persistSettings()
    }

    fun cycleTimerMode() {
        val all = TimerMode.entries
        val next = all[(all.indexOf(_uiState.value.timerMode) + 1) % all.size]
        _uiState.update { it.copy(timerMode = next) }
        showToast(if (next == TimerMode.OFF) "Temporizador desactivado" else "Temporizador: ${next.label}")
        persistSettings()
    }

    fun selectTimerMode(mode: TimerMode) {
        _uiState.update { it.copy(timerMode = mode) }
        showToast(if (mode == TimerMode.OFF) "Temporizador desactivado" else "Temporizador: ${mode.label}")
        persistSettings()
    }

    fun startCountdown(seconds: Int, onComplete: () -> Unit) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in seconds downTo 1) {
                _uiState.update { it.copy(countdownSeconds = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(countdownSeconds = 0) }
            onComplete()
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        if (_uiState.value.countdownSeconds > 0) {
            _uiState.update { it.copy(countdownSeconds = 0) }
            showToast("Temporizador cancelado")
        }
    }

    fun startRecordingTimer() {
        recordingTimerJob?.cancel()
        _uiState.update { it.copy(isRecordingVideo = true, recordingSeconds = 0) }
        recordingTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(recordingSeconds = it.recordingSeconds + 1) }
            }
        }
    }

    fun stopRecordingTimer() {
        recordingTimerJob?.cancel()
        _uiState.update { it.copy(isRecordingVideo = false, recordingSeconds = 0) }
    }

    fun onVideoRecorded(context: Context, uri: android.net.Uri?, displayName: String) {
        stopRecordingTimer()
        if (uri != null) {
            showToast("Video MP4 guardado en galería")
            refreshGallery(context)
        } else {
            showToast("Grabación finalizada")
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun cycleFlash() {
        val modes = FlashMode.entries
        val next = modes[(modes.indexOf(_uiState.value.flashMode) + 1) % modes.size]
        _uiState.update { it.copy(flashMode = next) }
        showToast(next.toast)
        persistSettings()
    }

    fun toggleNightMode() {
        val next = !_uiState.value.isNightMode
        _uiState.update { it.copy(isNightMode = next) }
    }

    fun cycleResolutionBadge() {
        val current = _uiState.value.resolutionBadge
        val idx = ResolutionCycle.indexOf(current)
        val next = ResolutionCycle[(idx + 1) % ResolutionCycle.size]
        _uiState.update { it.copy(resolutionBadge = next) }
    }

    fun togglePanel(panel: ActivePanel) {
        _uiState.update { state ->
            val nextPanel = if (state.activePanel == panel) ActivePanel.NONE else panel
            val enableDof = if (nextPanel == ActivePanel.MODE_OPTIONS && panel == ActivePanel.MODE_OPTIONS) {
                true
            } else {
                state.isDofActive
            }
            state.copy(activePanel = nextPanel, isDofActive = enableDof)
        }
    }

    fun closePanel() {
        _uiState.update { it.copy(activePanel = ActivePanel.NONE) }
    }

    // Quick settings toggles
    fun toggleGrid() {
        _uiState.update { it.copy(isGridEnabled = !it.isGridEnabled) }
        persistSettings()
    }

    fun toggleHevc() {
        val next = !_uiState.value.isHevcEnabled
        _uiState.update { it.copy(isHevcEnabled = next) }
        showToast(if (next) "4K HEVC activado" else "4K HEVC desactivado")
        persistSettings()
    }

    fun toggleHrMotor() {
        _uiState.update { it.copy(isHrMotorEnabled = !it.isHrMotorEnabled) }
        persistSettings()
    }

    fun toggleMirrorSelfie() {
        _uiState.update { it.copy(isMirrorSelfie = !it.isMirrorSelfie) }
        persistSettings()
    }

    fun toggleSysSync() {
        val next = !_uiState.value.isSysSyncEnabled
        _uiState.update { it.copy(isSysSyncEnabled = next) }
        showToast(if (next) "Sincronización nativa del sistema activa" else "Sincronización del sistema pausada")
        persistSettings()
    }

    fun toggleSmartErase() {
        val next = !_uiState.value.isSmartEraseEnabled
        _uiState.update { it.copy(isSmartEraseEnabled = next) }
        showToast(if (next) "Borrado IA del sistema activado" else "Borrado IA desactivado")
        persistSettings()
    }

    fun toggleHistogram() {
        val next = !_uiState.value.isHistogramEnabled
        _uiState.update { it.copy(isHistogramEnabled = next) }
        showToast(if (next) "Histograma en vivo activado" else "Histograma oculto")
        persistSettings()
    }

    fun selectPhotoResolution(res: PhotoResolution) {
        _uiState.update { it.copy(photoResolution = res, resolutionBadge = res.badge) }
        showToast("Resolución Foto: ${res.fullName}")
        persistSettings()
    }

    fun selectVideoResolution(res: VideoResolution) {
        _uiState.update { it.copy(videoResolution = res, resolutionBadge = res.badge) }
        showToast("Resolución Video: ${res.fullName}")
        persistSettings()
    }

    // Focus & Scene
    fun selectFocusMode(mode: FocusMode) {
        _uiState.update {
            it.copy(
                focusMode = mode,
                focusPulseNonce = it.focusPulseNonce + 1
            )
        }
    }

    fun selectSceneMode(mode: SceneMode) {
        _uiState.update { state ->
            val night = when (mode) {
                SceneMode.NIGHT_GLAM -> true
                else -> if (state.isNightMode) false else state.isNightMode
            }
            state.copy(sceneMode = mode, isNightMode = night)
        }
        showToast("Escena: ${mode.fullName}")
    }

    // Camera Lens Switching (Trasera / Lateral / Frontal) & Tap-to-Focus
    fun selectLensChoice(choice: CameraLensChoice) {
        val isFront = choice == CameraLensChoice.FRONT
        val lensInfo = _uiState.value.availableLenses.firstOrNull { it.choice == choice }
        _uiState.update {
            it.copy(
                selectedLensChoice = choice,
                isFrontCamera = isFront,
                activeCameraId = lensInfo?.id,
                focusPulseNonce = it.focusPulseNonce + 1,
                continuousZoomRatio = 1.0f,
                zoomOption = ZoomOption.NORMAL
            )
        }
        val nativeLabel = lensInfo?.megapixelsLabel?.takeIf { it.isNotBlank() }
        val target = _uiState.value.highResTarget
        val message = when {
            lensInfo?.isUltraHighResNative == true -> "Cámara ${choice.label} · ${nativeLabel ?: "50+ MP"} Nativo · Motores HD"
            target != HighResTarget.NATIVE && nativeLabel != null -> "Cámara ${choice.label} · $nativeLabel → ${target.label}"
            nativeLabel != null -> "Cámara ${choice.label} · $nativeLabel · Todos los motores"
            else -> "Cámara ${choice.label} · ${target.label}"
        }
        showToast(message)
        persistSettings()
    }

    fun flipCamera() {
        val nextChoice = if (_uiState.value.selectedLensChoice == CameraLensChoice.FRONT) {
            CameraLensChoice.SIDE_AUX
        } else {
            CameraLensChoice.FRONT
        }
        selectLensChoice(nextChoice)
    }

    fun onViewfinderTap(position: androidx.compose.ui.geometry.Offset? = null) {
        if (_uiState.value.countdownSeconds > 0) {
            cancelCountdown()
            return
        }
        _uiState.update {
            it.copy(
                focusPulseNonce = it.focusPulseNonce + 1,
                tapFocusPoint = position
            )
        }
        triggerFrontScreenFlash(isFocusAssist = true)
    }

    fun updateContinuousZoom(ratio: Float) {
        val clamped = ratio.coerceIn(0.8f, 4.0f)
        val nearest = ZoomOption.entries.minByOrNull { kotlin.math.abs(it.multiplier - clamped) }
            ?: ZoomOption.NORMAL
        _uiState.update {
            it.copy(
                continuousZoomRatio = clamped,
                zoomOption = nearest,
                isZoomExpanded = true
            )
        }
        scheduleZoomAutoCollapse()
    }

    private fun triggerFrontScreenFlash(isFocusAssist: Boolean): Boolean {
        val s = _uiState.value
        if (!s.isFrontCamera || s.flashMode == FlashMode.OFF) return false
        frontFlashJob?.cancel()
        _uiState.update {
            it.copy(
                frontFlashIntensity = if (isFocusAssist) 0.35f else 0.90f,
                frontFlashNonce = it.frontFlashNonce + 1
            )
        }
        frontFlashJob = viewModelScope.launch {
            delay(if (isFocusAssist) 160L else 220L)
            _uiState.update { it.copy(frontFlashIntensity = 0f) }
        }
        return true
    }

    // Zoom
    fun expandZoom() {
        _uiState.update { it.copy(isZoomExpanded = true) }
        scheduleZoomAutoCollapse()
    }

    fun selectZoom(option: ZoomOption) {
        _uiState.update {
            it.copy(
                zoomOption = option,
                continuousZoomRatio = option.multiplier,
                isZoomExpanded = true,
                focusPulseNonce = it.focusPulseNonce + 1
            )
        }
        scheduleZoomAutoCollapse()
    }

    private fun scheduleZoomAutoCollapse() {
        zoomHideJob?.cancel()
        zoomHideJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(isZoomExpanded = false) }
        }
    }

    // Modes
    fun selectCameraMode(mode: CameraMode) {
        _uiState.update { state ->
            val newBadge = when {
                mode == CameraMode.SLOW_MO -> "120 FPS"
                mode.isVideoLike -> "60 FPS"
                mode == CameraMode.HI_RES -> "108 MP"
                state.highResTarget != HighResTarget.NATIVE -> state.highResTarget.badge
                else -> "HDR"
            }
            val nextFront = if (mode == CameraMode.SELFIE) true else state.isFrontCamera
            val nextChoice = if (mode == CameraMode.SELFIE) {
                CameraLensChoice.FRONT
            } else {
                state.selectedLensChoice
            }
            val nextPanel = when {
                mode == CameraMode.PORTRAIT || mode == CameraMode.PRO || mode.specialOptions.isNotEmpty() ->
                    ActivePanel.MODE_OPTIONS
                mode == CameraMode.STICKERS -> ActivePanel.EMOJI
                else -> ActivePanel.NONE
            }
            state.copy(
                activeMode = mode,
                activeSpecialOption = mode.specialOptions.firstOrNull().orEmpty(),
                resolutionBadge = newBadge,
                isFrontCamera = nextFront,
                selectedLensChoice = nextChoice,
                activePanel = nextPanel,
                isDofActive = if (mode == CameraMode.PORTRAIT) true else state.isDofActive,
                isRecordingVideo = false
            )
        }
        showToast("Modo: ${mode.id}")
    }

    fun selectSpecialOption(option: String) {
        _uiState.update { it.copy(activeSpecialOption = option) }
    }

    // Unified Effects Strip (ALL effects in one movable, reorderable thumbnail strip)
    fun toggleEffectsStrip() {
        val next = !_uiState.value.isEffectsStripVisible
        _uiState.update { it.copy(isEffectsStripVisible = next) }
        persistSettings()
    }

    fun selectUnifiedEffect(effect: UnifiedEffect) {
        _uiState.update { state ->
            // Reset all effect channels first so only the explicitly chosen effect is active
            val base = state.copy(
                activeUnifiedEffect = effect,
                filterPreset = FilterPreset.ORIGINAL,
                artStyle = ArtStyle.NONE,
                landscapeScene = LandscapeScene.AUTO,
                proEffect = ProEffect.STANDARD,
                isGoldenHourEnabled = false
            )
            when (effect) {
                UnifiedEffect.ORIGINAL -> base
                UnifiedEffect.ROSE_SEDA -> base.copy(filterPreset = FilterPreset.ROSE_SEDA)
                UnifiedEffect.CHAMPAGNE -> base.copy(filterPreset = FilterPreset.CHAMPAGNE)
                UnifiedEffect.NOIR -> base.copy(filterPreset = FilterPreset.NOIR)
                UnifiedEffect.TERCIOPELO -> base.copy(filterPreset = FilterPreset.TERCIOPELO)
                UnifiedEffect.ENSUENO -> base.copy(filterPreset = FilterPreset.ENSUENO)
                UnifiedEffect.PAISAJE -> base.copy(filterPreset = FilterPreset.PAISAJE)
                UnifiedEffect.GOLDEN_HOUR -> base.copy(isGoldenHourEnabled = true)
                UnifiedEffect.PRO_VIVID -> base.copy(proEffect = ProEffect.VIVID)
                UnifiedEffect.PRO_CINEMA -> base.copy(proEffect = ProEffect.CINEMA)
                UnifiedEffect.PRO_MONO -> base.copy(proEffect = ProEffect.MONO)
                UnifiedEffect.WATERCOLOR -> base.copy(artStyle = ArtStyle.WATERCOLOR)
                UnifiedEffect.OIL -> base.copy(artStyle = ArtStyle.OIL)
                UnifiedEffect.SKETCH -> base.copy(artStyle = ArtStyle.SKETCH)
                UnifiedEffect.NEON_POP -> base.copy(artStyle = ArtStyle.NEON_POP)
                UnifiedEffect.VEGETATION -> base.copy(landscapeScene = LandscapeScene.VEGETATION)
                UnifiedEffect.MOUNTAIN -> base.copy(landscapeScene = LandscapeScene.MOUNTAIN)
                UnifiedEffect.BEACH -> base.copy(landscapeScene = LandscapeScene.BEACH)
            }
        }
        showToast(
            if (effect == UnifiedEffect.ORIGINAL) "Sin efecto · Imagen original"
            else "Efecto: ${effect.displayName}"
        )
    }

    fun moveEffect(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val current = state.effectOrder.toMutableList()
            if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
                return@update state
            }
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            state.copy(effectOrder = current)
        }
        persistSettings()
    }

    fun resetEffectOrder() {
        _uiState.update { it.copy(effectOrder = UnifiedEffect.entries) }
        showToast("Orden de efectos restablecido")
        persistSettings()
    }

    fun updateEffectsPreviewBitmap(bitmap: Bitmap) {
        _uiState.update { it.copy(effectsPreviewBitmap = bitmap) }
    }

    // Filters, Art Styles, Landscape, Golden Hour
    fun selectFilter(preset: FilterPreset) {
        val mapped = when (preset) {
            FilterPreset.ORIGINAL -> UnifiedEffect.ORIGINAL
            FilterPreset.ROSE_SEDA -> UnifiedEffect.ROSE_SEDA
            FilterPreset.CHAMPAGNE -> UnifiedEffect.CHAMPAGNE
            FilterPreset.NOIR -> UnifiedEffect.NOIR
            FilterPreset.TERCIOPELO -> UnifiedEffect.TERCIOPELO
            FilterPreset.ENSUENO -> UnifiedEffect.ENSUENO
            FilterPreset.PAISAJE -> UnifiedEffect.PAISAJE
        }
        _uiState.update { it.copy(filterPreset = preset, activeUnifiedEffect = mapped) }
    }

    fun selectArtStyle(style: ArtStyle) {
        val mapped = when (style) {
            ArtStyle.NONE -> UnifiedEffect.ORIGINAL
            ArtStyle.WATERCOLOR -> UnifiedEffect.WATERCOLOR
            ArtStyle.OIL -> UnifiedEffect.OIL
            ArtStyle.SKETCH -> UnifiedEffect.SKETCH
            ArtStyle.NEON_POP -> UnifiedEffect.NEON_POP
        }
        _uiState.update { it.copy(artStyle = style, activeUnifiedEffect = mapped) }
        showToast(if (style == ArtStyle.NONE) "Estilo artístico desactivado" else "Estilo: ${style.label}")
    }

    fun selectLandscapeScene(scene: LandscapeScene) {
        val mapped = when (scene) {
            LandscapeScene.AUTO -> UnifiedEffect.ORIGINAL
            LandscapeScene.VEGETATION -> UnifiedEffect.VEGETATION
            LandscapeScene.MOUNTAIN -> UnifiedEffect.MOUNTAIN
            LandscapeScene.BEACH -> UnifiedEffect.BEACH
        }
        _uiState.update { it.copy(landscapeScene = scene, activeUnifiedEffect = mapped) }
        showToast(if (scene == LandscapeScene.AUTO) "Paisaje IA: Detección automática" else "Paisaje IA: ${scene.label}")
    }

    fun toggleGoldenHour() {
        val next = !_uiState.value.isGoldenHourEnabled
        _uiState.update {
            it.copy(
                isGoldenHourEnabled = next,
                activeUnifiedEffect = if (next) UnifiedEffect.GOLDEN_HOUR else UnifiedEffect.ORIGINAL
            )
        }
        showToast(if (next) "Golden Hour: Temperatura cálida suave" else "Golden Hour desactivado")
    }

    // Studio Lighting
    fun selectStudioLightEffect(effect: StudioLightEffect) {
        _uiState.update { it.copy(studioLightEffect = effect) }
    }

    fun selectStudioLightAngle(angle: StudioLightAngle) {
        _uiState.update { it.copy(studioLightAngle = angle) }
    }

    fun setStudioLightIntensity(value: Int) {
        _uiState.update { it.copy(studioLightIntensity = value.coerceIn(0, 100)) }
    }

    // Beauty Mode Suite (ALL 6 subsystems + Master Switch)
    fun toggleBeautyMaster() {
        val next = !_uiState.value.isBeautyMasterEnabled
        _uiState.update {
            it.copy(
                isBeautyMasterEnabled = next,
                studioLightIntensity = if (next && it.studioLightIntensity == 0) 52 else it.studioLightIntensity,
                isDofActive = if (next) true else false
            )
        }
        showToast(if (next) "Todos los sistemas de belleza activados" else "Modo belleza desactivado")
        persistSettings()
    }

    fun selectBeautyPreset(preset: BeautyPreset) {
        _uiState.update {
            it.copy(
                isBeautyMasterEnabled = true,
                beautyPreset = preset,
                skinSmooth = preset.smooth,
                selfieLight = preset.light,
                skinGlow = preset.glow,
                eyeClarity = preset.eyeClarity,
                faceContour = preset.contour,
                naturalBlush = preset.blush
            )
        }
        showToast("Belleza: ${preset.label}")
        persistSettings()
    }

    fun setSkinSmooth(value: Int) {
        _uiState.update { it.copy(isBeautyMasterEnabled = true, skinSmooth = value.coerceIn(0, 100)) }
    }

    fun setSelfieLight(value: Int) {
        _uiState.update { it.copy(isBeautyMasterEnabled = true, selfieLight = value.coerceIn(0, 100)) }
    }

    fun setSkinGlow(value: Int) {
        _uiState.update { it.copy(isBeautyMasterEnabled = true, skinGlow = value.coerceIn(0, 100)) }
    }

    fun setEyeClarity(value: Int) {
        _uiState.update { it.copy(isBeautyMasterEnabled = true, eyeClarity = value.coerceIn(0, 100)) }
    }

    fun setFaceContour(value: Int) {
        _uiState.update { it.copy(isBeautyMasterEnabled = true, faceContour = value.coerceIn(0, 100)) }
    }

    fun setNaturalBlush(value: Int) {
        _uiState.update { it.copy(isBeautyMasterEnabled = true, naturalBlush = value.coerceIn(0, 100)) }
    }

    fun toggleQuickStudioLight() {
        _uiState.update {
            val enable = it.studioLightIntensity == 0
            it.copy(
                studioLightEffect = if (enable) StudioLightEffect.RING else it.studioLightEffect,
                studioLightIntensity = if (enable) 52 else 0
            )
        }
    }

    fun toggleQuickDof() {
        _uiState.update {
            val enable = !it.isDofActive
            it.copy(isDofActive = enable, portraitBlur = if (enable && it.portraitBlur == 0) 42 else it.portraitBlur)
        }
    }

    // Depth of Field / Portrait
    fun selectDofTarget(target: DofTarget) {
        _uiState.update { it.copy(dofTarget = target, isDofActive = true) }
        showToast("Desenfoque: ${target.label}")
    }

    fun selectPortraitAperture(aperture: String) {
        _uiState.update { it.copy(portraitAperture = aperture, isDofActive = true) }
    }

    fun setPortraitBlur(value: Int) {
        _uiState.update { it.copy(portraitBlur = value.coerceIn(0, 100), isDofActive = true) }
    }

    // Pro Controls & Continuous Manual Sliders
    fun selectProAperture(aperture: String) = _uiState.update { it.copy(proAperture = aperture) }

    fun selectProIso(iso: String) {
        val numeric = iso.toIntOrNull() ?: 100
        _uiState.update { it.copy(proIso = iso, proIsoSlider = numeric.coerceIn(50, 3200)) }
    }

    fun setProIsoSlider(value: Int) {
        val snapped = (value.coerceIn(50, 3200) / 10) * 10
        val safe = snapped.coerceAtLeast(50)
        _uiState.update { it.copy(proIsoSlider = safe, proIso = safe.toString()) }
    }

    fun selectProShutter(shutter: String) {
        val idx = ShutterSpeedSteps.indexOf(shutter).takeIf { it >= 0 } ?: 4
        _uiState.update { it.copy(proShutter = ShutterSpeedSteps[idx], proShutterIndex = idx) }
    }

    fun setProShutterIndex(index: Int) {
        val safe = index.coerceIn(0, ShutterSpeedSteps.lastIndex)
        _uiState.update { it.copy(proShutterIndex = safe, proShutter = ShutterSpeedSteps[safe]) }
    }

    fun selectProWhiteBalance(wb: ProWhiteBalance) {
        _uiState.update {
            it.copy(
                proWhiteBalance = wb,
                proWbKelvin = kelvinForWhiteBalancePreset(wb)
            )
        }
        showToast("Blancos: ${wb.fullName} · ${kelvinForWhiteBalancePreset(wb)}K")
    }

    fun setProWbKelvin(kelvin: Int) {
        val snapped = ((kelvin.coerceIn(2500, 8500) + 25) / 50) * 50
        _uiState.update {
            it.copy(
                proWbKelvin = snapped.coerceIn(2500, 8500),
                proWhiteBalance = ProWhiteBalance.AUTO
            )
        }
    }

    fun setManualFocus(normalized: Float) {
        val safe = normalized.coerceIn(0f, 1f)
        _uiState.update {
            it.copy(
                manualFocusNormalized = safe,
                focusMode = FocusMode.MANUAL
            )
        }
    }

    fun resetManualControls() {
        _uiState.update {
            it.copy(
                proIso = "100",
                proIsoSlider = 100,
                proShutter = "1/250s",
                proShutterIndex = 4,
                proWhiteBalance = ProWhiteBalance.AUTO,
                proWbKelvin = 5500,
                manualFocusNormalized = 0.45f,
                focusMode = FocusMode.EYE_AF
            )
        }
        showToast("Controles manuales en automático")
    }

    fun selectProEffect(fx: ProEffect) {
        _uiState.update { it.copy(proEffect = fx) }
        showToast("Efecto Pro: ${fx.label}")
    }

    // Emoji Stickers
    fun addEmoji(emoji: String) {
        _uiState.update { state ->
            val updated = if (state.emojiStickers.size >= 6) {
                state.emojiStickers.drop(1) + emoji
            } else {
                state.emojiStickers + emoji
            }
            state.copy(emojiStickers = updated)
        }
    }

    fun removeEmojiAt(index: Int) {
        _uiState.update { state ->
            if (index !in state.emojiStickers.indices) state
            else state.copy(emojiStickers = state.emojiStickers.toMutableList().also { it.removeAt(index) })
        }
    }

    fun clearEmojis() {
        _uiState.update { it.copy(emojiStickers = emptyList()) }
    }

    // Horizon Sensor
    fun updateHorizonTilt(degrees: Float) {
        val clamped = degrees.coerceIn(-25f, 25f)
        val snapped = if (kotlin.math.abs(clamped) < 1.5f) 0f else -clamped
        _uiState.update { it.copy(horizonTiltDegrees = snapped) }
    }

    // Capture & Review Pipeline
    fun performCapture(
        context: Context,
        isRapid: Boolean = false,
        capturedBitmap: Bitmap? = null
    ) {
        val s = _uiState.value
        if (s.activeMode.isVideoLike && !isRapid) {
            val nextRec = !s.isRecordingVideo
            _uiState.update { it.copy(isRecordingVideo = nextRec) }
            showToast(if (nextRec) "Grabando ${s.activeMode.shortLabel} · ${s.resolutionBadge}" else "Video guardado en galería")
            return
        }

        val usedFrontFlash = triggerFrontScreenFlash(isFocusAssist = false)
        _uiState.update {
            it.copy(
                shutterFlashNonce = it.shutterFlashNonce + 1,
                focusPulseNonce = if (usedFrontFlash) it.focusPulseNonce + 1 else it.focusPulseNonce
            )
        }

        viewModelScope.launch {
            if (s.highResTarget != HighResTarget.NATIVE) {
                _uiState.update { it.copy(isProcessingHighRes = true) }
            }
            val sourceBitmap = capturedBitmap ?: BitmapFactory.decodeResource(
                context.resources,
                R.drawable.img_viewfinder_portrait
            )
            val flashTag = if (usedFrontFlash) " · Flash Pantalla HD" else ""
            val effectLabel = if (s.hasActiveVisualEffect()) s.activeUnifiedEffect.displayName else "Original"
            val lensLabel = s.selectedLensChoice.label
            val isMirrored = s.isFrontCamera && s.isMirrorSelfie

            // Keep compact raw unfiltered thumbnail for live effect previews
            val previewThumb = runCatching {
                val maxSide = 220
                val scale = (maxSide.toFloat() / maxOf(sourceBitmap.width, sourceBitmap.height)).coerceAtMost(1f)
                val tw = (sourceBitmap.width * scale).toInt().coerceAtLeast(1)
                val th = (sourceBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(sourceBitmap, tw, th, true)
            }.getOrNull()

            // Step 1: Apply color effect ONLY if user explicitly selected one (zero tint otherwise!)
            val effectAppliedBitmap = if (s.hasActiveVisualEffect()) {
                val matrix = buildCombinedColorMatrix(state = s)
                renderFilteredBitmap(sourceBitmap, matrix, false)
            } else {
                sourceBitmap
            }

            // Step 2: Run 50+/64/108 MP high-resolution engine (native pass-through if sensor >= target)
            val effectiveTarget = if (isRapid) HighResTarget.NATIVE else s.highResTarget
            val superRes = SuperResEngine.process(
                source = effectAppliedBitmap,
                target = effectiveTarget,
                applyMirrorHorizontal = isMirrored
            )
            val finalBitmap = superRes.bitmap
            val meta = "$lensLabel · ${superRes.label} (${superRes.width}×${superRes.height})$flashTag · $effectLabel"

            val fileName = "YarolisCam_${System.currentTimeMillis()}.jpg"
            val savedUri = GalleryRepository.savePhotoWithUri(
                context = context,
                bitmap = finalBitmap,
                displayName = fileName,
                softwareLabel = if (superRes.wasNativeSensor) {
                    "Yarolis Cam Pro · Sensor Nativo"
                } else {
                    "Yarolis Cam Pro · Motor ${effectiveTarget.badge}"
                },
                exifComment = superRes.exifNote
            )
            // Keep crisp preview bitmap (up to 1600px long edge) for razor-sharp post-capture zoom
            val sharpPreviewBitmap = runCatching {
                val maxSide = 1600
                if (maxOf(finalBitmap.width, finalBitmap.height) <= maxSide) {
                    finalBitmap
                } else {
                    val scale = maxSide.toFloat() / maxOf(finalBitmap.width, finalBitmap.height)
                    val pw = (finalBitmap.width * scale).toInt().coerceAtLeast(1)
                    val ph = (finalBitmap.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(finalBitmap, pw, ph, true)
                }
            }.getOrNull() ?: finalBitmap

            val photo = CapturedPhoto(
                id = System.currentTimeMillis(),
                uri = savedUri,
                bitmap = sharpPreviewBitmap,
                metaSummary = meta,
                isMirrored = false,
                isSavedToGallery = savedUri != null
            )
            val galleryItem = GalleryItem(
                id = photo.id,
                uri = savedUri,
                bitmap = if (savedUri == null) sharpPreviewBitmap else null,
                displayName = fileName,
                mediaType = MediaType.PHOTO,
                metaSummary = meta
            )
            _uiState.update {
                it.copy(
                    latestCapture = photo,
                    hasPendingReview = true,
                    isPreviewModalOpen = !isRapid,
                    isProcessingHighRes = false,
                    postEnhancements = PostCaptureEnhancements(),
                    effectsPreviewBitmap = previewThumb ?: it.effectsPreviewBitmap,
                    galleryItems = listOf(galleryItem) + it.galleryItems
                )
            }
            if (savedUri != null) {
                refreshGallery(context)
            }
            showToast(
                when {
                    isRapid -> "Captura rápida guardada en galería"
                    usedFrontFlash -> "Flash frontal · ${superRes.label}"
                    else -> "${lensLabel} · ${superRes.label} guardada"
                }
            )
        }
    }

    fun openPreviewModal() {
        if (_uiState.value.latestCapture == null) {
            showToast("Sin capturas aún · Toma una foto")
            return
        }
        _uiState.update { it.copy(isPreviewModalOpen = true) }
    }

    fun closePreviewModal() {
        _uiState.update { it.copy(isPreviewModalOpen = false) }
    }

    fun applyAiErase(target: AiEraseTarget) {
        _uiState.update { state ->
            val capture = state.latestCapture ?: return@update state
            state.copy(latestCapture = capture.copy(appliedEraseTarget = target))
        }
        showToast("Borrado IA: ${target.label} eliminado")
    }

    fun undoAiErase() {
        _uiState.update { state ->
            val capture = state.latestCapture ?: return@update state
            state.copy(latestCapture = capture.copy(appliedEraseTarget = null))
        }
        showToast("Borrado IA deshecho")
    }

    fun deleteLatestCapture() {
        _uiState.update {
            it.copy(
                latestCapture = null,
                hasPendingReview = false,
                isPreviewModalOpen = false
            )
        }
        showToast("Foto eliminada")
    }

    fun selectPostColorPreset(preset: PostColorPreset) {
        _uiState.update { state ->
            state.copy(
                postEnhancements = state.postEnhancements.copy(
                    preset = preset,
                    vibrance = preset.vibrance,
                    contrast = preset.contrast,
                    clarity = preset.clarity,
                    warmth = preset.warmth,
                    brightness = preset.brightness
                )
            )
        }
    }

    fun updatePostEnhancements(transform: (PostCaptureEnhancements) -> PostCaptureEnhancements) {
        _uiState.update { state ->
            state.copy(postEnhancements = transform(state.postEnhancements))
        }
    }

    fun selectPostUltraDef(mode: UltraDefinitionMode) {
        _uiState.update { state ->
            state.copy(postEnhancements = state.postEnhancements.copy(ultraDefMode = mode))
        }
    }

    fun resetPostEnhancements() {
        _uiState.update { it.copy(postEnhancements = PostCaptureEnhancements()) }
        showToast("Mejoras restablecidas")
    }

    fun saveLatestCaptureToGallery(context: Context) {
        val state = _uiState.value
        val capture = state.latestCapture ?: return
        val enhancements = state.postEnhancements
        val hasErase = capture.appliedEraseTarget != null

        // If no post-capture edits were made and already saved during capture, just close cleanly
        if (!enhancements.hasChanges && !hasErase && capture.isSavedToGallery) {
            _uiState.update {
                it.copy(
                    isPreviewModalOpen = false,
                    hasPendingReview = false
                )
            }
            showToast("Foto confirmada en galería")
            return
        }

        _uiState.update { it.copy(isSavingEnhancedCapture = true) }
        viewModelScope.launch {
            val base: Bitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val decodedFromUri = capture.uri?.let { uri ->
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                decodedFromUri ?: capture.bitmap
            }
            if (base != null) {
                val colorMatrix = buildPostEnhanceColorMatrix(
                    enhancements = enhancements,
                    extraErasePolish = hasErase
                )
                val colorApplied = renderFilteredBitmap(base, colorMatrix, capture.isMirrored)
                val ultraRes = SuperResEngine.processUltraDefinition(
                    source = colorApplied,
                    mode = enhancements.ultraDefMode,
                    clarityPercent = enhancements.clarity,
                    applyMirrorHorizontal = false
                )
                val finalOut = ultraRes.bitmap
                val defTag = if (enhancements.ultraDefMode != UltraDefinitionMode.NATIVE) {
                    " · ${enhancements.ultraDefMode.label}"
                } else ""
                val colorTag = if (enhancements.vibrance > 0 || enhancements.contrast > 0 || enhancements.warmth != 0 || enhancements.brightness != 0) {
                    " · Color Realzado"
                } else ""
                val name = "YarolisCam_${enhancements.ultraDefMode.badge}_${System.currentTimeMillis()}.jpg"
                val savedUri = GalleryRepository.savePhotoWithUri(
                    context = context,
                    bitmap = finalOut,
                    displayName = name,
                    softwareLabel = "Yarolis Cam Pro · ${enhancements.ultraDefMode.label}",
                    exifComment = "${ultraRes.exifNote}$colorTag"
                )
                val updatedMeta = "${capture.metaSummary}$defTag$colorTag"
                val previewCopy = runCatching {
                    val maxSide = 1600
                    if (maxOf(finalOut.width, finalOut.height) <= maxSide) finalOut
                    else {
                        val s = maxSide.toFloat() / maxOf(finalOut.width, finalOut.height)
                        Bitmap.createScaledBitmap(
                            finalOut,
                            (finalOut.width * s).toInt().coerceAtLeast(1),
                            (finalOut.height * s).toInt().coerceAtLeast(1),
                            true
                        )
                    }
                }.getOrNull() ?: capture.bitmap

                val newItem = GalleryItem(
                    id = System.currentTimeMillis(),
                    uri = savedUri,
                    bitmap = if (savedUri == null) previewCopy else null,
                    displayName = name,
                    mediaType = MediaType.PHOTO,
                    metaSummary = updatedMeta
                )
                _uiState.update {
                    it.copy(
                        isSavingEnhancedCapture = false,
                        isPreviewModalOpen = false,
                        hasPendingReview = false,
                        latestCapture = capture.copy(
                            uri = savedUri ?: capture.uri,
                            bitmap = previewCopy,
                            metaSummary = updatedMeta,
                            isSavedToGallery = savedUri != null
                        ),
                        postEnhancements = PostCaptureEnhancements(),
                        galleryItems = listOf(newItem) + it.galleryItems
                    )
                }
                if (savedUri != null) {
                    refreshGallery(context)
                    showToast("Guardada (${ultraRes.width}×${ultraRes.height})$defTag")
                } else {
                    showToast("Mejora aplicada en vista previa")
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSavingEnhancedCapture = false,
                        isPreviewModalOpen = false,
                        hasPendingReview = false
                    )
                }
                showToast("Guardada en galería")
            }
        }
    }

    // In-App Gallery & Multi-Photo Editor
    fun openGallery(context: Context) {
        _uiState.update { it.copy(isGalleryOpen = true, isPreviewModalOpen = false, hasPendingReview = false) }
        refreshGallery(context)
    }

    fun closeGallery() {
        _uiState.update { it.copy(isGalleryOpen = false, selectedEditorItem = null) }
    }

    fun refreshGallery(context: Context) {
        viewModelScope.launch {
            val mediaStoreItems = GalleryRepository.loadSavedMedia(context)
            _uiState.update { state ->
                val sessionInMemory = state.galleryItems.filter { it.uri == null && it.bitmap != null }
                state.copy(galleryItems = (sessionInMemory + mediaStoreItems).distinctBy { it.uri ?: it.id })
            }
        }
    }

    fun setGalleryFilter(tab: GalleryFilterTab) {
        _uiState.update { it.copy(galleryFilter = tab) }
    }

    fun importExternalPhoto(context: Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val bitmap = GalleryRepository.decodeBitmapFromUri(context, uri)
            val exifSummary = GalleryRepository.readExifSummary(context, uri) ?: "Importada"
            val item = GalleryItem(
                id = System.currentTimeMillis(),
                uri = uri,
                bitmap = bitmap,
                displayName = "Importada_${System.currentTimeMillis() % 10000}.jpg",
                mediaType = MediaType.PHOTO,
                metaSummary = exifSummary
            )
            _uiState.update {
                it.copy(
                    galleryItems = listOf(item) + it.galleryItems,
                    selectedEditorItem = item,
                    editorAdjustments = EditorAdjustments(),
                    geminiAnalysisState = GeminiUiState.Idle
                )
            }
        }
    }

    fun openEditor(item: GalleryItem) {
        _uiState.update {
            it.copy(
                selectedEditorItem = item,
                editorAdjustments = EditorAdjustments(),
                geminiAnalysisState = GeminiUiState.Idle
            )
        }
        val ctx = prefsAppContext ?: return
        val uri = item.uri
        if (item.mediaType == MediaType.PHOTO && uri != null) {
            viewModelScope.launch {
                val exif = GalleryRepository.readExifSummary(ctx, uri)
                if (!exif.isNullOrBlank()) {
                    _uiState.update { state ->
                        val current = state.selectedEditorItem
                        if (current?.id == item.id) {
                            state.copy(selectedEditorItem = current.copy(metaSummary = exif))
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun closeEditor() {
        _uiState.update { it.copy(selectedEditorItem = null, geminiAnalysisState = GeminiUiState.Idle) }
    }

    fun openCloudSync() {
        _uiState.update { it.copy(isCloudSyncOpen = true, activePanel = ActivePanel.NONE) }
    }

    fun closeCloudSync() {
        _uiState.update { it.copy(isCloudSyncOpen = false) }
    }

    fun applyCloudPreset(preset: com.example.ui.cloud.CloudPreset) {
        val filter = preset.resolveFilterPreset()
        val mappedUnified = when (filter) {
            FilterPreset.ORIGINAL -> UnifiedEffect.ORIGINAL
            FilterPreset.ROSE_SEDA -> UnifiedEffect.ROSE_SEDA
            FilterPreset.CHAMPAGNE -> UnifiedEffect.CHAMPAGNE
            FilterPreset.NOIR -> UnifiedEffect.NOIR
            FilterPreset.TERCIOPELO -> UnifiedEffect.TERCIOPELO
            FilterPreset.ENSUENO -> UnifiedEffect.ENSUENO
            FilterPreset.PAISAJE -> UnifiedEffect.PAISAJE
        }
        _uiState.update { state ->
            state.copy(
                filterPreset = filter,
                activeUnifiedEffect = mappedUnified,
                proIsoSlider = preset.iso.toInt().coerceIn(50, 3200),
                proWbKelvin = preset.wbKelvin.toInt().coerceIn(2500, 8500),
                editorAdjustments = state.editorAdjustments.copy(
                    filterPreset = filter,
                    brightness = preset.brightness.toFloat().coerceIn(-0.4f, 0.4f),
                    contrast = preset.contrast.toFloat().coerceIn(0.6f, 1.6f),
                    saturation = preset.saturation.toFloat().coerceIn(0.0f, 2.0f),
                    warmth = preset.warmth.toFloat().coerceIn(-1.0f, 1.0f),
                    vignette = preset.vignette.toFloat().coerceIn(0.0f, 0.75f)
                ),
                isCloudSyncOpen = false
            )
        }
        showToast("Preset aplicado: ${preset.name}")
    }

    fun applyCloudPreferences(prefs: com.example.ui.cloud.CloudPreferences) {
        val photoRes = prefs.resolvePhotoResolution()
        val videoRes = prefs.resolveVideoResolution()
        _uiState.update { state ->
            state.copy(
                isGridEnabled = prefs.gridEnabled,
                isHevcEnabled = prefs.hevcEnabled,
                isHrMotorEnabled = prefs.hrMotorEnabled,
                isMirrorSelfie = prefs.mirrorSelfie,
                isHistogramEnabled = prefs.histogramEnabled,
                isCleanViewfinder = prefs.cleanViewfinder,
                aspectRatio = prefs.resolveAspectRatio(),
                timerMode = prefs.resolveTimerMode(),
                photoResolution = photoRes,
                videoResolution = videoRes,
                resolutionBadge = if (state.activeMode.isVideoLike) videoRes.badge else photoRes.badge
            )
        }
        persistSettings()
    }

    fun analyzeEditorPhotoWithGemini(context: Context) {
        val item = _uiState.value.selectedEditorItem ?: return
        if (item.mediaType != MediaType.PHOTO) return
        _uiState.update { it.copy(geminiAnalysisState = GeminiUiState.Loading) }
        viewModelScope.launch {
            val bitmap = item.bitmap ?: item.uri?.let { GalleryRepository.decodeBitmapFromUri(context, it) }
            if (bitmap == null) {
                _uiState.update {
                    it.copy(geminiAnalysisState = GeminiUiState.Error("No se pudo leer la imagen para analizar."))
                }
                return@launch
            }
            val result = GeminiPhotoAssistant.analyzePhoto(bitmap)
            result.fold(
                onSuccess = { analysis ->
                    _uiState.update { it.copy(geminiAnalysisState = GeminiUiState.Success(analysis)) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            geminiAnalysisState = GeminiUiState.Error(
                                error.localizedMessage ?: "No se pudo completar el análisis con Gemini."
                            )
                        )
                    }
                }
            )
        }
    }

    fun applyGeminiSuggestedAdjustments() {
        val success = _uiState.value.geminiAnalysisState as? GeminiUiState.Success ?: return
        val a = success.analysis
        _uiState.update { state ->
            state.copy(
                editorAdjustments = state.editorAdjustments.copy(
                    filterPreset = a.recommendedFilter,
                    brightness = a.brightness,
                    contrast = a.contrast,
                    saturation = a.saturation,
                    warmth = a.warmth,
                    vignette = a.vignette
                )
            )
        }
        showToast("Ajustes de Gemini aplicados (${a.recommendedFilter.shortLabel})")
    }

    fun updateEditorAdjustments(transform: (EditorAdjustments) -> EditorAdjustments) {
        _uiState.update { it.copy(editorAdjustments = transform(it.editorAdjustments)) }
    }

    fun resetEditorAdjustments() {
        _uiState.update { it.copy(editorAdjustments = EditorAdjustments()) }
        showToast("Ajustes restablecidos")
    }

    fun saveEditedCopy(context: Context) {
        val state = _uiState.value
        val item = state.selectedEditorItem ?: return
        val adj = state.editorAdjustments
        _uiState.update { it.copy(isSavingEditorCopy = true) }
        viewModelScope.launch {
            val source = item.bitmap ?: item.uri?.let { GalleryRepository.decodeBitmapFromUri(context, it) }
            if (source != null) {
                val edited = GalleryRepository.renderEditedBitmap(source, adj)
                val name = "YarolisEdit_${System.currentTimeMillis()}.jpg"
                val uri = GalleryRepository.savePhotoWithUri(context, edited, name)
                val copyItem = GalleryItem(
                    id = System.currentTimeMillis(),
                    uri = uri,
                    bitmap = if (uri == null) edited else null,
                    displayName = name,
                    mediaType = MediaType.PHOTO,
                    metaSummary = "Editada"
                )
                _uiState.update {
                    it.copy(
                        galleryItems = listOf(copyItem) + it.galleryItems,
                        selectedEditorItem = null,
                        isSavingEditorCopy = false
                    )
                }
                showToast("Copia editada guardada")
                if (uri != null) refreshGallery(context)
            } else {
                _uiState.update { it.copy(isSavingEditorCopy = false) }
                showToast("No se pudo abrir la imagen")
            }
        }
    }

    fun deleteGalleryItem(context: Context, item: GalleryItem) {
        viewModelScope.launch {
            GalleryRepository.deleteMediaItem(context, item)
            _uiState.update { state ->
                state.copy(
                    galleryItems = state.galleryItems.filterNot { it.id == item.id },
                    selectedEditorItem = if (state.selectedEditorItem?.id == item.id) null else state.selectedEditorItem
                )
            }
            showToast("Elemento eliminado")
        }
    }
}
