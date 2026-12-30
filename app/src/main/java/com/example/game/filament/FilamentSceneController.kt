package com.example.game.filament

import android.content.Context
import android.opengl.Matrix
import android.util.Log
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.GameStrings
import com.example.game.i18n.LevelContentLocalization
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.GraphicsQuality
import com.example.game.model.GridPos
import com.example.game.model.LevelConfig
import com.example.game.model.LevelTheme
import com.example.game.model.TileType
import com.google.android.filament.Camera
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.View
import io.github.sceneview.environment.Environment
import io.github.sceneview.loaders.EnvironmentLoader
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.loaders.ModelLoader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class ProjectedLabel(
    val id: String,
    val text: String,
    val screenX: Float,
    val screenY: Float,
    val kind: LabelKind,
)

enum class LabelKind {
    SPEECH_BUBBLE,
    FLOATING_DAMAGE,
    HIDE_PROMPT,
    BANDIT_ALERT,
}

/**
 * AAA Google Filament 1.56 + SceneView 2.3.0 Scene Controller (MGS4 Stealth-Action Pipeline):
 * - Drives rigged skeletal-animated GLB characters ([FilamentGlbCharacterRig]) via Filament gltfio.
 * - Loads a physically prefiltered HDR Specular Cubemap IBL (`environments/nocturnal_mansion_ibl.hdr`)
 *   for authentic GGX reflections across metals, glass, tactical visors, leather, and lacquered hardwood.
 * - Applies MGS4-inspired ACES Filmic ColorGrading (olive-slate nocturnal shadows, crisp midtones,
 *   warm tungsten highlights), always-on SSAO, HDR Bloom, exponential fog, vignette, and FXAA/MSAA.
 * - Implements a true Over-the-Shoulder (OTS) tactical camera with smooth yaw + pitch free-look,
 *   left/right shoulder framing, crouch dip, sprint FOV dynamics, and 5-ray sphere-cast wall collision.
 */
