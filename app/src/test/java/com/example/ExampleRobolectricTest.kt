package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.VaultRepository
import com.example.model.AppScreen
import com.example.model.VaultConfig
import com.example.ui.StudyHubViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Study Buddy", appName)
    }

    @Test
    fun `secret code triggers vault gate without polluting chat history`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = StudyHubViewModel(app)

        vm.onChatInputChanged(VaultConfig.DEFAULT_SECRET_CODE)
        vm.onSendStudyMessage()

        val state = vm.uiState.value
        assertEquals(AppScreen.VAULT_GATE, state.currentScreen)
        assertEquals("", state.chatInput)
        assertTrue(state.chatMessages.isEmpty())
    }

    @Test
    fun `one time setup persists username and subsequent unlock checks username`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = VaultRepository(app)
        repo.resetRegistration()

        val vm = StudyHubViewModel(app)
        vm.onChatInputChanged(VaultConfig.DEFAULT_SECRET_CODE)
        vm.onSendStudyMessage()
        assertFalse(vm.uiState.value.vaultConfig.registered)

        vm.onSetupUsernameChanged("alex_notes")
        vm.onSetupSecretCodeChanged("#MYSECRET")
        vm.completeOneTimeSetup()

        assertEquals(AppScreen.VAULT_SPACE, vm.uiState.value.currentScreen)
        assertTrue(vm.uiState.value.vaultConfig.registered)
        assertEquals("alex_notes", vm.uiState.value.vaultConfig.username)
        assertEquals("#MYSECRET", vm.uiState.value.vaultConfig.secretCode)

        vm.lockAndReturnToStudy()
        assertEquals(AppScreen.STUDY_HUB, vm.uiState.value.currentScreen)

        vm.onChatInputChanged("#MYSECRET")
        vm.onSendStudyMessage()
        assertEquals(AppScreen.VAULT_GATE, vm.uiState.value.currentScreen)

        vm.onGateUsernameChanged("wrong_user")
        vm.unlockWithUsername()
        assertEquals(AppScreen.VAULT_GATE, vm.uiState.value.currentScreen)

        vm.onGateUsernameChanged("alex_notes")
        vm.unlockWithUsername()
        assertEquals(AppScreen.VAULT_SPACE, vm.uiState.value.currentScreen)

        vm.updateYoutubeCode("#ONLYYT99")
        vm.lockAndReturnToStudy()
        assertEquals(AppScreen.STUDY_HUB, vm.uiState.value.currentScreen)

        vm.onChatInputChanged("#ONLYYT99")
        vm.onSendStudyMessage()
        assertEquals(AppScreen.YOUTUBE_ONLY, vm.uiState.value.currentScreen)
        assertEquals("", vm.uiState.value.chatInput)
        assertTrue(vm.uiState.value.chatMessages.isEmpty())
    }
}
