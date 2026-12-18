package com.lead.daywidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate

/**
 * 桌面小组件：上方日历（42 格），下方选中日期的待办列表。
 * - 不点开也能看：日历 + 当日事件全部由 RemoteViews 直接显示在桌面
 * - 点日期：只切换选中日期，纯本地刷新，瞬时完成
 * - 点事件条目 / ＋：打开轻量编辑页（只有事件、备注两栏）
 */
class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) mgr.updateAppWidget(id, render(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SELECT -> {
                val idx = intent.getIntExtra(EXTRA_INDEX, -1)
                if (idx in 0..41) {
                    val d = EventStore.gridStartDate(
                        EventStore.viewYear(context), EventStore.viewMonth(context)
                    ).plusDays(idx.toLong())
                    EventStore.setSelDate(context, d)
                }
                EventStore.refreshAll(context)
            }
            ACTION_PREV, ACTION_NEXT -> {
                var y = EventStore.viewYear(context)
                var m = EventStore.viewMonth(context)
                if (intent.action == ACTION_PREV) {
                    m--; if (m == 0) { m = 12; y-- }
                } else {
                    m++; if (m == 13) { m = 1; y++ }
                }
                EventStore.setView(context, y, m)
                EventStore.refreshAll(context)
            }
            ACTION_TODAY -> {
                val t = LocalDate.now()
                EventStore.setView(context, t.year, t.monthValue)
                EventStore.setSelDate(context, t)
                EventStore.refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_SELECT = "com.lead.daywidget.SELECT_DAY"
        const val ACTION_PREV = "com.lead.daywidget.PREV_MONTH"
        const val ACTION_NEXT = "com.lead.daywidget.NEXT_MONTH"
        const val ACTION_TODAY = "com.lead.daywidget.GO_TODAY"

        const val EXTRA_INDEX = "extra_index"
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_EVENT_INDEX = "extra_event_index"

        private const val EVENT_ROWS = 8

        // 缓存 42 个日期格子的资源 id，避免每次刷新都反射
        private val cellIds: IntArray by lazy {
            IntArray(42) { i -> R.id::class.java.getDeclaredField("day_$i").getInt(null) }
        }

        fun render(context: Context): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_calendar)
            val today = LocalDate.now()
            val y = EventStore.viewYear(context)
            val m = EventStore.viewMonth(context)
            val sel = EventStore.selDate(context)

            rv.setTextViewText(R.id.month_label, "${y}年${m}月")
            rv.setOnClickPendingIntent(R.id.month_label, piBroadcast(context, 999, ACTION_TODAY, -1))
            rv.setOnClickPendingIntent(R.id.btn_prev, piBroadcast(context, 998, ACTION_PREV, -1))
            rv.setOnClickPendingIntent(R.id.btn_next, piBroadcast(context, 997, ACTION_NEXT, -1))
            rv.setOnClickPendingIntent(R.id.btn_add, piEdit(context, 996, sel.toString(), -1))

            // ---- 日历网格 ----
            val start = EventStore.gridStartDate(y, m)
            for (i in 0 until 42) {
                val d = start.plusDays(i.toLong())
                val inMonth = d.monthValue == m && d.year == y
                val hasEvents = EventStore.events(context, d.toString()).isNotEmpty()
                val id = cellIds[i]

                rv.setTextViewText(id, d.dayOfMonth.toString())
                if (d == today) {
                    rv.setTextColor(id, Color.WHITE)
                    rv.setInt(id, "setBackgroundResource", R.drawable.cell_today)
                } else {
                    rv.setTextColor(
                        id,
                        when {
                            hasEvents && inMonth -> 0xFFE65100.toInt() // 有待办：橙色
                            inMonth -> 0xFF333333.toInt()
                            else -> 0xFFBBBBBB.toInt()                  // 非本月：浅灰
                        }
                    )
                    rv.setInt(id, "setBackgroundResource", R.drawable.cell_clear)
                }
                rv.setOnClickPendingIntent(id, piBroadcast(context, 100 + i, ACTION_SELECT, i))
            }

            // ---- 待办列表 ----
            val evs = EventStore.events(context, sel.toString())
            for (i in 0 until EVENT_ROWS) {
                val id = eventId(i)
                if (i < evs.size) {
                    val (t, n) = evs[i]
                    rv.setTextViewText(id, if (n.isBlank()) "•  $t" else "•  $t｜$n")
                    rv.setViewVisibility(id, View.VISIBLE)
                    rv.setOnClickPendingIntent(id, piEdit(context, 200 + i, sel.toString(), i))
                } else if (i == 0) {
                    rv.setTextViewText(id, "这一天还没有待办，点右上角 ＋ 添加")
                    rv.setTextColor(id, 0xFF999999.toInt())
                    rv.setViewVisibility(id, View.VISIBLE)
                    rv.setOnClickPendingIntent(id, piEdit(context, 200, sel.toString(), -1))
                } else {
                    rv.setTextViewText(id, "")
                    rv.setViewVisibility(id, View.INVISIBLE)
                    rv.setOnClickPendingIntent(id, null)
                }
            }
            if (evs.size > EVENT_ROWS) {
                val id = eventId(EVENT_ROWS - 1)
                rv.setTextViewText(id, "…还有 ${evs.size - EVENT_ROWS + 1} 条，点此继续查看")
                rv.setViewVisibility(id, View.VISIBLE)
                rv.setOnClickPendingIntent(id, piEdit(context, 299, sel.toString(), EVENT_ROWS - 1))
            }
            return rv
        }

        private fun eventId(i: Int): Int =
            R.id::class.java.getDeclaredField("event_$i").getInt(null)

        private fun piBroadcast(ctx: Context, code: Int, action: String, index: Int): PendingIntent {
            val intent = Intent(ctx, CalendarWidgetProvider::class.java).setAction(action)
            if (index >= 0) intent.putExtra(EXTRA_INDEX, index)
            return PendingIntent.getBroadcast(
                ctx, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun piEdit(ctx: Context, code: Int, date: String, eventIndex: Int): PendingIntent {
            val intent = Intent(ctx, EventEditActivity::class.java)
                .putExtra(EXTRA_DATE, date)
                .putExtra(EXTRA_EVENT_INDEX, eventIndex)
            return PendingIntent.getActivity(
                ctx, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
