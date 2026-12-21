package com.tong.workhours.ui

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.BlendMode
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }
/** Android 13+ 才有 AGSL（RuntimeShader）折射；12 有模糊；更低版本退回半透明实底 */
val HAS_AGSL = Build.VERSION.SDK_INT >= 33
val HAS_BLUR = Build.VERSION.SDK_INT >= 31

/* ---------------- 文字 ---------------- */
@Composable
fun Txt(text: String, size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Normal, color: Color = LocalTh.current.fg,
        modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, maxLines: Int = Int.MAX_VALUE, lineHeight: TextUnit = TextUnit.Unspecified, brush: Brush? = null) {
    val st = TextStyle(fontSize = size, fontWeight = weight, color = color, textAlign = align, lineHeight = lineHeight,
        platformStyle = PlatformTextStyle(includeFontPadding = false))
    BasicText(text, modifier, style = if (brush != null) st.copy(brush = brush) else st, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/* ---------------- 按压回弹 ---------------- */
@Composable
fun pressScale(src: MutableInteractionSource, to: Float = 0.94f): State<Float> {
    val p by src.collectIsPressedAsState()
    return animateFloatAsState(if (p) to else 1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), label = "press")
}

/* ---------------- AGSL 玻璃 ---------------- */
/**
 * 玻璃表面：对下层真实像素做 vibrancy + 模糊 + 透镜折射（含色散）+ 边缘高光 + 投影。
 * strength：0 = 轻（按钮/导航），1 = 重（弹层，需高可读性）
 */
/** 玻璃档位：Bar = 导航/按钮（最通透、折射最强），Card = 内容卡片（稍多模糊保证文字清楚），Sheet = 弹层/对话框（高可读） */
enum class GlassKind { Bar, Card, Sheet }

@Composable
fun Modifier.glass(shape: Shape, strong: Boolean = false, tint: Color? = null, scale: State<Float>? = null, refraction: Dp? = null, brush: Brush? = null,
                   kind: GlassKind = if (strong) GlassKind.Sheet else GlassKind.Bar, export: com.kyant.backdrop.backdrops.LayerBackdrop? = null, shadow: Boolean = true): Modifier {
    val th = LocalTh.current; val bd = LocalBackdrop.current
    val surface = tint ?: when (kind) { GlassKind.Sheet -> th.glassTintStrong; GlassKind.Card -> th.card; else -> th.glassTint }
    val fallback = if (kind == GlassKind.Card) th.cardSolid else if (th.dark) Color(0xFF141A2B).copy(alpha = if (kind == GlassKind.Sheet) 0.96f else 0.9f) else Color.White.copy(alpha = if (kind == GlassKind.Sheet) 0.97f else 0.9f)
    if (bd == null || !HAS_BLUR) {
        // Android 12 以下：不做实时模糊/折射，用半透明实底 + 细描边，保证可读
        return this.graphicsLayer { scale?.let { scaleX = it.value; scaleY = it.value } }
            .then(if (brush != null) Modifier.background(brush, shape) else Modifier.background(fallback, shape))
            .border(1.dp, th.cardLine, shape)
    }
    val d = LocalDensity.current
    // 折射高度（边缘弯曲带宽）与折射量（像素位移）——明显的透镜边缘是液态玻璃最关键的观感
    val rhDp = refraction ?: when (kind) { GlassKind.Bar -> 22.dp; GlassKind.Card -> 18.dp; GlassKind.Sheet -> 26.dp }
    val blurDp = when (kind) { GlassKind.Bar -> 2.dp; GlassKind.Card -> 5.dp; GlassKind.Sheet -> 9.dp }
    val blurPx = with(d) { blurDp.toPx() }
    val rh = with(d) { rhDp.toPx() }; val ra = with(d) { (rhDp * (if (kind == GlassKind.Card) 1.8f else 2.4f)).toPx() }
    val rimA = if (th.dark) 0.85f else 1f
    val fresnel = if (th.dark) 0.16f else 0.34f
    return this.drawBackdrop(
        backdrop = bd, shape = { shape },
        effects = { vibrancy(); blur(blurPx); lens(rh, ra, depthEffect = true, chromaticAberration = true) },
        // 边缘高光：45° 方向的亮边，falloff 小 = 亮边更宽
        highlight = { Highlight(width = if (kind == GlassKind.Card) 1.dp else 1.4.dp, blurRadius = 0.8.dp, alpha = rimA,
            style = HighlightStyle.Default(color = Color.White.copy(alpha = if (th.dark) 0.75f else 0.95f), angle = 45f, falloff = 0.8f)) },
        // Fresnel：内缘一圈柔和的白光（Plus 混合），让玻璃有厚度
        innerShadow = { InnerShadow(radius = if (kind == GlassKind.Bar) 10.dp else 14.dp, offset = DpOffset(0.dp, 0.dp), color = Color.White.copy(alpha = fresnel), blendMode = BlendMode.Plus) },
        shadow = if (shadow) { { Shadow(radius = if (kind == GlassKind.Sheet) 28.dp else 14.dp, offset = DpOffset(0.dp, if (kind == GlassKind.Sheet) 6.dp else 3.dp), color = Color.Black.copy(alpha = if (th.dark) 0.22f else 0.08f)) } } else null,
        layerBlock = if (scale != null) { { scaleX = scale.value; scaleY = scale.value } } else null,
        exportedBackdrop = export,
        onDrawSurface = {
            if (brush != null) drawRect(brush) else drawRect(surface)
            // 顶部一层很淡的镜面光泽
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (th.dark) 0.07f else 0.18f), Color.Transparent), endY = size.height * 0.55f))
        })
}

