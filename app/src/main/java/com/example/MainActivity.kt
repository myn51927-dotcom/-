package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameViewModel
import com.example.model.ActiveSheet
import com.example.model.AppScreen
import com.example.ui.ArenaSheet
import com.example.ui.BazaarSheet
import com.example.ui.CityMapSheet
import com.example.ui.FlyingRaceOverlay
import com.example.ui.GameHudOverlay
import com.example.ui.MainMenuScreen
import com.example.ui.MissionsSheet
import com.example.ui.PigeonLoftSheet
import com.example.ui.RivalDetailSheet
import com.example.ui.RivalsSheet
import com.example.ui.SettingsSheet
import com.example.ui.WildCatchMiniGame
import com.example.ui.World3DRenderer
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private var gameVm: GameViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveFullscreen()
        setContent {
            MyApplicationTheme {
                val vm: GameViewModel = viewModel()
                gameVm = vm
                val state by vm.ui.collectAsStateWithLifecycle()

                BackHandler(enabled = state.activeSheet != ActiveSheet.NONE || state.screen == AppScreen.PLAYING) {
                    if (state.activeSheet != ActiveSheet.NONE) vm.closeSheet()
                    else vm.returnToMenu()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.screen) {
                        AppScreen.MENU -> {
                            MainMenuScreen(
                                hasSavedGame = state.hasSavedGame,
                                savedDay = state.snapshot.day,
                                savedCoins = state.snapshot.coins,
                                onNewGame = { vm.startNewGame() },
                                onContinue = { vm.continueGame() },
                                onSettings = { vm.openSheet(ActiveSheet.SETTINGS) },
                                onExit = { finish() },
                            )
                            if (state.activeSheet == ActiveSheet.SETTINGS) {
                                SettingsSheet(state, vm, onClose = { vm.closeSheet() })
                            }
                        }

                        AppScreen.PLAYING -> {
                            World3DRenderer(
                                state = state,
                                onOrbit = { dy, dp -> vm.orbitCamera(dy, dp) },
                            )

                            if (state.activeSheet == ActiveSheet.NONE) {
                                GameHudOverlay(
                                    state = state,
                                    onJoystick = { x, y -> vm.setJoystick(x, y) },
                                    onOrbit = { dy, dp -> vm.orbitCamera(dy, dp) },
                                    onZoom = { d -> vm.adjustZoom(d) },
                                    onInteract = { vm.interactWithNearby() },
                                    onOpenSheet = { vm.openSheet(it) },
                                    onHome = { vm.teleportHome() },
                                    onMenu = { vm.returnToMenu() },
                                    onDismissToast = { vm.clearToast() },
                                    onNextDay = { vm.advanceToNextDay() },
                                    onToggleCameraMode = { vm.toggleCameraMode() },
                                    onRunToggle = { vm.setRunning(it) },
                                    onJump = { vm.jump() },
                                    onQuickFeed = { vm.quickFeedNearest() },
                                    onQuickWater = { vm.quickWaterNearest() },
                                )
                            }

                            when (state.activeSheet) {
                                ActiveSheet.LOFT -> PigeonLoftSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.BAZAAR -> BazaarSheet(state, vm, initialTab = 0, onClose = { vm.closeSheet() })
                                ActiveSheet.SUPPLIES -> BazaarSheet(state, vm, initialTab = 2, onClose = { vm.closeSheet() })
                                ActiveSheet.CONSTRUCTION -> BazaarSheet(state, vm, initialTab = 3, onClose = { vm.closeSheet() })
                                ActiveSheet.ARENA -> ArenaSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.RIVALS -> RivalsSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.RIVAL_DETAIL -> RivalDetailSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.MAP -> CityMapSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.MISSIONS -> MissionsSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.SETTINGS -> SettingsSheet(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.CATCH_MINIGAME -> WildCatchMiniGame(state, vm, onClose = { vm.closeSheet() })
                                ActiveSheet.FLYING_RACE -> FlyingRaceOverlay(state, vm)
                                ActiveSheet.NONE -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveFullscreen()
    }

    private fun enterImmersiveFullscreen() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onPause() {
        super.onPause()
        gameVm?.persistNow()
    }
}
