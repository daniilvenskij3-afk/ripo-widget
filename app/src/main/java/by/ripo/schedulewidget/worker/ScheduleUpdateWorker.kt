package by.ripo.schedulewidget.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import by.ripo.schedulewidget.data.PrefsManager
import by.ripo.schedulewidget.data.ScheduleRepository
import by.ripo.schedulewidget.widget.ScheduleWidgetProvider
import java.util.concurrent.TimeUnit

class ScheduleUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PrefsManager(applicationContext)
        val repo = ScheduleRepository()
        val result = repo.fetchAndParse(prefs.groupNumber)

        if (result.error == null) {
            prefs.saveSchedule(result)
            ScheduleWidgetProvider.notifyAllWidgets(applicationContext)
            return Result.success()
        }

        // Сохраняем ошибку только если ещё нет кэшированного расписания
        if (prefs.loadSchedule() == null) {
            prefs.saveSchedule(result)
            ScheduleWidgetProvider.notifyAllWidgets(applicationContext)
        }
        return Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "ripo_schedule_periodic_sync"
        private const val ONE_TIME_WORK_NAME = "ripo_schedule_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<ScheduleUpdateWorker>(
                2, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun triggerImmediate(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<ScheduleUpdateWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
