package by.ripo.schedulewidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import by.ripo.schedulewidget.R
import by.ripo.schedulewidget.data.PrefsManager
import by.ripo.schedulewidget.ui.MainActivity
import by.ripo.schedulewidget.worker.ScheduleUpdateWorker

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        ScheduleUpdateWorker.triggerImmediate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            ScheduleUpdateWorker.triggerImmediate(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "by.ripo.schedulewidget.ACTION_REFRESH"

        fun notifyAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateAppWidget(context, manager, id)
                }
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list_view)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = PrefsManager(context)
            val schedule = prefs.loadSchedule()
            val group = prefs.groupNumber

            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            views.setTextViewText(R.id.widget_group_title, "Группа $group")

            val dateText = when {
                schedule == null -> "Загрузка..."
                schedule.dateTitle.isNotEmpty() -> schedule.dateTitle
                else -> "Расписание"
            }
            views.setTextViewText(R.id.widget_date_title, dateText)

            val updatedText = if (schedule != null && schedule.updatedAt.isNotEmpty()) {
                "Обновлено: ${schedule.updatedAt}"
            } else {
                "Автообновление активно"
            }
            views.setTextViewText(R.id.widget_updated_at, updatedText)

            if (schedule != null && schedule.error != null && schedule.lessons.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
                views.setTextViewText(R.id.widget_empty_view, schedule.error)
            } else if (schedule != null && schedule.lessons.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
                views.setTextViewText(R.id.widget_empty_view, "Занятий для группы $group не найдено")
            } else {
                views.setViewVisibility(R.id.widget_empty_view, View.GONE)
            }

            val serviceIntent = Intent(context, ScheduleWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.widget_list_view, serviceIntent)
            views.setEmptyView(R.id.widget_list_view, R.id.widget_empty_view)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPending = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header_container, openAppPending)

            val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
