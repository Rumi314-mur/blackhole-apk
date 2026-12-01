package com.blackholelab.app.playground

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blackholelab.app.physics.SchwarzschildRayTracer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages the 2D Schwarzschild Photon Playground state.
 *
 * - Runs numerical RK4 integration off the UI thread on Dispatchers.Default.
 * - Keeps a bounded history (up to MAX_STORED_TRACES = 6) so memory stays bounded while always
 *   preserving at least the last two paths for side-by-side comparison.
 * - Uses the exact same stored samples for initial animation, Replay, and reported results.
 */
class PlaygroundViewModel : ViewModel() {

    companion object {
        const val MAX_STORED_TRACES = 6
    }

    private val _uiState = MutableStateFlow(PlaygroundUiState())
    val uiState: StateFlow<PlaygroundUiState> = _uiState.asStateFlow()

    private var traceJob: Job? = null
    private var replayJob: Job? = null

    fun setAim(angleDeg: Double, arrowLengthFraction: Float, aiming: Boolean) {
        val norm = SchwarzschildRayTracer.normalizeAngleDeg(angleDeg)
        _uiState.update {
            it.copy(
                aimAngleDeg = norm,
                aimArrowLengthFraction = arrowLengthFraction.coerceIn(0.25f, 1.0f),
                isAiming = aiming
            )
        }
    }

    fun stepAngle(deltaDeg: Double, autoLaunch: Boolean = false) {
        val nextAngle = SchwarzschildRayTracer.normalizeAngleDeg(_uiState.value.aimAngleDeg + deltaDeg)
        _uiState.update { it.copy(aimAngleDeg = nextAngle, isAiming = false) }
        if (autoLaunch) {
            launchRay(nextAngle)
        }
    }

    fun launchCurrentAim() {
        _uiState.update { it.copy(isAiming = false) }
        launchRay(_uiState.value.aimAngleDeg)
    }

    fun launchSampleShot(sample: SampleShot) {
        _uiState.update { it.copy(aimAngleDeg = sample.angleDeg, isAiming = false) }
        launchRay(sample.angleDeg)
    }

    /**
     * Lesson 2 ("Catch or escape?"): loads two nearby launch angles straddling the critical
     * photon-sphere capture boundary (b = 5.4 rg escaping, b = 5.0 rg captured).
     */
    fun loadCatchOrEscapeLesson() {
        val r0 = _uiState.value.emitterR0Rg
        traceJob?.cancel()
        replayJob?.cancel()

        _uiState.update { it.copy(isComputing = true, isAiming = false) }

        traceJob = viewModelScope.launch {
            val (escapeShot, captureShot) = withContext(Dispatchers.Default) {
                val esc = SchwarzschildRayTracer.traceInwardByImpactParameter(5.4, r0)
                val cap = SchwarzschildRayTracer.traceInwardByImpactParameter(5.0, r0)
                esc to cap
            }
            val traces = listOf(captureShot, escapeShot)
            _uiState.update { state ->
                state.copy(
                    isComputing = false,
                    aimAngleDeg = captureShot.launchAngleDeg,
                    traces = traces,
                    latestTraceProgress = 0f,
                    guidedExperiment = evaluateGuidedExperiment(traces)
                )
            }
            animateLatestTrace()
        }
    }

    fun launchRay(angleDeg: Double) {
        val r0 = _uiState.value.emitterR0Rg
        traceJob?.cancel()
        replayJob?.cancel()

        _uiState.update { it.copy(isComputing = true, isAiming = false) }

        traceJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                SchwarzschildRayTracer.traceFromLocalAngle(
                    alphaDeg = angleDeg,
                    r0Rg = r0
                )
            }

            _uiState.update { state ->
                val updatedTraces = (listOf(result) + state.traces).take(MAX_STORED_TRACES)
                state.copy(
                    isComputing = false,
                    aimAngleDeg = result.launchAngleDeg,
                    traces = updatedTraces,
                    latestTraceProgress = 0f,
                    guidedExperiment = evaluateGuidedExperiment(updatedTraces)
                )
            }

            animateLatestTrace()
        }
    }

    fun replayLatest() {
        if (_uiState.value.traces.isEmpty()) return
        replayJob?.cancel()
        _uiState.update { it.copy(latestTraceProgress = 0f) }
        animateLatestTrace()
    }

    fun clearTraces() {
        traceJob?.cancel()
        replayJob?.cancel()
        _uiState.update {
            it.copy(
                isComputing = false,
                traces = emptyList(),
                latestTraceProgress = 1f,
                guidedExperiment = GuidedExperimentStatus()
            )
        }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(noticeDismissed = true) }
    }

    private fun animateLatestTrace() {
        replayJob?.cancel()
        replayJob = viewModelScope.launch {
            val totalFrames = 42
            for (frame in 1..totalFrames) {
                delay(16L)
                val p = frame.toFloat() / totalFrames.toFloat()
                _uiState.update { it.copy(latestTraceProgress = p) }
            }
        }
    }
}
