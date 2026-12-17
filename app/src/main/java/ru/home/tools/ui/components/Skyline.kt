package ru.home.tools.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.home.tools.model.Building
import ru.home.tools.ui.theme.color

/** The six buildings of the complex as a skyline — header art for the sign-in screen. */
@Composable
fun Skyline(modifier: Modifier = Modifier, lit: Building? = null) {
    val heights = listOf(0.62f, 0.86f, 0.72f, 0.95f, 0.66f, 0.8f)
    Canvas(modifier) {
        val gap = 8.dp.toPx()
        val w = (size.width - gap * 5) / 6
        Building.entries.forEachIndexed { i, b ->
            val h = size.height * heights[i]
            val left = i * (w + gap)
            val top = size.height - h
            val base = Color.White.copy(alpha = if (lit == null || lit == b) 0.95f else 0.55f)
            drawRoundRect(base, Offset(left, top), Size(w, h), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
            drawRect(b.color(), Offset(left, top), Size(w, 6.dp.toPx()))
            val win = 5.dp.toPx()
            val stepX = (w - 8.dp.toPx()) / 3
            var y = top + 14.dp.toPx()
            var row = 0
            while (y + win < size.height - 10.dp.toPx()) {
                for (c in 0 until 3) {
                    val on = (row * 7 + c * 3 + i * 5) % 4 == 0
                    drawRect(
                        if (on) Color(0xFFFFD36B) else b.color().copy(alpha = 0.22f),
                        Offset(left + 4.dp.toPx() + c * stepX + (stepX - win) / 2, y),
                        Size(win, win),
                    )
                }
                y += 11.dp.toPx(); row++
            }
        }
    }
}
