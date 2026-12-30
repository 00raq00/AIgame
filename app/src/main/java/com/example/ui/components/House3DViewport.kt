package com.example.ui.components

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.filament.FilamentSceneController
import com.example.game.filament.LabelKind
import com.example.game.filament.ProjectedLabel
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.GridPos
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan
import io.github.sceneview.SceneView
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Hardware-accelerated Google Filament + SceneView 3D Viewport:
 * - Drives rigged GLB characters, HDR specular cubemap IBL, ORM PBR materials, SSAO, HDR Bloom,
 *   ACES Filmic grading, PCF shadows, and 2-axis Yaw + Pitch Over-the-Shoulder free-look touch drag.
 */
@Composable
fun House3DViewport(
    state: GameUiState,
    onTileTap: (GridPos) -> Unit,
    onCameraLookDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appLanguage = LocalAppLanguage.current
    val currentOnTileTap by rememberUpdatedState(onTileTap)
    val currentOnLookDrag by rememberUpdatedState(onCameraLookDrag)
    var projectedLabels by remember { mutableStateOf<List<ProjectedLabel>>(emptyList()) }

    val controllerHolder = remember { arrayOfNulls<FilamentSceneController>(1) }

    val sceneView = remember(context) {
        var camPointerId = MotionEvent.INVALID_POINTER_ID
        var camDownX = 0f
        var camDownY = 0f
        var camLastX = 0f
        var camLastY = 0f
        var camDragging = false
        var tapPointerId = MotionEvent.INVALID_POINTER_ID
        var tapDownX = 0f
        var tapDownY = 0f
        var tapMoved = false

        SceneView(context).apply {
            lifecycle = lifecycleOwner.lifecycle
            cameraManipulator = null
            mainLightNode = null

            val controller = FilamentSceneController(
                context = context.applicationContext,
                engine = engine,
                scene = scene,
                view = view,
                camera = cameraNode.camera,
                materialLoader = materialLoader,
                modelLoader = modelLoader,
                environmentLoader = environmentLoader,
                initialState = state,
                onProjectedLabels = { labels -> projectedLabels = labels },
            )
            controllerHolder[0] = controller

            addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                controller.onViewportChanged(v.width, v.height)
            }

            onFrame = { frameTimeNanos ->
                controller.onFrame(frameTimeNanos)
            }

            setOnTouchListener { v, event ->
                val curState = controller.gameState
                val isLivePersonView = curState.phase == GamePhase.PLAYING && curState.cameraMode != CameraMode.OVERVIEW
                val rightZoneStartX = v.width * 0.45f

                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                        val idx = event.actionIndex
                        val pid = event.getPointerId(idx)
                        val px = event.getX(idx)
                        val py = event.getY(idx)
                        val inCamZone = !isLivePersonView || px >= rightZoneStartX
                        if (inCamZone && camPointerId == MotionEvent.INVALID_POINTER_ID) {
                            camPointerId = pid
                            camDownX = px
                            camDownY = py
                            camLastX = px
                            camLastY = py
                            camDragging = false
                        } else if (tapPointerId == MotionEvent.INVALID_POINTER_ID) {
                            tapPointerId = pid
                            tapDownX = px
                            tapDownY = py
                            tapMoved = false
                        }
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (camPointerId != MotionEvent.INVALID_POINTER_ID) {
                            val idx = event.findPointerIndex(camPointerId)
                            if (idx >= 0) {
                                val px = event.getX(idx)
                                val py = event.getY(idx)
                                val dx = px - camLastX
                                val dy = py - camLastY
                                val totalDist = abs(px - camDownX) + abs(py - camDownY)
                                if (totalDist > 12f) {
                                    camDragging = true
                                }
                                if (camDragging) {
                                    currentOnLookDrag(-dx * 0.34f, dy * 0.22f)
                                }
                                camLastX = px
                                camLastY = py
                            }
                        }
                        if (tapPointerId != MotionEvent.INVALID_POINTER_ID) {
                            val idx = event.findPointerIndex(tapPointerId)
                            if (idx >= 0) {
                                val totalDist = abs(event.getX(idx) - tapDownX) + abs(event.getY(idx) - tapDownY)
                                if (totalDist > 22f) tapMoved = true
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                        val idx = event.actionIndex
                        val pid = event.getPointerId(idx)
                        val px = event.getX(idx)
                        val py = event.getY(idx)
                        if (pid == camPointerId) {
                            if (!camDragging) {
                                controller.screenToWorldGrid(px, py)?.let { grid ->
                                    currentOnTileTap(grid)
                                }
                            }
                            camPointerId = MotionEvent.INVALID_POINTER_ID
                            camDragging = false
                        } else if (pid == tapPointerId) {
                            if (!tapMoved) {
                                controller.screenToWorldGrid(px, py)?.let { grid ->
                                    currentOnTileTap(grid)
                                }
                            }
                            tapPointerId = MotionEvent.INVALID_POINTER_ID
                            tapMoved = false
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        camPointerId = MotionEvent.INVALID_POINTER_ID
                        camDragging = false
                        tapPointerId = MotionEvent.INVALID_POINTER_ID
                        tapMoved = false
                        true
                    }
                    else -> false
                }
            }
        }
    }

    controllerHolder[0]?.let { ctrl ->
        ctrl.gameState = state
        ctrl.targetYawDeg = state.cameraYawDeg
        ctrl.targetPitchDeg = state.cameraPitchDeg
        ctrl.rightShoulder = state.cameraRightShoulder
        ctrl.currentLanguage = appLanguage
    }

    DisposableEffect(sceneView) {
        onDispose {
            sceneView.onFrame = null
            sceneView.lifecycle = null
            runCatching { controllerHolder[0]?.destroy() }
            controllerHolder[0] = null
            runCatching { sceneView.destroy() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("house_blueprint_canvas"),
    ) {
        AndroidView(
            factory = { sceneView },
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle minimalist center aiming dot in OTS or full optic reticle in First-Person POV
        if (state.phase == GamePhase.PLAYING && state.cameraMode != CameraMode.OVERVIEW) {
            val isFpp = state.cameraMode == CameraMode.FIRST_PERSON
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (isFpp) 42.dp else 18.dp),
            ) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val col = TacticalCyan.copy(alpha = if (isFpp) 0.72f else 0.42f)
                if (isFpp) {
                    val gap = 7f
                    val arm = 15f
                    drawLine(col, Offset(c.x - arm, c.y), Offset(c.x - gap, c.y), 1.5f)
                    drawLine(col, Offset(c.x + gap, c.y), Offset(c.x + arm, c.y), 1.5f)
                    drawLine(col, Offset(c.x, c.y - arm), Offset(c.x, c.y - gap), 1.5f)
                    drawLine(col, Offset(c.x, c.y + gap), Offset(c.x, c.y + arm), 1.5f)
                    drawCircle(col, radius = 1.8f, center = c)
                } else {
                    drawCircle(col, radius = 2.0f, center = c)
                }
            }
        }

        // Minimalist MGS4 Tactical World-Projected Callouts
        for (label in projectedLabels) {
            val offsetX = (label.screenX - 64f).roundToInt()
            val offsetY = (label.screenY - 24f).roundToInt()
            when (label.kind) {
                LabelKind.SPEECH_BUBBLE -> {
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.84f),
                        shape = CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp),
                        border = BorderStroke(0.75.dp, TacticalCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.offset { IntOffset(offsetX, offsetY) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(18.dp)
                                    .background(TacticalCyan),
                            )
                            Text(
                                text = label.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                            )
                        }
                    }
                }
                LabelKind.FLOATING_DAMAGE -> {
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.88f),
                        shape = CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp),
                        border = BorderStroke(0.85.dp, McCallisterCrimson),
                        modifier = Modifier.offset { IntOffset(offsetX, offsetY) },
                    ) {
                        Text(
                            text = label.text,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HolidayAmber,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                LabelKind.HIDE_PROMPT -> {
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.78f),
                        shape = CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp),
                        border = BorderStroke(0.75.dp, TacticalCyan.copy(alpha = 0.65f)),
                        modifier = Modifier.offset { IntOffset(offsetX, offsetY) },
                    ) {
                        Text(
                            text = label.text,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TacticalCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                LabelKind.BANDIT_ALERT -> {
                    val isAlert = label.text == "!"
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.88f),
                        shape = CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp),
                        border = BorderStroke(1.5.dp, if (isAlert) McCallisterCrimson else HolidayAmber),
                        modifier = Modifier.offset { IntOffset((label.screenX - 15f).roundToInt(), offsetY) },
                    ) {
                        Text(
                            text = label.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                            ),
                            color = if (isAlert) McCallisterCrimson else HolidayAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}
