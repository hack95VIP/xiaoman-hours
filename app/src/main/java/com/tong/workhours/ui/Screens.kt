package com.tong.workhours.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun dayLabel(ui: Ui, k: String): String {
    val c = parse(k)
    return if (ui.s.en) SimpleDateFormat("EEE, MMM d", Locale.US).format(c.time)
    else "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日 周${WD[weekdayIdx(c)]}"
}
fun monthLabel(ui: Ui, y: Int, m: Int): String =
    if (ui.s.en) SimpleDateFormat("MMMM yyyy", Locale.US).format(Calendar.getInstance().apply { clear(); set(y, m, 1) }.time) else "${y}年${m + 1}月"

/** ‹ 标签 › 导航 */
@Composable
fun DateNav(label: String, onPrev: () -> Unit, onNext: () -> Unit, onLabel: (() -> Unit)? = null, big: Boolean = false) {
    val th = LocalTh.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onPrev), contentAlignment = Alignment.Center) { Icon(Ic.left, th.fg2, 16.dp) }
        Txt(label, if (big) 17.sp else 13.sp, if (big) FontWeight.Bold else FontWeight.Medium, if (onLabel != null && !big) th.acc else th.fg,
            Modifier.clip(Capsule()).then(if (onLabel != null) Modifier.clickable(onClick = onLabel) else Modifier).padding(horizontal = 6.dp, vertical = 4.dp), maxLines = 1)
        Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onNext), contentAlignment = Alignment.Center) { Icon(Ic.right, th.fg2, 16.dp) }
    }
}

/* ---------------- 当天卡片 ---------------- */
@Composable
fun DayCard(s: AppState, ui: Ui, k: String, title: String, nav: (@Composable () -> Unit)? = null) {
    val th = LocalTh.current; s.rev
    val r = s.rec.optJSONObject(k)
    val ap = s.presetList().firstOrNull { it.optBoolean("auto") }
    Card {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(title, 16.sp, FontWeight.SemiBold, maxLines = 1)
            if (ap != null && k == todayKey()) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.clip(Capsule()).background(th.pal.c0.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Txt(ui.t("自动 · ", "Auto · ") + ap.optString("name"), 11.sp, FontWeight.SemiBold, th.acc, maxLines = 1)
                }
            }
            Spacer(Modifier.weight(1f)); nav?.invoke()
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                if (r == null) {
                    Txt(ui.t("这天还没记工时", "No hours logged this day"), 15.sp, color = th.fg2, modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Txt(f1(s.hours(r)), 52.sp, FontWeight.Bold, brush = th.pal.brush, lineHeight = 52.sp)
                        Txt(ui.t("小时", "h"), 15.sp, FontWeight.Medium, th.fg2, Modifier.padding(start = 6.dp, bottom = 8.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Kv(r.optString("name").ifEmpty { ui.t("手动", "Manual") }.let { if (it == "手动" && s.en) "Manual" else it }, "${r.optString("s")}-${r.optString("e")}")
                    Kv(ui.t("扣除吃饭", "Meal break"), f1(s.num(r, "meal")) + "h")
                    val a = s.num(r, "adj"); Kv(ui.t("加班", "Overtime"), sg(a), if (a > 0) th.pos else th.fg2)
                }
            }
            Spacer(Modifier.width(12.dp))
            NoteBox(s, ui, k, Modifier.weight(1f))
        }
    }
}

@Composable
fun Kv(k: String, v: String, vc: Color = LocalTh.current.fg) {
    val th = LocalTh.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(k, 14.sp, color = th.fg2, modifier = Modifier.weight(1f), maxLines = 1); Txt(v, 14.sp, FontWeight.SemiBold, vc, maxLines = 1)
    }
}

@Composable
fun NoteBox(s: AppState, ui: Ui, k: String, modifier: Modifier) {
    val th = LocalTh.current; val t = s.note(k)
    Column(modifier.heightIn(min = 112.dp).roundedGlassBg(th, 18.dp).clickable { noteSheet(s, ui, k) }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Ic.edit, th.acc, 15.dp); Spacer(Modifier.width(6.dp)); Txt(ui.t("备注", "Note"), 13.sp, FontWeight.SemiBold, th.fg2) }
        Spacer(Modifier.height(8.dp))
        if (t.isNotEmpty()) Txt(t, 14.sp, color = th.fg, lineHeight = 20.sp, maxLines = 5)
        else Txt(ui.t("点击添加备注", "Tap to add a note"), 13.sp, color = th.fg3)
    }
}

