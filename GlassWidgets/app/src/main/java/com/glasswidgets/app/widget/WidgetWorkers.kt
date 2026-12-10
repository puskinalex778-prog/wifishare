package com.glasswidgets.app.widget

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.glasswidgets.app.data.WidgetPreferences
import java.util.concurrent.TimeUnit

class SlideshowWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        WidgetPreferences.advanceSlideshow(applicationContext)
        WidgetUpdater.updateSlideshowWidget(applicationContext)
        return Result.success()
    }
}

class PeriodicWidgetsWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        WidgetUpdater.updateSystemWidget(applicationContext)
        WidgetUpdater.updateCalendarWidget(applicationContext)
        WidgetUpdater.updateDayCounterWidget(applicationContext)
        return Result.success()
    }
}

object WidgetScheduler {
    private const val WORK_SLIDESHOW = "glass_widgets_slideshow_work"
    private const val WORK_PERIODIC = "glass_widgets_periodic_work"

    fun scheduleSlideshow(context: Context) {
        val settings = WidgetPreferences.load(context)
        val intervalMinutes = settings.slideshowIntervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<SlideshowWorker>(intervalMinutes, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_SLIDESHOW,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun schedulePeriodicRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<PeriodicWidgetsWorker>(30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
