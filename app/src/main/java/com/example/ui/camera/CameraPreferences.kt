package com.example.ui.camera

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.cameraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "yarolis_cam_prefs"
)

data class PersistedCameraSettings(
    val isGridEnabled: Boolean,
    val isHevcEnabled: Boolean,
    val isHrMotorEnabled: Boolean,
    val isMirrorSelfie: Boolean,
    val isSysSyncEnabled: Boolean,
    val isSmartEraseEnabled: Boolean,
    val isHistogramEnabled: Boolean,
    val isCleanViewfinder: Boolean,
    val aspectRatio: AspectRatioMode,
    val timerMode: TimerMode,
    val flashMode: FlashMode,
    val photoResolution: PhotoResolution,
    val videoResolution: VideoResolution,
    val selectedLensChoice: CameraLensChoice,
    val isEffectsStripVisible: Boolean,
    val effectOrder: List<UnifiedEffect>,
    val highResTarget: HighResTarget,
    val dynamicViewMode: DynamicViewMode,
    val isBeautyMasterEnabled: Boolean,
    val isLensBarVisible: Boolean,
    val areBottomBarsMinimized: Boolean,
    val isSideRailsMinimized: Boolean
)

/**
 * Persists user camera settings locally using Jetpack DataStore Preferences.
 */
object CameraPreferences {

    private val KEY_GRID = booleanPreferencesKey("is_grid_enabled")
    private val KEY_HEVC = booleanPreferencesKey("is_hevc_enabled")
    private val KEY_HR_MOTOR = booleanPreferencesKey("is_hr_motor_enabled")
    private val KEY_MIRROR_SELFIE = booleanPreferencesKey("is_mirror_selfie")
    private val KEY_SYS_SYNC = booleanPreferencesKey("is_sys_sync_enabled")
    private val KEY_SMART_ERASE = booleanPreferencesKey("is_smart_erase_enabled")
    private val KEY_HISTOGRAM = booleanPreferencesKey("is_histogram_enabled")
    private val KEY_CLEAN_VIEWFINDER = booleanPreferencesKey("is_clean_viewfinder")
    private val KEY_ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
    private val KEY_TIMER_MODE = stringPreferencesKey("timer_mode")
    private val KEY_FLASH_MODE = stringPreferencesKey("flash_mode")
    private val KEY_PHOTO_RES = stringPreferencesKey("photo_resolution")
    private val KEY_VIDEO_RES = stringPreferencesKey("video_resolution")
    private val KEY_LENS_CHOICE = stringPreferencesKey("selected_lens_choice")
    private val KEY_EFFECTS_VISIBLE = booleanPreferencesKey("is_effects_strip_visible")
    private val KEY_EFFECT_ORDER = stringPreferencesKey("effect_order")
    private val KEY_HIGH_RES_TARGET = stringPreferencesKey("high_res_target")
    private val KEY_DYNAMIC_VIEW = stringPreferencesKey("dynamic_view_mode")
    private val KEY_BEAUTY_MASTER = booleanPreferencesKey("is_beauty_master_enabled")
    private val KEY_LENS_BAR_VISIBLE = booleanPreferencesKey("is_lens_bar_visible")
    private val KEY_BOTTOM_BARS_MIN = booleanPreferencesKey("are_bottom_bars_minimized")
    private val KEY_SIDE_RAILS_MIN = booleanPreferencesKey("is_side_rails_minimized")

