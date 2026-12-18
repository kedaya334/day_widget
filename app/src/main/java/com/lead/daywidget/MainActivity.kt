package com.lead.daywidget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import java.time.LocalDate

/**
 * 应用入口：桌面上点「日历待办」图标 = 直接打开今天的编辑页，点完保存即回桌面（点开即用）。
 * 同时让系统认为应用"被打开过"，避免 HyperOS 把小部件过滤掉。
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, EventEditActivity::class.java)
                .putExtra(CalendarWidgetProvider.EXTRA_DATE, LocalDate.now().toString())
                .putExtra(CalendarWidgetProvider.EXTRA_EVENT_INDEX, -1)
        )
        finish()
    }
}
