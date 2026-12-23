package io.github.jacobpeterson.trimlab.ui.photo

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

internal fun Context.photoFile(name: String): File = File(File(cacheDir, "photos").apply { mkdirs() }, name)

internal fun Context.uriOf(photo: File): Uri = FileProvider.getUriForFile(this, "$packageName.photos", photo)
