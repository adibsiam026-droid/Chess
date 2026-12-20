package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.chess.AppScreen
import com.example.chess.ChessViewModel
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.GambitTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ChessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            GambitTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                var showLobbySettings by remember { mutableStateOf(false) }

                AnimatedContent(
                    targetState = uiState.screen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screen_transition",
                ) { screen ->
                    when (screen) {
                        AppScreen.LOBBY -> {
                            LobbyScreen(
                                uiState = uiState,
                                onSelectMode = viewModel::setLobbyMode,
                                onSelectDifficulty = viewModel::setLobbyDifficulty,
                                onSelectColorPreference = viewModel::setColorPreference,
                                onSelectTimeControl = viewModel::setLobbyTimeControl,
                                onSelectBoardTheme = { theme ->
                                    viewModel.updateSettings { it.copy(boardTheme = theme) }
                                },
                                onToggleAutoFlipLocal = { enabled ->
                                    viewModel.updateSettings { it.copy(autoFlipLocal = enabled) }
                                },
                                onOpenSettings = { showLobbySettings = true },
                                onStartGame = viewModel::startNewGame,
                                onResumeGame = viewModel::resumeSavedGame,
                            )
                        }

                        AppScreen.GAME -> {
                            GameScreen(
                                uiState = uiState,
                                haptics = viewModel.haptics,
                                onSquareTapped = viewModel::onSquareTapped,
                                onPieceDragged = viewModel::onPieceDragged,
                                onPromote = viewModel::completePromotion,
                                onCancelPromotion = viewModel::cancelPromotion,
                                onUndo = viewModel::undoMove,
                                onHint = viewModel::requestHint,
                                onFlipBoard = viewModel::flipBoard,
                                onResign = viewModel::resign,
                                onAgreeDraw = viewModel::agreeDraw,
                                onRematch = { viewModel.rematch(swapColors = true) },
                                onDismissResult = viewModel::dismissResultDialog,
                                onSelectReviewMove = viewModel::selectReviewMove,
                                onStepReviewBackward = viewModel::stepReviewBackward,
                                onStepReviewForward = viewModel::stepReviewForward,
                                onUpdateSettings = viewModel::updateSettings,
                                onBackToLobby = viewModel::returnToLobby,
                            )
                        }
                    }
                }

                if (showLobbySettings && uiState.screen == AppScreen.LOBBY) {
                    SettingsSheet(
                        settings = uiState.settings,
                        onUpdateSettings = viewModel::updateSettings,
                        onDismiss = { showLobbySettings = false },
                    )
                }
            }
        }
    }
}
