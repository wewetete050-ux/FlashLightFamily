package com.flashlightfamily

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

private val HackerRed = Color(0xFFFF2638)
private val HackerBlack = Color(0xFF09090D)
private val ComicPaper = Color(0xFFFFF3D6)
private val ComicYellow = Color(0xFFFFD43B)

@Composable
fun FamilyTheme(comic: Boolean, content: @Composable () -> Unit) {
    val scheme = if (comic) darkColorScheme(
        primary = Color(0xFFD71920), onPrimary = Color.White,
        secondary = ComicYellow, onSecondary = Color.Black,
        background = ComicPaper, onBackground = Color.Black,
        surface = Color(0xFFFFFBF0), onSurface = Color.Black,
        surfaceVariant = Color(0xFFFFE7B0), onSurfaceVariant = Color.Black,
        outline = Color.Black
    ) else darkColorScheme(
        primary = HackerRed, onPrimary = Color.White,
        secondary = Color(0xFFFF6672), onSecondary = Color.White,
        background = HackerBlack, onBackground = Color(0xFFF8F1F1),
        surface = Color(0xFF171116), onSurface = Color(0xFFF8F1F1),
        surfaceVariant = Color(0xFF29151B), onSurfaceVariant = Color(0xFFFFDDE0),
        outline = Color(0xFF9B2635)
    )
    val shapes = if (comic) Shapes(
        extraSmall = RoundedCornerShape(0.dp), small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp), large = RoundedCornerShape(0.dp), extraLarge = RoundedCornerShape(0.dp)
    ) else Shapes(
        extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
    MaterialTheme(colorScheme = scheme, shapes = shapes, content = content)
}

@Composable
fun FamilyBackdrop(comic: Boolean, modifier: Modifier = Modifier) {
    if (comic) ComicBackdrop(modifier) else HackerCodeBackdrop(modifier)
}

@Composable
fun ModeSwitch(comic: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.border(if (comic) 3.dp else 1.dp, if (comic) Color.Black else HackerRed, if (comic) RectangleShape else RoundedCornerShape(30.dp)),
        color = if (comic) ComicYellow else Color(0xDD170A10),
        shape = if (comic) RectangleShape else RoundedCornerShape(30.dp),
        shadowElevation = if (comic) 0.dp else 8.dp
    ) {
        TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) {
            Text(if (comic) "◼ MODE NORMAL" else "▣ MODE 3D COMIC", color = if (comic) Color.Black else Color.White)
        }
    }
}

@Composable
private fun HackerCodeBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hacker-code")
    val phase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "rain")
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
        drawRect(brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF050509), Color(0xFF19070D), Color(0xFF070609))))
        val columns = 18
        for (i in 0 until columns) {
            val x = size.width * (i + 0.5f) / columns
            val offset = ((phase * size.height * 1.7f) + i * 83f) % (size.height + 160f)
            for (j in 0 until 11) {
                val y = offset - j * 34f
                if (y in -20f..(size.height + 20f)) {
                    drawLine(Color(0x22FF2038), androidx.compose.ui.geometry.Offset(x, y - 20f), androidx.compose.ui.geometry.Offset(x, y + 10f), 1.5f)
                    drawCircle(Color(0x66FF2638), radius = 1.8f, center = androidx.compose.ui.geometry.Offset(x, y))
                }
            }
        }
        drawRect(Color(0x55200008))
        drawCircle(Color(0x22FF001E), radius = size.minDimension * 0.42f, center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.35f))
    }
}

@Composable
private fun ComicBackdrop(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
        drawRect(ComicPaper)
        val spacing = 13.dp.toPx()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawCircle(Color(0x33202020), radius = 1.15.dp.toPx(), center = androidx.compose.ui.geometry.Offset(x, y))
                x += spacing
            }
            y += spacing
        }
        drawLine(Color.Black, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), 5.dp.toPx())
    }
}
