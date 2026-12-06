package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.ui.AIWireViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AIWireViewModelTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `refresh respects saved offline mode without a preferences subscriber`() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val app = ApplicationProvider.getApplicationContext<AIWireApplication>()
        try {
            app.preferencesRepository.setOfflineModeEnabled(true)
            val viewModel = AIWireViewModel(app)

            viewModel.refresh()

            val message = withTimeout(5_000) {
                viewModel.statusMessage.first { it != null }?.text
            }
            assertEquals(
                "Offline Reading Mode is active. Turn off Offline Mode to sync live feeds.",
                message
            )
        } finally {
            app.preferencesRepository.setOfflineModeEnabled(false)
            Dispatchers.resetMain()
        }
    }
}
