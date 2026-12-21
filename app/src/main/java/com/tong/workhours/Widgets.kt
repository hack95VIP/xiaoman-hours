package com.tong.workhours

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import org.json.JSONObject
import java.util.*

/** 小组件包：每种一个 Provider，内容由 WidgetDraw 画成位图 */
abstract class GlassWidget(val kind: String) : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { for (id in ids) Widgets.update(c, m, id, kind) }
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) { Widgets.update(c, m, id, kind) }
    override fun onEnabled(c: Context) { Widgets.scheduleMidnight(c) }
    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        if (i.action == Widgets.ACT) Widgets.handle(c, i)
    }
}
class WToday : GlassWidget("today")
class WPunch : GlassWidget("punch")
class WMonth : GlassWidget("month")
class WBoard : GlassWidget("board")
class WPay : GlassWidget("pay")
class WHeat : GlassWidget("heat")
class WShifts : GlassWidget("shifts")
class WBig : GlassWidget("big")

object Widgets {
    const val ACT = "com.tong.workhours.GW"
    const val MIDNIGHT = "com.tong.workhours.MIDNIGHT"
    val CLS: Map<String, Class<out GlassWidget>> = mapOf("today" to WToday::class.java, "punch" to WPunch::class.java, "month" to WMonth::class.java,
        "board" to WBoard::class.java, "pay" to WPay::class.java, "heat" to WHeat::class.java, "shifts" to WShifts::class.java, "big" to WBig::class.java)

