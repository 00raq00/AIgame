package com.example.game.filament

import android.content.Context
import android.opengl.Matrix
import android.util.Log
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.CameraMode
import com.example.game.model.GameUiState
import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.Animator
import com.google.android.filament.gltfio.FilamentAsset
import io.github.sceneview.loaders.ModelLoader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * AAA Skeletal-Animated GLB Character Pipeline powered by Google Filament gltfio + SceneView ModelLoader.
 *
 * Key AAA upgrades:
 * - Uniform anatomical scaling per character (zero non-uniform distortion of normals or limbs).
 * - True skeletal crouch kinematics (lowers Hips, flexes UpLeg/Leg knees, pitches Spine/Spine1,
 *   and counter-pitches Neck/Head) instead of squashing root Y-scale.
 * - Hysteresis-stabilized Idle / Walk / Run cross-fading via native Filament `Animator.applyCrossFade`.
 * - Tactical arm aim posing so Harry & Marv hold their flashlights forward along their sightlines
 *   and Marv carries his forged steel crowbar cleanly during patrol, investigation, and pursuit.
 * - Distinct bone-socketed silhouettes (Kevin tactical stealth rucksack + Codec antenna/beacon,
 *   Harry winter knit watch-cap + flashlight, Marv utility bandolier + flashlight + crowbar).
 * - Supports drop-in bespoke GLB overrides (`models/kevin_tactical.glb`, `models/harry_intruder.glb`,
 *   `models/marv_intruder.glb`) while sharing `models/tactical_soldier.glb` as the bundled base rig.
 */
