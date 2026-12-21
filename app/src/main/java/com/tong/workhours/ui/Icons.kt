package com.tong.workhours.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 线性图标（24 网格，圆头描边，Lucide 风格），不使用 emoji */
private fun circ(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"
private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r},${y}h${w - 2 * r}a$r,$r 0 0 1 $r,$r v${h - 2 * r}a$r,$r 0 0 1 ${-r},$r h${-(w - 2 * r)}a$r,$r 0 0 1 ${-r},${-r}v${-(h - 2 * r)}a$r,$r 0 0 1 $r,${-r}z"

private fun icon(name: String, w: Float, vararg paths: String, fill: String? = null): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        for (p in paths) addPath(addPathNodes(p), stroke = SolidColor(Color.Black), strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        if (fill != null) addPath(addPathNodes(fill), fill = SolidColor(Color.Black))
    }.build()

object Ic {
    val home = icon("home", 1.8f, "M3.5 11 12 4l8.5 7", "M5.5 9.5V19a1.5 1.5 0 0 0 1.5 1.5h10a1.5 1.5 0 0 0 1.5-1.5V9.5", "M10 20.5v-5h4v5")
    val user = icon("user", 1.8f, circ(12f, 8.5f, 4f), "M4.5 20.5c.8-3.8 3.9-6 7.5-6s6.7 2.2 7.5 6")
    val clock = icon("clock", 1.8f, circ(12f, 12f, 9f), "M12 7v5l3.5 2")
    val cal = icon("cal", 1.8f, rect(3.5f, 5f, 17f, 15.5f, 3f), "M3.5 10h17M8 3v4M16 3v4")
    val chart = icon("chart", 1.8f, rect(4f, 12f, 3.6f, 8f, 1.2f), rect(10.2f, 7f, 3.6f, 13f, 1.2f), rect(16.4f, 3.5f, 3.6f, 16.5f, 1.2f))
    val ok = icon("ok", 2.6f, "M5 12.5l4.5 4.5L19 7.5")
    val bolt = icon("bolt", 1.7f, "M13 3 5 13.5h6L10 21l8-10.5h-6z")
    val meal = icon("meal", 1.7f, "M6 3v7a2 2 0 0 0 4 0V3M8 10v11M16 21V3c-2 1.5-3 4-3 8h3")
    val wage = icon("wage", 1.7f, rect(3f, 6f, 18f, 12f, 2.5f), circ(12f, 12f, 2.6f), "M6 9.5v5M18 9.5v5")
    val imp = icon("imp", 1.7f, "M12 3.5v11M7.5 10l4.5 4.5 4.5-4.5", "M4 15.5v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3")
    val exp = icon("exp", 1.7f, "M12 14.5v-11M7.5 8 12 3.5 16.5 8", "M4 15.5v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3")
    val cloud = icon("cloud", 1.7f, "M7 18.5a4.5 4.5 0 0 1-.6-9 6 6 0 0 1 11.4 1.5A3.8 3.8 0 0 1 17.5 18.5z", "M12 11v5M9.8 13.2 12 11l2.2 2.2")
    val poster = icon("poster", 1.7f, rect(5.5f, 2.5f, 13f, 19f, 2.5f), "M9 8.5h6M9 12h6M9 15.5h3.5")
    val auto = icon("auto", 1.7f, rect(3.5f, 3.5f, 17f, 17f, 4f), "M8 16l4-9 4 9M9.5 13h5")
    val widget = icon("widget", 1.7f, rect(3.5f, 3.5f, 7f, 7f, 2f), rect(13.5f, 3.5f, 7f, 7f, 2f), rect(3.5f, 13.5f, 17f, 7f, 2f))
    val palette = icon("palette", 1.7f, "M12 3.5a8.5 8.5 0 1 0 0 17c1.2 0 1.8-.8 1.8-1.7 0-1.3-1.1-1.6-1.1-2.7 0-1 .8-1.6 1.8-1.6h2a4 4 0 0 0 4-4c0-3.9-3.8-7-8.5-7z", circ(7.5f, 11f, 1f), circ(10.5f, 7.5f, 1f), circ(15f, 8f, 1f))
    val globe = icon("globe", 1.7f, circ(12f, 12f, 8.5f), "M3.5 12h17M12 3.5c2.4 2.4 3.5 5.4 3.5 8.5s-1.1 6.1-3.5 8.5c-2.4-2.4-3.5-5.4-3.5-8.5S9.6 5.9 12 3.5z")
    val info = icon("info", 1.7f, circ(12f, 12f, 8.5f), "M12 11v5.5", fill = circ(12f, 7.9f, 1f))
    val edit = icon("edit", 1.7f, "M4 20h4L19 9a2.1 2.1 0 0 0-3-3L5 17z", "M14.5 7.5l3 3")
    val left = icon("left", 2f, "M15 5l-7 7 7 7")
    val right = icon("right", 2f, "M9 5l7 7-7 7")
    val up = icon("up", 2f, "M6 15l6-6 6 6")
    val down = icon("down", 2f, "M6 9l6 6 6-6")
    val plus = icon("plus", 2.2f, "M12 5v14M5 12h14")
    val minus = icon("minus", 2.2f, "M5 12h14")
    val close = icon("close", 2f, "M6 6l12 12M18 6 6 18")
    val trash = icon("trash", 1.7f, "M4 7h16M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13", "M10 11v5.5M14 11v5.5")
    val image = icon("image", 1.7f, rect(3.5f, 4.5f, 17f, 15f, 3f), circ(9f, 9.5f, 1.6f), "M20.5 15.5l-5-5-9 9")
    val share = icon("share", 1.7f, circ(6f, 12f, 2.5f), circ(17.5f, 6f, 2.5f), circ(17.5f, 18f, 2.5f), "M8.3 10.8l7-3.6M8.3 13.2l7 3.6")
    val download = icon("download", 1.7f, "M12 4v11M7.5 11l4.5 4.5 4.5-4.5", "M5 20h14")
    val note = icon("note", 1.7f, "M5 4.5h10l4 4V19.5H5z", "M14.5 4.5v4.5h4.5", "M8.5 13h7M8.5 16.5h4.5")
    val sun = icon("sun", 1.7f, circ(12f, 12f, 4f), "M12 2.5v2M12 19.5v2M4.6 4.6l1.4 1.4M18 18l1.4 1.4M2.5 12h2M19.5 12h2M4.6 19.4 6 18M18 6l1.4-1.4")
    val sprout = icon("sprout", 1.8f, "M12 20.5v-8", "M12 12.5c0-4 2.6-6.6 7-7 .2 4.4-2.6 7-7 7z", "M12 14.5c-.2-3.6-2.4-5.8-6.4-6-.1 3.8 2.3 6 6.4 6z")
    val lock = icon("lock", 1.7f, rect(5f, 10.5f, 14f, 10f, 2.5f), "M8 10.5V8a4 4 0 0 1 8 0v2.5")
}

@Composable
fun Icon(v: ImageVector, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Image(rememberVectorPainter(v), null, modifier.size(size), colorFilter = ColorFilter.tint(tint))
}