@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, danger: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, height: Dp = 52.dp, onClick: () -> Unit) {
    val th = LocalTh.current; val src = remember { MutableInteractionSource() }; val sc = pressScale(src, 0.96f)
    val hf = LocalHapticFeedback.current
    val br = if (primary) Brush.horizontalGradient(listOf(th.pal.c0.copy(alpha = 0.86f), th.pal.c1.copy(alpha = 0.86f), th.pal.c2.copy(alpha = 0.86f))) else null
    Box(modifier.height(height).glass(Capsule(), scale = sc, brush = br)
        .clickable(src, null) { hf.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }, contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
            val c = when { primary -> Color(0xFF0B1410); danger -> th.danger; else -> th.fg }
            if (icon != null) { Icon(icon, c, 18.dp); Spacer(Modifier.width(8.dp)) }
            Txt(text, 16.sp, FontWeight.SemiBold, c, maxLines = 1)
        }
    }
}

@Composable
fun GlassCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, size: Dp = 44.dp, iconSize: Dp = 20.dp, tint: Color? = null, onClick: () -> Unit) {
    val th = LocalTh.current; val src = remember { MutableInteractionSource() }; val sc = pressScale(src, 0.9f)
    Box(modifier.size(size).glass(Capsule(), scale = sc).clickable(src, null, onClick = onClick), contentAlignment = Alignment.Center) { Icon(icon, tint ?: th.fg, iconSize) }
}

/* ---------------- 玻璃卡片：折射背景光斑，卡片内的小玻璃件折射卡片本身 ---------------- */
@Composable
fun Card(modifier: Modifier = Modifier, pad: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val ex = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    Column(modifier.fillMaxWidth().glass(CardShape, kind = GlassKind.Card, export = ex).padding(pad)) {
        CompositionLocalProvider(LocalBackdrop provides (if (LocalBackdrop.current != null) ex else null)) { content() }
    }
}
val CardShape = RoundedRectangle(26.dp)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(text, 16.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f)); trailing?.invoke()
    }
}

