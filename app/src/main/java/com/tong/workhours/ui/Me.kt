package com.tong.workhours.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tong.workhours.WidgetDraw
import java.util.Calendar

@Composable
fun Avatar(s: AppState, size: androidx.compose.ui.unit.Dp) {
    val th = LocalTh.current; val a = s.avatar
    Box(Modifier.size(size).clip(CircleShape).background(th.pal.brush).padding(2.dp).clip(CircleShape).background(if (th.dark) Color(0xFF13201C) else Color.White), contentAlignment = Alignment.Center) {
        if (a != null) Image(a.asImageBitmap(), null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
        else Txt(initial(s), (size.value * 0.42f).sp, FontWeight.Bold, brush = th.pal.brush)
    }
}
fun initial(s: AppState) = (s.str("nick").ifBlank { s.t("打工人", "Worker") }).trim().take(1)

@Composable
fun MeScreen(s: AppState, ui: Ui) {
    val th = LocalTh.current; s.rev
    val n = Calendar.getInstance(); val M = s.monthStats(n.get(Calendar.YEAR), n.get(Calendar.MONTH))
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).clickable { avatarMenu(s, ui) }) { Avatar(s, 64.dp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { nickSheet(s, ui) }.padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt(s.str("nick").ifBlank { ui.t("点击设置昵称", "Tap to set nickname") }, 20.sp, FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.width(6.dp)); Icon(Ic.edit, th.fg3, 14.dp)
                }
                Spacer(Modifier.height(4.dp)); Txt(ui.t("本地记录 · 数据仅保存在本机", "Local only · data stays on this device"), 12.sp, color = th.fg2, maxLines = 1)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            StatCell(s.rec.length().toString(), ui.t("记工天数", "Days"), Modifier.weight(1f))
            StatCell(f1(M.tot), ui.t("本月工时", "Hours (mo)"), Modifier.weight(1f), true)
            StatCell(f1(M.ot), ui.t("本月加班", "OT (mo)"), Modifier.weight(1f))
        }
    }
    // 功能宫格
    data class G(val k: String, val zh: String, val en: String, val ic: ImageVector)
    val gs = listOf(G("pre", "班次管理", "Shifts", Ic.bolt), G("meal", "扣餐设置", "Meal break", Ic.meal), G("sal", "工资设置", "Salary", Ic.wage),
        G("imp", "导入", "Import", Ic.imp), G("exp", "导出", "Export", Ic.exp), G("bak", "备份", "Backup", Ic.cloud), G("poster", "分享海报", "Poster", Ic.poster))
    Card(pad = 10.dp) {
        gs.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { g ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { meAct(s, ui, g.k) }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(th.pal.c0.copy(alpha = if (th.dark) 0.14f else 0.12f)), contentAlignment = Alignment.Center) { Icon(g.ic, th.acc, 22.dp) }
                        Spacer(Modifier.height(7.dp)); Txt(ui.t(g.zh, g.en), 12.sp, FontWeight.Medium, th.fg, maxLines = 1)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    // 列表
    val lang = s.str("lang", "system")
    val li = listOf(
        listOf("auto", ui.t("自动记工时", "Auto clock-in"), if (s.presetList().any { it.optBoolean("auto") }) ui.t("已开启", "On") else ui.t("未开启", "Off")),
        listOf("wg", ui.t("桌面组件", "Widget"), ui.t("9 款", "9 styles")),
        listOf("th", ui.t("主题外观", "Appearance"), ""),
        listOf("lang", ui.t("语言", "Language"), when (lang) { "en" -> "English"; "zh" -> "简体中文"; else -> ui.t("跟随系统", "System") }),
        listOf("about", ui.t("关于", "About"), "v" + com.tong.workhours.BuildConfig.VERSION_NAME))
    val ics = mapOf("auto" to Ic.auto, "wg" to Ic.widget, "th" to Ic.palette, "lang" to Ic.globe, "about" to Ic.info)
    Card(pad = 6.dp) {
        li.forEachIndexed { i, (k, name, v) ->
            if (i > 0) Box(Modifier.padding(start = 52.dp).fillMaxWidth().height(1.dp).background(th.cardLine))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { meAct(s, ui, k) }.padding(horizontal = 12.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(ics[k]!!, th.acc, 20.dp); Spacer(Modifier.width(14.dp))
                Txt(name, 15.sp, FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                Txt(v, 13.sp, color = th.fg2, maxLines = 1); Spacer(Modifier.width(6.dp)); Icon(Ic.right, th.fg3, 14.dp)
            }
        }
    }
}

fun meAct(s: AppState, ui: Ui, k: String) {
    when (k) {
        "pre" -> presetManager(s, ui)
        "meal" -> mealSheet(s, ui)
        "sal" -> salarySheet(s, ui)
        "imp" -> ui.host?.restore()
        "exp" -> exportCsv(s, ui)
        "bak" -> ui.host?.exportFile(Cfg.FILE + "-backup-" + todayKey() + ".json", "application/json", s.D.toString(1))
        "poster" -> posterSheet(s, ui)
        "auto" -> autoInfo(s, ui)
        "wg" -> ui.tab = "widgets"
        "th" -> ui.tab = "theme"
        "lang" -> langSheet(s, ui)
        "about" -> aboutSheet(s, ui)
    }
}

/* ---------------- 主题外观 ---------------- */
@Composable
fun ThemeScreen(s: AppState, ui: Ui) {
    val th = LocalTh.current; s.rev
    Card { SectionTitle(ui.t("外观模式", "Mode"))
        Segmented(listOf("light" to ui.t("浅色", "Light"), "dark" to ui.t("暗黑", "Dark"), "system" to ui.t("跟随系统", "System")), s.str("theme", "dark")) { s.put("theme", it) } }
    Card { SectionTitle(ui.t("主题色", "Accent"))
        val cur = s.str("accent", "cp")
        Row(Modifier.fillMaxWidth()) {
            PALS.forEach { p ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable {
                    s.put("accent", p.key) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box { Box(Modifier.size(48.dp).clip(CircleShape).background(p.brush).border(if (cur == p.key) 3.dp else 0.dp, if (cur == p.key) th.fg else Color.Transparent, CircleShape)) }
                    Spacer(Modifier.height(6.dp)); Txt(ui.t(p.zh, p.en), 12.sp, FontWeight.Medium, if (cur == p.key) th.fg else th.fg2, maxLines = 1)
                }
            }
        }
    }
    Card { SectionTitle(ui.t("模块透明度", "Module transparency"), trailing = { Txt("${s.int("transp", 60)}%", 14.sp, FontWeight.SemiBold, th.fg2) })
        Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(18.dp)).background(th.pal.brush).padding(10.dp)) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(th.card), contentAlignment = Alignment.Center) { Txt(ui.t("预览", "Preview"), 13.sp, FontWeight.Medium) }
        }
        Spacer(Modifier.height(8.dp))
        var v by remember { mutableFloatStateOf(s.int("transp", 60).toFloat()) }
        SafeSlider(v, 0f..100f, onChange = { v = it; s.D.put("transp", it.toInt()); s.bump() }, onDone = { s.save() })
    }
    Card { SectionTitle(ui.t("背景图片", "Background image"))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { ui.host?.pickBg() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.image, th.acc, 20.dp); Spacer(Modifier.width(10.dp)); Txt(ui.t("从相册选择", "Choose from gallery"), 15.sp, FontWeight.Medium, modifier = Modifier.weight(1f))
            Txt(if (s.bgBitmap != null) ui.t("已自定义", "Custom") else ui.t("默认", "Default"), 13.sp, color = th.fg2)
        }
        if (s.D.has("bg") && !s.D.isNull("bg")) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
            s.D.remove("bg"); ui.host?.let { }; com.tong.workhours.BgImage.file(ui.ctx).delete(); s.save(); s.loadBg(); ui.toast(ui.t("已恢复默认背景", "Default background restored")) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.close, th.fg2, 20.dp); Spacer(Modifier.width(10.dp)); Txt(ui.t("恢复默认背景", "Restore default"), 15.sp, FontWeight.Medium)
        }
        Spacer(Modifier.height(6.dp))
        var dim by remember { mutableFloatStateOf(s.int("bgDim", 25).toFloat()) }
        Row { Txt(ui.t("背景变暗", "Dim"), 13.sp, color = th.fg2, modifier = Modifier.weight(1f)); Txt("${dim.toInt()}%", 13.sp, FontWeight.SemiBold, th.fg2) }
        SafeSlider(dim, 0f..80f, onChange = { dim = it; s.D.put("bgDim", it.toInt()); s.bump() }, onDone = { s.save() })
        var bl by remember { mutableFloatStateOf(s.int("bgBlur", 0).toFloat()) }
        Row { Txt(ui.t("背景模糊", "Blur"), 13.sp, color = th.fg2, modifier = Modifier.weight(1f)); Txt("${bl.toInt()}px", 13.sp, FontWeight.SemiBold, th.fg2) }
        SafeSlider(bl, 0f..20f, onChange = { bl = it; s.D.put("bgBlur", it.toInt()); s.bump() }, onDone = { s.save() })
    }
    Card { SectionTitle(ui.t("字体大小", "Font size"))
        Segmented(listOf("std" to ui.t("标准", "Standard"), "lg" to ui.t("大", "Large")), s.str("font", "std")) { s.put("font", it) } }
}

