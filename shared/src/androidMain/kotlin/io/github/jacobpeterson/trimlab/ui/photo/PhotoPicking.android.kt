package io.github.jacobpeterson.trimlab.ui.photo

import android.Manifest.permission.CAMERA
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal actual fun rememberPhotoPicking(
    onPhoto: (ByteArray) -> Unit,
    onCameraBlocked: () -> Unit,
): PhotoPicking {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val picked by rememberUpdatedState(onPhoto)
    val blocked by rememberUpdatedState(onCameraBlocked)
    val load = { photo: Uri ->
        scope.launch {
            withContext(Dispatchers.IO) { context.contentResolver.readPhoto(photo) }?.let(picked)
        }
        Unit
    }
    val choosing =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo -> photo?.let(load) }
    val taking =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
            if (taken) load(context.uriOf(context.photoFile(TAKEN)))
        }
    val openCamera = {
        try {
            taking.launch(context.uriOf(context.photoFile(TAKEN)))
        } catch (_: ActivityNotFoundException) {
            choosing.launch(PickVisualMediaRequest(ImageOnly))
        }
    }
    val asking =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            when {
                allowed -> openCamera()
                activity?.shouldShowRequestPermissionRationale(CAMERA) == false -> blocked()
            }
        }
    val hasCamera = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    return PhotoPicking(
        take = { asking.launch(CAMERA) }.takeIf { hasCamera },
        choose = { choosing.launch(PickVisualMediaRequest(ImageOnly)) },
    )
}

private const val TAKEN = "taken.jpg"
