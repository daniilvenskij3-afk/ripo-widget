package by.ripo.schedulewidget.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import by.ripo.schedulewidget.R
import by.ripo.schedulewidget.data.LessonItem
import by.ripo.schedulewidget.data.PrefsManager

class ScheduleWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return ScheduleRemoteViewsFactory(applicationContext)
    }
}

class ScheduleRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<LessonItem> = emptyList()

    override fun onCreate() {
        loadItems()
    }

    override fun onDataSetChanged() {
        loadItems()
    }

    private fun loadItems() {
        val schedule = PrefsManager(context).loadSchedule()
        items = schedule?.lessons ?: emptyList()
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val item = items[position]
        val views = RemoteViews(context.packageName, R.layout.widget_schedule_item)
        views.setTextViewText(R.id.item_lesson_number, item.number.ifEmpty { "•" })
        views.setTextViewText(R.id.item_subject, item.subject)

        val details = buildString {
            if (item.room.isNotEmpty()) append("каб. ${item.room}")
            if (item.teacher.isNotEmpty()) {
                if (isNotEmpty()) append(" • ")
                append(item.teacher)
            }
        }
        views.setTextViewText(R.id.item_details, details)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
