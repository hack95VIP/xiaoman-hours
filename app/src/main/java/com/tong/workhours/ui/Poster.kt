package com.tong.workhours.ui

import android.graphics.*
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 月度分享海报 1080×1920（原生 Canvas 绘制，小满配色） */
object Poster {
    fun draw(s: AppState): Bitmap {
        val W = 1080f; val H = 1920f
        val bm = Bitmap.createBitmap(W.toInt(), H.toInt(), Bitmap.Config.ARGB_8888); val g = Canvas(bm)
        val n = Calendar.getInstance(); val y = n.get(Calendar.YEAR); val mo = n.get(Calendar.MONTH); val M = s.monthStats(y, mo)
        val pal = palOf(s.str("accent", "cp"))
        val c0 = pal.c0.toArgbInt(); val c1 = pal.c1.toArgbInt(); val c2 = pal.c2.toArgbInt()
        val en = s.en; fun t(zh: String, e: String) = if (en) e else zh
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        g.drawColor(0xFF07110F.toInt())
        fun blob(x: Float, yy: Float, r: Float, c: Int, a: Float) { p.shader = RadialGradient(x, yy, r, intArrayOf(withA(c, a), withA(c, 0f)), null, Shader.TileMode.CLAMP); g.drawRect(0f, 0f, W, H, p); p.shader = null }
        blob(140f, 420f, 680f, c0, .62f); blob(1000f, 900f, 600f, c2, .45f); blob(380f, 1500f, 640f, c1, .40f)
        // 麦田与朝阳
        p.shader = LinearGradient(0f, 1500f, 0f, 1760f, withA(c2, .85f), withA(c1, .2f), Shader.TileMode.CLAMP); g.drawCircle(540f, 1700f, 240f, p); p.shader = null
        for (i in 0 until 5) { val yy = 1660f + i * 52f; p.shader = LinearGradient(0f, yy, 0f, yy + 300f, withA(c0, .55f - i * .08f), withA(c0, 0f), Shader.TileMode.CLAMP)
            val path = Path().apply { moveTo(0f, yy + 60f); cubicTo(300f, yy - 40f, 700f, yy + 120f, W, yy); lineTo(W, H); lineTo(0f, H); close() }; g.drawPath(path, p); p.shader = null }
        fun rr(x: Float, yy: Float, w: Float, h: Float) = RectF(x, yy, x + w, yy + h)
        fun glass(x: Float, yy: Float, w: Float, h: Float, r: Float) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0; setShadowLayer(60f, 0f, 24f, 0x8C000000.toInt()) }
            sp.color = 0x14FFFFFF; g.drawRoundRect(rr(x, yy, w, h), r, r, sp)
            p.shader = LinearGradient(0f, yy, 0f, yy + h, 0x29FFFFFF, 0x0DFFFFFF, Shader.TileMode.CLAMP); g.drawRoundRect(rr(x, yy, w, h), r, r, p); p.shader = null
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x47FFFFFF }; g.drawRoundRect(rr(x + 1, yy + 1, w - 2, h - 2), r, r, st)
        }
        fun grad(x0: Float, x1: Float): Shader = LinearGradient(x0, 0f, x1, 0f, intArrayOf(c0, c1, c2), null, Shader.TileMode.CLAMP)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        fun text(s0: String, x: Float, yy: Float, size: Float, color: Int, bold: Boolean = true, align: Paint.Align = Paint.Align.LEFT, shader: Shader? = null): Float {
            tp.textSize = size; tp.color = color; tp.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL); tp.textAlign = align; tp.shader = shader
            g.drawText(s0, x, yy, tp); val w = tp.measureText(s0); tp.shader = null; return w
        }
        // 头像 + 昵称
        val ax = 150f; val ay = 230f; val ar = 82f
        p.shader = grad(ax - ar, ax + ar); g.drawCircle(ax, ay, ar + 6, p); p.shader = null
        g.save(); g.clipPath(Path().apply { addCircle(ax, ay, ar, Path.Direction.CW) })
        val av = s.avatar
        if (av != null) g.drawBitmap(av, null, RectF(ax - ar, ay - ar, ax + ar, ay + ar), Paint(Paint.FILTER_BITMAP_FLAG))
        else { p.color = 0xFF13201C.toInt(); g.drawCircle(ax, ay, ar, p); text(initial(s), ax, ay + 28f, 80f, -1, align = Paint.Align.CENTER) }
        g.restore()
        text(s.str("nick").ifBlank { t("打工人", "Worker") }, 270f, 215f, 58f, -1)
        text(if (en) java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.US).format(n.time) + " · Monthly report" else "$y 年 ${mo + 1} 月 · 工时月报", 270f, 270f, 34f, 0x9EFFFFFF.toInt(), false)
        // 主卡
        glass(70f, 380f, 940f, 560f, 56f)
        text(t("本月总工时", "Hours this month"), 130f, 470f, 40f, 0xB3FFFFFF.toInt(), false)
        val tw = text(f1(M.tot), 120f, 700f, 230f, -1, shader = grad(130f, 700f))
        text(t("小时", "h"), 140f + tw, 700f, 48f, 0xB3FFFFFF.toInt(), false)
        val ap = if (s.num(s.sal(), "wage") > 0) s.monthPay(y, mo) else 0.0
        if (ap > 0) { text(t("预计工资", "Est. pay"), 130f, 820f, 38f, 0xB3FFFFFF.toInt(), false); text(yuan(ap), 300f, 830f, 72f, 0xFFFFD27A.toInt()) }
        else text(t("每一小时，都算数。", "Every hour counts."), 130f, 830f, 34f, 0x80FFFFFF.toInt(), false)
        // 三个小块
        val tiles = listOf(t("加班", "Overtime") to f1(M.ot) + "h", t("出勤", "Days") to M.cnt.toString() + t("天", "d"), t("最长一天", "Longest day") to (if (M.mx > 0) f1(M.mx) + "h" else "-"))
        tiles.forEachIndexed { i, (a, b) -> val x = 70f + i * 320f; glass(x, 990f, 300f, 250f, 40f)
            text(a, x + 150f, 1065f, 34f, 0x9EFFFFFF.toInt(), false, Paint.Align.CENTER); text(b, x + 150f, 1170f, 76f, if (i == 0) c2 else c0, align = Paint.Align.CENTER) }
        if (M.mk.isNotEmpty()) { val c = parse(M.mk); text("${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.DAY_OF_MONTH)}", 710f, 1220f, 26f, 0x73FFFFFF, false, Paint.Align.CENTER) }
        // 打工人指数
        val stars = max(1, min(5, (M.tot / 45).roundToInt().takeIf { it > 0 } ?: 1))
        glass(70f, 1290f, 940f, 170f, 85f)
        text(t("本月打工人指数", "Grind index"), 470f, 1390f, 46f, -1, align = Paint.Align.CENTER)
        text("★".repeat(stars) + "☆".repeat(5 - stars), 790f, 1392f, 50f, -1, align = Paint.Align.CENTER, shader = grad(640f, 900f))
        val lines = listOf("摸鱼是不可能摸鱼的" to "Slacking? Never.", "人在工位，心在远方" to "Body at work, mind elsewhere", "打工魂，打工人，打工都是人上人" to "Hustle hard, stand tall", "今天也是元气满满的打工人" to "Full of energy, every day", "加班的你，闪闪发光" to "Overtime hero, shining bright")
        val ln = lines[min(4, stars - 1)]
        text(if (en) "“${ln.second}”" else "「${ln.first}」", 540f, 1560f, 40f, 0xCCFFFFFF.toInt(), false, Paint.Align.CENTER)
        // 页脚
        p.color = 0x8C07110F.toInt(); g.drawRoundRect(rr(250f, 1800f, 580f, 80f), 40f, 40f, p)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x40FFFFFF }; g.drawRoundRect(rr(250f, 1800f, 580f, 80f), 40f, 40f, st)
        text(t(Cfg.NAME + " · 一键记录每天工时", Cfg.NAME_EN + " · log your day in one tap"), 540f, 1853f, 38f, -1, align = Paint.Align.CENTER)
        return bm
    }
    private fun withA(c: Int, a: Float) = (c and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255).toInt() shl 24)
}
private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
