package com.tong.workhours.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tong.workhours.BgImage
import com.tong.workhours.Store
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/** 与旧版完全相同的数据结构（SharedPreferences "wh" / "data" 中的 JSON），原样读写，未知字段保留。 */
object Cfg {
    const val NAME = "小满记工"; const val NAME_EN = "Xiaoman Hours"; const val FILE = "XiaomanHours"
    /** 法定节假日（按年维护） */
    val HOLIDAYS = listOf("2026-01-01","2026-02-16","2026-02-17","2026-02-18","2026-02-19","2026-04-05","2026-05-01","2026-05-02","2026-06-19","2026-09-25","2026-10-01","2026-10-02","2026-10-03",
        "2027-01-01","2027-02-05","2027-02-06","2027-02-07","2027-02-08","2027-04-05","2027-05-01","2027-05-02","2027-06-09","2027-09-15","2027-10-01","2027-10-02","2027-10-03")
}
data class MonthStat(val tot: Double, val ot: Double, val cnt: Int, val mx: Double, val mk: String)

class AppState(val ctx: Context) {
    var D: JSONObject = JSONObject(); private set
    /** 每次数据变更 +1，界面读取它来重组 */
    var rev by mutableIntStateOf(0); private set
    var avatar by mutableStateOf<Bitmap?>(null)
    var bgBitmap by mutableStateOf<Bitmap?>(null)

    init { reload() }

    fun reload() {
        D = Store.load(ctx); D.put("hol", JSONArray(Cfg.HOLIDAYS))
        if (!D.has("meal")) D.put("meal", 1.0)
        loadAvatar(); loadBg(); rev++
    }
    fun save() { D.put("hol", JSONArray(Cfg.HOLIDAYS)); Store.save(ctx, D); rev++ }
    fun bump() { rev++ }
    fun loadAvatar() { avatar = try { val f = BgImage.avatarFile(ctx); if (f.exists() && f.length() > 0) BitmapFactory.decodeFile(f.path) else null } catch (_: Throwable) { null } }
    fun loadBg() { bgBitmap = try { if (D.has("bg") && !D.isNull("bg")) { val f = BgImage.file(ctx); if (f.exists() && f.length() > 0) BitmapFactory.decodeFile(f.path) else null } else null } catch (_: Throwable) { null } }

    /* ---------- 语言 ---------- */
    val en: Boolean get() { rev; return when (D.optString("lang", "system")) { "en" -> true; "zh" -> false; else -> !Locale.getDefault().language.startsWith("zh") } }
    fun t(zh: String, en: String) = if (this.en) en else zh

    /* ---------- 便捷读取 ---------- */
    val presets: JSONArray get() { rev; return D.optJSONArray("presets") ?: JSONArray().also { D.put("presets", it) } }
    val rec: JSONObject get() { rev; return D.optJSONObject("rec") ?: JSONObject().also { D.put("rec", it) } }
    val notes: JSONObject get() { rev; return D.optJSONObject("notes") ?: JSONObject().also { D.put("notes", it) } }
    fun presetList(): List<JSONObject> { val a = presets; return (0 until a.length()).map { a.getJSONObject(it) } }
    fun note(k: String): String = notes.optString(k, "")
    fun setNote(k: String, v: String) { val n = D.optJSONObject("notes") ?: JSONObject().also { D.put("notes", it) }; if (v.isEmpty()) n.remove(k) else n.put(k, v); save() }
    fun num(o: JSONObject, k: String, d: Double = 0.0): Double = o.optDouble(k, d).let { if (it.isNaN()) d else it }
    fun str(k: String, d: String = ""): String { rev; return if (D.has(k) && !D.isNull(k)) D.optString(k, d) else d }
    fun int(k: String, d: Int): Int { rev; return if (D.has(k) && !D.isNull(k)) D.optInt(k, d) else d }
    fun put(k: String, v: Any?) { if (v == null) D.remove(k) else D.put(k, v); save() }

    /* ---------- 计算（与旧版 JS 一致） ---------- */
    fun hours(r: JSONObject): Double { var d = mins(r.optString("e", "17:30")) - mins(r.optString("s", "08:00")); if (d <= 0) d += 1440; return d / 60.0 - num(r, "meal") + num(r, "adj") }
    fun mins(t: String): Int = try { val p = t.split(":"); p[0].toInt() * 60 + p[1].toInt() } catch (_: Exception) { 0 }
    fun monthStats(y: Int, mo: Int): MonthStat {
        var tot = 0.0; var ot = 0.0; var cnt = 0; var mx = 0.0; var mk = ""
        val p = String.format(Locale.US, "%04d-%02d-", y, mo + 1); val r = rec
        r.keys().forEach { k -> if (k.startsWith(p)) { val o = r.getJSONObject(k); val h = hours(o); val a = num(o, "adj"); tot += h; cnt++; if (a > 0) ot += a; if (h > mx) { mx = h; mk = k } } }
        return MonthStat(tot, ot, cnt, mx, mk)
    }
    fun sal(): JSONObject { val d = JSONObject().put("wage", 0).put("base", 8).put("ot", 1.5).put("we", 2).put("ho", 3); D.optJSONObject("sal")?.let { s -> s.keys().forEach { d.put(it, s.get(it)) } }; return d }
    fun dayPay(k: String, r: JSONObject): Double {
        val s = sal(); val w = num(s, "wage"); if (w <= 0) return 0.0
        val h = max(0.0, hours(r)); val dw = parse(k).get(Calendar.DAY_OF_WEEK)
        if (k in Cfg.HOLIDAYS) return h * w * num(s, "ho")
        if (dw == Calendar.SATURDAY || dw == Calendar.SUNDAY) return h * w * num(s, "we")
        val b = num(s, "base"); return min(h, b) * w + max(0.0, h - b) * w * num(s, "ot")
    }
    fun monthPay(y: Int, mo: Int): Double { var p = 0.0; val pre = String.format(Locale.US, "%04d-%02d-", y, mo + 1); rec.keys().forEach { k -> if (k.startsWith(pre)) p += dayPay(k, rec.getJSONObject(k)) }; return p }

    fun record(k: String, p: JSONObject) { rec.put(k, JSONObject(p.toString()).apply { remove("auto") }); save() }
}

/* ---------- 日期工具 ---------- */
fun pad(n: Int) = n.toString().padStart(2, '0')
fun key(c: Calendar): String = "${c.get(Calendar.YEAR)}-${pad(c.get(Calendar.MONTH) + 1)}-${pad(c.get(Calendar.DAY_OF_MONTH))}"
fun todayKey(): String = key(Calendar.getInstance())
fun parse(k: String): Calendar = Calendar.getInstance().apply { clear(); val p = k.split("-").map { it.toInt() }; set(p[0], p[1] - 1, p[2]) }
fun shiftDay(k: String, n: Int): String = key(parse(k).apply { add(Calendar.DAY_OF_MONTH, n) })
fun f1(h: Double): String { val v = Math.round(h * 10) / 10.0; return if (v % 1.0 == 0.0) v.toLong().toString() else v.toString() }
fun sg(h: Double) = (if (h >= 0) "+" else "") + f1(h) + "h"
fun yuan(v: Double) = "¥" + String.format(Locale.US, "%,d", v.roundToLong())
const val WD = "日一二三四五六"
fun weekdayIdx(c: Calendar) = c.get(Calendar.DAY_OF_WEEK) - 1
