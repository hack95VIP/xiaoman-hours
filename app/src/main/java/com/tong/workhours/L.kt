package com.tong.workhours

import android.content.Context
import java.util.Locale

/** 原生端文案语言：跟随 App 内设置（D.lang = system / zh / en） */
object L {
    fun en(c: Context): Boolean = when (try { Store.load(c).optString("lang", "system") } catch (_: Throwable) { "system" }) {
        "en" -> true; "zh" -> false
        else -> !Locale.getDefault().language.startsWith("zh")
    }
    fun t(c: Context, zh: String, en: String) = if (en(c)) en else zh
}