/* ---------------- 首页 ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(s: AppState, ui: Ui) {
    val th = LocalTh.current; s.rev; val hf = LocalHapticFeedback.current
    val sel = ui.sel; val today = sel == todayKey()
    DayCard(s, ui, sel, if (today) ui.t("今日", "Today") else dayLabel(ui, sel)) {
        DateNav(if (today) dayLabel(ui, sel) else ui.t("回到今天", "Today"), { ui.sel = shiftDay(sel, -1) }, { ui.sel = shiftDay(sel, 1) }, { ui.sel = todayKey() })
    }
    // 放在卡片之间：避免静止时和底部导航胶囊正好叠在一起形成“重影”
    GlassButton(ui.t("手动选择上下班时间", "Pick clock-in / out time"), Modifier.fillMaxWidth(), icon = Ic.clock) { picker(s, ui, sel) }
    Card {
        SectionTitle(ui.t("一键记工时", "Quick clock-in"))
        val cur = s.rec.optJSONObject(sel)
        s.presetList().forEachIndexed { i, p ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(th.cardLine))
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).combinedClickable(onLongClick = { hf.performHapticFeedback(HapticFeedbackType.LongPress); editPreset(s, ui, i) }) { editPreset(s, ui, i) }.padding(vertical = 2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Txt(p.optString("name"), 16.sp, FontWeight.SemiBold, maxLines = 1); Spacer(Modifier.width(4.dp)); Icon(Ic.edit, th.fg3, 13.dp) }
                    Spacer(Modifier.height(2.dp)); Txt("${p.optString("s")}-${p.optString("e")}", 12.sp, color = th.fg2, maxLines = 1)
                }
                ModeSwitch(p.optBoolean("auto"), s.en) {
                    val on = !p.optBoolean("auto")
                    s.presetList().forEachIndexed { j, q -> q.put("auto", on && j == i) }; s.save()
                    ui.toast(if (on) ui.t("已开启自动：每天 23:59:59 自动记「${p.optString("name")}」", "Auto on: logs \"${p.optString("name")}\" daily at 23:59:59") else ui.t("已切换为手动", "Switched to manual"))
                    if (on) ui.host?.checkExact()
                }
                Spacer(Modifier.width(8.dp))
                Stepper(s.num(p, "adj"), onMinus = { p.put("adj", s.num(p, "adj") - 0.5); s.save() }, onPlus = { p.put("adj", s.num(p, "adj") + 0.5); s.save() })
                Spacer(Modifier.width(8.dp))
                val done = cur != null && cur.optString("name") == p.optString("name")
                val src = remember { MutableInteractionSource() }; val sc = pressScale(src, 0.85f)
                Box(Modifier.size(40.dp).graphicsLayer { scaleX = sc.value; scaleY = sc.value }.clip(CircleShape)
                    .background(if (done) th.pal.brush else Brush.linearGradient(listOf(if (th.dark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f), if (th.dark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f))))
                    .border(1.dp, if (done) Color.Transparent else th.pal.c0.copy(alpha = 0.55f), CircleShape)
                    .clickable(src, null) {
                        hf.performHapticFeedback(HapticFeedbackType.LongPress)
                        s.record(sel, p); ui.toast(ui.t("已记 ${p.optString("name")} ${f1(s.hours(p))} 小时", "Logged ${p.optString("name")} ${f1(s.hours(p))} h"))
                    }, contentAlignment = Alignment.Center) { Icon(Ic.ok, if (done) Color(0xFF0B1410) else th.acc, 20.dp) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(th.cardLine))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { addPreset(s, ui) }.padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.plus, th.acc, 16.dp); Spacer(Modifier.width(6.dp)); Txt(ui.t("添加班次", "Add shift"), 15.sp, FontWeight.SemiBold, th.acc)
        }
    }
}

/* ---------------- 日历 ---------------- */
@Composable
fun CalendarScreen(s: AppState, ui: Ui) {
    val th = LocalTh.current; s.rev
    val y = ui.calY; val mo = ui.calM
    fun nav(n: Int) { val c = Calendar.getInstance().apply { clear(); set(y, mo, 1); add(Calendar.MONTH, n) }; ui.calY = c.get(Calendar.YEAR); ui.calM = c.get(Calendar.MONTH) }
    val first = Calendar.getInstance().apply { clear(); set(y, mo, 1) }
    val off = (weekdayIdx(first) + 6) % 7; val n = first.getActualMaximum(Calendar.DAY_OF_MONTH); val tk = todayKey()
    var tot = 0.0; var ot = 0.0
    Card {
        Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) { DateNav(monthLabel(ui, y, mo), { nav(-1) }, { nav(1) }, big = true) }
        val wk = if (s.en) listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su") else "一二三四五六日".map { it.toString() }
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) { wk.forEach { Txt(it, 12.sp, FontWeight.Medium, th.fg3, Modifier.weight(1f), TextAlign.Center) } }
        val cells = (0 until off).map { null } + (1..n).toList()
        cells.chunked(7).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val dd = row.getOrNull(i)
                    if (dd == null) { Spacer(Modifier.weight(1f).height(56.dp)); continue }
                    val k = "$y-${pad(mo + 1)}-${pad(dd)}"; val r = s.rec.optJSONObject(k)
                    if (r != null) { tot += s.hours(r); val a = s.num(r, "adj"); if (a > 0) ot += a }
                    val isSel = k == ui.sel; val isT = k == tk
                    Column(Modifier.weight(1f).height(56.dp).padding(2.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (isSel) th.pal.c0.copy(alpha = if (th.dark) 0.26f else 0.2f) else if (r != null) (if (th.dark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.035f)) else Color.Transparent)
                        .border(if (isT) 1.5.dp else 0.dp, if (isT) th.pal.c0 else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { ui.sel = k }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Txt(dd.toString(), 15.sp, if (isSel || isT) FontWeight.Bold else FontWeight.Medium, if (isT) th.acc else th.fg)
                        Spacer(Modifier.height(2.dp))
                        Txt(if (r != null) f1(s.hours(r)) else " ", 11.sp, FontWeight.SemiBold, th.fg2)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(5.dp).padding(top = 1.dp)) {
                            if (r != null && s.num(r, "adj") > 0) Box(Modifier.size(4.dp).clip(CircleShape).background(th.pal.c2))
                            if (s.note(k).isNotEmpty()) Box(Modifier.size(4.dp).clip(CircleShape).background(th.pal.c0))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Txt(ui.t("本月 ${f1(tot)} 小时 · 加班 ${f1(ot)} 小时", "Month ${f1(tot)} h · OT ${f1(ot)} h"), 14.sp, FontWeight.Medium, th.fg2, Modifier.fillMaxWidth(), TextAlign.Center)
    }
    DayCard(s, ui, ui.sel, dayLabel(ui, ui.sel))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(ui.t("编辑", "Edit"), Modifier.weight(1f)) { picker(s, ui, ui.sel) }
        GlassButton(ui.t("删除", "Delete"), Modifier.weight(1f), danger = true) {
            if (s.rec.has(ui.sel)) ui.confirm(ui.t("删除 ${dayLabel(ui, ui.sel)} 的记录？", "Delete the record for ${dayLabel(ui, ui.sel)}?"), "", ui.t("删除", "Delete")) { s.rec.remove(ui.sel); s.save() }
        }
        GlassButton(ui.t("记工时", "Log"), Modifier.weight(1.4f), primary = true) { picker(s, ui, ui.sel) }
    }
}

