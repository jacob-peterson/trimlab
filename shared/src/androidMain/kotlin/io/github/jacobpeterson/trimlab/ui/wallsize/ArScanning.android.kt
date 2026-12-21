package io.github.jacobpeterson.trimlab.ui.wallsize

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.ar.core.ArCoreApk

@Composable
internal actual fun rememberArSupport(): ArSupport {
    val context = LocalContext.current.applicationContext
    var support by remember { mutableStateOf(ArSupport.UNSUPPORTED) }
    DisposableEffect(context) {
        var listening = true
        ArCoreApk.getInstance().checkAvailabilityAsync(context) { availability ->
            if (listening) support = availability.toArSupport()
        }
        onDispose { listening = false }
    }
    return support
}

private fun ArCoreApk.Availability.toArSupport(): ArSupport =
    when (this) {
        ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArSupport.SUPPORTED

        ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
        ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED,
        -> ArSupport.NEEDS_INSTALL

        else -> ArSupport.UNSUPPORTED
    }

@Composable
internal actual fun rememberOpenAppSettings(): (() -> Unit)? {
    val context = LocalContext.current
    return remember(context) {
        {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
