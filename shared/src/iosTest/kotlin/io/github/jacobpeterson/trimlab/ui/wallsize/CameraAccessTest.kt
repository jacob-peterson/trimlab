package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class CameraAccessTest {
    private val blocked = ScanResult.Failed(ScanFailure.CAMERA_BLOCKED)

    @Test
    fun refusingThePromptBlocksTheCamera() =
        runComposeUiTest {
            val camera = FakeCamera(CameraPermission.NOT_ASKED)
            val results = openScanner(camera)
            assertEquals(emptyList(), results)

            assertNotNull(camera.answer).invoke(false)

            assertEquals(listOf<ScanResult>(blocked), results)
        }

    @Test
    fun aBlockedCameraFailsWithoutAsking() =
        runComposeUiTest {
            val camera = FakeCamera(CameraPermission.BLOCKED)

            assertEquals(listOf<ScanResult>(blocked), openScanner(camera))
            assertEquals(null, camera.answer)
        }

    private fun Ui.openScanner(camera: CameraAccess): List<ScanResult> {
        val results = mutableListOf<ScanResult>()
        setContent {
            CompositionLocalProvider(
                LocalWallScannerFactory provides FakeScannerFactory(isSupported = true),
                LocalCameraAccess provides camera,
            ) {
                ARWallScanner(results::add, Modifier.fillMaxSize())
            }
        }
        waitForIdle()
        return results
    }
}

private class FakeCamera(
    override val permission: CameraPermission,
) : CameraAccess {
    var answer: ((Boolean) -> Unit)? = null

    override fun ask(onAnswer: (granted: Boolean) -> Unit) {
        answer = onAnswer
    }
}
