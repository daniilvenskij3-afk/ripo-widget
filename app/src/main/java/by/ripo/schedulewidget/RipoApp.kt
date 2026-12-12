package by.ripo.schedulewidget

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import by.ripo.schedulewidget.worker.ScheduleUpdateWorker

class RipoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        ScheduleUpdateWorker.schedulePeriodic(this)
    }
}
