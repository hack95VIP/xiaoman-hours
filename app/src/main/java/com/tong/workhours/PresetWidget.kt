package com.tong.workhours

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import android.widget.Toast

class PresetWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { for (id in ids) m.updateAppWidget(id, build(c, id)) }
    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        if (i.action != ACT) return
        val idx = i.getIntExtra("idx", -1)
        val o = Store.load(c); val ps = o.getJSONArray("presets"); if (idx !in 0 until ps.length()) return
        val p = ps.getJSONObject(idx)
        when (i.getStringExtra("op")) {
            "plus" -> { p.put("adj", p.optDouble("adj") + 0.5); Store.save(c, o) }
            "minus" -> { p.put("adj", p.optDouble("adj") - 0.5); Store.save(c, o) }
            "rec" -> { Store.record(c, idx); Toast.makeText(c, L.t(c, "已记 ${p.getString("name")} ${Store.fmt(Store.hours(p))} 小时", "Logged ${p.getString("name")} ${Store.fmt(Store.hours(p))} h"), Toast.LENGTH_SHORT).show() }
        }
    }
    companion object {
        const val ACT = "com.tong.workhours.WIDGET"
        fun isLight(c: Context, th: String) = th == "light" || (th == "system" && (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES)
        fun refreshAll(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, PresetWidget::class.java))
            for (id in ids) m.updateAppWidget(id, build(c, id))
            if (ids.isNotEmpty()) @Suppress("DEPRECATION") m.notifyAppWidgetViewDataChanged(ids, R.id.grid)
            try { Widgets.refreshAll(c) } catch (_: Throwable) {}
        }
        fun build(c: Context, wid: Int): RemoteViews {
            val o = Store.load(c); val light = isLight(c, o.optString("theme"))
            val v = RemoteViews(c.packageName, R.layout.widget)
            val alpha = (255 * (1.0 - o.optInt("transp", 60) / 100.0 * 0.8)).toInt().coerceIn(40, 255)
            v.setImageViewResource(R.id.bg, if (light) R.drawable.w_bg_light else R.drawable.w_bg_dark)
            v.setInt(R.id.bg, "setImageAlpha", alpha)
            v.setTextViewText(R.id.title, L.t(c, "一键记工时", "Quick clock-in")); v.setTextViewText(R.id.empty, L.t(c, "打开 App 添加班次", "Open the app to add shifts"))
            v.setTextColor(R.id.title, if (light) 0xFF15201B.toInt() else -1)
            val rec = o.getJSONObject("rec").optJSONObject(Store.today())
            v.setTextViewText(R.id.today, if (rec != null) L.t(c, "今日", "Today") + " ${rec.optString("name")} ${Store.fmt(Store.hours(rec))}h ✓" else L.t(c, "今日未记", "Not logged today"))
            val svc = Intent(c, WidgetService::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)
            svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
            @Suppress("DEPRECATION") v.setRemoteAdapter(R.id.grid, svc)
            v.setEmptyView(R.id.grid, R.id.empty)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            v.setPendingIntentTemplate(R.id.grid, PendingIntent.getBroadcast(c, 0, Intent(c, PresetWidget::class.java).setAction(ACT), flags))
            v.setOnClickPendingIntent(R.id.title, PendingIntent.getActivity(c, 99, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            return v
        }
    }
}

class WidgetService : RemoteViewsService() {
    override fun onGetViewFactory(i: Intent): RemoteViewsFactory = object : RemoteViewsFactory {
        var ps = org.json.JSONArray(); var light = false
        override fun onCreate() {}
        override fun onDataSetChanged() { val o = Store.load(applicationContext); ps = o.getJSONArray("presets"); light = PresetWidget.isLight(applicationContext, o.optString("theme")) }
        override fun onDestroy() {}
        override fun getCount() = ps.length()
        override fun getViewAt(k: Int): RemoteViews {
            val v = RemoteViews(packageName, R.layout.widget_item)
            if (k >= ps.length()) return v
            val p = ps.getJSONObject(k); val a = p.optDouble("adj")
            val fg = if (light) 0xFF15201B.toInt() else -1; val fg2 = if (light) 0x9915201B.toInt() else 0x99FFFFFF.toInt()
            v.setInt(R.id.cell, "setBackgroundResource", if (light) R.drawable.w_cell_light else R.drawable.w_cell_dark)
            v.setTextViewText(R.id.n, p.getString("name")); v.setTextColor(R.id.n, fg)
            v.setTextViewText(R.id.t, "${p.getString("s")}-${p.getString("e")}"); v.setTextColor(R.id.t, fg2)
            v.setTextViewText(R.id.a, (if (a >= 0) "+" else "") + Store.fmt(a) + "h"); v.setTextColor(R.id.a, fg)
            v.setTextColor(R.id.m, fg); v.setTextColor(R.id.p, fg)
            fun fi(op: String) = Intent().putExtra("idx", k).putExtra("op", op)
            v.setOnClickFillInIntent(R.id.n, fi("rec")); v.setOnClickFillInIntent(R.id.t, fi("rec"))
            v.setOnClickFillInIntent(R.id.m, fi("minus")); v.setOnClickFillInIntent(R.id.p, fi("plus"))
            return v
        }
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(k: Int) = k.toLong()
        override fun hasStableIds() = false
    }
}
