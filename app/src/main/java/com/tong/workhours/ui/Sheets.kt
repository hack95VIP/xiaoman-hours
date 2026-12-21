package com.tong.workhours.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tong.workhours.BgImage
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ---------------- 输入框 ---------------- */
@Composable
fun GlassField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, number: Boolean = false, maxLen: Int = 100, minLines: Int = 1, autoFocus: Boolean = false) {
    val th = LocalTh.current; val fr = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { delay(120); try { fr.requestFocus() } catch (_: Throwable) {} }
    FieldBox(modifier) {
        if (value.isEmpty()) Txt(placeholder, 16.sp, color = th.fg3)
        var tfv by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(value, androidx.compose.ui.text.TextRange(value.length))) }
        if (tfv.text != value) tfv = androidx.compose.ui.text.input.TextFieldValue(value, androidx.compose.ui.text.TextRange(value.length))
        BasicTextField(tfv, { if (it.text.length <= maxLen) { tfv = it; if (it.text != value) onChange(it.text) } }, Modifier.fillMaxWidth().focusRequester(fr), singleLine = minLines == 1, minLines = minLines,
            textStyle = TextStyle(fontSize = 16.sp, color = th.fg), cursorBrush = SolidColor(th.pal.c0),
            keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default)
    }
}

@Composable
fun Label(t: String) { Txt(t, 13.sp, FontWeight.Medium, LocalTh.current.fg2, Modifier.padding(top = 16.dp, bottom = 8.dp)) }

/* ---------------- 密码锁式滚轮（无限循环） ---------------- */
@Composable
fun Drum(count: Int, step: Int, initial: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val th = LocalTh.current; val hf = LocalHapticFeedback.current
    val c = count / step; val rep = 400; val itemH = 44.dp
    val start = (rep / 2) * c + ((initial / step) % c)
    val st = rememberLazyListState(start)
    val fling = rememberSnapFlingBehavior(st)
    val d = LocalDensity.current; val ih = with(d) { itemH.toPx() }
    val center by remember { derivedStateOf { st.firstVisibleItemIndex + if (st.firstVisibleItemScrollOffset > ih / 2) 1 else 0 } }
    LaunchedEffect(center) { onChange((center % c) * step); hf.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    Box(modifier.height(itemH * 5), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(itemH).clip(RoundedCornerShape(14.dp)).background(th.pal.c0.copy(alpha = if (th.dark) 0.16f else 0.14f)))
        LazyColumn(Modifier.fillMaxSize(), state = st, flingBehavior = fling, contentPadding = PaddingValues(vertical = itemH * 2)) {
            items(rep * c) { i ->
                Box(Modifier.fillMaxWidth().height(itemH).graphicsLayer {
                    val info = st.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }
                    if (info != null) {
                        val mid = st.layoutInfo.viewportStartOffset + st.layoutInfo.viewportSize.height / 2f
                        val dd = ((info.offset + info.size / 2f) - (mid - st.layoutInfo.beforeContentPadding + st.layoutInfo.beforeContentPadding)) / ih
                        val dist = (info.offset + ih / 2f - (st.layoutInfo.viewportSize.height / 2f - st.layoutInfo.beforeContentPadding)) / ih
                        rotationX = (-dist * 22f).coerceIn(-80f, 80f); alpha = (1f - abs(dist) * 0.32f).coerceIn(0.12f, 1f)
                        @Suppress("UNUSED_VARIABLE") val unused = dd
                    }
                }, contentAlignment = Alignment.Center) {
                    Txt(pad((i % c) * step), 24.sp, FontWeight.SemiBold, if (i == center) th.fg else th.fg2)
                }
            }
        }
    }
}

