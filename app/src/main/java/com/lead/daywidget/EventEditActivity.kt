package com.lead.daywidget

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

/**
 * 极简编辑页：只有"事件 + 备注"两栏，保存即写回并立刻刷新桌面小组件。
 * 从桌面点条目进来（修改）或点 ＋ 进来（新增），点完保存马上返回桌面。
 */
class EventEditActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)

        val date = intent.getStringExtra(CalendarWidgetProvider.EXTRA_DATE)
            ?: LocalDate.now().toString()
        val index = intent.getIntExtra(CalendarWidgetProvider.EXTRA_EVENT_INDEX, -1)
        val d = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now())

        val title = findViewById<EditText>(R.id.edit_title)
        val note = findViewById<EditText>(R.id.edit_note)
        val btnDelete = findViewById<Button>(R.id.btn_delete)

        findViewById<TextView>(R.id.date_title).text =
            "${d.year}年${d.monthValue}月${d.dayOfMonth}日 · 共${EventStore.events(this, date).size}条"

        if (index >= 0) {
            val evs = EventStore.events(this, date)
            if (index < evs.size) {
                title.setText(evs[index].first)
                note.setText(evs[index].second)
            }
            btnDelete.visibility = View.VISIBLE
        } else {
            btnDelete.visibility = View.GONE
        }

        btnDelete.setOnClickListener {
            EventStore.delete(this, date, index)
            EventStore.refreshAll(this)
            Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show()
            finish()
        }

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            val t = title.text.toString().trim()
            if (t.isEmpty()) {
                Toast.makeText(this, "请填写事件内容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            EventStore.save(this, date, index, t, note.text.toString().trim())
            EventStore.refreshAll(this)
            finish()
        }
    }
}