/* ---------------- 统计 ---------------- */
@Composable
fun StatsScreen(s: AppState, ui: Ui) {
    val th = LocalTh.current; s.rev
    val t0 = Calendar.getInstance()
    val week = ui.statMode == "week"
    val now = if (week) (t0.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -7 * ui.statOff) } else Calendar.getInstance().apply { clear(); set(t0.get(Calendar.YEAR), t0.get(Calendar.MONTH), 1); add(Calendar.MONTH, -ui.statOff) }
    val days = if (week) (6 downTo 0).map { (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -it) } }
        else (1..now.getActualMaximum(Calendar.DAY_OF_MONTH)).map { Calendar.getInstance().apply { clear(); set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), it) } }
    val md = { c: Calendar -> "${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.DAY_OF_MONTH)}" }
    val pl = if (week) (if (ui.statOff > 0) md(days.first()) + " – " + md(days.last()) else ui.t("近 7 天", "Last 7 days")) else monthLabel(ui, now.get(Calendar.YEAR), now.get(Calendar.MONTH))
    val vals = days.map { c -> s.rec.optJSONObject(key(c))?.let { s.hours(it) } ?: 0.0 }
    val ots = days.map { c -> s.rec.optJSONObject(key(c))?.let { r -> s.num(r, "adj").takeIf { it > 0 } } ?: 0.0 }
    val tot = vals.sum(); val cnt = vals.count { it != 0.0 }; val mx = maxOf(12.0, vals.maxOrNull() ?: 0.0)
    Segmented(listOf("week" to ui.t("本周", "Week"), "month" to ui.t("本月", "Month")), ui.statMode) {
        ui.statMode = it; ui.statOff = 0
    }
    Card {
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) { DateNav(pl, { ui.statOff += 1 }, { ui.statOff = maxOf(0, ui.statOff - 1) }, big = true) }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            StatCell(f1(tot), ui.t("总工时", "Total hours"), Modifier.weight(1f), true)
            StatCell(f1(ots.sum()), ui.t("加班", "Overtime"), Modifier.weight(1f))
            StatCell(cnt.toString(), ui.t("出勤天数", "Days worked"), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(170.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(if (week) 10.dp else 2.dp)) {
            days.forEachIndexed { i, c ->
                val target = (vals[i] / mx).toFloat().coerceIn(0f, 1f)
                val hgt by animateFloatAsState(target, spring(0.8f, 200f), label = "bar")
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (week && vals[i] != 0.0) Txt(f1(vals[i]), 11.sp, FontWeight.SemiBold, th.fg2, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().weight(1f, fill = true), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.fillMaxWidth().fillMaxHeight(hgt.coerceAtLeast(0.015f)).clip(RoundedCornerShape(if (week) 10.dp else 3.dp))
                            .background(if (vals[i] > 0) Brush.verticalGradient(listOf(th.pal.c2, th.pal.c0)) else Brush.verticalGradient(listOf(th.fg3.copy(alpha = 0.3f), th.fg3.copy(alpha = 0.3f)))))
                    }
                    Spacer(Modifier.height(6.dp))
                    if (week) Txt(if (s.en) "SMTWTFS"[weekdayIdx(c)].toString() else "周" + WD[weekdayIdx(c)], 11.sp, color = th.fg3, maxLines = 1)
                    else androidx.compose.foundation.text.BasicText(if (c.get(Calendar.DAY_OF_MONTH) % 5 == 1) c.get(Calendar.DAY_OF_MONTH).toString() else " ",
                        Modifier.wrapContentWidth(unbounded = true), style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = th.fg3), softWrap = false, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Visible)
                }
            }
        }
    }
    Card { Kv(ui.t("日均", "Daily avg"), (if (cnt > 0) f1(tot / cnt) else "0") + ui.t(" 小时", " h")) }
    SalaryCard(s, ui)
    GlassButton(ui.t("生成本月分享海报", "Create monthly poster"), Modifier.fillMaxWidth(), icon = Ic.poster) { posterSheet(s, ui) }
}