@Composable
fun TimeLock(label: String, t: String, modifier: Modifier, onChange: (String) -> Unit) {
    val th = LocalTh.current
    val p = t.split(":"); var h by remember { mutableIntStateOf(p.getOrNull(0)?.toIntOrNull() ?: 8) }; var m by remember { mutableIntStateOf(p.getOrNull(1)?.toIntOrNull() ?: 0) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Txt(label, 13.sp, FontWeight.SemiBold, th.fg2, Modifier.padding(bottom = 6.dp))
        Row(Modifier.fillMaxWidth().roundedGlassBg(th, 18.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Drum(24, 1, h, Modifier.weight(1f)) { h = it; onChange("${pad(h)}:${pad(m)}") }
            Txt(":", 22.sp, FontWeight.Bold, th.fg2)
            Drum(60, 5, m, Modifier.weight(1f)) { m = it; onChange("${pad(h)}:${pad(m)}") }
        }
    }
}

/* ---------------- 记工时 / 班次编辑 ---------------- */
fun picker(s: AppState, ui: Ui, k: String?, preset: JSONObject? = null, isNew: Boolean = false, cb: ((JSONObject?) -> Unit)? = null) {
    val r = preset ?: k?.let { s.rec.optJSONObject(it) } ?: JSONObject().put("s", "08:00").put("e", "17:30").put("meal", s.num(s.D, "meal", 1.0)).put("adj", 0).put("name", "")
    val cancelNew = { if (isNew) { val a = s.presets; a.remove(a.length() - 1); s.bump() } }
    ui.sheet(onDismiss = { cancelNew() }) {
        val th = LocalTh.current
        var name by remember { mutableStateOf(preset?.optString("name") ?: "") }
        var st by remember { mutableStateOf(r.optString("s", "08:00")) }; var en by remember { mutableStateOf(r.optString("e", "17:30")) }
        var meal by remember { mutableDoubleStateOf(s.num(r, "meal")) }; var adj by remember { mutableDoubleStateOf(s.num(r, "adj")) }
        SheetTitle(if (preset != null) (if (isNew) ui.t("添加班次", "Add shift") else ui.t("编辑班次", "Edit shift")) else ui.t("选择上下班时间 · ", "Pick time · ") + dayLabel(ui, k!!))
        if (preset != null) { GlassField(name, { name = it }, ui.t("班次名称", "Shift name"), maxLen = 8); Spacer(Modifier.height(14.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeLock(ui.t("上班", "In"), st, Modifier.weight(1f)) { st = it }
            TimeLock(ui.t("下班", "Out"), en, Modifier.weight(1f)) { en = it }
        }
        Label(ui.t("吃饭扣除", "Meal break"))
        Chips(listOf(0.0, 0.5, 1.0, 1.5).map { f1(it) to f1(it) + "h" }, f1(meal)) { meal = it.toDouble() }
        if (preset == null) { Label(ui.t("加减工时", "Adjust hours")); Stepper(adj, Modifier.width(160.dp), { adj -= 0.5 }, { adj += 0.5 }) }
        val res = s.hours(JSONObject().put("s", st).put("e", en).put("meal", meal).put("adj", adj))
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
            Txt(ui.t("工作时长", "Worked"), 15.sp, color = th.fg2, modifier = Modifier.padding(bottom = 6.dp)); Spacer(Modifier.width(10.dp))
            Txt(f1(res), 40.sp, FontWeight.Bold, brush = th.pal.brush); Spacer(Modifier.width(6.dp))
            Txt(ui.t("小时", "h"), 15.sp, color = th.fg2, modifier = Modifier.padding(bottom = 6.dp))
        }
        Spacer(Modifier.height(16.dp))
        GlassButton(ui.t("保存", "Save"), Modifier.fillMaxWidth(), primary = true) {
            val v = JSONObject().put("s", st).put("e", en).put("meal", meal)
            if (preset != null) { v.put("name", name.trim().ifEmpty { preset.optString("name") }); ui.close(); cb?.invoke(v); return@GlassButton }
            s.rec.put(k!!, JSONObject().put("name", r.optString("name").ifEmpty { "手动" }).put("s", st).put("e", en).put("meal", meal).put("adj", adj)); s.save(); ui.close()
            ui.toast(ui.t("已保存 ${f1(res)} 小时", "Saved ${f1(res)} h"))
        }
        if (preset != null) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(ui.t("取消", "Cancel"), Modifier.weight(1f)) { ui.close(); cancelNew() }
                GlassButton(ui.t("删除班次", "Delete shift"), Modifier.weight(1f), danger = true, icon = Ic.trash) {
                    if (s.presets.length() <= 1) { ui.toast(ui.t("至少保留 1 个班次", "Keep at least 1 shift")); return@GlassButton }
                    if (isNew) { ui.close(); cb?.invoke(null) }
                    else ui.confirm(ui.t("删除班次「${preset.optString("name")}」？", "Delete shift \"${preset.optString("name")}\"?"), "", ui.t("删除", "Delete")) { ui.close(); cb?.invoke(null) }
                }
            }
        }
    }
}

