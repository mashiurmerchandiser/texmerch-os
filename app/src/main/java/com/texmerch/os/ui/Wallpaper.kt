package com.texmerch.os.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.texmerch.os.ui.theme.Gold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sin

val wallpapers = listOf(
    "twill" to "Navy twill", "jersey" to "Knit jersey", "herringbone" to "Herringbone", "plain" to "Plain weave",
    "yarn" to "Yarn flow", "solid" to "Solid", "photo" to "My photo", "system" to "Phone wallpaper"
)

fun photoFile(context: Context) = File(context.filesDir, "wallpaper.img")

@Composable
fun Wallpaper(kind: String, stamp: String, modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.background
    val dark = base.luminance() < 0.5f
    val thread = if (dark) Color.White.copy(alpha = 0.05f) else Color(0xFF142B45).copy(alpha = 0.07f)
    when (kind) {
        "system" -> Box(modifier.fillMaxSize().background(base.copy(alpha = 0.15f)))
        "photo" -> {
            val context = LocalContext.current
            val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, stamp) {
                value = withContext(Dispatchers.IO) {
                    val file = photoFile(context)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.path, bounds)
                    var sample = 1
                    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2560) sample *= 2
                    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                }
            }
            Box(modifier.fillMaxSize().background(base)) {
                image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                Box(Modifier.fillMaxSize().background(base.copy(alpha = 0.3f)))
            }
        }
        else -> Canvas(modifier.fillMaxSize().background(base)) { pattern(kind, thread, Gold.copy(alpha = if (dark) 0.14f else 0.25f)) }
    }
}

private fun DrawScope.pattern(kind: String, thread: Color, highlight: Color) {
    val u = 7f * density
    val cols = (size.width / u).toInt() + 2
    val rows = (size.height / u).toInt() + 2
    when (kind) {
        "twill" -> {
            var x = -size.height
            var i = 0
            while (x < size.width) {
                drawLine(if (i % 8 == 0) highlight else thread, Offset(x, size.height), Offset(x + size.height, 0f), u * 0.45f)
                x += u; i++
            }
        }
        "jersey" -> for (c in 0 until cols) for (r in 0 until rows) {
            val x = c * u * 1.6f
            val y = r * u
            val color = if (c % 9 == 4) highlight else thread
            drawLine(color, Offset(x, y), Offset(x + u * 0.55f, y + u * 0.8f), u * 0.3f)
            drawLine(color, Offset(x + u * 1.15f, y), Offset(x + u * 0.6f, y + u * 0.8f), u * 0.3f)
        }
        "herringbone" -> {
            val w = u * 5
            var x = 0f
            var flip = false
            while (x < size.width) {
                var y = -w
                while (y < size.height + w) {
                    drawLine(thread, Offset(x, y + if (flip) w else 0f), Offset(x + w, y + if (flip) 0f else w), u * 0.4f)
                    y += u
                }
                drawLine(highlight, Offset(x, 0f), Offset(x, size.height), 1f)
                x += w; flip = !flip
            }
        }
        "plain" -> for (c in 0 until cols) for (r in 0 until rows) {
            val warp = (c + r) % 2 == 0
            drawRect(thread, Offset(c * u, r * u), if (warp) Size(u * 0.6f, u) else Size(u, u * 0.6f))
        }
        "yarn" -> repeat(14) { n ->
            val path = Path()
            val y = size.height * n / 13f
            path.moveTo(0f, y)
            var x = 0f
            while (x <= size.width) {
                x += u
                path.lineTo(x, y + sin(x / (u * 7) + n) * u * 3)
            }
            drawPath(path, if (n % 4 == 1) highlight else thread, style = Stroke(u * 0.25f))
        }
    }
}
