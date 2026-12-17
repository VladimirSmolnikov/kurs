package ru.home.tools.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.home.tools.model.Building
import ru.home.tools.ui.theme.Golos
import ru.home.tools.ui.theme.color

/**
 * Schematic of the yard: two rows of three buildings around a courtyard.
 * Highlights where the tool is and draws the walking route from the viewer's building.
 */
@Composable
fun YardMap(target: Building, from: Building?, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val yard = MaterialTheme.colorScheme.surfaceContainerHigh
    val lawn = Color(0xFFCFE5C9)
    val path = MaterialTheme.colorScheme.onSurface
    val labelStyle = TextStyle(fontFamily = Golos, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    Canvas(modifier) {
        val pad = 10.dp.toPx()
        drawRoundRect(yard, cornerRadius = CornerRadius(12.dp.toPx()))
        val cols = 3
        val gapX = 18.dp.toPx()
        val courtyard = 34.dp.toPx()
        val bw = (size.width - pad * 2 - gapX * (cols - 1)) / cols
        val bh = (size.height - pad * 2 - courtyard) / 2
        // courtyard with a little park in the middle
        val court = Rect(pad, pad + bh, size.width - pad, pad + bh + courtyard)
        drawRoundRect(lawn, court.topLeft + Offset(bw * 0.9f, 6.dp.toPx()), Size(court.width - bw * 1.8f, court.height - 12.dp.toPx()), CornerRadius(10.dp.toPx()))

        fun rectOf(b: Building) = Rect(
            left = pad + b.col * (bw + gapX),
            top = if (b.row == 0) pad else pad + bh + courtyard,
            right = pad + b.col * (bw + gapX) + bw,
            bottom = if (b.row == 0) pad + bh else pad + bh * 2 + courtyard,
        )

        Building.entries.forEach { b ->
            val r = rectOf(b)
            val c = b.color()
            val highlight = b == target
            drawRoundRect(if (highlight) c else c.copy(alpha = 0.16f), r.topLeft, r.size, CornerRadius(6.dp.toPx()))
            drawRoundRect(c, r.topLeft, r.size, CornerRadius(6.dp.toPx()), style = Stroke(if (b == from) 3.dp.toPx() else 1.dp.toPx()))
            windows(r, if (highlight) Color.White.copy(alpha = 0.35f) else c.copy(alpha = 0.25f))
            val text = measurer.measure(b.short, labelStyle.copy(color = if (highlight) Color.White else c))
            drawText(text, topLeft = Offset(r.center.x - text.size.width / 2f, r.center.y - text.size.height / 2f))
        }

        if (from != null && from != target) {
            val a = rectOf(from)
            val t = rectOf(target)
            val y = court.center.y
            val start = Offset(a.center.x, if (from.row == 0) a.bottom else a.top)
            val end = Offset(t.center.x, if (target.row == 0) t.bottom else t.top)
            val route = Path().apply {
                moveTo(start.x, start.y)
                lineTo(start.x, y)
                lineTo(end.x, y)
                lineTo(end.x, end.y)
            }
            drawPath(route, path, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
            drawCircle(path, 5.dp.toPx(), start)
            drawCircle(Color.White, 2.5.dp.toPx(), start)
            drawCircle(target.color(), 6.dp.toPx(), end)
            drawCircle(Color.White, 3.dp.toPx(), end)
            val you = measurer.measure("вы", labelStyle.copy(color = path, fontSize = 11.sp))
            drawText(you, topLeft = Offset(start.x + 6.dp.toPx(), if (from.row == 0) start.y + 2.dp.toPx() else start.y - you.size.height - 2.dp.toPx()))
        }
    }
}

private fun DrawScope.windows(r: Rect, color: Color) {
    val w = 4.dp.toPx()
    val step = 9.dp.toPx()
    var y = r.top + 6.dp.toPx()
    while (y + w < r.bottom - 4.dp.toPx()) {
        var x = r.left + 6.dp.toPx()
        while (x + w < r.right - 4.dp.toPx()) {
            if (!(x > r.center.x - 14.dp.toPx() && x < r.center.x + 10.dp.toPx() && y > r.center.y - 10.dp.toPx() && y < r.center.y + 6.dp.toPx())) {
                drawRect(color, Offset(x, y), Size(w, w))
            }
            x += step
        }
        y += step
    }
}