fun editPreset(s: AppState, ui: Ui, i: Int, isNew: Boolean = false, back: (() -> Unit)? = null) {
    val p = s.presets.optJSONObject(i) ?: return
    picker(s, ui, null, p, isNew) { v ->
        if (v == null) { s.presets.remove(i); s.save(); ui.toast(ui.t("已删除 ", "Deleted ") + p.optString("name")) }
        else { v.keys().forEach { p.put(it, v.get(it)) }; s.save(); ui.toast(if (isNew) ui.t("已添加 ", "Added ") + p.optString("name") else ui.t("已保存", "Saved")) }
        back?.invoke()
    }
}
fun addPreset(s: AppState, ui: Ui, back: (() -> Unit)? = null) {
    val n = s.presets.length()
    if (n >= 12) { ui.toast(ui.t("最多 12 个班次", "Up to 12 shifts")); return }
    s.presets.put(JSONObject().put("name", ui.t("班次", "Shift ") + (n + 1)).put("s", "09:00").put("e", "18:00").put("meal", s.num(s.D, "meal", 1.0)).put("adj", 0))
    editPreset(s, ui, n, true, back)
}

fun presetManager(s: AppState, ui: Ui) {
    ui.sheet {
        val th = LocalTh.current; s.rev
        val list = s.presetList()
        SheetTitle(ui.t("一键记工时（${list.size} 个）", "Quick shifts (${list.size})"))
        list.forEachIndexed { i, p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).roundedGlassBg(th, 18.dp).padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Txt(p.optString("name"), 16.sp, FontWeight.SemiBold, maxLines = 1); Txt("${p.optString("s")}-${p.optString("e")} · " + ui.t("扣饭 ", "meal ") + f1(s.num(p, "meal")) + "h", 12.sp, color = th.fg2, maxLines = 1) }
                fun mv(a: Int, b: Int) { val arr = s.presets; val x = arr.get(a); arr.put(a, arr.get(b)); arr.put(b, x); s.save() }
                MiniBtn(Ic.up, i > 0) { mv(i, i - 1) }; MiniBtn(Ic.down, i < list.size - 1) { mv(i, i + 1) }; MiniBtn(Ic.edit, true) { editPreset(s, ui, i, back = { presetManager(s, ui) }) }
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassButton(ui.t("添加班次", "Add shift"), Modifier.fillMaxWidth(), primary = true, icon = Ic.plus) { addPreset(s, ui) { presetManager(s, ui) } }
    }
}
@Composable
fun MiniBtn(ic: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val th = LocalTh.current
    Box(Modifier.size(40.dp).clip(CircleShape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier), contentAlignment = Alignment.Center) { Icon(ic, if (enabled) th.fg2 else th.fg3.copy(alpha = 0.3f), 18.dp) }
}

fun mealSheet(s: AppState, ui: Ui) = ui.sheet {
    val th = LocalTh.current
    SheetTitle(ui.t("吃饭扣除预设", "Default meal break"))
    Chips(listOf(0.0, 0.5, 1.0, 1.5, 2.0).map { f1(it) to f1(it) + "h" }, f1(s.num(s.D, "meal", 1.0))) { s.put("meal", it.toDouble()); ui.close() }
    Spacer(Modifier.height(12.dp)); Txt(ui.t("新建班次和手动记工时默认扣除这么多吃饭时间", "New shifts and manual entries deduct this meal break by default"), 13.sp, color = th.fg2)
}

fun noteSheet(s: AppState, ui: Ui, k: String) = ui.sheet {
    var t by remember { mutableStateOf(s.note(k)) }
    SheetTitle(ui.t("编辑备注 · ", "Edit note · ") + dayLabel(ui, k))
    GlassField(t, { t = it }, ui.t("写点什么…（如：今天跟班长换了班）", "Write something… (e.g. swapped shift today)"), Modifier.heightIn(min = 120.dp), maxLen = 500, minLines = 4, autoFocus = true)
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(ui.t("清空", "Clear"), Modifier.weight(1f)) { s.setNote(k, ""); ui.close(); ui.toast(ui.t("已清空备注", "Note cleared")) }
        GlassButton(ui.t("保存", "Save"), Modifier.weight(1.4f), primary = true) { val v = t.trim(); s.setNote(k, v); ui.close(); ui.toast(if (v.isNotEmpty()) ui.t("备注已保存", "Note saved") else ui.t("已清空备注", "Note cleared")) }
    }
}

