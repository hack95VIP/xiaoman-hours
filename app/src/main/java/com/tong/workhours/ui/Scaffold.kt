package com.tong.workhours.ui

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.Capsule
import kotlinx.coroutines.delay
import java.util.Calendar

class SheetReq(val onDismiss: (() -> Unit)?, val content: @Composable () -> Unit)
class DialogReq(val title: String, val msg: String, val ok: String, val danger: Boolean, val onOk: () -> Unit)

/** 界面导航状态（对应旧版 tab / sel / calM / statMode / statOff） */
class Ui(val s: AppState) {
    val ctx get() = s.ctx
    var tab by mutableStateOf("home")
    var sel by mutableStateOf(todayKey())
    var calY by mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR))
    var calM by mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH))
    var statMode by mutableStateOf("week")
    var statOff by mutableIntStateOf(0)
    var sheets = mutableStateListOf<SheetReq>()
    var dialog by mutableStateOf<DialogReq?>(null)
    var toastMsg by mutableStateOf<String?>(null); var toastSeq by mutableIntStateOf(0)
    var host: Host? = null
    fun t(zh: String, en: String) = s.t(zh, en)
    fun toast(m: String) { toastMsg = m; toastSeq++ }
    fun sheet(onDismiss: (() -> Unit)? = null, content: @Composable () -> Unit) { sheets.clear(); sheets.add(SheetReq(onDismiss, content)) }
    fun close() { sheets.clear() }
    fun confirm(title: String, msg: String, ok: String, danger: Boolean = true, onOk: () -> Unit) { dialog = DialogReq(title, msg, ok, danger, onOk) }
    fun go(t: String) { tab = t; if (t == "home") {} }
    fun back(): Boolean {
        if (dialog != null) { dialog = null; return true }
        if (sheets.isNotEmpty()) { val r = sheets.last(); close(); r.onDismiss?.invoke(); return true }
        if (tab == "theme" || tab == "widgets") { tab = "me"; return true }
        if (tab != "home") { tab = "home"; return true }
        return false
    }
}

/** 由 Activity 实现的系统能力 */
interface Host {
    fun pickBg(); fun pickAvatar(); fun restore(); fun exportFile(name: String, mime: String, body: String)
    fun savePoster(bm: Bitmap); fun sharePoster(bm: Bitmap); fun checkExact(); fun battery(); fun finishApp()
    fun pinWidget(kind: String): Boolean; fun widgetPreview(kind: String): Bitmap?
}

@Composable
fun AppRoot(s: AppState, ui: Ui) {
    s.rev
    val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
    val theme = s.str("theme", "dark"); val dark = when (theme) { "light" -> false; "system" -> sysDark; else -> true }
    val pal = palOf(s.str("accent", "cp"))
    val th = makeTheme(dark, pal, s.int("transp", 60))
    val base = LocalDensity.current
    val dens = if (s.str("font", "std") == "lg") Density(base.density, base.fontScale * 1.18f) else base
    BackHandler { if (!ui.back()) ui.host?.finishApp() }
    CompositionLocalProvider(LocalTh provides th, LocalDensity provides dens) {
        val screenBd = rememberLayerBackdrop()
        val bgBd = rememberLayerBackdrop()
        val topBd = rememberLayerBackdrop()
        Box(Modifier.fillMaxSize().background(th.bg)) {
          // 对话框/提示读取的最上层：页面 + 顶栏底栏 + 弹层
          Box(Modifier.fillMaxSize().layerBackdrop(topBd)) {
            // 被顶栏/底栏/弹层折射的整层：背景 + 页面内容
            Box(Modifier.fillMaxSize().layerBackdrop(screenBd)) {
                // 页面里的小玻璃件（分段、步进、滑块等）只折射背景层，避免自引用渲染环
                Box(Modifier.fillMaxSize().layerBackdrop(bgBd)) { Background(s, th) }
                CompositionLocalProvider(LocalBackdrop provides bgBd) { Pages(s, ui) }
                // 底部滚动边缘：导航后面的内容轻微压暗（在被折射层里），内容仍能看到弯折，但不和导航文字抢
                val bIns = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bIns + 96.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, th.bg.copy(alpha = if (th.dark) 0.50f else 0.45f), th.bg.copy(alpha = if (th.dark) 0.62f else 0.55f)))))
            }
                CompositionLocalProvider(LocalBackdrop provides screenBd) {
                    Chrome(s, ui)
                    SheetHost(ui)
                }
            }
            CompositionLocalProvider(LocalBackdrop provides topBd) {
                DialogHost(ui)
                ToastHost(ui)
            }
        }
    }
}