/* ---------------- 桌面组件画廊 ---------------- */
private data class Wg(val k: String, val zh: String, val en: String, val sz: String, val dzh: String, val den: String)
private val WGS = listOf(
    Wg("today", "今日工时", "Today's hours", "2×1", "今日工时、班次和本月合计", "Today's hours, shift and month total"),
    Wg("punch", "一键打卡", "Quick punch", "1×1 / 2×1", "点 ✓ 直接记今天的默认班次，已记过不会重复记", "Tap ✓ to log your default shift for today; never logs twice"),
    Wg("month", "本月工时", "Hours (mo)", "2×2", "本月工时进度环，可设目标", "Month hours ring with a target"),
    Wg("list", "一键记工时", "Quick clock-in", "4×2", "全部班次列表，点名称记今天，− / + 调整", "All shifts; tap a name to log today, − / + to adjust"),
    Wg("board", "工时看板", "Hours board", "4×2", "今日 / 本周 / 本月 + 加班，7 天柱状图", "Today / week / month + overtime, 7-day chart"),
    Wg("pay", "工资预估", "Pay estimate", "4×2", "本月预计工资、加班拆分、发薪日进度", "Estimated pay, overtime split, payday progress"),
    Wg("heat", "出勤日历", "Attendance heatmap", "4×3", "本月热力图，深浅表示工时，小点表示有备注", "Month heatmap; color = hours, dots = notes"),
    Wg("shifts", "班次快捷", "Quick shifts", "4×2", "最多 4 个班次一键记，显示自动模式状态", "Up to 4 one-tap shifts plus auto status"),
    Wg("big", "玻璃大卡片", "Glass card", "4×2", "跟随主题色和背景图：今日工时、备注、快捷按钮", "Follows accent and background: hours, note, quick buttons"))