fun autoInfo(s: AppState, ui: Ui) = ui.sheet {
    val th = LocalTh.current; val ap = s.presetList().firstOrNull { it.optBoolean("auto") }
    Row(verticalAlignment = Alignment.CenterVertically) { SheetTitle(ui.t("自动记工时", "Auto clock-in")) }
    Txt(ui.t("在首页把某个班次的开关拨到「自动」，每天 23:59:59 会自动按这个班次记当天工时；当天已经手动记过的不会被覆盖。同一时间只能有一个自动班次。",
        "On Home, switch a shift to \"Auto\". Every day at 23:59:59 it logs that shift for the day, unless you already logged hours. Only one shift can be automatic."), 14.sp, color = th.fg2, lineHeight = 22.sp)
    Spacer(Modifier.height(12.dp))
    Txt(ui.t("当前：", "Current: ") + (ap?.optString("name") ?: ui.t("未开启", "Off")), 15.sp, FontWeight.SemiBold, th.acc)
    Spacer(Modifier.height(12.dp))
    Txt(ui.t("① 精确闹钟权限", "① Exact alarm permission"), 15.sp, FontWeight.SemiBold)
    Txt(ui.t("Android 12 及以上需要允许「闹钟和提醒」，否则系统可能推迟执行。", "On Android 12+, allow \"Alarms & reminders\", otherwise the system may delay it."), 14.sp, color = th.fg2, lineHeight = 21.sp)
    Spacer(Modifier.height(10.dp))
    Txt(ui.t("② 电池优化", "② Battery optimization"), 15.sp, FontWeight.SemiBold)
    Txt(ui.t("部分手机（小米、华为、OPPO、vivo 等）会在后台清理 App，请在电池设置里把「${Cfg.NAME}」设为「不限制 / 允许后台运行」。", "Some phones (Xiaomi, Huawei, OPPO, vivo…) kill background apps. Set \"${Cfg.NAME_EN}\" to \"Unrestricted\" in battery settings."), 14.sp, color = th.fg2, lineHeight = 21.sp)
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(ui.t("检查闹钟权限", "Check alarm permission"), Modifier.weight(1f)) { ui.host?.checkExact(); ui.toast(ui.t("已检查", "Checked")) }
        GlassButton(ui.t("电池设置", "Battery settings"), Modifier.weight(1f)) { ui.host?.battery() }
    }
}

fun langSheet(s: AppState, ui: Ui) = ui.sheet {
    SheetTitle(ui.t("语言", "Language"))
    Segmented(listOf("zh" to "简体中文", "en" to "English", "system" to ui.t("跟随系统", "System")), s.str("lang", "system")) { s.put("lang", it); com.tong.workhours.Widgets.refreshAll(s.ctx); ui.close() }
}

fun aboutSheet(s: AppState, ui: Ui) = ui.sheet {
    val th = LocalTh.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val ic = remember { androidx.core.content.ContextCompat.getDrawable(s.ctx, com.tong.workhours.R.mipmap.ic_launcher)?.let { d -> val b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); d.setBounds(0, 0, 192, 192); d.draw(c); b } }
        if (ic != null) Image(ic.asImageBitmap(), null, Modifier.size(84.dp))
        Spacer(Modifier.height(12.dp)); Txt(ui.t(Cfg.NAME, Cfg.NAME_EN), 22.sp, FontWeight.Bold)
        Spacer(Modifier.height(4.dp)); Txt(ui.t("小满系列 · 与「小满记账」同一家族", "Xiaoman family"), 13.sp, color = th.fg2)
        Txt(ui.t("版本 ", "Version ") + com.tong.workhours.BuildConfig.VERSION_NAME, 13.sp, color = th.fg2, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        Txt(ui.t("液态玻璃风格的本地记工时工具。数据只保存在本机，可在「备份」中导出。", "A liquid-glass work-hours tracker. Data stays on this device; export it from Backup."), 14.sp, color = th.fg2, align = TextAlign.Center, lineHeight = 22.sp)
        Spacer(Modifier.height(18.dp))
        GlassButton(ui.t("知道了", "Got it"), Modifier.fillMaxWidth(), primary = true) { ui.close() }
    }
}

