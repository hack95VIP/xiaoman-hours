package com.tong.workhours

import android.content.Context
import android.graphics.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

/** 液态玻璃小组件绘制：所有内容画进 Bitmap（dp 坐标系），由 ImageView 显示 */
object WidgetDraw {
    val KINDS = listOf("today", "punch", "month", "board", "pay", "heat", "shifts", "big")
    /** 默认尺寸 dp（宽, 高） */
    fun defSize(k: String): Pair<Float, Float> = when (k) {
        "today" -> 180f to 84f; "punch" -> 84f to 84f; "month" -> 170f to 170f
        "heat" -> 330f to 250f; else -> 330f to 160f
    }
    // 小满配色（键名沿用旧数据）
    private val PALS = mapOf("cp" to intArrayOf(0xFF34D399.toInt(), 0xFFA3E635.toInt(), 0xFFFBBF24.toInt()),
        "bp" to intArrayOf(0xFF4F8BFF.toInt(), 0xFF7B5CFF.toInt(), 0xFFC04DFF.toInt()),
        "mint" to intArrayOf(0xFF3FF0C0.toInt(), 0xFF22C8E6.toInt(), 0xFF4F8BFF.toInt()),
        "op" to intArrayOf(0xFFFFB347.toInt(), 0xFFFF6A88.toInt(), 0xFFFF3FD8.toInt()))
    private val ymd get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    class Ctx(val c: Context, val o: JSONObject, val light: Boolean, val en: Boolean) {
        val pal: IntArray = PALS[o.optString("accent", "cp")] ?: PALS["cp"]!!
        val fg = if (light) 0xFF15201B.toInt() else Color.WHITE
        val fg2 = if (light) 0x9915201B.toInt() else 0xA6FFFFFF.toInt()
        val fg3 = if (light) 0x5915201B.toInt() else 0x66FFFFFF.toInt()
        val fill = (1.0 - o.optInt("transp", 60) / 100.0 * 0.55).coerceIn(0.35, 1.0)
        fun t(zh: String, en: String) = if (this.en) en else zh
        val rec: JSONObject get() = o.optJSONObject("rec") ?: JSONObject()
        val notes: JSONObject get() = o.optJSONObject("notes") ?: JSONObject()
    }