/* ---------------- 背景：青禾/麦金柔光，让玻璃有东西可折射 ---------------- */
@Composable
fun Background(s: AppState, th: Th) {
    val bm = s.bgBitmap
    Box(Modifier.fillMaxSize()) {
        if (bm != null) {
            val blurPx = s.int("bgBlur", 0)
            Image(bm.asImageBitmap(), null, Modifier.fillMaxSize().then(if (blurPx > 0 && Build.VERSION.SDK_INT >= 31) Modifier.blur(blurPx.dp) else Modifier), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = s.int("bgDim", 25) / 100f)))
        } else {
            val p = th.pal
            Canvas(Modifier.fillMaxSize()) { drawFluidBg(th, p) }
        }
    }
}

/** 彩色流体背景：大面积柔光 + 带边缘的亮光斑 + 斜向光带。玻璃的折射/色散要有“东西”可弯，背景细节越丰富效果越明显。 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFluidBg(th: Th, p: Pal) {
    val w = size.width; val h = size.height; val dk = th.dark
    drawRect(Brush.verticalGradient(if (dk) listOf(Color(0xFF0D1238), Color(0xFF0A0B22), Color(0xFF05060F)) else listOf(Color(0xFFF6F3FF), Color(0xFFEFF4FC), Color(0xFFE8F1F7))))
    val magenta = Color(0xFFFF4FD8); val blue = Color(0xFF3D7BFF); val amber = Color(0xFFFFB347); val violet = Color(0xFF8B5CFF)
    val m = if (dk) 1f else 0.62f
    fun glow(x: Float, y: Float, r: Float, c: Color, a: Float) = drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a * m), c.copy(alpha = a * m * 0.45f), c.copy(alpha = 0f)), Offset(x, y), r), r, Offset(x, y))
    glow(w * 0.02f, h * 0.06f, w * 0.95f, p.c0, 0.95f)
    glow(w * 1.02f, h * 0.22f, w * 0.80f, p.c2, 0.85f)
    glow(w * 0.08f, h * 0.50f, w * 0.78f, magenta, 0.62f)
    glow(w * 0.98f, h * 0.66f, w * 0.85f, blue, 0.75f)
    glow(w * 0.45f, h * 0.95f, w * 0.85f, p.c1, 0.70f)
    glow(w * 0.62f, h * 0.38f, w * 0.45f, violet, 0.45f)
    // 斜向柔光带
    rotate(-28f, Offset(w / 2, h / 2)) {
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = if (dk) 0.07f else 0.35f), Color.Transparent), w * 0.15f, w * 0.45f), Offset(-w, 0f), Size(w * 3, h))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = if (dk) 0.05f else 0.28f), Color.Transparent), w * 0.62f, w * 0.80f), Offset(-w, 0f), Size(w * 3, h))
    }
    // 有边缘的亮光斑（像散景），滚动/折射时能清楚看到弯折
    val u = w / 100f
    data class O(val x: Float, val y: Float, val r: Float, val c: Color, val a: Float)
    listOf(O(0.82f, 0.10f, 9f, amber, 0.80f), O(0.18f, 0.30f, 13f, p.c1, 0.70f), O(0.70f, 0.47f, 7f, magenta, 0.75f),
        O(0.30f, 0.72f, 11f, p.c0, 0.70f), O(0.88f, 0.86f, 10f, amber, 0.65f), O(0.52f, 0.20f, 5f, Color.White, 0.55f),
        O(0.10f, 0.92f, 8f, violet, 0.70f), O(0.60f, 0.62f, 4f, Color.White, 0.50f)).forEach { o ->
        val c = Offset(w * o.x, h * o.y); val r = o.r * u; val a = o.a * (if (dk) 1f else 0.75f)
        drawCircle(Brush.radialGradient(0f to o.c.copy(alpha = a), 0.72f to o.c.copy(alpha = a * 0.85f), 1f to o.c.copy(alpha = 0f), center = c, radius = r), r, c)
    }
    if (dk) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f))))
}

@Composable
fun Pages(s: AppState, ui: Ui) {
    val tab = ui.tab
    val scrolls = remember { mutableMapOf<String, ScrollState>() }
    AnimatedContent(tab, transitionSpec = { (fadeIn(tween(220)) + scaleIn(tween(260), 0.985f)) togetherWith fadeOut(tween(140)) }, label = "pages") { t ->
        val sc = scrolls.getOrPut(t) { ScrollState(0) }
        ScreenFrame(sc, t, ui) {
            when (t) {
                "home" -> HomeScreen(s, ui)
                "cal" -> CalendarScreen(s, ui)
                "stats" -> StatsScreen(s, ui)
                "me" -> MeScreen(s, ui)
                "theme" -> ThemeScreen(s, ui)
                "widgets" -> WidgetsScreen(s, ui)
            }
        }
    }
    CurrentScroll.value = scrolls[tab]
}
val CurrentScroll = mutableStateOf<ScrollState?>(null)

@Composable
fun ScreenFrame(sc: ScrollState, tab: String, ui: Ui, content: @Composable ColumnScope.() -> Unit) {
    val ins = WindowInsets.systemBars.asPaddingValues()
    Column(Modifier.fillMaxSize().verticalScroll(sc).padding(top = ins.calculateTopPadding() + 58.dp, bottom = ins.calculateBottomPadding() + 110.dp).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LargeTitle(sc, titleOf(tab, ui), subtitleOf(tab, ui))
        content()
    }
}
fun titleOf(tab: String, ui: Ui) = when (tab) { "home" -> ui.t(Cfg.NAME, Cfg.NAME_EN); "cal" -> ui.t("日历", "Calendar"); "stats" -> ui.t("统计", "Stats"); "me" -> ui.t("我的", "Me"); "theme" -> ui.t("主题外观", "Appearance"); else -> ui.t("桌面组件", "Widgets") }
fun subtitleOf(tab: String, ui: Ui): String? = when (tab) { "home" -> ui.t("每一小时，都算数", "Every hour counts"); else -> null }

/** 大标题：随滚动淡出、上移并轻微缩小；顶部玻璃条里的小标题同步淡入 */
@Composable
fun LargeTitle(sc: ScrollState, title: String, sub: String?) {
    val th = LocalTh.current; val d = LocalDensity.current
    val k = (sc.value / with(d) { 64.dp.toPx() }).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp, bottom = 2.dp).graphicsLayer {
        alpha = 1f - k; translationY = -10.dp.toPx() * k; val z = 1f - 0.05f * k; scaleX = z; scaleY = z
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
    }) {
        Txt(title, 34.sp, FontWeight.Bold, th.fg, maxLines = 1)
        if (sub != null) { Spacer(Modifier.height(4.dp)); Txt(sub, 14.sp, FontWeight.Medium, th.fg2, maxLines = 1) }
    }
}

