package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.screens.MansionHudScreen
import com.example.ui.screens.TitleCreationScreen
import com.example.ui.theme.LagosHouseTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private var gameViewModelRef: GameViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            LagosHouseTheme {
                val vm: GameViewModel = viewModel()
                gameViewModelRef = vm

                val hasSaved by vm.hasSavedGame.collectAsStateWithLifecycle()
                val gameState by vm.gameState.collectAsStateWithLifecycle()
                val proximity by vm.proximity.collectAsStateWithLifecycle()
                val activeDialogue by vm.activeDialogue.collectAsStateWithLifecycle()
                val activeModal by vm.activeModal.collectAsStateWithLifecycle()
                val bannerToast by vm.bannerToast.collectAsStateWithLifecycle()

                val currentState = gameState
                if (currentState == null) {
                    TitleCreationScreen(
                        hasSavedGame = hasSaved,
                        onContinueSaved = { vm.continueSavedSeason() },
                        onStartNewSeason = { name, arch, skin, outfit ->
                            vm.startNewSeason(name, arch, skin, outfit)
                        }
                    )
                } else {
                    BackHandler {
                        when {
                            activeDialogue != null -> vm.finishDialogue()
                            activeModal != null -> vm.closeModal()
                            else -> vm.exitToLobby()
                        }
                    }
                    MansionHudScreen(
                        gameState = currentState,
                        proximity = proximity,
                        viewModel = vm,
                        activeDialogue = activeDialogue,
                        activeModal = activeModal,
                        bannerToast = bannerToast
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        gameViewModelRef?.saveOnPause()
    }
}