@Composable
fun StatCell(v: String, label: String, modifier: Modifier, hi: Boolean = false) {
    val th = LocalTh.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (hi) Txt(v, 28.sp, FontWeight.Bold, brush = th.pal.brush) else Txt(v, 28.sp, FontWeight.Bold)
        Spacer(Modifier.height(4.dp)); Txt(label, 12.sp, color = th.fg2, maxLines = 1)
    }
}

@Composable
fun SalaryCard(s: AppState, ui: Ui) {
    val th = LocalTh.current; val n = Calendar.getInstance(); val S = s.sal()
    Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { salarySheet(s, ui) }) {
        Card {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                Icon(Ic.wage, th.gold, 18.dp); Spacer(Modifier.width(8.dp)); Txt(ui.t("本月预计工资", "Estimated pay this month"), 16.sp, FontWeight.SemiBold)
            }
            when {
                s.num(S, "wage") <= 0 -> Txt(ui.t("点这里设置时薪，自动估算本月工资", "Tap to set your hourly wage"), 14.sp, color = th.fg2)
                else -> {
                    Txt(yuan(s.monthPay(n.get(Calendar.YEAR), n.get(Calendar.MONTH))), 38.sp, FontWeight.Bold, th.gold)
                    Spacer(Modifier.height(8.dp))
                    Txt(ui.t("时薪 ¥${f1(s.num(S, "wage"))}　平日加班 ${f1(s.num(S, "ot"))}×　周末 ${f1(s.num(S, "we"))}×　节假日 ${f1(s.num(S, "ho"))}×",
                        "Wage ¥${f1(s.num(S, "wage"))}  Weekday OT ${f1(s.num(S, "ot"))}×  Weekend ${f1(s.num(S, "we"))}×  Holiday ${f1(s.num(S, "ho"))}×"), 13.sp, color = th.fg2, lineHeight = 19.sp)
                    Spacer(Modifier.height(4.dp))
                    Txt(ui.t("每天前 ${f1(s.num(S, "base"))} 小时按时薪，超出按加班倍率；仅为估算", "First ${f1(s.num(S, "base"))} h/day at base wage, extra at OT rate; estimate only"), 12.sp, color = th.fg3)
                }
            }
        }
    }
}
@Suppress("unused") private fun keep(o: JSONObject) = o
