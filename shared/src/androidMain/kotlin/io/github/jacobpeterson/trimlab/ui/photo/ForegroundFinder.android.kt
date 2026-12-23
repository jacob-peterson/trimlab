package io.github.jacobpeterson.trimlab.ui.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.scale
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import io.github.jacobpeterson.trimlab.scene.view.Cover
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import kotlin.coroutines.resume
import kotlin.math.roundToInt

@Composable
internal actual fun rememberForegroundFinder(): ForegroundFinder? {
    val context = LocalContext.current.applicationContext
    return remember(context) { MlKitForegroundFinder(context) }
}

private class MlKitForegroundFinder(
    private val context: Context,
) : ForegroundFinder {
    override suspend fun find(photo: WallPhoto): ByteArray? =
        withContext(Dispatchers.Default) {
            val image = photo.image.toBitmap()?.shrunk() ?: return@withContext null
            val options = SubjectSegmenterOptions.Builder().enableForegroundConfidenceMask().build()
            SubjectSegmentation.getClient(options).use { segmenter ->
                if (!context.hasModelFor(segmenter)) return@withContext null
                segmenter.coverOf(image)?.toForeground(image.width, image.height)
            }
        }
}

private fun ByteArray.toBitmap(): Bitmap? = BitmapFactory.decodeByteArray(this, 0, size)

private fun Bitmap.shrunk(): Bitmap {
    val shrink = FOREGROUND_SIDE / maxOf(width, height)
    if (shrink >= 1) return this
    return scale((width * shrink).roundToInt().coerceAtLeast(1), (height * shrink).roundToInt().coerceAtLeast(1))
}

private suspend fun Context.hasModelFor(segmenter: SubjectSegmenter): Boolean =
    suspendCancellableCoroutine { waiting ->
        val installer = ModuleInstall.getClient(this)

        fun finish(installed: Boolean) {
            if (waiting.isActive) waiting.resume(installed)
        }
        val listener =
            InstallStatusListener { update ->
                when (update.installState) {
                    InstallState.STATE_COMPLETED -> finish(true)
                    InstallState.STATE_FAILED, InstallState.STATE_CANCELED -> finish(false)
                }
            }
        val request =
            ModuleInstallRequest
                .newBuilder()
                .addApi(segmenter)
                .setListener(listener)
                .build()
        installer
            .installModules(request)
            .addOnSuccessListener { if (it.areModulesAlreadyInstalled()) finish(true) }
            .addOnFailureListener { finish(false) }
        waiting.invokeOnCancellation { installer.unregisterListener(listener) }
    }

private suspend fun SubjectSegmenter.coverOf(image: Bitmap): FloatBuffer? =
    suspendCancellableCoroutine { waiting ->
        process(InputImage.fromBitmap(image, 0)).addOnCompleteListener {
            waiting.resume(if (it.isSuccessful) it.result.foregroundConfidenceMask else null)
        }
    }

private fun FloatBuffer.toForeground(
    width: Int,
    height: Int,
): ByteArray = coverImage(Cover(width, height, FloatArray(width * height) { get(it).coerceIn(0f, 1f) })).toPng()

internal actual fun coverImage(cover: Cover): ImageBitmap {
    val pixels =
        IntArray(cover.width * cover.height) {
            (cover.at(it % cover.width, it / cover.width) * 0xFF).roundToInt() shl
                ALPHA_SHIFT
        }
    return Bitmap.createBitmap(pixels, cover.width, cover.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private const val ALPHA_SHIFT = 24