class FilamentSceneController(
    context: Context,
    private val engine: Engine,
    private val scene: Scene,
    private val view: View,
    private val camera: Camera,
    materialLoader: MaterialLoader,
    modelLoader: ModelLoader,
    private val environmentLoader: EnvironmentLoader,
    initialState: GameUiState,
    private val onProjectedLabels: (List<ProjectedLabel>) -> Unit,
) {
    @Volatile
    var gameState: GameUiState = initialState

    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.EN

    @Volatile
    var targetYawDeg: Float = initialState.cameraYawDeg

    @Volatile
    var targetPitchDeg: Float = initialState.cameraPitchDeg

    @Volatile
    var rightShoulder: Boolean = initialState.cameraRightShoulder

    private val geometries = FilamentGeometryLibrary(engine)
    private val materials = FilamentMaterialLibrary(context, engine, materialLoader)
    private val pool = FilamentRenderPool(engine, scene, geometries, materials)
    private val houseBuilder = FilamentHouseBuilder(pool, FilamentFurniture(engine, scene, modelLoader))
    private val characterRig = FilamentGlbCharacterRig(context, engine, scene, modelLoader, pool)
    private val dynamicEntities = FilamentDynamicEntities(pool)
    private val cameraCollider = FilamentCameraCollider()

    private val entityManager = EntityManager.get()
    private val lightManager = engine.lightManager

    // Native Filament Lighting & HDR Cubemap IBL Resources
    private val moonLightEntity: Int
    private val fireLightEntity: Int
    private val roomLight1Entity: Int
    private val roomLight2Entity: Int
    private val streetLampLightEntity: Int
    private val kevinRimLightEntity: Int
    private val spot0Entity: Int
    private val spot1Entity: Int
    private val hdrEnvironment: Environment?
    private val fallbackIndirectLight: IndirectLight?
    private val activeIndirectLight: IndirectLight
    private val skybox: Skybox
    private val colorGrading: ColorGrading

    // Camera & Picking Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val matrixLock = Any()
    private val cachedVp = FloatArray(16)
    private val cachedInvVp = FloatArray(16)

    @Volatile
    private var viewportW = 1

    @Volatile
    private var viewportH = 1

    private var camEyeX = 7.0f
    private var camEyeY = 11.5f
    private var camEyeZ = 14.5f
    private var camLookX = 7.0f
    private var camLookY = 0.35f
    private var camLookZ = 5.5f
    private var camYawDeg = initialState.cameraYawDeg
    private var camPitchDeg = initialState.cameraPitchDeg
    private var camShoulderOffset = 0.34f
    private var smoothedOtsDist = 1.95f
    private var smoothedOtsLiftY = 0f
    private var smoothedOtsLat = 0.32f
    private var smoothedTightness = 0f
    private var camFovDeg = 46f
    private var cameraInitialized = false
    private var lastEffectiveMode: CameraMode? = null
    private var lastViewedFloor: Int = -1
    private var lastLevelId: Int = -1
    private var lastFrameNs = 0L
    private var emaFrameMs = 16.6f
    private var adaptiveLodScale = 1.0f
    private var labelFrameCounter = 0
    private var lastUltraQuality: Boolean? = null
    private var lastFogOverview: Boolean? = null

    init {
        // 1. Deep MGS4 Nocturnal Olive-Slate Skybox
        skybox = Skybox.Builder()
            .color(0.014f, 0.019f, 0.018f, 1.0f)
            .build(engine)
        scene.skybox = skybox

        // 2. Real Prefiltered GGX Specular Cubemap IBL from bundled nocturnal HDR panorama (restrained for deep shadows)
        hdrEnvironment = try {
            environmentLoader.createHDREnvironment(
                assetFileLocation = "environments/nocturnal_mansion_ibl.hdr",
                createSkybox = false,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "HDR IBL prefilter failed, falling back to SH IndirectLight", t)
            null
        }
        val envIbl = hdrEnvironment?.indirectLight
        if (envIbl != null) {
            envIbl.intensity = 360f
            activeIndirectLight = envIbl
            fallbackIndirectLight = null
        } else {
            val irradiance = floatArrayOf(
                0.42f, 0.48f, 0.44f,
                0.06f, 0.08f, 0.07f,
                0.12f, 0.15f, 0.14f,
                -0.03f, -0.02f, -0.01f,
                0.02f, 0.02f, 0.02f,
                0.02f, 0.02f, 0.01f,
                0.02f, 0.03f, 0.02f,
                -0.01f, 0.01f, 0.01f,
                0.01f, 0.01f, 0.01f,
            )
            val fb = IndirectLight.Builder()
                .irradiance(3, irradiance)
                .intensity(320f)
                .build(engine)
            activeIndirectLight = fb
            fallbackIndirectLight = fb
        }
        scene.indirectLight = activeIndirectLight

        // 3. Cool Desaturated Directional Moonlight with crisp 2-Cascade CSM Shadows anchored to feet & furniture
        moonLightEntity = entityManager.create()
        val moonShadowOpts = LightManager.ShadowOptions().apply {
            mapSize = if (initialState.graphicsQuality == GraphicsQuality.ULTRA_4K) 2048 else 1024
            shadowCascades = 2
            cascadeSplitPositions = floatArrayOf(0.24f)
            shadowFar = 54.0f
            stable = true
            normalBias = 0.24f
            constantBias = 0.0005f
        }
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.72f, 0.79f, 0.84f)
            .intensity(2_650f)
            .direction(0.44f, -0.76f, 0.48f)
            .castShadows(true)
            .shadowOptions(moonShadowOpts)
            .build(engine, moonLightEntity)
        scene.addEntity(moonLightEntity)

        // 4. Contrasting Warm Amber Fireplace / Furnace Point Light (scaled for 2.1x mansion rooms)
        val ws = HOUSE_WORLD_SCALE
        fireLightEntity = createPointLight(1.0f, 0.48f, 0.14f, 115_000f, 14.0f, 2.0f * ws, 0.84f * ws, 5.0f * ws)

        // 5. Localized Warm Tungsten Interior Lamp Pools (tight falloff for true MGS4 chiaroscuro)
        roomLight1Entity = createPointLight(1.0f, 0.66f, 0.30f, 82_000f, 13.5f, 4.2f * ws, 2.02f * ws, 4.8f * ws)
        roomLight2Entity = createPointLight(1.0f, 0.64f, 0.28f, 72_000f, 13.5f, 9.8f * ws, 2.02f * ws, 5.2f * ws)

        // 6. Warm Sodium-Amber Exterior Front Streetlamp Light Pool
        streetLampLightEntity = createPointLight(1.0f, 0.64f, 0.24f, 125_000f, 16.5f, 0.65f * ws, 2.05f * ws, 10.2f * ws)

        // 7. Back-Edge Tactical Rim Light tracking behind-above Kevin relative to camera for crisp silhouette separation
        kevinRimLightEntity = createPointLight(0.68f, 0.86f, 0.92f, 16_000f, 3.2f, 7.0f * ws, 1.72f, 5.5f * ws)

        // 8. Budgeted Bandit Tactical Flashlights: closest active bandit casts real-time shadows;
        //    secondary bandit uses a fast non-shadowed fill spotlight (halves mobile shadow-pass cost).
        spot0Entity = createSpotLight(castShadows = true)
        spot1Entity = createSpotLight(castShadows = false)

        // 9. MGS4 Guns of the Patriots ACES Filmic Color Grading:
        //    Desaturated palette, olive-gray shadows, neutral-muted midtones, warm tungsten lamp highlights.
        //    (In Filament whiteBalance: negative tint = olive-green, positive = magenta.)
        colorGrading = ColorGrading.Builder()
            .toneMapping(ColorGrading.ToneMapping.ACES)
            .exposure(0.14f)
            .contrast(1.22f)
            .saturation(0.56f)
            .whiteBalance(-0.03f, -0.05f)
            .shadowsMidtonesHighlights(
                floatArrayOf(0.89f, 0.95f, 0.85f, -0.015f), // MGS4 olive-gray stealth shadows
                floatArrayOf(0.98f, 1.00f, 0.95f, 0.000f),  // Desaturated tactical midtones
                floatArrayOf(1.14f, 1.01f, 0.82f, 0.020f),  // Warm tungsten lamp highlights
                floatArrayOf(0.00f, 0.26f, 0.54f, 1.000f),
            )
            .build(engine)
        view.colorGrading = colorGrading
        view.setShadowType(View.ShadowType.PCF)
        view.antiAliasing = View.AntiAliasing.FXAA
        view.dithering = View.Dithering.TEMPORAL

        // 10. Subtle Film Lens Vignette framing the viewport cleanly
        view.vignetteOptions = View.VignetteOptions().apply {
            enabled = true
            midPoint = 0.60f
            roundness = 0.56f
            feather = 0.82f
            color = floatArrayOf(0.010f, 0.014f, 0.011f, 0.38f)
        }

        // 11. Nocturnal Olive-Slate Atmospheric Depth Fog
        applyFogForMode(isOverview = true)

        // Calibrated night camera exposure (EV100 ≈ 7.6) for readable shadows on mobile OLED displays
        camera.setExposure(4.0f, 1.0f / 50.0f, 400.0f)
        applyQualitySettings(initialState.graphicsQuality == GraphicsQuality.ULTRA_4K)
        lastFrameNs = System.nanoTime()
    }

    private fun applyFogForMode(isOverview: Boolean) {
        if (lastFogOverview == isOverview) return
        lastFogOverview = isOverview
        view.fogOptions = View.FogOptions().apply {
            enabled = true
            distance = if (isOverview) 38.0f else 12.0f
            density = if (isOverview) 0.011f else 0.026f
            height = 0.55f
            heightFalloff = 0.35f
            color = floatArrayOf(0.024f, 0.032f, 0.029f)
            maximumOpacity = if (isOverview) 0.42f else 0.54f
            inScatteringStart = 0.0f
            inScatteringSize = -1.0f
        }
    }

    private fun createPointLight(
        r: Float,
        g: Float,
        b: Float,
        intensity: Float,
        falloff: Float,
        x: Float,
        y: Float,
        z: Float,
    ): Int {
        val e = entityManager.create()
        LightManager.Builder(LightManager.Type.POINT)
            .color(r, g, b)
            .intensity(intensity)
            .falloff(falloff)
            .position(x, y, z)
            .castShadows(false)
            .build(engine, e)
        scene.addEntity(e)
        return e
    }

    private fun createSpotLight(castShadows: Boolean): Int {
        val e = entityManager.create()
        val builder = LightManager.Builder(LightManager.Type.FOCUSED_SPOT)
            .color(0.92f, 0.96f, 1.0f)
            .intensity(0f)
            .falloff(19.0f)
            .spotLightCone(0.20f, 0.52f)
            .position(0f, -10f, 0f)
            .direction(1f, -0.20f, 0f)
            .castShadows(castShadows)
        if (castShadows) {
            val spotShadowOpts = LightManager.ShadowOptions().apply {
                mapSize = 1024
                shadowCascades = 1
                stable = false
                normalBias = 0.25f
                constantBias = 0.0006f
            }
            builder.shadowOptions(spotShadowOpts)
        }
        builder.build(engine, e)
        scene.addEntity(e)
        return e
    }

    private fun applyQualitySettings(ultraMode: Boolean) {
        if (lastUltraQuality == ultraMode) return
        lastUltraQuality = ultraMode

        view.ambientOcclusionOptions = View.AmbientOcclusionOptions().apply {
            enabled = true
            quality = if (ultraMode) View.QualityLevel.HIGH else View.QualityLevel.LOW
            radius = 0.56f
            intensity = 2.05f
            power = 1.65f
            bias = 0.004f
            resolution = if (ultraMode) 1.0f else 0.5f
            bilateralThreshold = 0.05f
        }
        view.bloomOptions = View.BloomOptions().apply {
            enabled = true
            strength = if (ultraMode) 0.085f else 0.060f
            threshold = true
            highlight = 850f
            quality = View.QualityLevel.LOW
        }
        // Mobile-optimized AA: 2x MSAA in Ultra + FXAA (avoids expensive 4x tile-GPU resolve)
        view.multiSampleAntiAliasingOptions = View.MultiSampleAntiAliasingOptions().apply {
            enabled = ultraMode
            sampleCount = if (ultraMode) 4 else 1
        }
        // Native Filament Dynamic Resolution Scaling to lock smooth 30-60 FPS across Android GPUs
        view.dynamicResolutionOptions = View.DynamicResolutionOptions().apply {
            enabled = !ultraMode // Ultra: zawsze natywna rozdzielczość, bez rozmycia
            homogeneousScaling = true
            minScale = if (ultraMode) 0.72f else 0.62f
            maxScale = 1.0f
            sharpness = 0.85f
            quality = View.QualityLevel.MEDIUM
        }
    }

    fun onViewportChanged(width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
    }

    fun onFrame(frameTimeNanos: Long) {
        val rawDt = if (lastFrameNs == 0L) 0.016f else ((frameTimeNanos - lastFrameNs) / 1_000_000_000f)
        val dt = rawDt.coerceIn(0.004f, 0.05f)
        lastFrameNs = frameTimeNanos

        // Rolling frame-time monitor for adaptive particle LOD scaling on mobile GPUs
        val frameMs = (rawDt * 1000f).coerceIn(8f, 60f)
        emaFrameMs = emaFrameMs * 0.92f + frameMs * 0.08f
        val targetLod = when {
            emaFrameMs > 28f -> 0.48f
            emaFrameMs > 21f -> 0.72f
            else -> 1.0f
        }
        adaptiveLodScale += (targetLod - adaptiveLodScale) * (dt * 2.5f).coerceAtMost(1f)

        val state = gameState
        val level = state.level
        val floor = state.viewedFloor
        val timeSec = state.animTimeSec
        val isUltra = state.graphicsQuality == GraphicsQuality.ULTRA_4K

        applyQualitySettings(isUltra)

        // 1. Update Cinematic MGS4 Low Over-the-Shoulder / Overview / First-Person Camera
        val effectiveMode = if (state.phase == GamePhase.PREP) CameraMode.OVERVIEW else state.cameraMode
        val modeOrContextChanged = !cameraInitialized ||
            lastEffectiveMode != effectiveMode ||
            lastViewedFloor != floor ||
            lastLevelId != level.id
        lastEffectiveMode = effectiveMode
        lastViewedFloor = floor
        lastLevelId = level.id

        if (modeOrContextChanged) {
            // Instant snap on camera mode / floor / level change so the camera NEVER flies through walls or ceilings
            camYawDeg = targetYawDeg
            camPitchDeg = targetPitchDeg
            camShoulderOffset = if (rightShoulder) 0.34f else -0.34f
        } else {
            var yawDiff = targetYawDeg - camYawDeg
            while (yawDiff > 180f) yawDiff -= 360f
            while (yawDiff < -180f) yawDiff += 360f
            val rotAlpha = 1f - exp(-20.0f * dt)
            camYawDeg += yawDiff * rotAlpha
            camPitchDeg += (targetPitchDeg - camPitchDeg) * rotAlpha
            val desiredShoulder = if (rightShoulder) 0.34f else -0.34f
            camShoulderOffset += (desiredShoulder - camShoulderOffset) * (1f - exp(-10.0f * dt))
        }

        val yawRad = camYawDeg * PI.toFloat() / 180f
        val fwdX = -sin(yawRad)
        val fwdZ = -cos(yawRad)
        // Right vector perpendicular to forward: cross(fwd, up) = (cos(yaw), 0, -sin(yaw))
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)

        val aspect = viewportW.toFloat() / viewportH.toFloat()
        val portraitBoost = if (aspect < 0.85f) 1.36f else 1.0f

        // Sync dynamic character capsules (Harry & Marv) for airtight 3D camera collision
        if (effectiveMode != CameraMode.OVERVIEW) {
            cameraCollider.updateDynamicBandits(state.bandits, floor)
        }

        val shakeAmp = (state.cameraShakeSec / 0.42f).coerceIn(0f, 1f) * if (effectiveMode == CameraMode.FIRST_PERSON) 0.06f else 0.14f
        val shakeX = if (shakeAmp > 0.005f) sin(timeSec * 65f) * shakeAmp else 0f
        val shakeZ = if (shakeAmp > 0.005f) cos(timeSec * 57f) * shakeAmp else 0f

        val eyeX: Float; val eyeY: Float; val eyeZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float
        val desiredFov: Float

        val ws = HOUSE_WORLD_SCALE
        when (effectiveMode) {
            CameraMode.OVERVIEW -> {
                val centerX = (level.gridWidth / 2f) * ws
                val centerZ = (level.gridHeight / 2f + 0.35f) * ws
                val bias = if (state.phase == GamePhase.PLAYING && state.kevin.pos.floor == floor) 0.22f else 0f
                val tx = centerX + (state.kevin.pos.x * ws - centerX) * bias
                val tz = centerZ + (state.kevin.pos.y * ws - centerZ) * bias
                val dist = 14.2f * ws * portraitBoost
                val ovPitch = 52f * PI.toFloat() / 180f
                val desiredEyeX = tx + sin(yawRad) * cos(ovPitch) * dist
                val desiredEyeY = sin(ovPitch) * dist
                val desiredEyeZ = tz + cos(yawRad) * cos(ovPitch) * dist
                val desiredLookX = tx; val desiredLookY = 0.45f * ws; val desiredLookZ = tz
                desiredFov = 46f

                val camSmooth = if (modeOrContextChanged) 1f else (dt * 9.5f).coerceAtMost(1f)
                camEyeX += (desiredEyeX - camEyeX) * camSmooth
                camEyeY += (desiredEyeY - camEyeY) * camSmooth
                camEyeZ += (desiredEyeZ - camEyeZ) * camSmooth
                camLookX += (desiredLookX - camLookX) * camSmooth
                camLookY += (desiredLookY - camLookY) * camSmooth
                camLookZ += (desiredLookZ - camLookZ) * camSmooth

                eyeX = camEyeX + shakeX
                eyeY = camEyeY
                eyeZ = camEyeZ + shakeZ
                lookX = camLookX + shakeX * 0.4f
                lookY = camLookY
                lookZ = camLookZ + shakeZ * 0.4f
            }
            CameraMode.THIRD_PERSON -> {
                // Spacious, Playable MGS4 Over-the-Shoulder (OTS) Camera:
                // - Portrait-adapted FOV (76-78° vertical on 9:20 phones -> ~40° HFOV, zero sniper tunnel vision!)
                // - Keeps Kevin cleanly visible in the lower-left third at all distances (tapered shoulder offset)
                // - Direct Kevin-to-Eye 3D line-of-sight clamp guarantees zero walls/furniture/characters in lens
                val kx = state.kevin.pos.x * ws
                val kz = state.kevin.pos.y * ws
                val crouch = state.kevin.crouchBlend.coerceIn(0f, 1f)
                val spd = state.kevin.speedNormalized.coerceIn(0f, 1.2f)
                val breatheY = sin(timeSec * 2.1f) * 0.010f * (1f - spd * 0.6f)

                val basePivotY = (1.24f - crouch * 0.28f) + breatheY
                val otsPitchDeg = (camPitchDeg + 5f).coerceIn(-10f, 26f)
                val otsPitchRad = otsPitchDeg * PI.toFloat() / 180f
                val cosP = cos(otsPitchRad).coerceAtLeast(0.55f)
                val sinP = sin(otsPitchRad)
                val backDirX = -fwdX * cosP
                val backDirZ = -fwdZ * cosP

                val shoulderScale = if (aspect < 0.85f) 0.82f else 1.12f
                val desiredLat = camShoulderOffset * shoulderScale * (1f - crouch * 0.14f)
                val maxArmDist = (if (aspect < 0.85f) 3.35f else 2.85f) - crouch * 0.28f + spd * 0.16f

                val solved = cameraCollider.solveOtsTarget(
                    level = level,
                    floor = floor,
                    kx = kx,
                    kz = kz,
                    crouch = crouch,
                    rightX = rightX,
                    rightZ = rightZ,
                    backDirX = backDirX,
                    backDirZ = backDirZ,
                    desiredLat = desiredLat,
                    basePivotY = basePivotY,
                    sinPitch = sinP,
                    maxArmDist = maxArmDist,
                )

                if (modeOrContextChanged) {
                    smoothedOtsDist = solved.armDist
                    smoothedOtsLiftY = solved.liftY
                    smoothedOtsLat = solved.lateralOffset
                    smoothedTightness = solved.tightness
                } else {
                    val distRate = if (solved.armDist < smoothedOtsDist) 26.0f else 5.5f
                    val liftRate = if (solved.liftY > smoothedOtsLiftY) 18.0f else 5.0f
                    smoothedOtsDist += (solved.armDist - smoothedOtsDist) * (dt * distRate).coerceAtMost(1f)
                    smoothedOtsLiftY += (solved.liftY - smoothedOtsLiftY) * (dt * liftRate).coerceAtMost(1f)
                    smoothedOtsLat += (solved.lateralOffset - smoothedOtsLat) * (dt * 12.0f).coerceAtMost(1f)
                    smoothedTightness += (solved.tightness - smoothedTightness) * (dt * 10.0f).coerceAtMost(1f)
                }

                val anchorX = kx + rightX * smoothedOtsLat
                val anchorZ = kz + rightZ * smoothedOtsLat
                val rawEyeX = anchorX + backDirX * smoothedOtsDist + shakeX
                val rawEyeY = (basePivotY + smoothedOtsLiftY + sinP * smoothedOtsDist * (1f - smoothedTightness * 0.50f) + 0.06f)
                    .coerceIn(0.62f, 3.25f)
                val rawEyeZ = anchorZ + backDirZ * smoothedOtsDist + shakeZ

                val isHidden = state.kevin.hidingSpotId != null
                // Hard post-smoothing 3D safety + direct Kevin-to-Eye LOS clamp
                val safeEye = cameraCollider.clampEyeSafe(
                    level = level,
                    floor = floor,
                    anchorX = anchorX,
                    anchorY = (basePivotY + smoothedOtsLiftY * 0.45f).coerceIn(0.65f, 3.00f),
                    anchorZ = anchorZ,
                    candidateX = if (isHidden) kx + fwdX * 0.55f else rawEyeX,
                    candidateY = if (isHidden) 1.38f else rawEyeY,
                    candidateZ = if (isHidden) kz + fwdZ * 0.55f else rawEyeZ,
                    kx = kx,
                    kz = kz,
                    crouch = crouch,
                    avoidKevin = !isHidden,
                )

                // Frame Kevin cleanly in the lower-left third while looking down the spacious room ahead
                val lookAhead = (5.4f - smoothedTightness * 2.1f) + spd * 0.45f
                val leadX = cos(state.kevin.visualFacingRad) * spd * 0.24f
                val leadZ = sin(state.kevin.visualFacingRad) * spd * 0.24f
                val desiredLookX = anchorX + fwdX * lookAhead + leadX
                val overShoulderDip = smoothedTightness * 0.34f
                val desiredLookY = (basePivotY - 0.14f - overShoulderDip - sinP * 1.15f).coerceIn(0.32f, 2.35f)
                val desiredLookZ = anchorZ + fwdZ * lookAhead + leadZ

                // Adaptive FOV eliminates portrait sniper-zoom while staying cinematic on tablets/landscape
                val targetHalfH = tan(29.0 * PI / 180.0)
                val adaptiveBaseFov = (2.0 * atan(targetHalfH / aspect.coerceAtLeast(0.35f)) * 180.0 / PI)
                    .toFloat().coerceIn(52f, 78f)
                desiredFov = (adaptiveBaseFov - crouch * 2.5f + spd * 2.8f).coerceIn(50f, 80f)

                val lookSmooth = if (modeOrContextChanged) 1f else (dt * 12.0f).coerceAtMost(1f)
                camEyeX = safeEye.x
                camEyeY = safeEye.y
                camEyeZ = safeEye.z
                camLookX += (desiredLookX - camLookX) * lookSmooth
                camLookY += (desiredLookY - camLookY) * lookSmooth
                camLookZ += (desiredLookZ - camLookZ) * lookSmooth

                eyeX = camEyeX
                eyeY = camEyeY
                eyeZ = camEyeZ
                lookX = camLookX + shakeX * 0.35f
                lookY = camLookY
                lookZ = camLookZ + shakeZ * 0.35f
            }
            CameraMode.FIRST_PERSON -> {
                val kx = state.kevin.pos.x * ws
                val kz = state.kevin.pos.y * ws
                val pitchRad = camPitchDeg * PI.toFloat() / 180f
                val headBob = sin(state.kevin.walkCycleRad * 2f) * 0.020f * state.kevin.speedNormalized
                val baseEyeY = when {
                    state.kevin.hidingSpotId != null -> 0.92f
                    state.kevin.isSneaking -> 0.84f
                    else -> 1.20f
                }
                val safeFpp = cameraCollider.clampFirstPersonEye(
                    level = level,
                    floor = floor,
                    kx = kx,
                    kz = kz,
                    eyeX = kx + fwdX * 0.14f + shakeX,
                    eyeY = baseEyeY + headBob,
                    eyeZ = kz + fwdZ * 0.14f + shakeZ,
                )
                val desiredLookX = safeFpp.x + fwdX * 6.5f
                val desiredLookY = safeFpp.y - sin(pitchRad) * 3.8f
                val desiredLookZ = safeFpp.z + fwdZ * 6.5f
                desiredFov = if (aspect < 0.85f) 80f else 64f

                val lookSmooth = if (modeOrContextChanged) 1f else (dt * 16.0f).coerceAtMost(1f)
                camEyeX = safeFpp.x
                camEyeY = safeFpp.y
                camEyeZ = safeFpp.z
                camLookX += (desiredLookX - camLookX) * lookSmooth
                camLookY += (desiredLookY - camLookY) * lookSmooth
                camLookZ += (desiredLookZ - camLookZ) * lookSmooth

                eyeX = camEyeX
                eyeY = camEyeY
                eyeZ = camEyeZ
                lookX = camLookX
                lookY = camLookY
                lookZ = camLookZ
            }
        }

        cameraInitialized = true
        camFovDeg = if (modeOrContextChanged) desiredFov else {
            camFovDeg + (desiredFov - camFovDeg) * (dt * 7.5f).coerceAtMost(1f)
        }

        // Near plane 0.12m in OTS/FPP stays strictly inside the 0.28m collision sphere even at 78° vfov
        val nearPlane = when (effectiveMode) {
            CameraMode.OVERVIEW -> 0.90f
            CameraMode.THIRD_PERSON -> 0.12f
            CameraMode.FIRST_PERSON -> 0.12f
        }
        val farPlane = 140.0

        // Push camera projection, transform, and calibrated night exposure into Google Filament
        camera.setExposure(4.0f, 1.0f / 50.0f, 400.0f)
        camera.setProjection(camFovDeg.toDouble(), aspect.toDouble(), nearPlane.toDouble(), farPlane, Camera.Fov.VERTICAL)
        camera.lookAt(
            eyeX.toDouble(), eyeY.toDouble(), eyeZ.toDouble(),
            lookX.toDouble(), lookY.toDouble(), lookZ.toDouble(),
            0.0, 1.0, 0.0,
        )
        applyFogForMode(effectiveMode == CameraMode.OVERVIEW)

        // Sync picking & HUD projection matrices
        Matrix.perspectiveM(projMatrix, 0, camFovDeg, aspect, nearPlane, farPlane.toFloat())
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)
        synchronized(matrixLock) {
            System.arraycopy(vpMatrix, 0, cachedVp, 0, 16)
            System.arraycopy(invVpMatrix, 0, cachedInvVp, 0, 16)
        }

        // 2. Update Dynamic Filament Lights & IBL Exposure (passing camera basis for true back-edge rim light)
        updateDynamicLights(state, floor, timeSec, fwdX, fwdZ, rightX, rightZ)

        // 3. Update Retained Architecture, Rigged GLB Characters, Traps & Adaptive Atmospheric FX
        houseBuilder.update(state, effectiveMode, eyeX, eyeZ, isUltra, timeSec)
        characterRig.update(state, effectiveMode, dt, timeSec)
        dynamicEntities.update(state, effectiveMode, isUltra, timeSec, adaptiveLodScale)

        // 4. Emit projected tactical HUD markers
        labelFrameCounter++
        if (labelFrameCounter % 3 == 0) {
            emitProjectedLabels(state, floor)
        }
    }

    private fun updateDynamicLights(
        state: GameUiState,
        floor: Int,
        timeSec: Float,
        camFwdX: Float,
        camFwdZ: Float,
        camRightX: Float,
        camRightZ: Float,
    ) {
        if (scene.indirectLight !== activeIndirectLight) scene.indirectLight = activeIndirectLight
        if (scene.skybox !== skybox) scene.skybox = skybox

        val isBlackout = state.level.isNightBlackout && state.phase == GamePhase.PLAYING
        val ambientScale = when {
            isBlackout -> 0.46f
            state.phase == GamePhase.PREP -> 1.15f
            else -> 0.92f
        }
        // Restrained IBL keeps unlit stealth corners dark olive-gray so cast shadows & warm lamps pop
        val baseIbl = if (hdrEnvironment != null) 370f else 325f
        activeIndirectLight.intensity = baseIbl * ambientScale

        val moonInst = lightManager.getInstance(moonLightEntity)
        if (moonInst != 0) {
            val moonScale = if (isBlackout) 0.58f else if (state.phase == GamePhase.PREP) 1.08f else 1.0f
            lightManager.setIntensity(moonInst, 2_650f * moonScale)
        }

        val ws = HOUSE_WORLD_SCALE
        val r1 = lightManager.getInstance(roomLight1Entity)
        val r2 = lightManager.getInstance(roomLight2Entity)
        val roomPower = if (isBlackout) 32_000f else if (state.phase == GamePhase.PREP) 125_000f else 82_000f
        if (r1 != 0) {
            lightManager.setPosition(r1, state.level.gridWidth * 0.30f * ws, 2.02f * ws, state.level.gridHeight * 0.48f * ws)
            lightManager.setIntensity(r1, roomPower)
        }
        if (r2 != 0) {
            lightManager.setPosition(r2, state.level.gridWidth * 0.72f * ws, 2.02f * ws, state.level.gridHeight * 0.52f * ws)
            lightManager.setIntensity(r2, roomPower * 0.86f)
        }

        val sl = lightManager.getInstance(streetLampLightEntity)
        if (sl != 0) {
            val hum = 0.97f + sin(timeSec * 3.4f) * 0.03f
            lightManager.setPosition(sl, state.level.gridWidth * 0.5f * ws, 2.05f * ws, (state.level.gridHeight - 0.15f) * ws)
            lightManager.setIntensity(sl, (if (isBlackout) 76_000f else 125_000f) * hum)
        }

        val fi = lightManager.getInstance(fireLightEntity)
        if (fi != 0) {
            val firePos = state.level.fireplacePos
            if (floor == 0 && firePos != null) {
                val flick = 0.86f + sin(timeSec * 15f) * 0.14f + cos(timeSec * 23f) * 0.08f
                val isFurnace = state.level.theme == LevelTheme.BASEMENT_WORKSHOP
                lightManager.setPosition(fi, (firePos.first + 0.45f) * ws, 0.82f * ws, firePos.second * ws)
                if (isFurnace) {
                    lightManager.setColor(fi, 1.0f, 0.34f, 0.09f)
                } else {
                    lightManager.setColor(fi, 1.0f, 0.48f, 0.14f)
                }
                lightManager.setIntensity(fi, 115_000f * flick)
            } else if (floor == 0 && state.level.theme == LevelTheme.DUNCANS_TOY_CHEST) {
                val twinkle = 0.90f + sin(timeSec * 6f) * 0.12f
                lightManager.setPosition(fi, 7.5f * ws, 1.6f * ws, 5.5f * ws)
                lightManager.setColor(fi, 1.0f, 0.72f, 0.36f)
                lightManager.setIntensity(fi, 102_000f * twinkle)
            } else {
                lightManager.setPosition(fi, 7.5f * ws, 1.95f * ws, 5.0f * ws)
                lightManager.setColor(fi, 0.96f, 0.68f, 0.34f)
                lightManager.setIntensity(fi, if (isBlackout) 28_000f else 54_000f)
            }
        }

        // True back-edge rim light positioned slightly ahead & above-side of Kevin relative to camera
        val ki = lightManager.getInstance(kevinRimLightEntity)
        if (ki != 0) {
            if (state.kevin.pos.floor == floor && state.kevin.hidingSpotId == null) {
                val rimX = state.kevin.pos.x * ws + camFwdX * 0.72f + camRightX * 0.44f
                val rimZ = state.kevin.pos.y * ws + camFwdZ * 0.72f + camRightZ * 0.44f
                lightManager.setPosition(ki, rimX, 1.72f, rimZ)
                lightManager.setIntensity(ki, if (isBlackout) 20_000f else 16_000f)
            } else {
                lightManager.setIntensity(ki, 0f)
            }
        }

        // Prioritize the bandit closest to Kevin for the shadow-casting spotlight (spot0Entity)
        val kx = state.kevin.pos.x
        val kz = state.kevin.pos.y
        val activeBandits = state.bandits
            .filter {
                it.pos.floor == floor &&
                    it.alertState != BanditAlertState.DEFEATED &&
                    it.alertState != BanditAlertState.STUNNED
            }
            .sortedBy { b ->
                val dx = b.pos.x - kx
                val dz = b.pos.y - kz
                dx * dx + dz * dz
            }
        updateSpotLight(spot0Entity, activeBandits.getOrNull(0))
        updateSpotLight(spot1Entity, activeBandits.getOrNull(1))
    }

    private fun updateSpotLight(entity: Int, bandit: BanditState?) {
        val inst = lightManager.getInstance(entity)
        if (inst == 0) return
        if (bandit == null) {
            lightManager.setIntensity(inst, 0f)
            return
        }
        val ws = HOUSE_WORLD_SCALE
        val facing = bandit.visualFacingRad
        val dx = cos(facing)
        val dz = sin(facing)
        val lampY = if (bandit.identity == BanditIdentity.HARRY) 1.24f else 1.38f
        val ox = bandit.pos.x * ws + dx * 0.44f + dz * 0.21f
        val oz = bandit.pos.y * ws + dz * 0.44f - dx * 0.21f
        lightManager.setPosition(inst, ox, lampY, oz)
        lightManager.setDirection(inst, dx, -0.18f, dz)
        when (bandit.alertState) {
            BanditAlertState.CHASING -> {
                lightManager.setColor(inst, 1.0f, 0.22f, 0.18f)
                lightManager.setIntensity(inst, 108_000f)
            }
            BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> {
                lightManager.setColor(inst, 1.0f, 0.72f, 0.24f)
                lightManager.setIntensity(inst, 92_000f)
            }
            else -> {
                lightManager.setColor(inst, 0.94f, 0.96f, 0.92f)
                lightManager.setIntensity(inst, 84_000f)
            }
        }
    }

    fun screenToWorldGrid(screenX: Float, screenY: Float): GridPos? {
        val state = gameState
        val w = viewportW.toFloat()
        val h = viewportH.toFloat()
        if (w <= 1f || h <= 1f) return null

        val ndcX = (2f * screenX) / w - 1f
        val ndcY = 1f - (2f * screenY) / h

        val inv = FloatArray(16)
        synchronized(matrixLock) { System.arraycopy(cachedInvVp, 0, inv, 0, 16) }

        val worldNear = FloatArray(4)
        val worldFar = FloatArray(4)
        Matrix.multiplyMV(worldNear, 0, inv, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
        Matrix.multiplyMV(worldFar, 0, inv, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
        if (worldNear[3] == 0f || worldFar[3] == 0f) return null

        val nx = worldNear[0] / worldNear[3]
        val ny = worldNear[1] / worldNear[3]
        val nz = worldNear[2] / worldNear[3]
        val fx = worldFar[0] / worldFar[3]
        val fy = worldFar[1] / worldFar[3]
        val fz = worldFar[2] / worldFar[3]

        val dy = fy - ny
        if (abs(dy) < 0.0001f) return null
        val t = -ny / dy
        if (t < 0f) return null

        val hitX = nx + (fx - nx) * t
        val hitZ = nz + (fz - nz) * t
        val gx = floor(hitX / HOUSE_WORLD_SCALE).toInt()
        val gy = floor(hitZ / HOUSE_WORLD_SCALE).toInt()
        if (gx in 0 until state.level.gridWidth && gy in 0 until state.level.gridHeight) {
            return GridPos(gx, gy, state.viewedFloor)
        }
        return null
    }

    private fun emitProjectedLabels(state: GameUiState, floor: Int) {
        val labels = ArrayList<ProjectedLabel>()
        val vp = FloatArray(16)
        synchronized(matrixLock) { System.arraycopy(cachedVp, 0, vp, 0, 16) }
        val ws = HOUSE_WORLD_SCALE

        fun project(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
            val clip = FloatArray(4)
            Matrix.multiplyMV(clip, 0, vp, 0, floatArrayOf(wx, wy, wz, 1f), 0)
            if (clip[3] <= 0.1f) return null
            val ndcX = clip[0] / clip[3]
            val ndcY = clip[1] / clip[3]
            if (ndcX < -1.1f || ndcX > 1.1f || ndcY < -1.1f || ndcY > 1.1f) return null
            val sx = (ndcX * 0.5f + 0.5f) * viewportW
            val sy = (1f - (ndcY * 0.5f + 0.5f)) * viewportH
            return sx to sy
        }

        for (b in state.bandits.filter { it.pos.floor == floor }) {
            val speech = b.speechText
            if (!speech.isNullOrBlank()) {
                project(b.pos.x * ws, 2.15f, b.pos.y * ws)?.let { (sx, sy) ->
                    labels.add(ProjectedLabel("sp_${b.id}", speech, sx, sy, LabelKind.SPEECH_BUBBLE))
                }
            } else if (b.alertState == BanditAlertState.CHASING || b.alertState == BanditAlertState.SUSPICIOUS) {
                project(b.pos.x * ws, 2.05f, b.pos.y * ws)?.let { (sx, sy) ->
                    val sym = if (b.alertState == BanditAlertState.CHASING) "!" else "?"
                    labels.add(ProjectedLabel("al_${b.id}", sym, sx, sy, LabelKind.BANDIT_ALERT))
                }
            }
        }

        val lang = currentLanguage
        for (crate in state.supplyCrates.filter { !it.collected && it.pos.floor == floor }) {
            val dx = (crate.pos.x + 0.5f) - state.kevin.pos.x
            val dz = (crate.pos.y + 0.5f) - state.kevin.pos.y
            val distSq = dx * dx + dz * dz
            if (state.phase == GamePhase.PREP || distSq < 6.2f) {
                project((crate.pos.x + 0.5f) * ws, 1.25f, (crate.pos.y + 0.5f) * ws)?.let { (sx, sy) ->
                    val tag = crate.craftItem?.let {
                        LevelContentLocalization.trapText(it, lang).shortName
                    } ?: GameStrings.scrapUnit(lang, crate.scrapAmount)
                    labels.add(ProjectedLabel("item_${crate.id}", "+ $tag", sx, sy, LabelKind.HIDE_PROMPT))
                }
            }
        }

        for (fx in state.effects.filter { it.pos.floor == floor && it.text.isNotBlank() }) {
            val lift = (fx.ageSec / fx.durationSec).coerceIn(0f, 1f) * 1.45f
            project(fx.pos.x * ws, 1.55f + lift, fx.pos.y * ws)?.let { (sx, sy) ->
                labels.add(ProjectedLabel("fx_${fx.id}", fx.text, sx, sy, LabelKind.FLOATING_DAMAGE))
            }
        }

        onProjectedLabels(labels)
    }

    fun destroy() {
        houseBuilder.destroy()
        characterRig.destroy()
        dynamicEntities.destroy()

        val lights = intArrayOf(
            moonLightEntity, fireLightEntity, roomLight1Entity,
            roomLight2Entity, streetLampLightEntity, kevinRimLightEntity, spot0Entity, spot1Entity,
        )
        for (l in lights) {
            scene.removeEntity(l)
            engine.destroyEntity(l)
            entityManager.destroy(l)
        }
        scene.indirectLight = null
        scene.skybox = null
        view.colorGrading = null
        hdrEnvironment?.let { runCatching { environmentLoader.destroyEnvironment(it) } }
        fallbackIndirectLight?.let { engine.destroyIndirectLight(it) }
        engine.destroySkybox(skybox)
        engine.destroyColorGrading(colorGrading)
        materials.destroy()
        geometries.destroy()
    }

    private companion object {
        const val TAG = "FilamentSceneController"
    }
}
