package by.ripo.schedulewidget.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import by.ripo.schedulewidget.R
import by.ripo.schedulewidget.data.PrefsManager
import by.ripo.schedulewidget.data.ScheduleRepository
import by.ripo.schedulewidget.widget.ScheduleWidgetProvider
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var groupInput: EditText
    private lateinit var statusText: TextView
    private lateinit var scheduleText: TextView
    private lateinit var refreshBtn: Button
    private lateinit var saveGroupBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)
        groupInput = findViewById(R.id.edit_group)
        statusText = findViewById(R.id.text_status)
        scheduleText = findViewById(R.id.text_schedule)
        refreshBtn = findViewById(R.id.btn_refresh)
        saveGroupBtn = findViewById(R.id.btn_save_group)

        groupInput.setText(prefs.groupNumber)
        renderCached()

        saveGroupBtn.setOnClickListener {
            val newGroup = groupInput.text.toString().trim()
            if (newGroup.isEmpty()) {
                Toast.makeText(this, "Введите номер группы", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.groupNumber = newGroup
            refreshSchedule()
        }

        refreshBtn.setOnClickListener {
            refreshSchedule()
        }

        if (prefs.loadSchedule() == null) {
            refreshSchedule()
        }
    }

    private fun renderCached() {
        val schedule = prefs.loadSchedule()
        if (schedule == null) {
            statusText.text = "Нажмите «Обновить» для загрузки расписания"
            scheduleText.text = ""
            return
        }
        statusText.text = buildString {
            append("Группа ${schedule.group} • ${schedule.dateTitle}")
            if (schedule.updatedAt.isNotEmpty()) append("\nОбновлено: ${schedule.updatedAt}")
            if (schedule.error != null) append("\nОшибка: ${schedule.error}")
        }
        scheduleText.text = if (schedule.lessons.isEmpty()) {
            "Занятий не найдено"
        } else {
            schedule.lessons.joinToString("\n") { item ->
                val room = if (item.room.isNotEmpty()) " (каб. ${item.room})" else ""
                val teacher = if (item.teacher.isNotEmpty()) " — ${item.teacher}" else ""
                "${item.number}. ${item.subject}$room$teacher"
            }
        }
    }

    private fun refreshSchedule() {
        refreshBtn.isEnabled = false
        statusText.text = "Загрузка расписания с college-ripo.by..."
        val group = prefs.groupNumber
        thread {
            val result = ScheduleRepository().fetchAndParse(group)
            prefs.saveSchedule(result)
            runOnUiThread {
                refreshBtn.isEnabled = true
                ScheduleWidgetProvider.notifyAllWidgets(this)
                renderCached()
            }
        }
    }
}
