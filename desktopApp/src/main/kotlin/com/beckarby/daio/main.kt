package com.beckarby.daio

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.jetbrains.skia.Image

fun main() = application {
    val windowIcon = remember {
        Thread.currentThread().contextClassLoader
            ?.getResourceAsStream("daio_icono.png")
            ?.use { stream ->
                BitmapPainter(Image.makeFromEncoded(stream.readBytes()).toComposeImageBitmap())
            }
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Daio",
        icon = windowIcon,
    ) {
        App()
    }
}
