package com.blackholelab.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.blackholelab.app.model.AppearanceParams
import com.blackholelab.app.model.BlackHolePhysicsParams
import com.blackholelab.app.model.CameraState
import com.blackholelab.app.model.DiskParams
import com.blackholelab.app.model.RenderQuality
import com.blackholelab.app.model.SceneState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.blackHoleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "black_hole_lab_settings"
)

data class PersistedSettings(
    val scene: SceneState = SceneState(),
    val activePresetId: String = BlackHolePresets.ID_NON_SPINNING
)

/**
 * Local offline Preferences DataStore for persisting the viewer's last settings.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
        val MASS_SOLAR = doublePreferencesKey("mass_solar")
        val SPIN = doublePreferencesKey("spin")
        val PHYSICS_LINKED = booleanPreferencesKey("physics_linked_inner_edge")
        val OUTER_RADIUS_RG = doublePreferencesKey("outer_radius_rg")
        val TEMPERATURE_K = doublePreferencesKey("temperature_k")
        val THICKNESS = floatPreferencesKey("disk_thickness")
        val DENSITY = floatPreferencesKey("disk_density")
        val ROTATION_SPEED = floatPreferencesKey("rotation_speed")
        val CAM_YAW = floatPreferencesKey("cam_yaw")
        val CAM_PITCH = floatPreferencesKey("cam_pitch")
        val CAM_DIST = floatPreferencesKey("cam_dist")
        val LENSING = floatPreferencesKey("lensing_strength")
        val ASYMMETRY = floatPreferencesKey("brightness_asymmetry")
        val BLOOM = floatPreferencesKey("bloom")
        val EXPOSURE = floatPreferencesKey("exposure")
        val QUALITY = stringPreferencesKey("render_quality")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val SEED = floatPreferencesKey("seed")
    }

    val settingsFlow: Flow<PersistedSettings> = context.blackHoleDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val defaults = SceneState()
            val qualityName = prefs[Keys.QUALITY]
            val quality = RenderQuality.entries.firstOrNull { it.name == qualityName }
                ?: defaults.appearance.quality

            val scene = SceneState(
                physics = BlackHolePhysicsParams(
                    massSolar = prefs[Keys.MASS_SOLAR] ?: defaults.physics.massSolar,
                    spin = prefs[Keys.SPIN] ?: defaults.physics.spin,
                    physicsLinkedInnerEdge = prefs[Keys.PHYSICS_LINKED] ?: defaults.physics.physicsLinkedInnerEdge
                ),
                disk = DiskParams(
                    outerRadiusRg = prefs[Keys.OUTER_RADIUS_RG] ?: defaults.disk.outerRadiusRg,
                    temperatureK = prefs[Keys.TEMPERATURE_K] ?: defaults.disk.temperatureK,
                    thickness = prefs[Keys.THICKNESS] ?: defaults.disk.thickness,
                    relativeDensity = prefs[Keys.DENSITY] ?: defaults.disk.relativeDensity,
                    rotationSpeed = prefs[Keys.ROTATION_SPEED] ?: defaults.disk.rotationSpeed
                ),
                camera = CameraState(
                    yawRad = prefs[Keys.CAM_YAW] ?: defaults.camera.yawRad,
                    pitchRad = prefs[Keys.CAM_PITCH] ?: defaults.camera.pitchRad,
                    distanceRg = prefs[Keys.CAM_DIST] ?: defaults.camera.distanceRg
                ),
                appearance = AppearanceParams(
                    lensingStrength = prefs[Keys.LENSING] ?: defaults.appearance.lensingStrength,
                    brightnessAsymmetry = prefs[Keys.ASYMMETRY] ?: defaults.appearance.brightnessAsymmetry,
                    bloom = prefs[Keys.BLOOM] ?: defaults.appearance.bloom,
                    exposure = prefs[Keys.EXPOSURE] ?: defaults.appearance.exposure,
                    quality = quality,
                    reducedMotion = prefs[Keys.REDUCED_MOTION] ?: defaults.appearance.reducedMotion
                ),
                seed = prefs[Keys.SEED] ?: defaults.seed,
                isPaused = false
            )

            PersistedSettings(
                scene = scene,
                activePresetId = prefs[Keys.ACTIVE_PRESET_ID] ?: BlackHolePresets.ID_NON_SPINNING
            )
        }

    suspend fun save(scene: SceneState, activePresetId: String) {
        context.blackHoleDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PRESET_ID] = activePresetId
            prefs[Keys.MASS_SOLAR] = scene.physics.massSolar
            prefs[Keys.SPIN] = scene.physics.spin
            prefs[Keys.PHYSICS_LINKED] = scene.physics.physicsLinkedInnerEdge
            prefs[Keys.OUTER_RADIUS_RG] = scene.disk.outerRadiusRg
            prefs[Keys.TEMPERATURE_K] = scene.disk.temperatureK
            prefs[Keys.THICKNESS] = scene.disk.thickness
            prefs[Keys.DENSITY] = scene.disk.relativeDensity
            prefs[Keys.ROTATION_SPEED] = scene.disk.rotationSpeed
            prefs[Keys.CAM_YAW] = scene.camera.yawRad
            prefs[Keys.CAM_PITCH] = scene.camera.pitchRad
            prefs[Keys.CAM_DIST] = scene.camera.distanceRg
            prefs[Keys.LENSING] = scene.appearance.lensingStrength
            prefs[Keys.ASYMMETRY] = scene.appearance.brightnessAsymmetry
            prefs[Keys.BLOOM] = scene.appearance.bloom
            prefs[Keys.EXPOSURE] = scene.appearance.exposure
            prefs[Keys.QUALITY] = scene.appearance.quality.name
            prefs[Keys.REDUCED_MOTION] = scene.appearance.reducedMotion
            prefs[Keys.SEED] = scene.seed
        }
    }
}