/* ---------------- 顶部玻璃条 + 底部玻璃导航 + 记工按钮 ---------------- */
@Composable
fun Chrome(s: AppState, ui: Ui) {
    val th = LocalTh.current; val d = LocalDensity.current; val ins = WindowInsets.systemBars.asPaddingValues()
    val sc = CurrentScroll.value
    val k = ((sc?.value ?: 0) / with(d) { 64.dp.toPx() }).coerceIn(0f, 1f)
    val sub = ui.tab == "theme" || ui.tab == "widgets"
    Box(Modifier.fillMaxSize()) {
        // 状态栏下的柔和遮罩，滚动后渐显，保证状态栏文字清楚
        Box(Modifier.fillMaxWidth().height(ins.calculateTopPadding() + 40.dp).graphicsLayer { alpha = k }
            .background(Brush.verticalGradient(listOf(th.bg.copy(alpha = 0.92f), th.bg.copy(alpha = 0.6f), Color.Transparent))))
        // 顶部：返回键 + 渐显的小标题
        Row(Modifier.fillMaxWidth().padding(top = ins.calculateTopPadding() + 6.dp, start = 14.dp, end = 14.dp).height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            if (sub) GlassCircle(Ic.left, size = 44.dp) { ui.tab = "me" } else Spacer(Modifier.size(44.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (k > 0.01f) Box(Modifier.graphicsLayer { alpha = k; translationY = (1 - k) * 8.dp.toPx() }.height(40.dp).glass(Capsule()).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                    Txt(titleOf(ui.tab, ui), 16.sp, FontWeight.SemiBold, th.fg, maxLines = 1)
                }
            }
            Spacer(Modifier.size(44.dp))
        }
        // 底部导航
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = ins.calculateBottomPadding() + 12.dp, start = 16.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            BottomTabs(ui, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            ClockFab(s, ui)
        }
    }
}

private val TABS = listOf(Triple("home", "首页" to "Home", Ic.home), Triple("cal", "日历" to "Calendar", Ic.cal), Triple("stats", "统计" to "Stats", Ic.chart), Triple("me", "我的" to "Me", Ic.user))

@Composable
fun BottomTabs(ui: Ui, modifier: Modifier) {
    val th = LocalTh.current
    val act = if (ui.tab == "theme" || ui.tab == "widgets") "me" else ui.tab
    val idx = TABS.indexOfFirst { it.first == act }.coerceAtLeast(0)
    val pos by animateFloatAsState(idx.toFloat(), spring(0.72f, 380f), label = "tab")
    val hf = LocalHapticFeedback.current
    BoxWithConstraints(modifier.height(64.dp).glass(Capsule()).padding(5.dp)) {
        val cw = maxWidth / TABS.size
        // 选中块：带细亮边的半透明胶囊（不再叠模糊层，避免重影）
        Box(Modifier.offset(x = cw * pos).width(cw).fillMaxHeight().clip(Capsule())
            .background(Brush.verticalGradient(if (th.dark) listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.08f)) else listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.45f))))
            .border(0.8.dp, Color.White.copy(alpha = if (th.dark) 0.28f else 0.8f), Capsule()))
        Row(Modifier.fillMaxSize()) {
            TABS.forEachIndexed { i, (k, n, ic) ->
                val on = i == idx
                Column(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) {
                    if (ui.tab != k) hf.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ui.tab = k; CurrentScroll.value?.let { } }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(ic, if (on) (if (th.dark) th.pal.c0 else th.pal.c0.darken()) else th.fg, 22.dp)
                    Spacer(Modifier.height(3.dp))
                    Txt(ui.t(n.first, n.second), 11.sp, if (on) FontWeight.Bold else FontWeight.SemiBold, th.fg, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun ClockFab(s: AppState, ui: Ui) {
    val th = LocalTh.current; val src = remember { MutableInteractionSource() }; val sc = pressScale(src, 0.88f)
    val hf = LocalHapticFeedback.current
    Box(Modifier.size(64.dp).glass(Capsule(), scale = sc, refraction = 26.dp, brush = Brush.linearGradient(listOf(th.pal.c0.copy(alpha = 0.55f), th.pal.c2.copy(alpha = 0.50f))))
        .clickable(src, null) { hf.performHapticFeedback(HapticFeedbackType.LongPress); picker(s, ui, ui.sel) }, contentAlignment = Alignment.Center) {
        Icon(Ic.plus, Color.White, 30.dp)
    }
}

/* ---------------- 玻璃弹层 ---------------- */
@Composable
fun SheetHost(ui: Ui) {
    val th = LocalTh.current; val cur = ui.sheets.lastOrNull()
    var shown by remember { mutableStateOf<SheetReq?>(null) }
    if (cur != null) shown = cur
    val vis = cur != null
    AnimatedVisibility(vis, enter = fadeIn(tween(200)), exit = fadeOut(tween(180))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (th.dark) 0.38f else 0.22f)).clickable(remember { MutableInteractionSource() }, null) {
            val r = ui.sheets.lastOrNull(); ui.close(); r?.onDismiss?.invoke()
        })
    }
    val ins = WindowInsets.systemBars.asPaddingValues()
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(vis, enter = slideInVertically(spring(0.82f, 420f)) { it } + fadeIn(tween(120)), exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(200))) {
            val maxH = LocalConfiguration.current.screenHeightDp.dp * 0.86f
            val ex = rememberLayerBackdrop()
            Box(Modifier.padding(start = 8.dp, end = 8.dp, bottom = ins.calculateBottomPadding() + 8.dp).fillMaxWidth().heightIn(max = maxH)
                .glass(SheetShape, strong = true, export = ex).clickable(remember { MutableInteractionSource() }, null) {}) {
              CompositionLocalProvider(LocalBackdrop provides ex) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 20.dp)) {
                    Box(Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(5.dp).graphicsLayer { clip = true; shape = Capsule() }.background(th.fg3))
                    Spacer(Modifier.height(14.dp))
                    key(shown) { shown?.content?.invoke() }
                }
              }
            }
        }
    }
}