class FilamentGlbCharacterRig(
    private val context: Context,
    private val engine: Engine,
    private val scene: Scene,
    private val modelLoader: ModelLoader,
    private val pool: FilamentRenderPool,
) {
    private enum class AnimKind { IDLE, WALK, RUN }

    private data class CharacterProfile(
        val preferredAsset: String,
        val fallbackAsset: String,
        val uniformScale: Float,
        val bodyTint: FloatArray,
        val bodyRoughness: Float,
        val bodyMetallic: Float,
        val visorBaseColor: FloatArray,
        val visorEmissive: FloatArray,
        val attachFlashlight: Boolean,
        val attachCrowbar: Boolean,
        val attachKevinPack: Boolean,
        val attachHarryBeanie: Boolean,
        val attachMarvRig: Boolean,
    )

    private data class ClipKinematics(
        val naturalSpeedMps: Float,
        val leftHeelPhase: Float,
    )

    private class SkinnedCharacterSlot(
        val asset: FilamentAsset,
        val profile: CharacterProfile,
        val idleIdx: Int,
        val walkIdx: Int,
        val runIdx: Int,
        val naturalWalkSpeedMps: Float,
        val naturalRunSpeedMps: Float,
        val walkHeelPhase: Float,
        val runHeelPhase: Float,
        val hipsEntity: Int,
        val leftUpLegEntity: Int,
        val rightUpLegEntity: Int,
        val leftLegEntity: Int,
        val rightLegEntity: Int,
        val spineEntity: Int,
        val spine1Entity: Int,
        val spine2Entity: Int,
        val neckEntity: Int,
        val headEntity: Int,
        val rightArmEntity: Int,
        val rightForeArmEntity: Int,
        val rightHandEntity: Int,
        val leftArmEntity: Int,
        val leftForeArmEntity: Int,
        val leftHandEntity: Int,
        val propGroup: FilamentRenderPool.EntityGroup,
        val flashlightBody: Int = 0,
        val flashlightHead: Int = 0,
        val flashlightLens: Int = 0,
        val crowbarShaft: Int = 0,
        val crowbarHook: Int = 0,
        val codecBeacon: Int = 0,
        val kevinPackBody: Int = 0,
        val kevinPackPocket: Int = 0,
        val kevinAntenna: Int = 0,
        val harryBeanieCrown: Int = 0,
        val harryBeanieCuff: Int = 0,
        val marvPackRoll: Int = 0,
        val marvPouch: Int = 0,
    ) {
        var attachedToScene: Boolean = true
        var currentKind: AnimKind = AnimKind.IDLE
        var prevKind: AnimKind = AnimKind.IDLE
        var gaitPhase: Float = 0f // Normalized [0, 1) stride cycle locked to Left Heel Strike
        var idleTimeSec: Float = 0f
        var fadeWeight: Float = 1f
        var lastAlertVisorState: BanditAlertState? = null
    }

    private val transformManager = engine.transformManager
    private val renderableManager = engine.renderableManager

    private val kevinProfile = CharacterProfile(
        preferredAsset = "models/kevin_tactical.glb",
        fallbackAsset = "models/tactical_soldier.glb",
        uniformScale = 0.72f, // ~1.32m agile youth stealth operative in 1:1 metric scale
        bodyTint = floatArrayOf(0.64f, 0.69f, 0.71f, 1.0f), // MGS4 cool steel-frost tactical sneaking jacket
        bodyRoughness = 0.58f,
        bodyMetallic = 0.16f,
        visorBaseColor = floatArrayOf(0.08f, 0.28f, 0.28f, 1.0f),
        visorEmissive = floatArrayOf(0.18f, 0.92f, 0.78f),
        attachFlashlight = false,
        attachCrowbar = false,
        attachKevinPack = true,
        attachHarryBeanie = false,
        attachMarvRig = false,
    )

    private val harryProfile = CharacterProfile(
        preferredAsset = "models/harry_intruder.glb",
        fallbackAsset = "models/tactical_soldier.glb",
        uniformScale = 0.94f, // ~1.72m stocky intruder in 1:1 metric scale
        bodyTint = floatArrayOf(0.24f, 0.27f, 0.33f, 1.0f),
        bodyRoughness = 0.64f,
        bodyMetallic = 0.16f,
        visorBaseColor = floatArrayOf(0.18f, 0.14f, 0.08f, 1.0f),
        visorEmissive = floatArrayOf(0.90f, 0.58f, 0.16f),
        attachFlashlight = true,
        attachCrowbar = false,
        attachKevinPack = false,
        attachHarryBeanie = true,
        attachMarvRig = false,
    )

    private val marvProfile = CharacterProfile(
        preferredAsset = "models/marv_intruder.glb",
        fallbackAsset = "models/tactical_soldier.glb",
        uniformScale = 1.04f, // ~1.90m tall imposing intruder in 1:1 metric scale
        bodyTint = floatArrayOf(0.47f, 0.45f, 0.35f, 1.0f),
        bodyRoughness = 0.66f,
        bodyMetallic = 0.14f,
        visorBaseColor = floatArrayOf(0.18f, 0.14f, 0.08f, 1.0f),
        visorEmissive = floatArrayOf(0.84f, 0.52f, 0.16f),
        attachFlashlight = true,
        attachCrowbar = true,
        attachKevinPack = false,
        attachHarryBeanie = false,
        attachMarvRig = true,
    )

    private var kevinSlot: SkinnedCharacterSlot? = null
    private val banditSlots = HashMap<String, SkinnedCharacterSlot>()

    private val rootMat = FloatArray(16)
    private val boneMat = FloatArray(16)
    private val modMat = FloatArray(16)
    private val worldMat = FloatArray(16)
    private val localOffMat = FloatArray(16)
    private val propMat = FloatArray(16)

    init {
        kevinSlot = loadCharacterSlot(kevinProfile)
    }

    private fun assetExists(path: String): Boolean = try {
        context.assets.open(path).use { true }
    } catch (_: Exception) {
        false
    }

    private fun loadCharacterSlot(profile: CharacterProfile): SkinnedCharacterSlot? {
        val chosenPath = if (assetExists(profile.preferredAsset)) profile.preferredAsset else profile.fallbackAsset
        val asset = try {
            modelLoader.createModel(chosenPath)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to load rigged GLB character: $chosenPath", t)
            null
        } ?: return null

        // Attach all GLB renderable & bone entities to Filament Scene and enable real-time shadows
        scene.addEntities(asset.entities)
        for (re in asset.renderableEntities) {
            val ri = renderableManager.getInstance(re)
            if (ri != 0) {
                renderableManager.setCastShadows(ri, true)
                renderableManager.setReceiveShadows(ri, true)
            }
        }

        // Customize per-character PBR tactical materials on the gltfio Ubershader instances
        applyCharacterMaterialStyle(asset, profile)

        val animator = asset.instance.animator
        val idleIdx = findAnimationIndex(animator, listOf("idle", "stand", "breath"), fallback = 0)
        val walkIdx = findAnimationIndex(animator, listOf("walk", "sneak", "patrol"), fallback = (animator.animationCount - 1).coerceAtLeast(0))
        val runIdx = findAnimationIndex(animator, listOf("run", "sprint", "jog"), fallback = 1.coerceAtMost((animator.animationCount - 1).coerceAtLeast(0)))

        val hips = findBoneEntity(asset, listOf("mixamorig:Hips", "Hips", "hips", "pelvis"))
        val leftUpLeg = findBoneEntity(asset, listOf("mixamorig:LeftUpLeg", "LeftUpLeg", "thigh_l"))
        val rightUpLeg = findBoneEntity(asset, listOf("mixamorig:RightUpLeg", "RightUpLeg", "thigh_r"))
        val leftLeg = findBoneEntity(asset, listOf("mixamorig:LeftLeg", "LeftLeg", "calf_l"))
        val rightLeg = findBoneEntity(asset, listOf("mixamorig:RightLeg", "RightLeg", "calf_r"))
        val spine = findBoneEntity(asset, listOf("mixamorig:Spine", "Spine", "spine"))
        val spine1 = findBoneEntity(asset, listOf("mixamorig:Spine1", "Spine1", "spine_01"))
        val spine2 = findBoneEntity(asset, listOf("mixamorig:Spine2", "Spine2", "Chest", "spine_02"))
        val neck = findBoneEntity(asset, listOf("mixamorig:Neck", "Neck", "neck"))
        val head = findBoneEntity(asset, listOf("mixamorig:Head", "Head", "head"))
        val rightArm = findBoneEntity(asset, listOf("mixamorig:RightArm", "RightArm", "upperarm_r"))
        val rightForeArm = findBoneEntity(asset, listOf("mixamorig:RightForeArm", "RightForeArm", "lowerarm_r"))
        val rightHand = findBoneEntity(asset, listOf("mixamorig:RightHand", "RightHand", "hand_r"))
        val leftArm = findBoneEntity(asset, listOf("mixamorig:LeftArm", "LeftArm", "upperarm_l"))
        val leftForeArm = findBoneEntity(asset, listOf("mixamorig:LeftForeArm", "LeftForeArm", "lowerarm_l"))
        val leftHand = findBoneEntity(asset, listOf("mixamorig:LeftHand", "LeftHand", "hand_l"))
        val leftFoot = findBoneEntity(asset, listOf("mixamorig:LeftFoot", "LeftFoot", "mixamorig:LeftToeBase", "foot_l"))
        val rightFoot = findBoneEntity(asset, listOf("mixamorig:RightFoot", "RightFoot", "mixamorig:RightToeBase", "foot_r"))

        // Calibrate exact natural ground speed & heel-strike phase from the GLB's own foot bones
        val walkKin = measureClipKinematics(
            asset = asset,
            animIdx = walkIdx,
            leftFootEntity = leftFoot,
            rightFootEntity = rightFoot,
            uniformScale = profile.uniformScale,
            fallbackSpeedMps = 1.38f * profile.uniformScale,
        )
        val runKin = measureClipKinematics(
            asset = asset,
            animIdx = runIdx,
            leftFootEntity = leftFoot,
            rightFootEntity = rightFoot,
            uniformScale = profile.uniformScale,
            fallbackSpeedMps = 3.25f * profile.uniformScale,
        )

        // Create bone-socketed tactical gear entities so Kevin, Harry, and Marv have distinct silhouettes
        val propGroup = pool.createGroup()
        var flBody = 0; var flHead = 0; var flLens = 0
        if (profile.attachFlashlight) {
            flBody = pool.spawnCylinder(
                propGroup, 0f, -20f, 0f, 0.044f, 0.24f, 0.044f,
                0.16f, 0.18f, 0.21f, kind = PbrSurfaceKind.METAL, shininess = 84f,
            )
            flHead = pool.spawnCylinder(
                propGroup, 0f, -20f, 0f, 0.068f, 0.065f, 0.068f,
                0.38f, 0.42f, 0.46f, kind = PbrSurfaceKind.METAL, shininess = 90f,
            )
            flLens = pool.spawnSphere(
                propGroup, 0f, -20f, 0f, 0.056f, 0.026f, 0.056f,
                1.0f, 0.96f, 0.86f, kind = PbrSurfaceKind.SOLID, emissive = 1.85f, castShadows = false,
            )
        }
        var cbShaft = 0; var cbHook = 0
        if (profile.attachCrowbar) {
            cbShaft = pool.spawnCylinder(
                propGroup, 0f, -20f, 0f, 0.024f, 0.58f, 0.024f,
                0.34f, 0.38f, 0.42f, kind = PbrSurfaceKind.METAL, shininess = 88f,
            )
            cbHook = pool.spawnBox(
                propGroup, 0f, -20f, 0f, 0.036f, 0.12f, 0.020f,
                0.56f, 0.16f, 0.14f, kind = PbrSurfaceKind.METAL, shininess = 84f, beveled = true,
            )
        }
        var beacon = 0; var packBody = 0; var packPocket = 0; var antenna = 0
        if (profile.attachKevinPack) {
            packBody = pool.spawnBox(
                propGroup, 0f, -20f, 0f, 0.28f, 0.34f, 0.14f,
                0.24f, 0.27f, 0.22f, kind = PbrSurfaceKind.FABRIC_KNIT, beveled = true,
            )
            packPocket = pool.spawnBox(
                propGroup, 0f, -20f, 0f, 0.22f, 0.14f, 0.06f,
                0.36f, 0.16f, 0.16f, kind = PbrSurfaceKind.LEATHER, beveled = true,
            )
            antenna = pool.spawnCylinder(
                propGroup, 0f, -20f, 0f, 0.012f, 0.26f, 0.012f,
                0.22f, 0.24f, 0.26f, kind = PbrSurfaceKind.METAL, castShadows = false,
            )
            beacon = pool.spawnSphere(
                propGroup, 0f, -20f, 0f, 0.026f, 0.026f, 0.026f,
                0.18f, 0.96f, 0.72f, kind = PbrSurfaceKind.SOLID, emissive = 1.65f, castShadows = false,
            )
        }
        var beanieCrown = 0; var beanieCuff = 0
        if (profile.attachHarryBeanie) {
            beanieCrown = pool.spawnSphere(
                propGroup, 0f, -20f, 0f, 0.24f, 0.22f, 0.25f,
                0.14f, 0.16f, 0.20f, kind = PbrSurfaceKind.FABRIC_KNIT,
            )
            beanieCuff = pool.spawnCylinder(
                propGroup, 0f, -20f, 0f, 0.25f, 0.07f, 0.26f,
                0.19f, 0.21f, 0.26f, kind = PbrSurfaceKind.FABRIC_KNIT,
            )
        }
        var marvRoll = 0; var marvPouch = 0
        if (profile.attachMarvRig) {
            marvRoll = pool.spawnCylinder(
                propGroup, 0f, -20f, 0f, 0.12f, 0.34f, 0.12f,
                0.22f, 0.24f, 0.18f, kind = PbrSurfaceKind.FABRIC_KNIT,
            )
            marvPouch = pool.spawnBox(
                propGroup, 0f, -20f, 0f, 0.14f, 0.16f, 0.09f,
                0.28f, 0.20f, 0.14f, kind = PbrSurfaceKind.LEATHER, beveled = true,
            )
        }

        // Prime initial Idle pose so GPU skinning buffers are valid before first render frame
        if (animator.animationCount > 0) {
            animator.applyAnimation(idleIdx, 0f)
            animator.updateBoneMatrices()
        }

        return SkinnedCharacterSlot(
            asset = asset,
            profile = profile,
            idleIdx = idleIdx,
            walkIdx = walkIdx,
            runIdx = runIdx,
            naturalWalkSpeedMps = walkKin.naturalSpeedMps,
            naturalRunSpeedMps = runKin.naturalSpeedMps,
            walkHeelPhase = walkKin.leftHeelPhase,
            runHeelPhase = runKin.leftHeelPhase,
            hipsEntity = hips,
            leftUpLegEntity = leftUpLeg,
            rightUpLegEntity = rightUpLeg,
            leftLegEntity = leftLeg,
            rightLegEntity = rightLeg,
            spineEntity = spine,
            spine1Entity = spine1,
            spine2Entity = spine2,
            neckEntity = neck,
            headEntity = head,
            rightArmEntity = rightArm,
            rightForeArmEntity = rightForeArm,
            rightHandEntity = rightHand,
            leftArmEntity = leftArm,
            leftForeArmEntity = leftForeArm,
            leftHandEntity = leftHand,
            propGroup = propGroup,
            flashlightBody = flBody,
            flashlightHead = flHead,
            flashlightLens = flLens,
            crowbarShaft = cbShaft,
            crowbarHook = cbHook,
            codecBeacon = beacon,
            kevinPackBody = packBody,
            kevinPackPocket = packPocket,
            kevinAntenna = antenna,
            harryBeanieCrown = beanieCrown,
            harryBeanieCuff = beanieCuff,
            marvPackRoll = marvRoll,
            marvPouch = marvPouch,
        )
    }

    private fun applyCharacterMaterialStyle(asset: FilamentAsset, profile: CharacterProfile) {
        val instances = asset.instance.materialInstances
        for (mi in instances) {
            val matName = runCatching { mi.name ?: "" }.getOrDefault("").lowercase()
            val isVisor = matName.contains("visor") || matName.contains("glass") || matName.contains("optic")
            if (isVisor) {
                runCatching {
                    mi.setParameter(
                        "baseColorFactor",
                        profile.visorBaseColor[0],
                        profile.visorBaseColor[1],
                        profile.visorBaseColor[2],
                        profile.visorBaseColor[3],
                    )
                }
                runCatching { mi.setParameter("metallicFactor", 0.85f) }
                runCatching { mi.setParameter("roughnessFactor", 0.14f) }
                runCatching {
                    mi.setParameter(
                        "emissiveFactor",
                        profile.visorEmissive[0],
                        profile.visorEmissive[1],
                        profile.visorEmissive[2],
                    )
                }
            } else {
                runCatching {
                    mi.setParameter(
                        "baseColorFactor",
                        profile.bodyTint[0],
                        profile.bodyTint[1],
                        profile.bodyTint[2],
                        profile.bodyTint[3],
                    )
                }
                runCatching { mi.setParameter("metallicFactor", profile.bodyMetallic) }
                runCatching { mi.setParameter("roughnessFactor", profile.bodyRoughness) }
            }
        }
    }

    private fun updateBanditAlertVisor(slot: SkinnedCharacterSlot, alertState: BanditAlertState) {
        if (slot.lastAlertVisorState == alertState) return
        slot.lastAlertVisorState = alertState
        val (er, eg, eb) = when (alertState) {
            BanditAlertState.CHASING -> Triple(1.85f, 0.18f, 0.16f)
            BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> Triple(1.45f, 0.88f, 0.16f)
            BanditAlertState.STUNNED -> Triple(0.45f, 0.55f, 0.95f)
            BanditAlertState.DEFEATED -> Triple(0.04f, 0.04f, 0.05f)
            BanditAlertState.PATROL -> Triple(
                slot.profile.visorEmissive[0],
                slot.profile.visorEmissive[1],
                slot.profile.visorEmissive[2],
            )
        }
        for (mi in slot.asset.instance.materialInstances) {
            val matName = runCatching { mi.name ?: "" }.getOrDefault("").lowercase()
            if (matName.contains("visor") || matName.contains("glass") || matName.contains("optic")) {
                runCatching { mi.setParameter("emissiveFactor", er, eg, eb) }
            }
        }
    }

    private fun findAnimationIndex(animator: Animator, keywords: List<String>, fallback: Int): Int {
        val count = animator.animationCount
        if (count <= 0) return 0
        for (kw in keywords) {
            for (i in 0 until count) {
                val n = animator.getAnimationName(i).lowercase()
                if (n.contains(kw)) return i
            }
        }
        return fallback.coerceIn(0, count - 1)
    }

    private fun findBoneEntity(asset: FilamentAsset, candidates: List<String>): Int {
        for (name in candidates) {
            val e = asset.getFirstEntityByName(name)
            if (e != 0) return e
        }
        return 0
    }

    private fun setSlotVisible(slot: SkinnedCharacterSlot, visible: Boolean) {
        if (slot.attachedToScene != visible) {
            slot.attachedToScene = visible
            if (visible) {
                scene.addEntities(slot.asset.entities)
            } else {
                scene.removeEntities(slot.asset.entities)
            }
        }
        slot.propGroup.setVisible(visible)
    }

    fun update(state: GameUiState, effectiveMode: CameraMode, dt: Float, timeSec: Float) {
        val floor = state.viewedFloor

        // 1. Update Kevin Skinned GLB Rig
        kevinSlot?.let { slot ->
            val showKevin = state.kevin.pos.floor == floor &&
                state.kevin.hidingSpotId == null &&
                effectiveMode != CameraMode.FIRST_PERSON
            setSlotVisible(slot, showKevin)
            if (showKevin) {
                animateKevin(slot, state, dt, timeSec)
            }
        }

        // 2. Update Harry & Marv Skinned GLB Rigs
        val seenIds = HashSet<String>(state.bandits.size)
        for (bandit in state.bandits) {
            seenIds.add(bandit.id)
            val slot = banditSlots[bandit.id] ?: run {
                val prof = if (bandit.identity == BanditIdentity.HARRY) harryProfile else marvProfile
                loadCharacterSlot(prof)?.also { banditSlots[bandit.id] = it }
            } ?: continue
            val showBandit = bandit.pos.floor == floor
            setSlotVisible(slot, showBandit)
            if (showBandit) {
                animateBandit(slot, bandit, dt, timeSec)
            }
        }
        for ((id, slot) in banditSlots) {
            if (id !in seenIds) setSlotVisible(slot, false)
        }
    }

    /**
     * Measures the true natural stance-foot speed (m/s) and Left-Foot heel-strike phase [0, 1)
     * directly from the loaded GLB skeleton at its active [uniformScale], preventing foot sliding
     * and ensuring Walk <-> Run cross-fades lock both feet in phase.
     */
    private fun measureClipKinematics(
        asset: FilamentAsset,
        animIdx: Int,
        leftFootEntity: Int,
        rightFootEntity: Int,
        uniformScale: Float,
        fallbackSpeedMps: Float,
    ): ClipKinematics {
        val animator = asset.instance.animator
        if (animator.animationCount <= animIdx || leftFootEntity == 0 || rightFootEntity == 0) {
            return ClipKinematics(fallbackSpeedMps, 0f)
        }
        val dur = animator.getAnimationDuration(animIdx)
        if (dur <= 0.08f) return ClipKinematics(fallbackSpeedMps, 0f)

        val rootTi = transformManager.getInstance(asset.root)
        val leftTi = transformManager.getInstance(leftFootEntity)
        val rightTi = transformManager.getInstance(rightFootEntity)
        if (rootTi == 0 || leftTi == 0 || rightTi == 0) {
            return ClipKinematics(fallbackSpeedMps, 0f)
        }

        // Put root at identity translation/rotation with uniform character scale
        Matrix.setIdentityM(rootMat, 0)
        Matrix.scaleM(rootMat, 0, uniformScale, uniformScale, uniformScale)
        transformManager.setTransform(rootTi, rootMat)

        val n = 32
        val lx = FloatArray(n); val ly = FloatArray(n); val lz = FloatArray(n)
        val rx = FloatArray(n); val ry = FloatArray(n); val rz = FloatArray(n)
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE

        for (i in 0 until n) {
            val t = (i.toFloat() / n.toFloat()) * dur
            animator.applyAnimation(animIdx, t)
            animator.updateBoneMatrices()

            transformManager.getWorldTransform(leftTi, worldMat)
            lx[i] = worldMat[12]; ly[i] = worldMat[13]; lz[i] = worldMat[14]
            transformManager.getWorldTransform(rightTi, worldMat)
            rx[i] = worldMat[12]; ry[i] = worldMat[13]; rz[i] = worldMat[14]

            if (ly[i] < minY) minY = ly[i]; if (ly[i] > maxY) maxY = ly[i]
            if (ry[i] < minY) minY = ry[i]; if (ry[i] > maxY) maxY = ry[i]
            if (lx[i] < minX) minX = lx[i]; if (lx[i] > maxX) maxX = lx[i]
            if (lz[i] < minZ) minZ = lz[i]; if (lz[i] > maxZ) maxZ = lz[i]
        }

        val useXAxis = (maxX - minX) > (maxZ - minZ)
        val lAxis = if (useXAxis) lx else lz
        val rAxis = if (useXAxis) rx else rz
        val stanceMaxY = minY + (maxY - minY) * 0.36f
        val dtSample = dur / n.toFloat()

        var stanceDist = 0f
        var stanceSigned = 0f
        var stanceTime = 0f
        for (i in 0 until n) {
            val next = (i + 1) % n
            val leftStance = ly[i] <= ry[i]
            val footY = if (leftStance) ly[i] else ry[i]
            if (footY <= stanceMaxY) {
                val delta = if (leftStance) (lAxis[next] - lAxis[i]) else (rAxis[next] - rAxis[i])
                stanceDist += abs(delta)
                stanceSigned += delta
                stanceTime += dtSample
            }
        }

        val rawSpeed = if (stanceTime > 0.05f) stanceDist / stanceTime else fallbackSpeedMps
        val clampedSpeed = rawSpeed.coerceIn(fallbackSpeedMps * 0.55f, fallbackSpeedMps * 1.65f)

        // Forward reach is opposite to backward stance travel direction -> Left Heel Strike phase
        val fwdSign = if (stanceSigned >= 0f) -1f else 1f
        var bestIdx = 0
        var bestReach = -Float.MAX_VALUE
        for (i in 0 until n) {
            val reach = fwdSign * lAxis[i]
            if (reach > bestReach) {
                bestReach = reach
                bestIdx = i
            }
        }
        return ClipKinematics(
            naturalSpeedMps = clampedSpeed,
            leftHeelPhase = bestIdx.toFloat() / n.toFloat(),
        )
    }

    /**
     * Phase-locked locomotion playback:
     * - Advances shared normalized [SkinnedCharacterSlot.gaitPhase] using exact formula:
     *   `playbackRate = groundSpeedMps / naturalClipSpeedMps` so feet never slip on the floor.
     * - Preserves stride phase seamlessly across Walk <-> Run cross-fades via calibrated heel-strike offsets.
     */
    private fun stepSkeletalAnimation(
        slot: SkinnedCharacterSlot,
        desiredKind: AnimKind,
        groundSpeedMps: Float,
        dt: Float,
        idleRate: Float = 0.95f,
        freezePose: Boolean = false,
    ) {
        val animator = slot.asset.instance.animator
        if (animator.animationCount <= 0) return

        if (desiredKind != slot.currentKind) {
            slot.prevKind = slot.currentKind
            slot.currentKind = desiredKind
            slot.fadeWeight = 0f
        }

        fun clipIndex(kind: AnimKind): Int = when (kind) {
            AnimKind.IDLE -> slot.idleIdx
            AnimKind.WALK -> slot.walkIdx
            AnimKind.RUN -> slot.runIdx
        }

        fun clipNaturalSpeed(kind: AnimKind): Float = when (kind) {
            AnimKind.WALK -> slot.naturalWalkSpeedMps
            AnimKind.RUN -> slot.naturalRunSpeedMps
            AnimKind.IDLE -> 1.0f
        }

        fun clipHeelOffset(kind: AnimKind): Float = when (kind) {
            AnimKind.WALK -> slot.walkHeelPhase
            AnimKind.RUN -> slot.runHeelPhase
            AnimKind.IDLE -> 0f
        }

        val curIdx = clipIndex(slot.currentKind)
        val curDur = animator.getAnimationDuration(curIdx).coerceAtLeast(0.1f)
        val prevIdx = clipIndex(slot.prevKind)
        val prevDur = animator.getAnimationDuration(prevIdx).coerceAtLeast(0.1f)

        // Advance cross-fade weight smoothly (S-curve easing for organic transitions)
        if (slot.fadeWeight < 1f) {
            val fadeRate = if (slot.currentKind == AnimKind.IDLE) 5.5f else 4.5f
            slot.fadeWeight = (slot.fadeWeight + dt * fadeRate).coerceAtMost(1f)
        }
        val smoothFade = slot.fadeWeight * slot.fadeWeight * (3f - 2f * slot.fadeWeight)

        if (!freezePose) {
            val idleDur = animator.getAnimationDuration(slot.idleIdx).coerceAtLeast(0.1f)
            slot.idleTimeSec = (slot.idleTimeSec + dt * idleRate) % idleDur

            // Advance shared locomotion gaitPhase using exact (groundSpeed / naturalClipSpeed)
            val curIsLoco = slot.currentKind != AnimKind.IDLE
            val prevIsLoco = slot.prevKind != AnimKind.IDLE && slot.fadeWeight < 1f
            if (curIsLoco || prevIsLoco) {
                val effNatSpeed: Float
                val effDur: Float
                if (curIsLoco && prevIsLoco) {
                    val natPrev = clipNaturalSpeed(slot.prevKind)
                    val natCur = clipNaturalSpeed(slot.currentKind)
                    effNatSpeed = natPrev + (natCur - natPrev) * smoothFade
                    effDur = prevDur + (curDur - prevDur) * smoothFade
                } else if (curIsLoco) {
                    effNatSpeed = clipNaturalSpeed(slot.currentKind)
                    effDur = curDur
                } else {
                    effNatSpeed = clipNaturalSpeed(slot.prevKind)
                    effDur = prevDur
                }
                val playbackRate = (groundSpeedMps / effNatSpeed.coerceAtLeast(0.25f)).coerceIn(0f, 2.4f)
                slot.gaitPhase = (slot.gaitPhase + (dt * playbackRate) / effDur) % 1f
            }
        }

        fun sampleTime(kind: AnimKind, dur: Float): Float = when (kind) {
            AnimKind.IDLE -> slot.idleTimeSec % dur
            AnimKind.WALK, AnimKind.RUN -> ((slot.gaitPhase + clipHeelOffset(kind)) % 1f) * dur
        }

        val curTime = sampleTime(slot.currentKind, curDur)
        animator.applyAnimation(curIdx, curTime)

        if (slot.fadeWeight < 1f && slot.prevKind != slot.currentKind) {
            val prevTime = sampleTime(slot.prevKind, prevDur)
            animator.applyCrossFade(prevIdx, prevTime, smoothFade)
        }
    }

    private fun applyBoneLocalRotation(entity: Int, rotXDeg: Float, rotYDeg: Float, rotZDeg: Float) {
        if (entity == 0) return
        if (rotXDeg == 0f && rotYDeg == 0f && rotZDeg == 0f) return
        val ti = transformManager.getInstance(entity)
        if (ti == 0) return
        transformManager.getTransform(ti, boneMat)
        Matrix.setIdentityM(modMat, 0)
        if (rotYDeg != 0f) Matrix.rotateM(modMat, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(modMat, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(modMat, 0, rotZDeg, 0f, 0f, 1f)
        Matrix.multiplyMM(localOffMat, 0, boneMat, 0, modMat, 0)
        transformManager.setTransform(ti, localOffMat)
    }

    private fun applyBoneLocalTranslation(entity: Int, tx: Float, ty: Float, tz: Float) {
        if (entity == 0) return
        if (tx == 0f && ty == 0f && tz == 0f) return
        val ti = transformManager.getInstance(entity)
        if (ti == 0) return
        transformManager.getTransform(ti, boneMat)
        boneMat[12] += tx
        boneMat[13] += ty
        boneMat[14] += tz
        transformManager.setTransform(ti, boneMat)
    }

    private fun animateKevin(slot: SkinnedCharacterSlot, state: GameUiState, dt: Float, timeSec: Float) {
        val kevin = state.kevin
        val groundMps = kevin.groundSpeedMps.coerceAtLeast(0f)
        val spd = kevin.speedNormalized.coerceIn(0f, 1.2f)
        val crouch = kevin.crouchBlend.coerceIn(0f, 1f)

        // Hysteresis-stabilized Idle <-> Walk <-> Run driven by true metric ground speed (walk 1.2, run 2.6 m/s)
        val desiredAnim = when (slot.currentKind) {
            AnimKind.IDLE -> when {
                groundMps > 1.75f && crouch <= 0.45f -> AnimKind.RUN
                groundMps > 0.08f -> AnimKind.WALK
                else -> AnimKind.IDLE
            }
            AnimKind.WALK -> when {
                groundMps < 0.04f -> AnimKind.IDLE
                groundMps > 1.75f && crouch < 0.40f -> AnimKind.RUN
                else -> AnimKind.WALK
            }
            AnimKind.RUN -> when {
                groundMps < 0.04f -> AnimKind.IDLE
                crouch > 0.45f || groundMps < 1.50f -> AnimKind.WALK
                else -> AnimKind.RUN
            }
        }

        // Uniform anatomical scale — placed in HOUSE_WORLD_SCALE world meters
        val yawDeg = -(kevin.visualFacingRad * 180f / PI.toFloat()) - 90f
        val turnDeg = (kevin.turnTiltRad * 180f / PI.toFloat()).coerceIn(-16f, 16f)
        val s = slot.profile.uniformScale

        Matrix.setIdentityM(rootMat, 0)
        Matrix.translateM(rootMat, 0, kevin.pos.x * HOUSE_WORLD_SCALE, 0.0f, kevin.pos.y * HOUSE_WORLD_SCALE)
        Matrix.rotateM(rootMat, 0, yawDeg, 0f, 1f, 0f)
        if (turnDeg != 0f) Matrix.rotateM(rootMat, 0, -turnDeg * 0.42f, 0f, 0f, 1f)
        Matrix.scaleM(rootMat, 0, s, s, s)

        val rootTi = transformManager.getInstance(slot.asset.root)
        if (rootTi != 0) transformManager.setTransform(rootTi, rootMat)

        stepSkeletalAnimation(slot, desiredAnim, groundMps, dt, idleRate = 1.0f)

        // Authentic anatomical MGS4 tactical crouch kinematics (hips drop + knee flex + torso pitch + head counter-level)
        if (crouch > 0.01f) {
            applyBoneLocalTranslation(slot.hipsEntity, 0f, -crouch * 24f, 0f)
            applyBoneLocalRotation(slot.leftUpLegEntity, rotXDeg = -crouch * 32f, rotYDeg = 0f, rotZDeg = 0f)
            applyBoneLocalRotation(slot.rightUpLegEntity, rotXDeg = -crouch * 32f, rotYDeg = 0f, rotZDeg = 0f)
            applyBoneLocalRotation(slot.leftLegEntity, rotXDeg = crouch * 54f, rotYDeg = 0f, rotZDeg = 0f)
            applyBoneLocalRotation(slot.rightLegEntity, rotXDeg = crouch * 54f, rotYDeg = 0f, rotZDeg = 0f)
            applyBoneLocalRotation(slot.spineEntity, rotXDeg = crouch * 20f, rotYDeg = turnDeg * 0.55f, rotZDeg = 0f)
            applyBoneLocalRotation(slot.spine1Entity, rotXDeg = crouch * 10f, rotYDeg = 0f, rotZDeg = 0f)
        } else if (turnDeg != 0f) {
            applyBoneLocalRotation(slot.spineEntity, rotXDeg = 0f, rotYDeg = turnDeg * 0.65f, rotZDeg = 0f)
        }

        val idleScan = sin(timeSec * 1.15f) * 14f * (1f - spd * 0.85f)
        applyBoneLocalRotation(slot.neckEntity, rotXDeg = -crouch * 12f, rotYDeg = turnDeg * 0.35f, rotZDeg = 0f)
        applyBoneLocalRotation(slot.headEntity, rotXDeg = -crouch * 14f, rotYDeg = idleScan + turnDeg * 0.45f, rotZDeg = 0f)

        slot.asset.instance.animator.updateBoneMatrices()

        // Bone-socketed Kevin tactical stealth rucksack + radio antenna + Codec telemetry beacon on Spine2
        if (slot.spine2Entity != 0) {
            val ti = transformManager.getInstance(slot.spine2Entity)
            if (ti != 0) {
                transformManager.getWorldTransform(ti, worldMat)
                updateBoneProp(slot.kevinPackBody, worldMat, 0f, 3f, -18f, 26f, 32f, 14f)
                updateBoneProp(slot.kevinPackPocket, worldMat, 0f, -4f, -26f, 20f, 14f, 6f)
                updateBoneProp(slot.kevinAntenna, worldMat, -9f, 24f, -16f, 1.2f, 26f, 1.2f)
                updateBoneProp(slot.codecBeacon, worldMat, -10.5f, 13.0f, -15.5f, 2.4f, 2.4f, 2.4f)
            }
        }
    }

    private fun animateBandit(slot: SkinnedCharacterSlot, bandit: BanditState, dt: Float, timeSec: Float) {
        updateBanditAlertVisor(slot, bandit.alertState)

        val isDefeated = bandit.alertState == BanditAlertState.DEFEATED
        val isStunned = bandit.alertState == BanditAlertState.STUNNED
        val isSlowed = bandit.slowTimerSec > 0f
        val groundMps = if (isDefeated || isStunned) 0f else bandit.groundSpeedMps.coerceAtLeast(0f)
        val spd = bandit.speedNormalized.coerceIn(0f, 1.2f)

        // Hysteresis-stabilized Idle <-> Walk <-> Run driven by real metric speed (patrol 1.0, chase 2.3 m/s)
        val desiredAnim = when {
            isDefeated || isStunned -> AnimKind.IDLE
            slot.currentKind == AnimKind.IDLE -> when {
                groundMps > 1.65f -> AnimKind.RUN
                groundMps > 0.07f -> AnimKind.WALK
                else -> AnimKind.IDLE
            }
            slot.currentKind == AnimKind.WALK -> when {
                groundMps < 0.035f -> AnimKind.IDLE
                groundMps > 1.65f -> AnimKind.RUN
                else -> AnimKind.WALK
            }
            else -> when {
                groundMps < 0.035f -> AnimKind.IDLE
                groundMps < 1.40f -> AnimKind.WALK
                else -> AnimKind.RUN
            }
        }

        val yawDeg = -(bandit.visualFacingRad * 180f / PI.toFloat()) - 90f
        val recoilT = (bandit.hitRecoilSec / 0.75f).coerceIn(0f, 1f)
        val stunSway = if (isStunned) sin(timeSec * 6.2f) * 11f else 0f
        val limpRoll = if (isSlowed && !isDefeated && spd > 0.06f) sin(bandit.walkCycleRad) * 6.5f else 0f
        val s = slot.profile.uniformScale

        Matrix.setIdentityM(rootMat, 0)
        Matrix.translateM(rootMat, 0, bandit.pos.x * HOUSE_WORLD_SCALE, if (isDefeated) 0.16f else 0.0f, bandit.pos.y * HOUSE_WORLD_SCALE)
        Matrix.rotateM(rootMat, 0, yawDeg, 0f, 1f, 0f)
        if (isDefeated) {
            Matrix.rotateM(rootMat, 0, 90f, 1f, 0f, 0f)
        } else if (stunSway != 0f || limpRoll != 0f) {
            Matrix.rotateM(rootMat, 0, stunSway + limpRoll, 0f, 0f, 1f)
        }
        Matrix.scaleM(rootMat, 0, s, s, s)

        val rootTi = transformManager.getInstance(slot.asset.root)
        if (rootTi != 0) transformManager.setTransform(rootTi, rootMat)

        stepSkeletalAnimation(
            slot = slot,
            desiredKind = desiredAnim,
            groundSpeedMps = groundMps,
            dt = dt,
            idleRate = if (isStunned) 0.55f else 0.90f,
            freezePose = isDefeated,
        )

        // Procedural combat/alert spine, tactical flashlight arm carry, and head sweep
        if (!isDefeated) {
            val spinePitch = when {
                recoilT > 0.02f -> -recoilT * 32f
                isStunned -> 24f + sin(timeSec * 7.4f) * 6f
                bandit.alertState == BanditAlertState.CHASING -> 8f
                else -> 0f
            }
            if (spinePitch != 0f) {
                applyBoneLocalRotation(slot.spineEntity, rotXDeg = spinePitch, rotYDeg = 0f, rotZDeg = 0f)
            }
            val sweepYaw = when {
                isStunned -> sin(timeSec * 5.0f) * 20f
                bandit.alertState == BanditAlertState.INVESTIGATING -> sin(timeSec * 3.8f) * 28f
                bandit.alertState == BanditAlertState.SUSPICIOUS -> sin(timeSec * 2.9f) * 20f
                else -> sin(timeSec * 1.5f + bandit.id.hashCode()) * 9f
            }
            applyBoneLocalRotation(slot.headEntity, rotXDeg = 0f, rotYDeg = sweepYaw, rotZDeg = 0f)

            // Steady tactical flashlight carry pose in RightArm/RightForeArm so the torch aims forward
            if (slot.profile.attachFlashlight && !isStunned) {
                val alertRaise = if (bandit.alertState == BanditAlertState.CHASING) 10f else 0f
                applyBoneLocalRotation(slot.rightArmEntity, rotXDeg = -34f - alertRaise, rotYDeg = 0f, rotZDeg = 8f)
                applyBoneLocalRotation(slot.rightForeArmEntity, rotXDeg = -28f, rotYDeg = 0f, rotZDeg = 0f)
            }
            // Ready-carry crowbar pose for Marv's LeftArm
            if (slot.profile.attachCrowbar && !isStunned) {
                applyBoneLocalRotation(slot.leftArmEntity, rotXDeg = -18f, rotYDeg = 0f, rotZDeg = -6f)
                applyBoneLocalRotation(slot.leftForeArmEntity, rotXDeg = -22f, rotYDeg = 0f, rotZDeg = 0f)
            }
        }

        slot.asset.instance.animator.updateBoneMatrices()

        // Bone-socketed heavy tactical flashlight in RightHand
        if (slot.flashlightBody != 0 && slot.rightHandEntity != 0) {
            val ti = transformManager.getInstance(slot.rightHandEntity)
            if (ti != 0) {
                transformManager.getWorldTransform(ti, worldMat)
                updateBoneProp(slot.flashlightBody, worldMat, 0f, 10f, 4f, 4.2f, 22f, 4.2f, rotXDeg = 76f)
                updateBoneProp(slot.flashlightHead, worldMat, 0f, 12f, 15f, 6.4f, 6.0f, 6.4f, rotXDeg = 76f)
                updateBoneProp(slot.flashlightLens, worldMat, 0f, 12.6f, 18.5f, 5.2f, 2.4f, 5.2f, rotXDeg = 76f)
            }
        }

        // Bone-socketed forged steel crowbar in Marv's LeftHand
        if (slot.crowbarShaft != 0 && slot.leftHandEntity != 0) {
            val ti = transformManager.getInstance(slot.leftHandEntity)
            if (ti != 0) {
                transformManager.getWorldTransform(ti, worldMat)
                updateBoneProp(slot.crowbarShaft, worldMat, 0f, 10f, 18f, 2.4f, 54f, 2.4f, rotXDeg = 82f)
                updateBoneProp(slot.crowbarHook, worldMat, 0f, 14f, 42f, 3.4f, 11f, 2.0f, rotXDeg = 32f)
            }
        }

        // Harry's dark winter knit watch cap anchored to Head bone
        if (slot.harryBeanieCrown != 0 && slot.headEntity != 0) {
            val ti = transformManager.getInstance(slot.headEntity)
            if (ti != 0) {
                transformManager.getWorldTransform(ti, worldMat)
                updateBoneProp(slot.harryBeanieCrown, worldMat, 0f, 14.5f, -1.5f, 23f, 20f, 24f)
                updateBoneProp(slot.harryBeanieCuff, worldMat, 0f, 9.0f, -1.0f, 24.5f, 6.5f, 25.5f)
            }
        }

        // Marv's surplus winter bedroll & leather utility pouch anchored to Spine2
        if (slot.marvPackRoll != 0 && slot.spine2Entity != 0) {
            val ti = transformManager.getInstance(slot.spine2Entity)
            if (ti != 0) {
                transformManager.getWorldTransform(ti, worldMat)
                updateBoneProp(slot.marvPackRoll, worldMat, 0f, 12f, -18f, 11f, 32f, 11f, rotZDeg = 90f)
                updateBoneProp(slot.marvPouch, worldMat, 9f, -4f, -15f, 13f, 15f, 8f)
            }
        }
    }

    private fun updateBoneProp(
        entity: Int,
        boneWorldMat: FloatArray,
        ox: Float,
        oy: Float,
        oz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
    ) {
        if (entity == 0) return
        Matrix.setIdentityM(localOffMat, 0)
        Matrix.translateM(localOffMat, 0, ox, oy, oz)
        if (rotXDeg != 0f) Matrix.rotateM(localOffMat, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(localOffMat, 0, rotZDeg, 0f, 0f, 1f)
        Matrix.scaleM(localOffMat, 0, sx, sy, sz)
        Matrix.multiplyMM(propMat, 0, boneWorldMat, 0, localOffMat, 0)
        pool.updateTransform(entity, propMat)
    }

    private fun destroySlot(slot: SkinnedCharacterSlot) {
        if (slot.attachedToScene) {
            scene.removeEntities(slot.asset.entities)
        }
        slot.propGroup.clear()
        runCatching { modelLoader.destroyModel(slot.asset) }
    }

    fun destroy() {
        kevinSlot?.let { destroySlot(it) }
        kevinSlot = null
        for (slot in banditSlots.values) destroySlot(slot)
        banditSlots.clear()
    }

    private companion object {
        const val TAG = "FilamentGlbCharRig"
    }
}
