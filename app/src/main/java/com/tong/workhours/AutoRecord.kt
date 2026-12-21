package com.tong.workhours

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/** 自动记工时：每天 23:59:59 用设为「自动」的班次记当天工时（已有记录则不覆盖） */
object AutoRecord {
    const val ACT = "com.tong.workhours.AUTO_RECORD"
    fun autoIndex(o: JSONObject): Int { val a = o.getJSONArray("presets"); for (i in 0 until a.length()) if (a.getJSONObject(i).optBoolean("auto")) return i; return -1 }
    fun nextFire(now: Calendar = Calendar.getInstance()): Calendar {
        val c = now.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, 23); c.set(Calendar.MINUTE, 59); c.set(Calendar.SECOND, 59); c.set(Calendar.MILLISECOND, 0)
        if (!c.after(now)) c.add(Calendar.DAY_OF_MONTH, 1)
        return c
    }
    fun canExact(c: Context): Boolean = Build.VERSION.SDK_INT < 31 || (c.getSystemService(AlarmManager::class.java)).canScheduleExactAlarms()
    private fun pi(c: Context, day: String?): PendingIntent {
        val i = Intent(c, AutoReceiver::class.java).setAction(ACT); if (day != null) i.putExtra("day", day)
        return PendingIntent.getBroadcast(c, 7, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val o = Store.load(c)
        if (autoIndex(o) < 0) { am.cancel(pi(c, null)); return }
        val t = nextFire()
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(t.time)
        val p = pi(c, day)
        try {
            if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.timeInMillis, p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.timeInMillis, p)
        } catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.timeInMillis, p) }
    }
    /** 返回 true 表示写入了记录 */
    fun fire(c: Context, day: String): Boolean {
        val o = Store.load(c); val i = autoIndex(o); if (i < 0) return false
        val rec = o.getJSONObject("rec"); if (rec.has(day)) return false
        rec.put(day, JSONObject(o.getJSONArray("presets").getJSONObject(i).toString()).apply { remove("auto"); put("autoRec", true) })
        Store.save(c, o); return true
    }
}

class AutoReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == AutoRecord.ACT) {
            val day = i.getStringExtra("day") ?: Store.today()
            AutoRecord.fire(c, day)
        }
        Widgets.scheduleMidnight(c)
        AutoRecord.schedule(c) // 触发后/开机/改时间/改时区 都重新排程
        PresetWidget.refreshAll(c)
    }
}