@Composable
fun SheetTitle(text: String) { Txt(text, 19.sp, FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp)) }

@Composable
fun DialogHost(ui: Ui) {
    val th = LocalTh.current; val d = ui.dialog
    var last by remember { mutableStateOf<DialogReq?>(null) }; if (d != null) last = d
    AnimatedVisibility(d != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (th.dark) 0.38f else 0.22f)).clickable(remember { MutableInteractionSource() }, null) { ui.dialog = null }, contentAlignment = Alignment.Center) {
            val x = last ?: return@Box
            val ex = rememberLayerBackdrop()
            Column(Modifier.padding(horizontal = 36.dp).fillMaxWidth().glass(DialogShape, strong = true, export = ex).clickable(remember { MutableInteractionSource() }, null) {}.padding(22.dp)) {
              CompositionLocalProvider(LocalBackdrop provides ex) {
                Txt(x.title, 18.sp, FontWeight.Bold)
                if (x.msg.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Txt(x.msg, 15.sp, color = th.fg2, lineHeight = 22.sp) }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(ui.t("取消", "Cancel"), Modifier.weight(1f), height = 46.dp) { ui.dialog = null }
                    GlassButton(x.ok, Modifier.weight(1f), danger = x.danger, primary = !x.danger, height = 46.dp) { ui.dialog = null; x.onOk() }
                }
              }
            }
        }
    }
}

@Composable
fun ToastHost(ui: Ui) {
    val th = LocalTh.current; val ins = WindowInsets.systemBars.asPaddingValues()
    var vis by remember { mutableStateOf(false) }
    LaunchedEffect(ui.toastSeq) { if (ui.toastSeq > 0) { vis = true; delay(1700); vis = false } }
    Box(Modifier.fillMaxSize().padding(bottom = ins.calculateBottomPadding() + 96.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(vis, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
            Box(Modifier.padding(horizontal = 30.dp).glass(Capsule(), strong = true).padding(horizontal = 20.dp, vertical = 12.dp)) {
                Txt(ui.toastMsg ?: "", 14.sp, FontWeight.Medium, th.fg, align = TextAlign.Center)
            }
        }
    }
}
@Suppress("unused") private fun unusedLerp() = lerp(0f, 1f, 0.5f)
