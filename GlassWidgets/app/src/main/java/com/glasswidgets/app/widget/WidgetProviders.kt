package com.glasswidgets.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.glasswidgets.app.data.WidgetPreferences

class DigitalClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateDigitalClock(context)
    }
}

class AnalogClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateAnalogClock(context)
    }
}

class PhotoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updatePhotoWidget(context)
    }
}

class SlideshowWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateSlideshowWidget(context)
        WidgetScheduler.scheduleSlideshow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_SLIDESHOW_NEXT -> {
                WidgetPreferences.stepSlideshow(context, 1)
                WidgetUpdater.updateSlideshowWidget(context)
            }
            WidgetUpdater.ACTION_SLIDESHOW_PREV -> {
                WidgetPreferences.stepSlideshow(context, -1)
                WidgetUpdater.updateSlideshowWidget(context)
            }
        }
    }
}

class DayCounterWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateDayCounterWidget(context)
        WidgetScheduler.schedulePeriodicRefresh(context)
    }
}

class NotesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateNotesWidget(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdater.ACTION_TOGGLE_NOTE) {
            val idx = intent.getIntExtra(WidgetUpdater.EXTRA_NOTE_INDEX, -1)
            if (idx >= 0) {
                WidgetPreferences.toggleNote(context, idx)
                WidgetUpdater.updateNotesWidget(context)
            }
        }
    }
}

class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateCalendarWidget(context)
        WidgetScheduler.schedulePeriodicRefresh(context)
    }
}

class SystemWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateSystemWidget(context)
        WidgetScheduler.schedulePeriodicRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_REFRESH_SYSTEM,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED -> {
                WidgetUpdater.updateSystemWidget(context)
            }
        }
    }
}

class QuoteWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateQuoteWidget(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdater.ACTION_NEXT_QUOTE) {
            WidgetPreferences.advanceQuote(context)
            WidgetUpdater.updateQuoteWidget(context)
        }
    }
}

class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateWeatherWidget(context)
        WidgetScheduler.enqueueWeatherSyncNow(context)
        WidgetScheduler.schedulePeriodicRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdater.ACTION_REFRESH_WEATHER) {
            WidgetScheduler.enqueueWeatherSyncNow(context)
        }
    }
}

class HabitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateHabitWidget(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_HABIT_INC -> {
                WidgetPreferences.adjustHabit(context, 1)
                WidgetUpdater.updateHabitWidget(context)
            }
            WidgetUpdater.ACTION_HABIT_DEC -> {
                WidgetPreferences.adjustHabit(context, -1)
                WidgetUpdater.updateHabitWidget(context)
            }
        }
    }
}
