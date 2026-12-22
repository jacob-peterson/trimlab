package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import platform.UIKit.UIViewController
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class WallScannerFactoryTest {
    @Test
    fun aFactoryThatCanScanTurnsMeasuringOn() {
        assertEquals(ArSupport.SUPPORTED, supportWith(FakeScannerFactory(isSupported = true)))
    }

    @Test
    fun withoutAFactoryOrARSupportThereIsNoMeasuring() {
        assertEquals(ArSupport.UNSUPPORTED, supportWith(null))
        assertEquals(ArSupport.UNSUPPORTED, supportWith(FakeScannerFactory(isSupported = false)))
    }

    @Test
    fun aScannerThatCannotRunFails() =
        runComposeUiTest {
            val results = mutableListOf<ScanResult>()
            showScanner(FakeScannerFactory(isSupported = false), results)

            assertEquals(listOf<ScanResult>(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)), results)
        }

    private fun Ui.showScanner(
        factory: WallScannerFactory,
        results: MutableList<ScanResult>,
    ) {
        setContent {
            CompositionLocalProvider(LocalWallScannerFactory provides factory) {
                ARWallScanner(results::add, Modifier.fillMaxSize())
            }
        }
        waitForIdle()
    }

    private fun supportWith(factory: WallScannerFactory?): ArSupport? {
        var support: ArSupport? = null
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalWallScannerFactory provides factory) { support = rememberArSupport() }
            }
            waitForIdle()
        }
        return support
    }
}

internal class FakeScannerFactory(
    override val isSupported: Boolean,
) : WallScannerFactory {
    override fun makeScanner(onResult: (ScanResult) -> Unit) = UIViewController()
}