/* ---------------- 分段选择（玻璃胶囊 + 滑动指示块） ---------------- */
@Composable
fun Segmented(options: List<Pair<String, String>>, selected: String, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    val th = LocalTh.current; val idx = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val pos by animateFloatAsState(idx.toFloat(), spring(0.75f, 420f), label = "seg")
    var w by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxWidth().height(46.dp).glass(Capsule()).padding(4.dp).onSizeChanged { w = it.width }) {
        val n = options.size; val d = LocalDensity.current
        val cw = with(d) { (w / n).toDp() }
        Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(((w / n) * pos).roundToInt(), 0) }.width(cw).fillMaxHeight().clip(Capsule())
            .background(if (th.dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.9f)))
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, (k, label) ->
                Box(Modifier.weight(1f).fillMaxHeight().clip(Capsule()).clickable { onSelect(k) }, contentAlignment = Alignment.Center) {
                    Txt(label, 14.sp, if (i == idx) FontWeight.SemiBold else FontWeight.Medium, if (i == idx) th.fg else th.fg2, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun Chips(values: List<Pair<String, String>>, selected: String?, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    val th = LocalTh.current
    FlowRowSimple(modifier) {
        values.forEach { (k, label) ->
            val on = k == selected
            Box(Modifier.height(38.dp).clip(Capsule())
                .background(if (on) th.pal.c0.copy(alpha = if (th.dark) 0.28f else 0.22f) else if (th.dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f))
                .border(1.dp, if (on) th.pal.c0.copy(alpha = 0.8f) else Color.Transparent, Capsule())
                .clickable { onSelect(k) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Txt(label, 14.sp, if (on) FontWeight.SemiBold else FontWeight.Medium, if (on) th.fg else th.fg2, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRowSimple(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/* ---------------- −/+ 步进器 ---------------- */
@Composable
fun Stepper(value: Double, modifier: Modifier = Modifier, onMinus: () -> Unit, onPlus: () -> Unit) {
    val th = LocalTh.current
    Row(modifier.height(36.dp).clip(Capsule()).background(if (th.dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f)), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(Capsule()).clickable(onClick = onMinus), contentAlignment = Alignment.Center) { Icon(Ic.minus, th.fg2, 16.dp) }
        Txt(sg(value), 13.sp, FontWeight.SemiBold, if (value > 0) th.pos else if (value < 0) th.neg else th.fg2, Modifier.widthIn(min = 42.dp), TextAlign.Center, maxLines = 1)
        Box(Modifier.size(36.dp).clip(Capsule()).clickable(onClick = onPlus), contentAlignment = Alignment.Center) { Icon(Ic.plus, th.fg2, 16.dp) }
    }
}

/* ---------------- 防误触滑块 ----------------
 * 1. 轻点轨道不会跳值；2. 必须按住滑块附近（±28dp）开始拖动；3. 纵向手势优先交给页面滚动，横向位移超过阈值后才接管。 */
@Composable
fun SafeSlider(value: Float, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier, step: Float = 1f, onChange: (Float) -> Unit, onDone: () -> Unit = {}) {
    val th = LocalTh.current; val d = LocalDensity.current; val hf = LocalHapticFeedback.current
    var w by remember { mutableIntStateOf(1) }
    val cur by rememberUpdatedState(value); val ch by rememberUpdatedState(onChange); val done by rememberUpdatedState(onDone)
    var dragging by remember { mutableStateOf(false) }
    val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    val thumbR = with(d) { 13.dp.toPx() }; val grab = with(d) { 28.dp.toPx() }; val slop = with(d) { 10.dp.toPx() }
    Box(modifier.fillMaxWidth().height(44.dp).onSizeChanged { w = it.width }.pointerInput(range, step) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val usable = (w - 2 * thumbR).coerceAtLeast(1f)
            val f0 = ((cur - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
            val tx = thumbR + usable * f0
            if (abs(down.position.x - tx) > grab) return@awaitEachGesture   // 不在滑块附近：忽略（防误触）
            var acc = Offset.Zero; var engaged = false
            while (true) {
                val ev = awaitPointerEvent(); val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (!c.pressed) break
                acc += c.positionChange()
                if (!engaged) {
                    if (abs(acc.y) > slop && abs(acc.y) > abs(acc.x)) break // 纵向：让给滚动
                    if (abs(acc.x) > slop) { engaged = true; dragging = true; hf.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
                if (engaged) {
                    c.consume()
                    val nf = ((c.position.x - thumbR) / usable).coerceIn(0f, 1f)
                    var v = range.start + nf * (range.endInclusive - range.start)
                    v = (Math.round(v / step) * step).coerceIn(range.start, range.endInclusive)
                    if (v != cur) ch(v)
                }
            }
            if (engaged) { dragging = false; done() }
        }
    }) {
        val sc by animateFloatAsState(if (dragging) 1.25f else 1f, label = "thumb")
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(horizontal = 13.dp).height(6.dp).clip(Capsule())
            .background(if (th.dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)))
        Box(Modifier.align(Alignment.CenterStart).padding(start = 13.dp).fillMaxWidth(frac * (1f - with(d) { 26.dp.toPx() } / w.coerceAtLeast(1))).height(6.dp).clip(Capsule()).background(th.pal.hBrush))
        Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(((w - 2 * thumbR) * frac).roundToInt(), 0) }.align(Alignment.CenterStart).size(26.dp)
            .graphicsLayer { scaleX = sc; scaleY = sc }.glass(Capsule(), tint = Color.White.copy(alpha = 0.85f), refraction = 6.dp))
    }
}

/* ---------------- 手动 / 自动 小开关 ---------------- */
@Composable
fun ModeSwitch(auto: Boolean, en: Boolean, onToggle: () -> Unit) {
    val th = LocalTh.current
    val pos by animateFloatAsState(if (auto) 1f else 0f, spring(0.7f, 500f), label = "ms")
    Box(Modifier.width(84.dp).height(32.dp).clip(Capsule()).background(if (th.dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f)).clickable(onClick = onToggle).padding(3.dp)) {
        Box(Modifier.offset { androidx.compose.ui.unit.IntOffset((pos * with(this) { 39.dp.toPx() }).roundToInt(), 0) }.width(39.dp).fillMaxHeight().clip(Capsule())
            .background(if (auto) th.pal.brush else Brush.linearGradient(listOf(if (th.dark) Color.White.copy(alpha = 0.18f) else Color.White, if (th.dark) Color.White.copy(alpha = 0.18f) else Color.White))))
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Txt(if (en) "Man" else "手动", 12.sp, FontWeight.SemiBold, if (!auto) th.fg else th.fg3, Modifier.weight(1f), TextAlign.Center, 1)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Txt(if (en) "Auto" else "自动", 12.sp, FontWeight.SemiBold, if (auto) Color(0xFF0B1410) else th.fg3, maxLines = 1)
            }
        }
    }
}

/* ---------------- 输入框 ---------------- */
@Composable
fun FieldBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val th = LocalTh.current; val sh = RoundedCornerShape(16.dp)
    Box(modifier.fillMaxWidth().clip(sh).background(if (th.dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.045f)).border(1.dp, th.cardLine, sh).padding(horizontal = 14.dp, vertical = 13.dp), content = content)
}

fun Modifier.roundedGlassBg(th: Th, r: Dp = 22.dp) = this.clip(RoundedCornerShape(r)).background(if (th.dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))

/** 渐变描边小圆点等装饰 */
fun Modifier.dot(color: Color, r: Dp) = this.drawBehind { drawCircle(color, r.toPx()) }

val SheetShape = RoundedRectangle(34.dp)
val DialogShape = RoundedRectangle(30.dp)
val CardCorner = CornerRadius(26f)
@Suppress("unused") private val keepSize = Size.Zero