/* ---------------- 昵称 / 头像 ---------------- */
fun nickSheet(s: AppState, ui: Ui) = ui.sheet {
    var t by remember { mutableStateOf(s.str("nick")) }
    SheetTitle(ui.t("修改昵称", "Edit nickname"))
    GlassField(t, { t = it }, ui.t("打工人", "Worker"), maxLen = 12, autoFocus = true)
    Spacer(Modifier.height(16.dp))
    GlassButton(ui.t("保存", "Save"), Modifier.fillMaxWidth(), primary = true) { s.put("nick", t.trim()); ui.close() }
}
fun avatarMenu(s: AppState, ui: Ui) = ui.sheet {
    val th = LocalTh.current
    SheetTitle(ui.t("头像", "Avatar"))
    Row(Modifier.fillMaxWidth().roundedGlassBg(th, 18.dp).clickable { ui.close(); ui.host?.pickAvatar() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.image, th.acc, 20.dp); Spacer(Modifier.width(12.dp)); Txt(ui.t("从相册选择", "Choose from gallery"), 15.sp, FontWeight.Medium) }
    if (s.avatar != null) { Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().roundedGlassBg(th, 18.dp).clickable { BgImage.avatarFile(s.ctx).delete(); s.loadAvatar(); ui.close(); ui.toast(ui.t("已恢复默认头像", "Default avatar restored")) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.user, th.fg2, 20.dp); Spacer(Modifier.width(12.dp)); Txt(ui.t("恢复默认（显示昵称首字）", "Reset (show initial)"), 15.sp, FontWeight.Medium) } }
}
fun cropSheet(s: AppState, ui: Ui, src: Bitmap) = ui.sheet {
    val th = LocalTh.current; val d = LocalDensity.current
    val V = with(d) { 260.dp.toPx() }
    val base = V / min(src.width, src.height)
    var sc by remember { mutableFloatStateOf(1f) }
    var x by remember { mutableFloatStateOf((V - src.width * base) / 2) }; var y by remember { mutableFloatStateOf((V - src.height * base) / 2) }
    fun clamp() { val w = src.width * base * sc; val h = src.height * base * sc; x = min(0f, max(V - w, x)); y = min(0f, max(V - h, y)) }
    SheetTitle(ui.t("裁剪头像", "Crop avatar"))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Box(Modifier.size(260.dp).clip(RoundedCornerShape(24.dp)).background(Color.Black)
        .pointerInput(Unit) { detectDragGestures { ch, dr -> ch.consume(); x += dr.x; y += dr.y; clamp() } }) {
        val ib = remember(src) { src.asImageBitmap() }
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawImage(ib, dstOffset = androidx.compose.ui.unit.IntOffset(x.roundToInt(), y.roundToInt()),
                dstSize = androidx.compose.ui.unit.IntSize((src.width * base * sc).roundToInt(), (src.height * base * sc).roundToInt()))
        }
        Box(Modifier.fillMaxSize().border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape))
    } }
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Txt(ui.t("缩放", "Zoom"), 13.sp, color = th.fg2); Spacer(Modifier.width(10.dp))
        SafeSlider(sc * 100, 100f..300f, Modifier.weight(1f), onChange = { v -> val o = sc; sc = v / 100f; val c = V / 2; x = c - (c - x) * sc / o; y = c - (c - y) * sc / o; clamp() })
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(ui.t("取消", "Cancel"), Modifier.weight(1f)) { ui.close() }
        GlassButton(ui.t("使用", "Use"), Modifier.weight(1.4f), primary = true) {
            try {
                val out = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(out)
                val path = android.graphics.Path().apply { addCircle(256f, 256f, 256f, android.graphics.Path.Direction.CW) }; cv.clipPath(path)
                val k = 512f / V; val dst = android.graphics.RectF(x * k, y * k, x * k + src.width * base * sc * k, y * k + src.height * base * sc * k)
                cv.drawBitmap(src, null, dst, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG))
                BgImage.avatarFile(s.ctx).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
                s.loadAvatar(); s.bump(); ui.close(); ui.toast(ui.t("头像已更新", "Avatar updated"))
            } catch (e: Throwable) { ui.toast(ui.t("保存失败", "Save failed")) }
        }
    }
}

