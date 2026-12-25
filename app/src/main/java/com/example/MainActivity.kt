package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.AppScreen
import com.example.ui.StudyHubViewModel
import com.example.ui.screens.StudyHubScreen
import com.example.ui.screens.VaultGateScreen
import com.example.ui.screens.VaultSpaceScreen
import com.example.ui.screens.YouTubeOnlyScreen
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SlateCardElevated
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.StudyHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            StudyHubTheme {
                val viewModel: StudyHubViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(viewModel) {
                    viewModel.toastMessages.collect { message ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                }

                Surface(
                    color = MidnightBg,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = uiState.currentScreen,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) togetherWith
                                    fadeOut(animationSpec = tween(180))
                            },
                            label = "screen_transition"
                        ) { screen ->
                            when (screen) {
                                AppScreen.STUDY_HUB -> {
                                    StudyHubScreen(
                                        uiState = uiState,
                                        onTopicSelected = viewModel::onTopicSelected,
                                        onChatInputChanged = viewModel::onChatInputChanged,
                                        onToggleImageMode = viewModel::onToggleImageMode,
                                        onSendMessage = viewModel::onSendStudyMessage,
                                        onPreviewGeneratedImage = viewModel::onPreviewGeneratedImage,
                                        onExportGeneratedImage = viewModel::onExportGeneratedImage,
                                        onSelectStudyView = viewModel::onSelectStudyView,
                                        onFindChatsQueryChanged = viewModel::onFindChatsQueryChanged,
                                        onNewChat = viewModel::onNewChat,
                                        onSelectChat = viewModel::onSelectChat,
                                        onDeleteChat = viewModel::onDeleteChat,
                                        onSelectFormulaSubject = viewModel::onSelectFormulaSubject,
                                        onFormulaSearchQueryChanged = viewModel::onFormulaSearchQueryChanged,
                                        onFindFormulaQueryChanged = viewModel::onFindFormulaQueryChanged,
                                        onFindFormulaWithAi = viewModel::onFindFormulaWithAi,
                                        onClearFindFormula = viewModel::onClearFindFormula,
                                        onSaveFoundFormula = viewModel::onSaveFoundFormulaToVault,
                                        onDeleteCustomFormula = viewModel::onDeleteCustomFormula,
                                        onAskAiExampleForFormula = viewModel::onAskAiExampleForFormula,
                                        onShowToast = viewModel::emitToast
                                    )
                                }

                                AppScreen.VAULT_GATE -> {
                                    VaultGateScreen(
                                        uiState = uiState,
                                        onSetupUsernameChanged = viewModel::onSetupUsernameChanged,
                                        onSetupSecretCodeChanged = viewModel::onSetupSecretCodeChanged,
                                        onSetupYoutubeCodeChanged = viewModel::onSetupYoutubeCodeChanged,
                                        onCompleteSetup = viewModel::completeOneTimeSetup,
                                        onGateUsernameChanged = viewModel::onGateUsernameChanged,
                                        onUnlockWithUsername = viewModel::unlockWithUsername,
                                        onBackToStudy = viewModel::lockAndReturnToStudy
                                    )
                                }

                                AppScreen.VAULT_SPACE -> {
                                    VaultSpaceScreen(
                                        uiState = uiState,
                                        onSelectTab = viewModel::selectVaultTab,
                                        onSetWebFullscreen = viewModel::setWebFullscreen,
                                        onSelectMediaSubTab = viewModel::selectMediaSubTab,
                                        onLockAndReturn = viewModel::lockAndReturnToStudy,
                                        onOpenSettings = viewModel::setShowSettingsDialog,
                                        onUpdateSecretCode = viewModel::updateSecretCode,
                                        onUpdateYoutubeCode = viewModel::updateYoutubeCode,
                                        onUpdateStudyWebUrl = viewModel::updateStudyWebUrl,
                                        onResetRegistration = viewModel::resetDeviceRegistration,
                                        onAddCustomLink = viewModel::addCustomLink,
                                        onDeleteCustomLink = viewModel::deleteCustomLink,
                                        onPreviewLink = viewModel::openLinkPreview,
                                        onImportPhotos = viewModel::importPhotos,
                                        onOpenLightbox = viewModel::openLightbox,
                                        onExportPhoto = viewModel::exportPhoto,
                                        onDeletePhoto = viewModel::deletePhoto,
                                        onSaveNote = viewModel::saveNote,
                                        onDeleteNote = viewModel::deleteNote
                                    )
                                }

                                AppScreen.YOUTUBE_ONLY -> {
                                    YouTubeOnlyScreen(
                                        onLockAndReturn = viewModel::lockAndReturnToStudy
                                    )
                                }
                            }
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 76.dp, start = 16.dp, end = 16.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = SlateCardElevated,
                                contentColor = SlateTextPrimary,
                                actionColor = AcademicSky
                            )
                        }
                    }
                }
            }
        }
    }
}
