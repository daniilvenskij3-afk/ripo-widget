package by.ripo.schedulewidget.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("ripo_schedule_prefs", Context.MODE_PRIVATE)

    var groupNumber: String
        get() = prefs.getString(KEY_GROUP, "491") ?: "491"
        set(value) = prefs.edit().putString(KEY_GROUP, value.trim().ifEmpty { "491" }).apply()

    fun saveSchedule(schedule: GroupSchedule) {
        val root = JSONObject().apply {
            put("group", schedule.group)
            put("dateTitle", schedule.dateTitle)
            put("pdfUrl", schedule.pdfUrl)
            put("updatedAt", schedule.updatedAt)
            put("error", schedule.error ?: JSONObject.NULL)
            val arr = JSONArray()
            schedule.lessons.forEach { item ->
                arr.put(JSONObject().apply {
                    put("number", item.number)
                    put("subject", item.subject)
                    put("room", item.room)
                    put("teacher", item.teacher)
                })
            }
            put("lessons", arr)
        }
        prefs.edit().putString(KEY_LAST_SCHEDULE, root.toString()).apply()
    }

    fun loadSchedule(): GroupSchedule? {
        val raw = prefs.getString(KEY_LAST_SCHEDULE, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("lessons") ?: JSONArray()
            val list = mutableListOf<LessonItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    LessonItem(
                        number = obj.optString("number", ""),
                        subject = obj.optString("subject", ""),
                        room = obj.optString("room", ""),
                        teacher = obj.optString("teacher", "")
                    )
                )
            }
            val err = if (root.isNull("error")) null else root.optString("error")
            GroupSchedule(
                group = root.optString("group", groupNumber),
                dateTitle = root.optString("dateTitle", ""),
                pdfUrl = root.optString("pdfUrl", ""),
                updatedAt = root.optString("updatedAt", ""),
                lessons = list,
                error = err
            )
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val KEY_GROUP = "group_number"
        private const val KEY_LAST_SCHEDULE = "last_schedule_json"
    }
}
