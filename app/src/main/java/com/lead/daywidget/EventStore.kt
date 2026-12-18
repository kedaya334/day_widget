package com.lead.daywidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 数据层：事件存 SharedPreferences（按日期存 JSON 数组），视图状态（当前查看的月份 / 选中的日期）也存这里。
 * 无数据库、无网络，读写都是毫秒级，保证小组件"反应迅速"。
 */
object EventStore {

    private const val PREFS = "day_widget_store"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ---------- 事件 ----------

    /** 返回某日期的全部事件：Pair(标题, 备注) */
    fun events(ctx: Context, date: String): List<Pair<String, String>> {
        val arr = JSONArray(sp(ctx).getString("ev_$date", "[]") ?: "[]")
        val list = ArrayList<Pair<String, String>>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(o.optString("t") to o.optString("n"))
        }
        return list
    }

    /** 保存事件：index >= 0 为修改第 index 条，-1 为追加新条目 */
    fun save(ctx: Context, date: String, index: Int, title: String, note: String) {
        val arr = JSONArray(sp(ctx).getString("ev_$date", "[]") ?: "[]")
        val o = JSONObject().put("t", title).put("n", note)
        if (index in 0 until arr.length()) arr.put(index, o) else arr.put(o)
        sp(ctx).edit().putString("ev_$date", arr.toString()).apply()
    }

    fun delete(ctx: Context, date: String, index: Int) {
        val arr = JSONArray(sp(ctx).getString("ev_$date", "[]") ?: "[]")
        if (index in 0 until arr.length()) {
            val out = JSONArray()
            for (i in 0 until arr.length()) if (i != index) out.put(arr.get(i))
            sp(ctx).edit().putString("ev_$date", out.toString()).apply()
        }
    }

    // ---------- 视图状态（小组件当前显示的月份 / 选中的日期） ----------

    fun viewYear(ctx: Context): Int = sp(ctx).getInt("view_year", LocalDate.now().year)
    fun viewMonth(ctx: Context): Int = sp(ctx).getInt("view_month", LocalDate.now().monthValue)

    fun setView(ctx: Context, year: Int, month: Int) {
        sp(ctx).edit().putInt("view_year", year).putInt("view_month", month).apply()
    }

    fun selDate(ctx: Context): LocalDate =
        runCatching { LocalDate.parse(sp(ctx).getString("sel_date", null)) }
            .getOrDefault(LocalDate.now())

    fun setSelDate(ctx: Context, d: LocalDate) {
        sp(ctx).edit().putString("sel_date", d.toString()).apply()
    }

    /** 该月 6x7 网格的第一格（周一为一周起点） */
    fun gridStartDate(year: Int, month: Int): LocalDate {
        val first = LocalDate.of(year, month, 1)
        return first.minusDays(((first.dayOfWeek.value + 6) % 7).toLong())
    }

    /** 重新渲染桌面上的所有小组件实例 */
    fun refreshAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, CalendarWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            mgr.updateAppWidget(ids, CalendarWidgetProvider.render(ctx))
        }
    }
}
