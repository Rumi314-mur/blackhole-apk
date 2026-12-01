package com.blackholelab.app.ui

import androidx.lifecycle.ViewModel
import com.blackholelab.app.model.ActiveSliderControl
import com.blackholelab.app.model.AppDestination
import com.blackholelab.app.model.AppearanceParams
import com.blackholelab.app.model.CameraState
import com.blackholelab.app.model.CompareState
import com.blackholelab.app.model.PinSnapshot
import com.blackholelab.app.model.RenderQuality
import com.blackholelab.app.model.SceneState
import com.blackholelab.app.physics.KerrPhysics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.PI

data class MainUiState(
    val destination: AppDestination = AppDestination.EXPLORE,
    val scene: SceneState = SceneState(),
    val compare: CompareState = CompareState(),
    val activeSlider: ActiveSliderControl? = null,
    val showControlsSheet: Boolean = false,
    val showReadoutsExpanded: Boolean = false,
    val showInfoDialog: Boolean = false,
    val showFps: Boolean = false,
    val fps: Float = 0f,
    val uiVisible: Boolean = true,
    val isInteracting: Boolean = false,
    val renderError: String? = null
)

class BlackHoleViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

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
            // Keep UI visible while editing a slider or comparing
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
            // Lock camera during Before/After comparison so both views remain aligned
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
    }

    fun resetCamera() {
        _uiState.update { state ->
            if (state.compare.isActive) return@update state
            state.copy(scene = state.scene.copy(camera = CameraState.DEFAULT))
        }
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
    }

    fun resetActiveSliderControl(control: ActiveSliderControl) {
        val defaults = SceneState()
        when (control) {
            ActiveSliderControl.SPIN -> setSpin(defaults.physics.spin)
            ActiveSliderControl.TEMPERATURE -> setTemperatureK(defaults.disk.temperatureK)
            ActiveSliderControl.MASS -> setMassSolar(defaults.physics.massSolar)
            ActiveSliderControl.OUTER_RADIUS -> setOuterDiskRadiusRg(defaults.disk.outerRadiusRg)
            ActiveSliderControl.THICKNESS -> setDiskThickness(defaults.disk.thickness)
            ActiveSliderControl.DENSITY -> setDiskDensity(defaults.disk.relativeDensity)
            ActiveSliderControl.ROTATION_SPEED -> setRotationSpeed(defaults.disk.rotationSpeed)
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
    }

    fun setBrightnessAsymmetry(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(brightnessAsymmetry = value.coerceIn(0.0f, 1.4f))
                )
            )
        }
    }

    fun setBloom(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(bloom = value.coerceIn(0.0f, 1.0f))
                )
            )
        }
    }

    fun setExposure(value: Float) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(exposure = value.coerceIn(0.5f, 1.8f))
                )
            )
        }
    }

    fun setRenderQuality(quality: RenderQuality) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(quality = quality)
                )
            )
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                scene = state.scene.copy(
                    appearance = state.scene.appearance.copy(reducedMotion = enabled)
                )
            )
        }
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
    }

    fun exitCompareKeepingEdited() {
        _uiState.update { state ->
            val lockedCam = state.compare.snapshot?.scene?.camera ?: state.scene.camera
            state.copy(
                scene = state.scene.copy(camera = lockedCam),
                compare = CompareState(isActive = false, snapshot = null, dividerFraction = 0.5f),
                activeSlider = null,
                showControlsSheet = false
            )
        }
    }
}
