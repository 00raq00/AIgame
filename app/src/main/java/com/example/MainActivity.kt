package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.engine.GameViewModel
import com.example.game.engine.LevelRepository
import androidx.compose.runtime.LaunchedEffect
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.CameraPrefs
import com.example.game.i18n.GraphicsPrefs
import com.example.game.i18n.LanguagePrefs
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.GraphicsQuality
import com.example.ui.screens.CampaignScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.TrapCodexScreen
import com.example.ui.theme.KevinsTrapsTheme

private sealed interface AppRoute {
    data object Home : AppRoute
    data object Campaign : AppRoute
    data object TrapCodex : AppRoute
    data class Gameplay(val levelId: Int) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KevinsTrapsTheme {
                KevinsTrapsApp()
            }
        }
    }
}

@Composable
private fun KevinsTrapsApp(
    gameViewModel: GameViewModel = viewModel(),
) {
    val context = LocalContext.current
    val allLevels = remember { LevelRepository.getAllLevels() }
    val records by gameViewModel.campaignRecords.collectAsStateWithLifecycle()
    val gameState by gameViewModel.uiState.collectAsStateWithLifecycle()
    var route by remember { mutableStateOf<AppRoute>(AppRoute.Home) }
    var language by remember { mutableStateOf(LanguagePrefs.load(context)) }
    var graphicsQuality by remember { mutableStateOf(GraphicsPrefs.load(context)) }
    var autoFollowCamera by remember { mutableStateOf(CameraPrefs.loadAutoTurn(context)) }

    LaunchedEffect(Unit) {
        gameViewModel.setLanguage(language)
        gameViewModel.setGraphicsQuality(graphicsQuality)
        gameViewModel.setAutoFollowCamera(autoFollowCamera)
    }

    fun selectLanguage(next: AppLanguage) {
        language = next
        LanguagePrefs.save(context, next)
        gameViewModel.setLanguage(next)
    }

    fun selectGraphicsQuality(next: GraphicsQuality) {
        graphicsQuality = next
        GraphicsPrefs.save(context, next)
        gameViewModel.setGraphicsQuality(next)
    }

    fun toggleAutoFollowCamera(enabled: Boolean) {
        autoFollowCamera = enabled
        CameraPrefs.saveAutoTurn(context, enabled)
        gameViewModel.setAutoFollowCamera(enabled)
    }

    fun launchLevel(levelId: Int) {
        gameViewModel.loadLevel(levelId)
        route = AppRoute.Gameplay(levelId)
    }

    CompositionLocalProvider(LocalAppLanguage provides language) {
        when (val current = route) {
            AppRoute.Home -> {
                HomeScreen(
                    records = records,
                    totalLevels = allLevels.size,
                    currentLanguage = language,
                    onSelectLanguage = ::selectLanguage,
                    graphicsQuality = graphicsQuality,
                    onSelectGraphicsQuality = ::selectGraphicsQuality,
                    autoFollowCamera = autoFollowCamera,
                    onToggleAutoFollowCamera = ::toggleAutoFollowCamera,
                    onPlayLevelOne = { launchLevel(1) },
                    onOpenCampaign = { route = AppRoute.Campaign },
                    onOpenTrapCodex = { route = AppRoute.TrapCodex },
                )
            }
            AppRoute.Campaign -> {
                CampaignScreen(
                    levels = allLevels,
                    records = records,
                    onBack = { route = AppRoute.Home },
                    onSelectLevel = { levelId -> launchLevel(levelId) },
                )
            }
            AppRoute.TrapCodex -> {
                TrapCodexScreen(
                    onBack = { route = AppRoute.Home },
                )
            }
            is AppRoute.Gameplay -> {
                val nextLevelId = current.levelId + 1
                val hasNext = allLevels.any { it.id == nextLevelId }
                GameScreen(
                    state = gameState,
                    currentLanguage = language,
                    onSelectLanguage = ::selectLanguage,
                    onSelectGraphicsQuality = ::selectGraphicsQuality,
                    onToggleAutoFollowCamera = { toggleAutoFollowCamera(!gameState.autoFollowCamera) },
                    onBack = {
                        gameViewModel.stopSimulation()
                        route = AppRoute.Home
                    },
                    onSelectFloor = gameViewModel::setViewedFloor,
                    onSelectTrap = gameViewModel::selectTrap,
                    onTileTap = gameViewModel::onTileTapped,
                    onStartRaid = gameViewModel::startRaidNow,
                    onJoystickChange = gameViewModel::setJoystickVector,
                    onToggleSneak = gameViewModel::toggleSneak,
                    onSetSprinting = gameViewModel::setSprinting,
                    onToggleHide = gameViewModel::toggleHide,
                    onUseStairs = gameViewModel::useNearbyStairs,
                    onTriggerLure = gameViewModel::triggerLureDecoys,
                    onTogglePause = gameViewModel::togglePause,
                    onToggleSound = gameViewModel::toggleSound,
                    onSelectCameraMode = gameViewModel::setCameraMode,
                    onToggleCameraZoom = gameViewModel::toggleCameraZoom,
                    onOrbitCamera = gameViewModel::rotateCameraBy,
                    onCameraLookDrag = gameViewModel::rotateCameraLook,
                    onToggleShoulder = gameViewModel::toggleCameraShoulder,
                    onRestart = { gameViewModel.loadLevel(current.levelId) },
                    onNextLevel = { if (hasNext) launchLevel(nextLevelId) },
                    hasNextLevel = hasNext,
                )
            }
        }
    }
}
