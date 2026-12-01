package com.blackholelab.app.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blackholelab.app.data.BlackHolePreset
import com.blackholelab.app.data.BlackHolePresets
import com.blackholelab.app.data.GuidedLessonId
import com.blackholelab.app.data.SettingsRepository
import com.blackholelab.app.export.FrameSaver
import com.blackholelab.app.export.SavedFrameResult
import com.blackholelab.app.model.ActiveSliderControl
import com.blackholelab.app.model.AppDestination
import com.blackholelab.app.model.AppearanceParams
import com.blackholelab.app.model.CameraState
import com.blackholelab.app.model.CompareState
import com.blackholelab.app.model.PinSnapshot
import com.blackholelab.app.model.RenderQuality
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.physics.KerrPhysics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI

data class MainUiState(
    val destination: AppDestination = AppDestination.EXPLORE,
    val scene: SceneState = BlackHolePresets.NON_SPINNING_REFERENCE.scene,
    val activePresetId: String = BlackHolePresets.ID_NON_SPINNING,
    val activeLesson: GuidedLessonId? = null,
    val compare: CompareState = CompareState(),
    val activeSlider: ActiveSliderControl? = null,
    val showControlsSheet: Boolean = false,
    val showReadoutsExpanded: Boolean = false,
    val showInfoDialog: Boolean = false,
    val showFps: Boolean = false,
    val fps: Float = 0f,
    val uiVisible: Boolean = true,
    val isInteracting: Boolean = false,
    val isSavingFrame: Boolean = false,
    val savedFrame: SavedFrameResult? = null,
    val saveError: String? = null,
    val renderError: String? = null
)

class BlackHoleViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val persisted = settingsRepository.settingsFlow.first()
            _uiState.update {
                it.copy(
                    scene = persisted.scene,
                    activePresetId = persisted.activePresetId
                )
            }
        }
    }

    private fun schedulePersist() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(300L)
            val current = _uiState.value
            settingsRepository.save(current.scene, current.activePresetId)
        }
    }

    suspend fun flushSettingsNow() {
        saveJob?.cancel()
        val current = _uiState.value
        settingsRepository.save(current.scene, current.activePresetId)
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update {
            it.copy(
                destination = destination,
                showControlsSheet = false,
                activeSlider = if (destination == AppDestination.EXPLORE) it.activeSlider else null
            )
        }
    }

    fun toggleUiVisibility() {
        _uiState.update { state ->
            if (state.activeSlider != null || state.showControlsSheet || state.compare.isActive) {
                state
            } else {
                state.copy(uiVisible = !state.uiVisible, showReadoutsExpanded = false)
            }
        }
    }

    fun setUiVisible(visible: Boolean) {
        _uiState.update { it.copy(uiVisible = visible) }
    }

    fun setInteracting(interacting: Boolean) {
        _uiState.update { it.copy(isInteracting = interacting) }
    }

    fun orbitCamera(deltaYawRad: Float, deltaPitchRad: Float) {
        _uiState.update { state ->
            if (state.compare.isActive) return@update state
            val twoPi = (2.0 * PI).toFloat()
            val newYaw = (state.scene.camera.yawRad + deltaYawRad) % twoPi
            val newPitch = (state.scene.camera.pitchRad + deltaPitchRad)
                .coerceIn(CameraState.MIN_PITCH_RAD, CameraState.MAX_PITCH_RAD)
            state.copy(
                scene = state.scene.copy(
                    camera = state.scene.camera.copy(yawRad = newYaw, pitchRad = newPitch)
                )
            )
        }
        schedulePersist()
    }

    fun zoomCamera(zoomFactor: Float) {
        _uiState.update { state ->
            if (state.compare.isActive) return@update state
            val safeFactor = zoomFactor.coerceIn(0.75f, 1.35f)
            val newDist = (state.scene.camera.distanceRg / safeFactor)
                .coerceIn(CameraState.MIN_DISTANCE_RG, CameraState.MAX_DISTANCE_RG)
            state.copy(
                scene = state.scene.copy(
                    camera = state.scene.camera.copy(distanceRg = newDist)
                )
            )
        }
        schedulePersist()
    }

    fun resetCamera() {
        _uiState.update { state ->
            if (state.compare.isActive) return@update state
            val presetCamera = BlackHolePresets.findById(state.activePresetId)?.scene?.camera
                ?: CameraState.DEFAULT
            state.copy(scene = state.scene.copy(camera = presetCamera))
        }
        schedulePersist()
    }

    fun togglePause() {
        _uiState.update { state ->
            state.copy(scene = state.scene.copy(isPaused = !state.scene.isPaused))
        }
    }

    fun openControlsSheet() {
        _uiState.update {
            it.copy(
                showControlsSheet = true,
                activeSlider = null,
                showReadoutsExpanded = false,
                uiVisible = true
            )
        }
    }

    fun closeControlsSheet() {
        _uiState.update { it.copy(showControlsSheet = false) }
    }

    fun openFullscreenSlider(control: ActiveSliderControl) {
        _uiState.update {
            it.copy(
                showControlsSheet = false,
                activeSlider = control,
                showReadoutsExpanded = false,
                uiVisible = true
            )
        }
    }

    fun closeFullscreenSlider() {
        _uiState.update { it.copy(activeSlider = null) }
    }

    fun toggleReadoutsExpanded() {
        _uiState.update { it.copy(showReadoutsExpanded = !it.showReadoutsExpanded) }
    }

    fun setShowInfoDialog(show: Boolean) {
        _uiState.update { it.copy(showInfoDialog = show) }
    }

    fun toggleShowFps() {
        _uiState.update { it.copy(showFps = !it.showFps) }
    }

    fun updateFps(fps: Float) {
        _uiState.update { it.copy(fps = fps) }
    }

    fun setRenderError(message: String) {
        _uiState.update { it.copy(renderError = message) }
    }

    // --- Presets & Guided Lessons (Stage 3) ---

    fun applyPreset(preset: BlackHolePreset, navigateToExplore: Boolean = true) {
        _uiState.update { state ->
            state.copy(
                destination = if (navigateToExplore) AppDestination.EXPLORE else state.destination,
                scene = preset.scene.copy(
                    appearance = preset.scene.appearance.copy(
                        quality = state.scene.appearance.quality,
                        reducedMotion = state.scene.appearance.reducedMotion
                    )
                ),
                activePresetId = preset.id,
                activeLesson = null,
                compare = CompareState(),
                activeSlider = null,
                showControlsSheet = false,
                uiVisible = true
            )
        }
        schedulePersist()
    }

    fun resetToActivePreset() {
        val preset = BlackHolePresets.findById(_uiState.value.activePresetId)
            ?: BlackHolePresets.NON_SPINNING_REFERENCE
        applyPreset(preset, navigateToExplore = false)
    }

    /**
     * Lesson 1 ("Move the inner edge"): starts at zero spin, pins a baseline,
     * and opens the fullscreen Spin slider so the viewer can watch r_ISCO and the disk edge shrink.
     */
    fun startLessonMoveInnerEdge() {
        val baseline = BlackHolePresets.NON_SPINNING_REFERENCE.scene
        val snap = PinSnapshot(scene = baseline, animationTimeSec = 1.5f)
        _uiState.update { state ->
            state.copy(
                destination = AppDestination.EXPLORE,
                scene = baseline.copy(
                    appearance = baseline.appearance.copy(
                        quality = state.scene.appearance.quality,
                        reducedMotion = state.scene.appearance.reducedMotion
                    )
                ),
                activePresetId = BlackHolePresets.ID_NON_SPINNING,
                activeLesson = GuidedLessonId.MOVE_INNER_EDGE,
                compare = CompareState(
                    isActive = true,
                    snapshot = snap,
                    dividerFraction = 0.5f
                ),
                activeSlider = ActiveSliderControl.SPIN,
                showControlsSheet = false,
                uiVisible = true
            )
        }
        schedulePersist()
    }

    fun startLessonCatchOrEscape() {
        _uiState.update {
            it.copy(
                destination = AppDestination.PLAYGROUND,
                activeLesson = GuidedLessonId.CATCH_OR_ESCAPE,
                showControlsSheet = false,
                activeSlider = null
            )
        }
    }

    fun exitLessonReturnToExplore() {
        _uiState.update { state ->
            state.copy(
                destination = AppDestination.EXPLORE,
                activeLesson = null,
                compare = CompareState(),
                activeSlider = null
            )
        }
    }

    // --- Save Frame (Stage 3) ---

    fun onSaveFrameStarted() {
        _uiState.update { it.copy(isSavingFrame = true, saveError = null, savedFrame = null) }
    }

    fun onCapturedBitmapReady(result: Result<Bitmap>) {
        result.fold(
            onSuccess = { bitmap ->
                viewModelScope.launch {
                    val saved = FrameSaver.savePngToGallery(getApplication(), bitmap)
                    saved.fold(
                        onSuccess = { info ->
                            _uiState.update {
                                it.copy(isSavingFrame = false, savedFrame = info, saveError = null)
                            }
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    isSavingFrame = false,
                                    savedFrame = null,
                                    saveError = err.message ?: "Could not save PNG to gallery."
                                )
                            }
                        }
                    )
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        isSavingFrame = false,
                        savedFrame = null,
                        saveError = err.message ?: "Could not capture frame."
                    )
                }
            }
        )
    }

    fun dismissSaveBanner() {
        _uiState.update { it.copy(savedFrame = null, saveError = null) }
    }

    // --- Physics & Disk controls ---

    fun setSpin(spin: Double) {
        val clamped = KerrPhysics.clampSpin(spin)
        _uiState.update { state ->
            val updatedPhysics = state.scene.physics.copy(spin = clamped)
            val tempScene = state.scene.copy(physics = updatedPhysics)
            val safeOuter = KerrPhysics.clampOuterDiskRadiusRg(
                state.scene.disk.outerRadiusRg,
                tempScene.effectiveInnerRadiusRg()
            )
            state.copy(
                scene = tempScene.copy(disk = state.scene.disk.copy(outerRadiusRg = safeOuter))
            )
        }
        schedulePersist()
    }

    fun setMassSolar(massSolar: Double) {
        val clamped = massSolar.coerceIn(KerrPhysics.MIN_MASS_SOLAR, KerrPhysics.MAX_MASS_SOLAR)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    physics = state.scene.physics.copy(massSolar = clamped)
                )
            )
        }
        schedulePersist()
    }

    fun setPhysicsLinkedInnerEdge(linked: Boolean) {
        _uiState.update { state ->
            val updatedPhysics = state.scene.physics.copy(physicsLinkedInnerEdge = linked)
            val tempScene = state.scene.copy(physics = updatedPhysics)
            val safeOuter = KerrPhysics.clampOuterDiskRadiusRg(
                state.scene.disk.outerRadiusRg,
                tempScene.effectiveInnerRadiusRg()
            )
            state.copy(
                scene = tempScene.copy(disk = state.scene.disk.copy(outerRadiusRg = safeOuter))
            )
        }
        schedulePersist()
    }

    fun setTemperatureK(kelvin: Double) {
        val clamped = kelvin.coerceIn(1500.0, 40000.0)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    disk = state.scene.disk.copy(temperatureK = clamped)
                )
            )
        }
        schedulePersist()
    }

    fun setOuterDiskRadiusRg(outerRg: Double) {
        _uiState.update { state ->
            val clamped = KerrPhysics.clampOuterDiskRadiusRg(
                outerRg = outerRg,
                innerRg = state.scene.effectiveInnerRadiusRg()
            )
            state.copy(
                scene = state.scene.copy(
                    disk = state.scene.disk.copy(outerRadiusRg = clamped)
                )
            )
        }
        schedulePersist()
    }

    fun setDiskThickness(thickness: Float) {
        val clamped = thickness.coerceIn(0.15f, 1.20f)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    disk = state.scene.disk.copy(thickness = clamped)
                )
            )
        }
        schedulePersist()
    }

    fun setDiskDensity(density: Float) {
        val clamped = density.coerceIn(0.25f, 2.20f)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    disk = state.scene.disk.copy(relativeDensity = clamped)
                )
            )
        }
        schedulePersist()
    }

    fun setRotationSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.0f, 3.0f)
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    disk = state.scene.disk.copy(rotationSpeed = clamped)
                )
            )
        }
        schedulePersist()
    }

    fun resetActiveSliderControl(control: ActiveSliderControl) {
        val presetScene = BlackHolePresets.findById(_uiState.value.activePresetId)?.scene ?: SceneState()
        when (control) {
            ActiveSliderControl.SPIN -> setSpin(presetScene.physics.spin)
            ActiveSliderControl.TEMPERATURE -> setTemperatureK(presetScene.disk.temperatureK)
            ActiveSliderControl.MASS -> setMassSolar(presetScene.physics.massSolar)
            ActiveSliderControl.OUTER_RADIUS -> setOuterDiskRadiusRg(presetScene.disk.outerRadiusRg)
            ActiveSliderControl.THICKNESS -> setDiskThickness(presetScene.disk.thickness)
            ActiveSliderControl.DENSITY -> setDiskDensity(presetScene.disk.relativeDensity)
            ActiveSliderControl.ROTATION_SPEED -> setRotationSpeed(presetScene.disk.rotationSpeed)
        }
    }

    // --- Appearance controls ---

    fun setLensingStrength(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(lensingStrength = value.coerceIn(0.0f, 1.6f))
                )
            )
        }
        schedulePersist()
    }

    fun setBrightnessAsymmetry(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(brightnessAsymmetry = value.coerceIn(0.0f, 1.4f))
                )
            )
        }
        schedulePersist()
    }

    fun setBloom(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(bloom = value.coerceIn(0.0f, 1.0f))
                )
            )
        }
        schedulePersist()
    }

    fun setExposure(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(exposure = value.coerceIn(0.5f, 1.8f))
                )
            )
        }
        schedulePersist()
    }

    fun setRenderQuality(quality: RenderQuality) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(quality = quality)
                )
            )
        }
        schedulePersist()
    }

    fun setReducedMotion(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(reducedMotion = enabled)
                )
            )
        }
        schedulePersist()
    }

    fun resetAppearance() {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = AppearanceParams(
                        quality = state.scene.appearance.quality,
                        reducedMotion = state.scene.appearance.reducedMotion
                    )
                )
            )
        }
        schedulePersist()
    }

    // --- Pin / Compare controls ---

    fun pinCurrentScene(animationTimeSec: Float) {
        _uiState.update { state ->
            val snapshot = PinSnapshot(
                scene = state.scene,
                animationTimeSec = animationTimeSec
            )
            state.copy(
                compare = CompareState(
                    isActive = true,
                    snapshot = snapshot,
                    dividerFraction = 0.5f
                ),
                showControlsSheet = false,
                showReadoutsExpanded = false,
                uiVisible = true
            )
        }
    }

    fun updateDividerFraction(fraction: Float) {
        _uiState.update { state ->
            state.copy(
                compare = state.compare.copy(dividerFraction = fraction.coerceIn(0.05f, 0.95f))
            )
        }
    }

    fun replacePin() {
        _uiState.update { state ->
            val existingSnap = state.compare.snapshot ?: return@update state
            val updatedSnap = PinSnapshot(
                scene = state.scene.copy(camera = existingSnap.scene.camera),
                animationTimeSec = existingSnap.animationTimeSec
            )
            state.copy(compare = state.compare.copy(snapshot = updatedSnap))
        }
    }

    fun restorePin() {
        _uiState.update { state ->
            val existingSnap = state.compare.snapshot ?: return@update state
            state.copy(scene = existingSnap.scene)
        }
        schedulePersist()
    }

    fun exitCompareKeepingEdited() {
        _uiState.update { state ->
            val lockedCam = state.compare.snapshot?.scene?.camera ?: state.scene.camera
            state.copy(
                scene = state.scene.copy(camera = lockedCam),
                compare = CompareState(isActive = false, snapshot = null, dividerFraction = 0.5f),
                activeSlider = null,
                activeLesson = if (state.activeLesson == GuidedLessonId.MOVE_INNER_EDGE) null else state.activeLesson,
                showControlsSheet = false
            )
        }
        schedulePersist()
    }
}