    /* ---------- 数据 ---------- */
    fun key(cal: Calendar): String = ymd.format(cal.time)
    fun hOf(r: JSONObject?): Double = if (r == null) 0.0 else try { Store.hours(r) } catch (_: Exception) { 0.0 }
    fun monthSum(x: Ctx, cal: Calendar = Calendar.getInstance()): DoubleArray { // tot, ot, days
        val p = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time); var t = 0.0; var ot = 0.0; var n = 0
        val r = x.rec; r.keys().forEach { k -> if (k.startsWith(p)) { val o = r.getJSONObject(k); t += hOf(o); n++; val a = o.optDouble("adj", 0.0); if (a > 0) ot += a } }
        return doubleArrayOf(t, ot, n.toDouble())
    }
    fun salary(x: Ctx): JSONObject { val d = JSONObject("{\"wage\":0,\"base\":8,\"ot\":1.5,\"we\":2,\"ho\":3,\"payday\":10}"); x.o.optJSONObject("sal")?.let { s -> s.keys().forEach { d.put(it, s.get(it)) } }; return d }
    /** 返回 [合计, 正常部分, 加班部分] */
    fun monthPay(x: Ctx): DoubleArray {
        val s = salary(x); val w = s.optDouble("wage"); if (w <= 0) return doubleArrayOf(0.0, 0.0, 0.0)
        val hol = x.o.optJSONArray("hol") ?: JSONArray(); val hs = (0 until hol.length()).map { hol.getString(it) }.toSet()
        val p = SimpleDateFormat("yyyy-MM", Locale.US).format(Date()); var base = 0.0; var extra = 0.0
        x.rec.keys().forEach { k -> if (k.startsWith(p)) {
            val h = max(0.0, hOf(x.rec.getJSONObject(k))); val cal = Calendar.getInstance().apply { time = ymd.parse(k)!! }; val dw = cal.get(Calendar.DAY_OF_WEEK)
            when { k in hs -> extra += h * w * s.optDouble("ho"); dw == Calendar.SATURDAY || dw == Calendar.SUNDAY -> extra += h * w * s.optDouble("we")
                else -> { val b = s.optDouble("base"); base += min(h, b) * w; extra += max(0.0, h - b) * w * s.optDouble("ot") } }
        } }
        return doubleArrayOf(base + extra, base, extra)
    }
    fun fmt(h: Double) = Store.fmt(round(h * 10) / 10)
    fun yuan(v: Double) = "¥" + String.format(Locale.US, "%,d", v.roundToLong())

    /* ---------- 绘制工具 ---------- */
    private fun p(color: Int = Color.WHITE) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private fun tp(x: Ctx, size: Float, color: Int, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
    private fun a(c: Int, al: Double) = (c and 0xFFFFFF) or ((al.coerceIn(0.0, 1.0) * 255).toInt() shl 24)

    fun glass(cv: Canvas, x: Ctx, r: RectF, rad: Float, strong: Boolean = false, bg: Bitmap? = null) {
        val path = Path().apply { addRoundRect(r, rad, rad, Path.Direction.CW) }
        cv.save(); cv.clipPath(path)
        if (bg != null) {
            val s = max(r.width() / bg.width, r.height() / bg.height); val w = bg.width * s; val h = bg.height * s
            cv.drawBitmap(bg, null, RectF(r.centerX() - w / 2, r.centerY() - h / 2, r.centerX() + w / 2, r.centerY() + h / 2), p().apply { isFilterBitmap = true })
            cv.drawRect(r, p(if (x.light) 0x55FFFFFF else 0x66000000))
        }
        val f = x.fill * (if (bg != null) 0.55 else 1.0)
        val g = if (x.light) LinearGradient(0f, r.top, 0f, r.bottom, a(0xFFFFFFFF.toInt(), 0.86 * f), a(0xFFEEF5EE.toInt(), 0.66 * f), Shader.TileMode.CLAMP)
                else LinearGradient(0f, r.top, 0f, r.bottom, a(0xFF1C2E28.toInt(), 0.92 * f), a(0xFF09130F.toInt(), 0.92 * f), Shader.TileMode.CLAMP)
        cv.drawRect(r, p().apply { shader = g })
        val k = if (strong) 0.55 else if (x.light) 0.22 else 0.32
        cv.drawRect(r, p().apply { shader = RadialGradient(r.left + r.width() * .12f, r.top, max(r.width(), r.height()) * .75f, a(x.pal[0], k), 0, Shader.TileMode.CLAMP) })
        cv.drawRect(r, p().apply { shader = RadialGradient(r.right, r.bottom, max(r.width(), r.height()) * .8f, a(x.pal[2], k * .95), 0, Shader.TileMode.CLAMP) })
        // 顶部高光
        cv.drawRect(RectF(r.left, r.top, r.right, r.top + r.height() * .45f), p().apply { shader = LinearGradient(0f, r.top, 0f, r.top + r.height() * .45f, if (x.light) 0x88FFFFFF.toInt() else 0x2EFFFFFF, 0, Shader.TileMode.CLAMP) })
        cv.restore()
        // 细亮边
        val e = RectF(r.left + .5f, r.top + .5f, r.right - .5f, r.bottom - .5f)
        cv.drawRoundRect(e, rad, rad, p().apply { style = Paint.Style.STROKE; strokeWidth = 1f
            shader = LinearGradient(0f, r.top, 0f, r.bottom, if (x.light) 0xFFFFFFFF.toInt() else 0x8CFFFFFF.toInt(), if (x.light) 0x33FFFFFF else 0x14FFFFFF, Shader.TileMode.CLAMP) })
        cv.drawLine(r.left + rad, r.top + 1f, r.right - rad, r.top + 1f, p(if (x.light) Color.WHITE else 0x80FFFFFF.toInt()).apply { strokeWidth = .8f })
    }
    private fun chip(cv: Canvas, x: Ctx, r: RectF, on: Boolean = false) {
        val rad = r.height() / 2
        if (on) cv.drawRoundRect(r, rad, rad, p().apply { shader = LinearGradient(r.left, 0f, r.right, 0f, x.pal, null, Shader.TileMode.CLAMP) })
        else cv.drawRoundRect(r, rad, rad, p(if (x.light) 0x14000000 else 0x1AFFFFFF))
        cv.drawRoundRect(RectF(r.left + .5f, r.top + .5f, r.right - .5f, r.bottom - .5f), rad, rad, p(if (x.light) 0x22000000 else 0x33FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = .8f })
    }
    private fun gtext(cv: Canvas, x: Ctx, s: String, xx: Float, y: Float, size: Float, align: Paint.Align = Paint.Align.LEFT, cols: IntArray = x.pal): Float {
        val pt = tp(x, size, Color.WHITE, true).apply { textAlign = align }; val w = pt.measureText(s)
        val l = when (align) { Paint.Align.CENTER -> xx - w / 2; Paint.Align.RIGHT -> xx - w; else -> xx }
        pt.shader = LinearGradient(l, 0f, l + w, 0f, cols, null, Shader.TileMode.CLAMP); cv.drawText(s, xx, y, pt); return w
    }
    private fun text(cv: Canvas, s: String, xx: Float, y: Float, pt: Paint) = cv.drawText(s, xx, y, pt)
    private fun ellip(s: String, pt: Paint, w: Float): String { if (pt.measureText(s) <= w) return s; var e = s; while (e.isNotEmpty() && pt.measureText("$e…") > w) e = e.dropLast(1); return "$e…" }
    private fun check(cv: Canvas, cx: Float, cy: Float, s: Float, col: Int = Color.WHITE) {
        val path = Path().apply { moveTo(cx - s * .42f, cy + s * .02f); lineTo(cx - s * .12f, cy + s * .32f); lineTo(cx + s * .42f, cy - s * .28f) }
        cv.drawPath(path, p(col).apply { style = Paint.Style.STROKE; strokeWidth = s * .14f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND })
    }

    /* ---------- 入口 ---------- */
    fun render(c: Context, kind: String, wDp: Float, hDp: Float, density: Float): Bitmap {
        val o = Store.load(c)
        val light = PresetWidget.isLight(c, o.optString("theme"))
        val x = Ctx(c, o, light, L.en(c))
        val s = min(density, 2.6f).coerceAtLeast(1f)
        val w = wDp.coerceIn(60f, 460f); val h = hDp.coerceIn(40f, 420f)
        val bm = Bitmap.createBitmap((w * s).toInt(), (h * s).toInt(), Bitmap.Config.ARGB_8888)
        val cv = Canvas(bm); cv.scale(s, s)
        when (kind) { "today" -> today(cv, x, w, h); "punch" -> punch(cv, x, w, h); "month" -> month(cv, x, w, h); "board" -> board(cv, x, w, h)
            "pay" -> pay(cv, x, w, h); "heat" -> heat(cv, x, w, h); "shifts" -> shifts(cv, x, w, h); "big" -> big(cv, x, w, h) }
        return bm
    }

    private fun card(cv: Canvas, x: Ctx, w: Float, h: Float, strong: Boolean = false, bg: Bitmap? = null) = glass(cv, x, RectF(1f, 1f, w - 1f, h - 1f), min(22f, min(w, h) * .26f), strong, bg)

    fun today(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val r = x.rec.optJSONObject(Store.today()); val m = monthSum(x)
        text(cv, x.t("今日工时", "Today"), 14f, 22f, tp(x, 11.5f, x.fg2, true))
        val big = if (r != null) fmt(hOf(r)) else "--"; val bw = gtext(cv, x, big, 14f, h - 18f, min(34f, h * .44f))
        text(cv, x.t("小时", "h"), 18f + bw, h - 19f, tp(x, 11f, x.fg2))
        val rp = tp(x, 11.5f, x.fg, true).apply { textAlign = Paint.Align.RIGHT }
        text(cv, ellip(if (r != null) r.optString("name", x.t("手动", "Manual")) else x.t("未记", "Not yet"), rp, w * .45f), w - 14f, 22f, rp)
        val mp = tp(x, 10.5f, x.fg2).apply { textAlign = Paint.Align.RIGHT }
        text(cv, x.t("本月", "Month"), w - 14f, h - 34f, mp)
        gtext(cv, x, fmt(m[0]) + "h", w - 14f, h - 18f, 13f, Paint.Align.RIGHT)
    }
    fun punch(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val ps = x.o.getJSONArray("presets"); val i = x.o.optInt("wdef", 0).coerceIn(0, max(0, ps.length() - 1))
        val pr = if (ps.length() > 0) ps.getJSONObject(i) else null; val done = x.rec.has(Store.today())
        val wide = w > h * 1.5f; val d = min(h * .52f, 46f); val cx = if (wide) 14f + d / 2 else w / 2; val cy = if (wide) h / 2 else h * .42f
        val circ = RectF(cx - d / 2, cy - d / 2, cx + d / 2, cy + d / 2)
        if (done) cv.drawOval(circ, p(if (x.light) 0x1A000000 else 0x26FFFFFF))
        else cv.drawOval(circ, p().apply { shader = LinearGradient(circ.left, circ.top, circ.right, circ.bottom, x.pal, null, Shader.TileMode.CLAMP); setShadowLayer(6f, 0f, 3f, a(x.pal[2], .55)) })
        cv.drawOval(RectF(circ.left + .6f, circ.top + .6f, circ.right - .6f, circ.bottom - .6f), p(0x66FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = .8f })
        check(cv, cx, cy, d * .62f, if (done) x.fg2 else Color.WHITE)
        val r = x.rec.optJSONObject(Store.today())
        val l1 = if (done) x.t("今日已记", "Logged") else x.t("打卡", "Clock in"); val l2 = if (done) fmt(hOf(r)) + "h" else (pr?.optString("name") ?: "")
        if (wide) { text(cv, l1, cx + d / 2 + 10f, h / 2 - 3f, tp(x, 13f, x.fg, true)); text(cv, ellip(l2, tp(x, 11f, x.fg2), w - cx - d / 2 - 22f), cx + d / 2 + 10f, h / 2 + 13f, tp(x, 11f, x.fg2)) }
        else { val pt = tp(x, 10.5f, x.fg2, true).apply { textAlign = Paint.Align.CENTER }; text(cv, ellip(if (done) l1 else l2, pt, w - 10f), w / 2, h - 10f, pt) }
    }
    fun month(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val m = monthSum(x); val tgt = x.o.optDouble("target", 208.0).let { if (it > 0) it else 208.0 }
        text(cv, x.t("本月工时", "This month"), 14f, 22f, tp(x, 11.5f, x.fg2, true))
        val d = min(w - 36f, h - 52f); val cx = w / 2; val cy = 30f + d / 2 + (h - 40f - d) / 2 - 2f; val rr = RectF(cx - d / 2, cy - d / 2, cx + d / 2, cy + d / 2)
        val sw = d * .1f
        cv.drawArc(rr, 0f, 360f, false, p(if (x.light) 0x14000000 else 0x1FFFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = sw })
        val frac = (m[0] / tgt).toFloat().coerceIn(0f, 1f)
        val sg = SweepGradient(cx, cy, intArrayOf(x.pal[0], x.pal[1], x.pal[2], x.pal[0]), floatArrayOf(0f, .5f, .95f, 1f)); val mt = Matrix(); mt.setRotate(-90f, cx, cy); sg.setLocalMatrix(mt)
        if (frac > 0) cv.drawArc(rr, -90f, 360f * frac, false, p().apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND; shader = sg; setShadowLayer(4f, 0f, 0f, a(x.pal[2], .5)) })
        gtext(cv, x, fmt(m[0]), cx, cy + d * .06f, d * .26f, Paint.Align.CENTER)
        val pt = tp(x, max(9f, d * .085f), x.fg2).apply { textAlign = Paint.Align.CENTER }
        text(cv, "/ " + fmt(tgt) + "h", cx, cy + d * .22f, pt)
        val pc = tp(x, 11f, x.fg, true).apply { textAlign = Paint.Align.RIGHT }; text(cv, "${(m[0] / tgt * 100).roundToInt()}%", w - 14f, 22f, pc)
    }
    private fun bars(cv: Canvas, x: Ctx, r: RectF) {
        val cal = Calendar.getInstance(); val vals = DoubleArray(7); val lbl = Array(7) { "" }
        val wd = if (x.en) arrayOf("S", "M", "T", "W", "T", "F", "S") else arrayOf("日", "一", "二", "三", "四", "五", "六")
        for (i in 6 downTo 0) { val c = cal.clone() as Calendar; c.add(Calendar.DAY_OF_MONTH, -i); vals[6 - i] = hOf(x.rec.optJSONObject(key(c))); lbl[6 - i] = wd[c.get(Calendar.DAY_OF_WEEK) - 1] }
        val mx = max(12.0, vals.max()); val bw = r.width() / 7; val ch = r.height() - 26f
        val lp = tp(x, 9.5f, x.fg3).apply { textAlign = Paint.Align.CENTER }; val vp = tp(x, 8.5f, x.fg2).apply { textAlign = Paint.Align.CENTER }
        for (i in 0 until 7) { val cx = r.left + bw * i + bw / 2; val bh = (vals[i] / mx * ch).toFloat(); val top = r.top + 12f + ch - bh; val br = RectF(cx - bw * .22f, top, cx + bw * .22f, r.top + 12f + ch)
            cv.drawRoundRect(RectF(br.left, r.top + 12f, br.right, br.bottom), 4f, 4f, p(if (x.light) 0x0F000000 else 0x14FFFFFF))
            if (bh > 0) { cv.drawRoundRect(br, 4f, 4f, p().apply { shader = LinearGradient(0f, br.bottom, 0f, br.top, x.pal[2], x.pal[0], Shader.TileMode.CLAMP) }); text(cv, fmt(vals[i]), cx, top - 3f, vp) }
            text(cv, lbl[i], cx, r.bottom - 2f, if (i == 6) tp(x, 9.5f, x.pal[0], true).apply { textAlign = Paint.Align.CENTER } else lp) }
    }
    fun board(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val m = monthSum(x); val cal = Calendar.getInstance(); var wk = 0.0
        val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7; for (i in 0..dow) { val c = cal.clone() as Calendar; c.add(Calendar.DAY_OF_MONTH, -i); wk += hOf(x.rec.optJSONObject(key(c))) }
        val td = hOf(x.rec.optJSONObject(Store.today()))
        text(cv, x.t("工时看板", "Hours board"), 16f, 24f, tp(x, 12.5f, x.fg, true))
        val lw = w * .42f; val rows = listOf(x.t("今日", "Today") to td, x.t("本周", "Week") to wk, x.t("本月", "Month") to m[0])
        val rh = (h - 72f) / 3
        rows.forEachIndexed { i, (l, v) -> val y = 36f + rh * i + rh * .78f; text(cv, l, 16f, y, tp(x, 11f, x.fg2)); gtext(cv, x, fmt(v) + "h", lw - 4f, y + 1f, if (i == 0) 20f else 17f, Paint.Align.RIGHT) }
        val ot = tp(x, 10.5f, x.fg2); text(cv, x.t("本月加班", "OT this month"), 16f, h - 12f, ot)
        val op = tp(x, 11.5f, x.pal[2], true).apply { textAlign = Paint.Align.RIGHT }; text(cv, "+" + fmt(m[1]) + "h", lw - 4f, h - 12f, op)
        cv.drawLine(lw + 10f, 34f, lw + 10f, h - 14f, p(if (x.light) 0x1A000000 else 0x1FFFFFFF).apply { strokeWidth = .8f })
        bars(cv, x, RectF(lw + 18f, 28f, w - 12f, h - 10f))
    }
    fun pay(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val pv = monthPay(x); val s = salary(x)
        text(cv, x.t("本月预计工资", "Est. pay this month"), 16f, 24f, tp(x, 12f, x.fg2, true))
        if (s.optDouble("wage") <= 0) { text(cv, x.t("在 App「我的 → 工资设置」填写时薪", "Set your wage in Me → Salary"), 16f, h / 2 + 6f, tp(x, 12f, x.fg)); return }
        val gold = intArrayOf(0xFFFFE08A.toInt(), 0xFFFFB35C.toInt(), x.pal[2])
        gtext(cv, x, yuan(pv[0]), 16f, 24f + min(40f, h * .28f) + 6f, min(36f, h * .26f), cols = gold)
        val rp = tp(x, 10.5f, x.fg2).apply { textAlign = Paint.Align.RIGHT }; val rv = tp(x, 13f, x.fg, true).apply { textAlign = Paint.Align.RIGHT }
        text(cv, x.t("正常", "Regular"), w - 16f, 26f, rp); text(cv, yuan(pv[1]), w - 16f, 42f, rv)
        text(cv, x.t("加班", "Overtime"), w - 16f, 62f, rp); text(cv, yuan(pv[2]), w - 16f, 78f, rv.apply { color = x.pal[2] })
        // 发薪日进度
        val pd = s.optInt("payday", 10).coerceIn(1, 28); val now = Calendar.getInstance(); val last = now.clone() as Calendar
        if (now.get(Calendar.DAY_OF_MONTH) < pd) last.add(Calendar.MONTH, -1); last.set(Calendar.DAY_OF_MONTH, pd)
        val next = last.clone() as Calendar; next.add(Calendar.MONTH, 1)
        val tot = (next.timeInMillis - last.timeInMillis) / 86400000.0; val gone = (now.timeInMillis - last.timeInMillis) / 86400000.0
        val left = ceil(tot - gone).toInt(); val frac = (gone / tot).toFloat().coerceIn(0f, 1f)
        val by = h - 22f; val br = RectF(16f, by, w - 16f, by + 7f)
        cv.drawRoundRect(br, 4f, 4f, p(if (x.light) 0x14000000 else 0x1FFFFFFF))
        cv.drawRoundRect(RectF(br.left, br.top, br.left + br.width() * max(frac, .04f), br.bottom), 4f, 4f, p().apply { shader = LinearGradient(br.left, 0f, br.right, 0f, gold, null, Shader.TileMode.CLAMP) })
        text(cv, if (left == 0) x.t("今天发薪", "Payday today") else x.t("距发薪日 $left 天（每月 $pd 号）", "$left days to payday (day $pd)"), 16f, by - 6f, tp(x, 10.5f, x.fg2))
    }
    fun heat(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val now = Calendar.getInstance(); val m = monthSum(x)
        val title = if (x.en) SimpleDateFormat("MMMM yyyy", Locale.US).format(now.time) else "${now.get(Calendar.YEAR)}年${now.get(Calendar.MONTH) + 1}月"
        text(cv, x.t("出勤日历", "Attendance") + " · " + title, 16f, 24f, tp(x, 12.5f, x.fg, true))
        val rp = tp(x, 11f, x.fg2).apply { textAlign = Paint.Align.RIGHT }; text(cv, x.t("${fmt(m[0])}h · ${m[2].toInt()} 天", "${fmt(m[0])}h · ${m[2].toInt()}d"), w - 16f, 24f, rp)
        val first = now.clone() as Calendar; first.set(Calendar.DAY_OF_MONTH, 1); val off = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7; val n = now.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rows = ceil((off + n) / 7.0).toInt(); val gx = 14f; val gy = 46f; val cw = (w - 28f) / 7; val chh = (h - gy - 10f) / rows
        val wd = if (x.en) arrayOf("M", "T", "W", "T", "F", "S", "S") else arrayOf("一", "二", "三", "四", "五", "六", "日")
        val hp = tp(x, 9f, x.fg3).apply { textAlign = Paint.Align.CENTER }; for (i in 0 until 7) text(cv, wd[i], gx + cw * i + cw / 2, 40f, hp)
        val dp = tp(x, min(10.5f, chh * .34f), x.fg).apply { textAlign = Paint.Align.CENTER }
        for (d in 1..n) { val idx = off + d - 1; val cx = gx + cw * (idx % 7); val cy = gy + chh * (idx / 7); val c = first.clone() as Calendar; c.set(Calendar.DAY_OF_MONTH, d); val k = key(c)
            val hv = hOf(x.rec.optJSONObject(k)); val cell = RectF(cx + 2f, cy + 2f, cx + cw - 2f, cy + chh - 2f); val rad = min(8f, chh * .28f)
            if (hv > 0) { val t = (hv / 12.0).coerceIn(.25, 1.0); cv.drawRoundRect(cell, rad, rad, p().apply { shader = LinearGradient(cell.left, cell.top, cell.right, cell.bottom, a(x.pal[0], t * .95), a(x.pal[2], t * .95), Shader.TileMode.CLAMP) }) }
            else cv.drawRoundRect(cell, rad, rad, p(if (x.light) 0x0D000000 else 0x12FFFFFF))
            if (k == Store.today()) cv.drawRoundRect(cell, rad, rad, p(x.fg).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f })
            dp.color = if (hv > 0) Color.WHITE else x.fg2; text(cv, d.toString(), cell.centerX(), cell.centerY() + dp.textSize * .36f, dp)
            if (x.notes.has(k)) cv.drawCircle(cell.right - 4f, cell.top + 4f, 2f, p(if (hv > 0) Color.WHITE else x.pal[0])) }
    }
    fun shifts(cv: Canvas, x: Ctx, w: Float, h: Float) {
        card(cv, x, w, h); val ps = x.o.getJSONArray("presets"); val ai = AutoRecord.autoIndex(x.o); val today = x.rec.optJSONObject(Store.today())
        text(cv, x.t("班次快捷", "Quick shifts"), 16f, 24f, tp(x, 12.5f, x.fg, true))
        val st = if (ai >= 0) x.t("自动：", "Auto: ") + ps.getJSONObject(ai).optString("name") else x.t("自动未开启", "Auto off")
        val sp = tp(x, 10f, if (ai >= 0) Color.WHITE else x.fg2, true); val sw = sp.measureText(st) + 18f; val sr = RectF(w - 14f - sw, 11f, w - 14f, 29f)
        chip(cv, x, sr, ai >= 0); text(cv, st, sr.left + 9f, sr.bottom - 5.5f, sp)
        val tt = if (today != null) x.t("今日 ", "Today ") + today.optString("name") + " " + fmt(hOf(today)) + "h ✓" else x.t("今日未记 · 点下方班次一键记", "Not logged · tap a shift")
        text(cv, ellip(tt, tp(x, 10.5f, x.fg2), w - 32f), 16f, 46f, tp(x, 10.5f, x.fg2))
        val n = min(4, ps.length()); if (n == 0) return; val top = h / 2 + 2f; val gap = 8f; val bw = (w - 24f - gap * (n - 1)) / n
        for (i in 0 until n) { val pr = ps.getJSONObject(i); val r = RectF(12f + i * (bw + gap), top, 12f + i * (bw + gap) + bw, h - 10f); val on = today != null && today.optString("name") == pr.optString("name")
            glass(cv, x, r, 14f, on)
            if (on) cv.drawRoundRect(r, 14f, 14f, p().apply { style = Paint.Style.STROKE; strokeWidth = 1.4f; shader = LinearGradient(r.left, 0f, r.right, 0f, x.pal, null, Shader.TileMode.CLAMP) })
            val np = tp(x, 12f, x.fg, true).apply { textAlign = Paint.Align.CENTER }; text(cv, ellip(pr.optString("name"), np, bw - 8f), r.centerX(), r.centerY() - 1f, np)
            val hp = tp(x, 9.5f, x.fg2).apply { textAlign = Paint.Align.CENTER }; text(cv, fmt(hOf(pr)) + "h", r.centerX(), r.centerY() + 13f, hp)
            if (i == ai) cv.drawCircle(r.right - 7f, r.top + 7f, 2.5f, p(x.pal[0])) }
    }
    fun big(cv: Canvas, x: Ctx, w: Float, h: Float) {
        val bg = if (x.o.has("bg") && !x.o.isNull("bg")) try { val f = BgImage.file(x.c); if (f.exists()) blurBg(BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 })) else null } catch (_: Throwable) { null } else null
        card(cv, x, w, h, true, bg); val r = x.rec.optJSONObject(Store.today()); val note = x.notes.optString(Store.today(), "")
        val now = Date(); val dl = if (x.en) SimpleDateFormat("EEE, MMM d", Locale.US).format(now) else SimpleDateFormat("M月d日 EEE", Locale.CHINA).format(now)
        text(cv, dl, 16f, 24f, tp(x, 11.5f, x.fg2, true))
        val bw = gtext(cv, x, if (r != null) fmt(hOf(r)) else "--", 16f, h / 2 + 8f, min(40f, h * .3f), cols = if (x.light) x.pal else intArrayOf(Color.WHITE, x.pal[0], x.pal[2]))
        text(cv, if (r != null) r.optString("name") else x.t("今日未记", "Not logged"), 22f + bw, h / 2 + 7f, tp(x, 11f, x.fg2))
        // 备注片段
        val nl = w * .5f; val nr = RectF(nl, 12f, w - 12f, h / 2 + 14f); glass(cv, x, nr, 14f)
        text(cv, "✎ " + x.t("备注", "Note"), nr.left + 10f, nr.top + 17f, tp(x, 10f, x.fg2, true))
        val np = tp(x, 10.5f, if (note.isEmpty()) x.fg3 else x.fg); val lines = wrap(if (note.isEmpty()) x.t("在 App 里添加今日备注", "Add a note in the app") else note, np, nr.width() - 20f, max(1, ((nr.height() - 26f) / 14f).toInt()))
        lines.forEachIndexed { i, s -> text(cv, s, nr.left + 10f, nr.top + 33f + i * 14f, np) }
        // 快捷按钮（与 zones 对齐：底部一半，3 个）
        val ps = x.o.getJSONArray("presets"); val labels = listOf(if (ps.length() > 0) "✓ " + ps.getJSONObject(0).optString("name") else "✓", if (ps.length() > 1) "✓ " + ps.getJSONObject(1).optString("name") else "✓", x.t("打开 ›", "Open ›"))
        val top = h / 2 + 22f; val gap = 8f; val bwid = (w - 24f - gap * 2) / 3
        labels.forEachIndexed { i, l -> val b = RectF(12f + i * (bwid + gap), top, 12f + i * (bwid + gap) + bwid, h - 12f); val on = i == 0 && r == null
            if (on) cv.drawRoundRect(b, b.height() / 2, b.height() / 2, p().apply { shader = LinearGradient(b.left, 0f, b.right, 0f, x.pal, null, Shader.TileMode.CLAMP) }) else chip(cv, x, b)
            val tp2 = tp(x, 11.5f, if (on) Color.WHITE else x.fg, true).apply { textAlign = Paint.Align.CENTER }; text(cv, ellip(l, tp2, bwid - 10f), b.centerX(), b.centerY() + 4f, tp2) }
    }
    private fun blurBg(b: Bitmap?): Bitmap? { if (b == null) return null; val s = Bitmap.createScaledBitmap(b, max(1, b.width / 10), max(1, b.height / 10), true); return Bitmap.createScaledBitmap(s, max(1, b.width / 3), max(1, b.height / 3), true) }
    private fun wrap(s: String, pt: Paint, w: Float, maxLines: Int): List<String> {
        val out = ArrayList<String>(); var cur = ""
        for (ch in s.replace('\n', ' ')) { if (pt.measureText(cur + ch) > w) { out.add(cur); cur = ""; if (out.size == maxLines) break }; cur += ch }
        if (out.size < maxLines && cur.isNotEmpty()) out.add(cur)
        if (out.size == maxLines && out.joinToString("").length < s.length) out[maxLines - 1] = ellip(out[maxLines - 1] + "…", pt, w)
        return out
    }
}