/* ---------------- 工资计算器 ---------------- */
fun salarySheet(s: AppState, ui: Ui) = ui.sheet {
    val S = s.sal()
    fun v(k: String) = s.num(S, k).let { if (it == 0.0 && k == "wage") "" else f1(it) }
    var wage by remember { mutableStateOf(v("wage")) }; var base by remember { mutableStateOf(v("base")) }; var pay by remember { mutableStateOf(f1(s.num(S, "payday", 10.0))) }
    var ot by remember { mutableStateOf(v("ot")) }; var we by remember { mutableStateOf(v("we")) }; var ho by remember { mutableStateOf(v("ho")) }
    SheetTitle(ui.t("工资计算器", "Salary calculator"))
    Label(ui.t("时薪（元/小时）", "Hourly wage (¥/h)")); GlassField(wage, { wage = it }, "0", number = true, maxLen = 8)
    Label(ui.t("每天正常工时（小时）", "Regular hours per day")); GlassField(base, { base = it }, "8", number = true, maxLen = 5)
    Label(ui.t("每月发薪日（1-28 号）", "Payday (day 1–28)")); GlassField(pay, { pay = it }, "10", number = true, maxLen = 2)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) { Label(ui.t("平日加班倍率", "Weekday OT ×")); GlassField(ot, { ot = it }, "1.5", number = true, maxLen = 4) }
        Column(Modifier.weight(1f)) { Label(ui.t("周末倍率", "Weekend ×")); GlassField(we, { we = it }, "2", number = true, maxLen = 4) }
        Column(Modifier.weight(1f)) { Label(ui.t("节假日倍率", "Holiday ×")); GlassField(ho, { ho = it }, "3", number = true, maxLen = 4) }
    }
    Txt(ui.t("已内置 2026、2027 年法定节假日", "Public holidays for 2026–2027 are built in"), 12.sp, color = LocalTh.current.fg3, modifier = Modifier.padding(top = 12.dp))
    Spacer(Modifier.height(14.dp))
    GlassButton(ui.t("保存", "Save"), Modifier.fillMaxWidth(), primary = true) {
        fun g(t: String) = t.trim().toDoubleOrNull() ?: 0.0
        s.put("sal", JSONObject().put("wage", g(wage)).put("base", g(base).takeIf { it > 0 } ?: 8.0).put("ot", g(ot).takeIf { it > 0 } ?: 1.5)
            .put("we", g(we).takeIf { it > 0 } ?: 2.0).put("ho", g(ho).takeIf { it > 0 } ?: 3.0).put("payday", (g(pay).roundToInt().takeIf { it > 0 } ?: 10).coerceIn(1, 28)))
        ui.close(); ui.toast(ui.t("已保存", "Saved"))
    }
}

/* ---------------- 导出 CSV ---------------- */
fun exportCsv(s: AppState, ui: Ui) {
    val N = s.notes; val q = { v: String -> "\"" + v.replace("\"", "\"\"") + "\"" }
    val rows = mutableListOf(listOf("日期" to "Date", "星期" to "Weekday", "班次" to "Shift", "上班" to "In", "下班" to "Out", "吃饭扣除(h)" to "Meal (h)", "加减(h)" to "Adjust (h)", "工时(h)" to "Hours (h)", "备注" to "Note").joinToString(",") { ui.t(it.first, it.second) })
    val keys = (s.rec.keys().asSequence().toList() + N.keys().asSequence().toList()).toSortedSet()
    keys.forEach { k ->
        val r = s.rec.optJSONObject(k); val c = parse(k)
        val wd = if (s.en) java.text.SimpleDateFormat("EEE", java.util.Locale.US).format(c.time) else "周" + WD[weekdayIdx(c)]
        rows += if (r != null) listOf(k, wd, q(r.optString("name").ifEmpty { "手动" }), r.optString("s"), r.optString("e"), f1(s.num(r, "meal")), f1(s.num(r, "adj")), f1(s.hours(r)), q(N.optString(k, ""))).joinToString(",")
        else listOf(k, wd, "", "", "", "", "", "", q(N.optString(k, ""))).joinToString(",")
    }
    ui.host?.exportFile(Cfg.FILE + "-" + todayKey() + ".csv", "text/csv", rows.joinToString("\n"))
}

/* ---------------- 海报 ---------------- */
fun posterSheet(s: AppState, ui: Ui) = ui.sheet {
    val th = LocalTh.current
    var bm by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(Unit) { bm = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { Poster.draw(s) } }
    SheetTitle(ui.t("本月分享海报", "Monthly poster"))
    Box(Modifier.fillMaxWidth().aspectRatio(1080f / 1920f).clip(RoundedCornerShape(20.dp)).background(if (th.dark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f)), contentAlignment = Alignment.Center) {
        val b = bm
        if (b == null) Txt(ui.t("生成中…", "Generating…"), 14.sp, color = th.fg2) else Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(ui.t("保存到相册", "Save to gallery"), Modifier.weight(1f), icon = Ic.download) { bm?.let { ui.host?.savePoster(it) } }
        GlassButton(ui.t("分享", "Share"), Modifier.weight(1.2f), primary = true, icon = Ic.share) { bm?.let { ui.host?.sharePoster(it) } }
    }
}
