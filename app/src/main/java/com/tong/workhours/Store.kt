package com.tong.workhours

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

object Store {
    private const val P = "wh"
    fun load(c: Context): JSONObject {
        val s = c.getSharedPreferences(P, 0).getString("data", null)
        val o = try { if (s != null) JSONObject(s) else JSONObject() } catch (e: Exception) { JSONObject() }
        if (!o.has("theme")) o.put("theme", "dark")
        if (!o.has("transp")) o.put("transp", 60)
        if (!o.has("meal")) o.put("meal", 1.0)
        if (!o.has("rec")) o.put("rec", JSONObject())
        if (!o.has("presets")) {
            val a = JSONArray()
            fun p(n: String, s: String, e: String, m: Double) = a.put(JSONObject().put("name", n).put("s", s).put("e", e).put("meal", m).put("adj", 0.0))
            p("白班", "08:00", "17:30", 1.0); p("早班", "07:00", "15:00", 0.5); p("晚班", "20:00", "05:00", 1.0); p("半天", "08:00", "12:00", 0.0)
            o.put("presets", a)
        }
        return o
    }
    fun save(c: Context, o: JSONObject) {
        c.getSharedPreferences(P, 0).edit().putString("data", o.toString()).apply()
        PresetWidget.refreshAll(c)
        AutoRecord.schedule(c)
    }
    fun mins(t: String): Int { val p = t.split(":"); return p[0].toInt() * 60 + p[1].toInt() }
    fun hours(r: JSONObject): Double {
        var d = mins(r.getString("e")) - mins(r.getString("s")); if (d <= 0) d += 1440
        return d / 60.0 - r.optDouble("meal", 0.0) + r.optDouble("adj", 0.0)
    }
    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun fmt(h: Double): String = if (h % 1.0 == 0.0) h.toInt().toString() else String.format(Locale.US, "%.1f", h)
    fun record(c: Context, idx: Int, day: String = today()) {
        val o = load(c); val p = o.getJSONArray("presets").getJSONObject(idx)
        o.getJSONObject("rec").put(day, JSONObject(p.toString()).apply { remove("auto") })
        save(c, o)
    }
}