    fun refreshAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        for ((k, cls) in CLS) for (id in m.getAppWidgetIds(ComponentName(c, cls))) try { update(c, m, id, k) } catch (_: Throwable) {}
    }
    private fun sizeDp(c: Context, m: AppWidgetManager, id: Int, kind: String): Pair<Float, Float> {
        val o = m.getAppWidgetOptions(id); val d = WidgetDraw.defSize(kind)
        val portrait = c.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val w = (if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)).toFloat()
        val h = (if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)).toFloat()
        return (if (w > 30) w else d.first) to (if (h > 30) h else d.second)
    }
    private fun pi(c: Context, kind: String, id: Int, slot: Int, op: String, idx: Int = -1): PendingIntent {
        val i = Intent(c, CLS[kind]).setAction(ACT).putExtra("op", op).putExtra("idx", idx).putExtra("kind", kind)
        return PendingIntent.getBroadcast(c, id * 10 + slot, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    fun openApp(c: Context, js: String, req: Int): PendingIntent =
        PendingIntent.getActivity(c, req, Intent(c, MainActivity::class.java).putExtra("wjs", js).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun update(c: Context, m: AppWidgetManager, id: Int, kind: String) {
        val (w, h) = sizeDp(c, m, id, kind)
        val bm = WidgetDraw.render(c, kind, w, h, c.resources.displayMetrics.density)
        val v = RemoteViews(c.packageName, R.layout.w_glass)
        v.setImageViewBitmap(R.id.img, bm)
        v.setContentDescription(R.id.img, label(c, kind))
        val zones = intArrayOf(R.id.z0, R.id.z1, R.id.z2, R.id.z3)
        val o = Store.load(c); val np = o.getJSONArray("presets").length()
        var nz = 0
        when (kind) {
            "shifts" -> nz = minOf(4, np)
            "big" -> nz = 3
        }
        v.setViewVisibility(R.id.zones, if (nz > 0) View.VISIBLE else View.GONE)
        for (i in 0 until 4) v.setViewVisibility(zones[i], if (i < nz) View.VISIBLE else View.GONE)
        when {
            kind == "punch" -> v.setOnClickPendingIntent(R.id.img, pi(c, kind, id, 0, "punch"))
            kind == "heat" -> v.setOnClickPendingIntent(R.id.img, openApp(c, "cal", id * 10 + 9))
            kind == "month" -> v.setOnClickPendingIntent(R.id.img, openApp(c, "stats", id * 10 + 9))
            else -> v.setOnClickPendingIntent(R.id.img, openApp(c, "home", id * 10 + 9))
        }
        if (kind == "shifts") for (i in 0 until nz) v.setOnClickPendingIntent(zones[i], pi(c, kind, id, i, "rec", i))
        if (kind == "big") { v.setOnClickPendingIntent(zones[0], pi(c, kind, id, 0, "rec", 0)); v.setOnClickPendingIntent(zones[1], pi(c, kind, id, 1, if (np > 1) "rec" else "open", 1)); v.setOnClickPendingIntent(zones[2], openApp(c, "home", id * 10 + 8)) }
        m.updateAppWidget(id, v)
    }
    fun label(c: Context, k: String): String = when (k) {
        "today" -> L.t(c, "今日工时", "Today's hours"); "punch" -> L.t(c, "一键打卡", "Quick punch"); "month" -> L.t(c, "本月工时", "Month ring")
        "board" -> L.t(c, "工时看板", "Hours board"); "pay" -> L.t(c, "工资预估", "Pay estimate"); "heat" -> L.t(c, "出勤日历", "Attendance heatmap")
        "shifts" -> L.t(c, "班次快捷", "Quick shifts"); else -> L.t(c, "玻璃大卡片", "Glass card") }

    /** 点击：打卡不重复记；班次按钮记当天（已记同一班次则提示） */
    fun handle(c: Context, i: Intent) {
        val op = i.getStringExtra("op"); val kind = i.getStringExtra("kind") ?: ""
        val o = Store.load(c); val ps = o.getJSONArray("presets"); val rec = o.getJSONObject("rec"); val day = Store.today()
        fun toast(s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()
        when (op) {
            "punch" -> {
                if (rec.has(day)) { val r = rec.getJSONObject(day); toast(L.t(c, "今天已记过：${r.optString("name")} ${Store.fmt(Store.hours(r))} 小时", "Already logged today: ${r.optString("name")} ${Store.fmt(Store.hours(r))} h")); return }
                if (ps.length() == 0) return
                val idx = o.optInt("wdef", 0).coerceIn(0, ps.length() - 1); Store.record(c, idx)
                val p = ps.getJSONObject(idx); toast(L.t(c, "已打卡：${p.getString("name")} ${Store.fmt(Store.hours(p))} 小时", "Clocked in: ${p.getString("name")} ${Store.fmt(Store.hours(p))} h"))
            }
            "rec" -> {
                val idx = i.getIntExtra("idx", -1); if (idx !in 0 until ps.length()) return; val p = ps.getJSONObject(idx)
                val cur = rec.optJSONObject(day)
                if (cur != null && cur.optString("name") == p.optString("name")) { toast(L.t(c, "今天已记「${p.getString("name")}」", "\"${p.getString("name")}\" already logged today")); return }
                Store.record(c, idx)
                toast(if (cur != null) L.t(c, "已改为 ${p.getString("name")} ${Store.fmt(Store.hours(p))} 小时", "Changed to ${p.getString("name")} ${Store.fmt(Store.hours(p))} h")
                      else L.t(c, "已记 ${p.getString("name")} ${Store.fmt(Store.hours(p))} 小时", "Logged ${p.getString("name")} ${Store.fmt(Store.hours(p))} h"))
            }
        }
    }

    fun scheduleMidnight(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val t = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 20); set(Calendar.MILLISECOND, 0) }
        val p = PendingIntent.getBroadcast(c, 8, Intent(c, AutoReceiver::class.java).setAction(MIDNIGHT), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try { am.setAndAllowWhileIdle(AlarmManager.RTC, t.timeInMillis, p) } catch (_: Throwable) { am.set(AlarmManager.RTC, t.timeInMillis, p) }
    }

    fun pin(c: Context, kind: String): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        val m = c.getSystemService(AppWidgetManager::class.java) ?: return false
        if (!m.isRequestPinAppWidgetSupported) return false
        val cls: Class<*> = if (kind == "list") PresetWidget::class.java else (CLS[kind] ?: return false)
        return m.requestPinAppWidget(ComponentName(c, cls), null, null)
    }
    fun installed(c: Context): JSONObject { val m = AppWidgetManager.getInstance(c); val o = JSONObject(); for ((k, cls) in CLS) o.put(k, m.getAppWidgetIds(ComponentName(c, cls)).size); return o }
}
