package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/**
 * The root of TrimLab's UI, shared by Android, iOS and the desktop window.
 *
 * A placeholder until the wall canvas lands.
 */
@Composable
fun App() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4EFE6)),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = "TrimLab",
            style = TextStyle(color = Color(0xFF3B3A36), fontSize = 32.sp),
        )
    }
}