    fun settingsFlow(context: Context, defaults: CameraUiState = CameraUiState()): Flow<PersistedCameraSettings> {
        return context.cameraDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val rawOrder = prefs[KEY_EFFECT_ORDER]
                val parsedOrder = if (rawOrder.isNullOrBlank()) {
                    UnifiedEffect.entries
                } else {
                    val saved = rawOrder.split(",")
                        .mapNotNull { token ->
                            runCatching { enumValueOf<UnifiedEffect>(token.trim()) }.getOrNull()
                        }
                        .distinct()
                    val missing = UnifiedEffect.entries.filterNot { it in saved }
                    saved + missing
                }
                PersistedCameraSettings(
                    isGridEnabled = prefs[KEY_GRID] ?: defaults.isGridEnabled,
                    isHevcEnabled = prefs[KEY_HEVC] ?: defaults.isHevcEnabled,
                    isHrMotorEnabled = prefs[KEY_HR_MOTOR] ?: defaults.isHrMotorEnabled,
                    isMirrorSelfie = prefs[KEY_MIRROR_SELFIE] ?: defaults.isMirrorSelfie,
                    isSysSyncEnabled = prefs[KEY_SYS_SYNC] ?: defaults.isSysSyncEnabled,
                    isSmartEraseEnabled = prefs[KEY_SMART_ERASE] ?: defaults.isSmartEraseEnabled,
                    isHistogramEnabled = prefs[KEY_HISTOGRAM] ?: defaults.isHistogramEnabled,
                    isCleanViewfinder = prefs[KEY_CLEAN_VIEWFINDER] ?: defaults.isCleanViewfinder,
                    aspectRatio = enumOrDefault(prefs[KEY_ASPECT_RATIO], defaults.aspectRatio),
                    timerMode = enumOrDefault(prefs[KEY_TIMER_MODE], defaults.timerMode),
                    flashMode = enumOrDefault(prefs[KEY_FLASH_MODE], defaults.flashMode),
                    photoResolution = enumOrDefault(prefs[KEY_PHOTO_RES], defaults.photoResolution),
                    videoResolution = enumOrDefault(prefs[KEY_VIDEO_RES], defaults.videoResolution),
                    selectedLensChoice = enumOrDefault(prefs[KEY_LENS_CHOICE], defaults.selectedLensChoice),
                    isEffectsStripVisible = prefs[KEY_EFFECTS_VISIBLE] ?: defaults.isEffectsStripVisible,
                    effectOrder = parsedOrder,
                    highResTarget = enumOrDefault(prefs[KEY_HIGH_RES_TARGET], defaults.highResTarget),
                    dynamicViewMode = enumOrDefault(prefs[KEY_DYNAMIC_VIEW], defaults.dynamicViewMode),
                    isBeautyMasterEnabled = prefs[KEY_BEAUTY_MASTER] ?: defaults.isBeautyMasterEnabled,
                    isLensBarVisible = prefs[KEY_LENS_BAR_VISIBLE] ?: defaults.isLensBarVisible,
                    areBottomBarsMinimized = prefs[KEY_BOTTOM_BARS_MIN] ?: defaults.areBottomBarsMinimized,
                    isSideRailsMinimized = prefs[KEY_SIDE_RAILS_MIN] ?: defaults.isSideRailsMinimized
                )
            }
    }

    suspend fun save(context: Context, state: CameraUiState) {
        context.cameraDataStore.edit { prefs ->
            prefs[KEY_GRID] = state.isGridEnabled
            prefs[KEY_HEVC] = state.isHevcEnabled
            prefs[KEY_HR_MOTOR] = state.isHrMotorEnabled
            prefs[KEY_MIRROR_SELFIE] = state.isMirrorSelfie
            prefs[KEY_SYS_SYNC] = state.isSysSyncEnabled
            prefs[KEY_SMART_ERASE] = state.isSmartEraseEnabled
            prefs[KEY_HISTOGRAM] = state.isHistogramEnabled
            prefs[KEY_CLEAN_VIEWFINDER] = state.isCleanViewfinder
            prefs[KEY_ASPECT_RATIO] = state.aspectRatio.name
            prefs[KEY_TIMER_MODE] = state.timerMode.name
            prefs[KEY_FLASH_MODE] = state.flashMode.name
            prefs[KEY_PHOTO_RES] = state.photoResolution.name
            prefs[KEY_VIDEO_RES] = state.videoResolution.name
            prefs[KEY_LENS_CHOICE] = state.selectedLensChoice.name
            prefs[KEY_EFFECTS_VISIBLE] = state.isEffectsStripVisible
            prefs[KEY_EFFECT_ORDER] = state.effectOrder.joinToString(",") { it.name }
            prefs[KEY_HIGH_RES_TARGET] = state.highResTarget.name
            prefs[KEY_DYNAMIC_VIEW] = state.dynamicViewMode.name
            prefs[KEY_BEAUTY_MASTER] = state.isBeautyMasterEnabled
            prefs[KEY_LENS_BAR_VISIBLE] = state.isLensBarVisible
            prefs[KEY_BOTTOM_BARS_MIN] = state.areBottomBarsMinimized
            prefs[KEY_SIDE_RAILS_MIN] = state.isSideRailsMinimized
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