@Composable
fun WidgetsScreen(s: AppState, ui: Ui) {
    val th = LocalTh.current; s.rev
    Card { SectionTitle(ui.t("怎么添加", "How to add"))
        Txt(ui.t("点每个组件下方的「添加到桌面」，在弹出的窗口里确认即可。也可以长按桌面空白处 → 小组件 → 找到「${Cfg.NAME}」拖出来。", "Tap \"Add to home screen\" under a widget and confirm. Or long-press the home screen → Widgets → find \"${Cfg.NAME_EN}\"."), 14.sp, color = th.fg2, lineHeight = 21.sp)
    }
    WGS.forEach { w ->
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(ui.t(w.zh, w.en), 16.sp, FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp)); Txt(w.sz, 12.sp, FontWeight.Medium, th.fg3); Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp)); Txt(ui.t(w.dzh, w.den), 13.sp, color = th.fg2, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(th.pal.c0.copy(alpha = 0.35f), th.pal.c2.copy(alpha = 0.35f)))).padding(14.dp), contentAlignment = Alignment.Center) {
                if (w.k == "list") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(th.card).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.presetList().take(4).forEach { p -> Row { Txt(p.optString("name"), 14.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f)); Txt("${p.optString("s")}-${p.optString("e")}", 12.sp, color = th.fg2) } }
                    }
                } else {
                    val bm = remember(w.k, s.rev, th.dark) { ui.host?.widgetPreview(w.k) }
                    if (bm != null) Image(bm.asImageBitmap(), null, Modifier.fillMaxWidth(if (w.k == "punch") 0.32f else if (w.k == "today" || w.k == "month") 0.6f else 1f), contentScale = ContentScale.FillWidth)
                }
            }
            if (w.k == "punch") { Spacer(Modifier.height(12.dp)); Txt(ui.t("默认班次", "Default shift"), 13.sp, color = th.fg2); Spacer(Modifier.height(8.dp))
                Chips(s.presetList().take(6).mapIndexed { i, p -> i.toString() to p.optString("name") }, s.int("wdef", 0).toString()) { s.put("wdef", it.toInt()); ui.toast(ui.t("已保存", "Saved")) } }
            if (w.k == "month") { Spacer(Modifier.height(12.dp)); Txt(ui.t("每月目标工时", "Monthly target"), 13.sp, color = th.fg2); Spacer(Modifier.height(8.dp))
                Chips(listOf(176, 208, 240, 260).map { it.toString() to "${it}h" }, s.int("target", 208).toString()) { s.put("target", it.toInt()); ui.toast(ui.t("已保存", "Saved")) } }
            Spacer(Modifier.height(12.dp))
            GlassButton(ui.t("添加到桌面", "Add to home screen"), Modifier.fillMaxWidth(), icon = Ic.plus, height = 46.dp) {
                val ok = ui.host?.pinWidget(w.k) ?: false
                ui.toast(if (ok) ui.t("请在弹出的窗口中确认添加", "Confirm in the popup to add") else ui.t("此桌面不支持一键添加，请长按桌面 → 小组件 手动添加", "This launcher cannot pin directly; long-press the home screen → Widgets"))
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") WidgetDraw
}
