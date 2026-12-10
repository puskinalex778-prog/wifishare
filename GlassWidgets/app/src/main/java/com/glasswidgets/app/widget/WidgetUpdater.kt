package com.glasswidgets.app.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.glasswidgets.app.MainActivity
import com.glasswidgets.app.R
import com.glasswidgets.app.data.WeatherService
import com.glasswidgets.app.data.WidgetKind
import com.glasswidgets.app.data.WidgetPreferences
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

object WidgetUpdater {

    const val ACTION_SLIDESHOW_NEXT = "com.glasswidgets.app.ACTION_SLIDESHOW_NEXT"
    const val ACTION_SLIDESHOW_PREV = "com.glasswidgets.app.ACTION_SLIDESHOW_PREV"
    const val ACTION_TOGGLE_NOTE = "com.glasswidgets.app.ACTION_TOGGLE_NOTE"
    const val EXTRA_NOTE_INDEX = "note_index"
    const val ACTION_REFRESH_SYSTEM = "com.glasswidgets.app.ACTION_REFRESH_SYSTEM"
    const val ACTION_NEXT_QUOTE = "com.glasswidgets.app.ACTION_NEXT_QUOTE"
    const val ACTION_REFRESH_WEATHER = "com.glasswidgets.app.ACTION_REFRESH_WEATHER"
    const val ACTION_HABIT_INC = "com.glasswidgets.app.ACTION_HABIT_INC"
    const val ACTION_HABIT_DEC = "com.glasswidgets.app.ACTION_HABIT_DEC"

    fun updateAllWidgets(context: Context) {
        updateDigitalClock(context)
        updateAnalogClock(context)
        updatePhotoWidget(context)
        updateSlideshowWidget(context)
        updateDayCounterWidget(context)
        updateNotesWidget(context)
        updateCalendarWidget(context)
        updateSystemWidget(context)
        updateQuoteWidget(context)
        updateWeatherWidget(context)
        updateHabitWidget(context)
    }

    fun requestPinWidget(context: Context, providerClass: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClass)
        return try {
            manager.requestPinAppWidget(provider, null, null)
        } catch (_: Exception) {
            false
        }
    }

    fun resolveWidgetKindForId(context: Context, appWidgetId: Int): WidgetKind? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId) ?: return null
        return when (info.provider.className) {
            DigitalClockWidgetProvider::class.java.name -> WidgetKind.DIGITAL_CLOCK
            AnalogClockWidgetProvider::class.java.name -> WidgetKind.ANALOG_CLOCK
            PhotoWidgetProvider::class.java.name -> WidgetKind.PHOTO
            SlideshowWidgetProvider::class.java.name -> WidgetKind.SLIDESHOW
            DayCounterWidgetProvider::class.java.name -> WidgetKind.DAY_COUNTER
            NotesWidgetProvider::class.java.name -> WidgetKind.NOTES
            CalendarWidgetProvider::class.java.name -> WidgetKind.CALENDAR
            SystemWidgetProvider::class.java.name -> WidgetKind.SYSTEM
            QuoteWidgetProvider::class.java.name -> WidgetKind.QUOTE
            WeatherWidgetProvider::class.java.name -> WidgetKind.WEATHER
            HabitWidgetProvider::class.java.name -> WidgetKind.HABIT
            else -> null
        }
    }

    private fun openWidgetEditorPendingIntent(
        context: Context,
        requestCode: Int,
        kind: WidgetKind
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_widget", kind.id)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun updateDigitalClock(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, DigitalClockWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(560, 260, colors)

        val fmt24 = if (settings.clockShowSeconds) "HH:mm:ss" else "HH:mm"
        val fmt12 = if (settings.clockShowSeconds) "hh:mm:ss a" else "hh:mm a"

        val views = RemoteViews(context.packageName, R.layout.widget_digital_clock).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            val lbl = settings.clockLabel.trim()
            if (lbl.isEmpty()) {
                setViewVisibility(R.id.tv_clock_label, View.GONE)
            } else {
                setViewVisibility(R.id.tv_clock_label, View.VISIBLE)
                setTextViewText(R.id.tv_clock_label, lbl.uppercase(Locale.getDefault()))
                setTextColor(R.id.tv_clock_label, colors.accentArgb)
            }

            if (settings.clockUse24Hour) {
                setCharSequence(R.id.tc_time, "setFormat12Hour", fmt24)
                setCharSequence(R.id.tc_time, "setFormat24Hour", fmt24)
            } else {
                setCharSequence(R.id.tc_time, "setFormat12Hour", fmt12)
                setCharSequence(R.id.tc_time, "setFormat24Hour", fmt12)
            }
            setTextViewTextSize(R.id.tc_time, TypedValue.COMPLEX_UNIT_SP, settings.clockFontSizeSp.coerceIn(32f, 60f))
            setTextColor(R.id.tc_time, Color.WHITE)

            if (settings.clockShowDate) {
                setViewVisibility(R.id.tc_date, View.VISIBLE)
                setTextColor(R.id.tc_date, GlassBitmapRenderer.blendWithAlpha(colors.secondaryArgb, 235))
            } else {
                setViewVisibility(R.id.tc_date, View.GONE)
            }
            setOnClickPendingIntent(R.id.widget_root, openWidgetEditorPendingIntent(context, 101, WidgetKind.DIGITAL_CLOCK))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateAnalogClock(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, AnalogClockWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(360, 360, colors)

        val views = RemoteViews(context.packageName, R.layout.widget_analog_clock).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setOnClickPendingIntent(R.id.widget_root, openWidgetEditorPendingIntent(context, 102, WidgetKind.ANALOG_CLOCK))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updatePhotoWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val photoBmp = GlassBitmapRenderer.renderShapedPhoto(
            photoPath = settings.staticPhotoPath,
            shape = settings.photoShape,
            caption = settings.photoCaption,
            colors = colors,
            dimPercent = settings.photoDimPercent,
            sizePx = 520
        )

        val views = RemoteViews(context.packageName, R.layout.widget_photo).apply {
            setImageViewBitmap(R.id.iv_photo, photoBmp)
            setOnClickPendingIntent(R.id.widget_root, openWidgetEditorPendingIntent(context, 103, WidgetKind.PHOTO))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateSlideshowWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SlideshowWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val list = settings.slideshowPaths
        val currentIdx = if (list.isNotEmpty()) settings.slideshowIndex.coerceIn(0, list.lastIndex) else 0
        val currentPath = list.getOrNull(currentIdx)

        val photoBmp = GlassBitmapRenderer.renderShapedPhoto(
            photoPath = currentPath,
            shape = settings.photoShape,
            caption = "",
            colors = colors,
            dimPercent = settings.photoDimPercent,
            sizePx = 540
        )

        val nextPi = PendingIntent.getBroadcast(
            context,
            204,
            Intent(context, SlideshowWidgetProvider::class.java).apply { action = ACTION_SLIDESHOW_NEXT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val prevPi = PendingIntent.getBroadcast(
            context,
            205,
            Intent(context, SlideshowWidgetProvider::class.java).apply { action = ACTION_SLIDESHOW_PREV },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_slideshow).apply {
            setImageViewBitmap(R.id.iv_slideshow_photo, photoBmp)
            if (list.isNotEmpty()) {
                setViewVisibility(R.id.tv_slideshow_badge, View.VISIBLE)
                setViewVisibility(R.id.btn_slideshow_prev, View.VISIBLE)
                setViewVisibility(R.id.btn_slideshow_next, View.VISIBLE)
                setTextViewText(R.id.tv_slideshow_badge, "${currentIdx + 1} / ${list.size}")
                setTextColor(R.id.tv_slideshow_badge, colors.accentArgb)
                setOnClickPendingIntent(R.id.btn_slideshow_next, nextPi)
                setOnClickPendingIntent(R.id.btn_slideshow_prev, prevPi)
                setOnClickPendingIntent(R.id.iv_slideshow_photo, nextPi)
                setOnClickPendingIntent(R.id.tv_slideshow_badge, openWidgetEditorPendingIntent(context, 104, WidgetKind.SLIDESHOW))
            } else {
                setViewVisibility(R.id.btn_slideshow_prev, View.GONE)
                setViewVisibility(R.id.btn_slideshow_next, View.GONE)
                setTextViewText(R.id.tv_slideshow_badge, "Выбрать фото")
                setTextColor(R.id.tv_slideshow_badge, colors.accentArgb)
                val openEditor = openWidgetEditorPendingIntent(context, 104, WidgetKind.SLIDESHOW)
                setOnClickPendingIntent(R.id.widget_root, openEditor)
                setOnClickPendingIntent(R.id.iv_slideshow_photo, openEditor)
            }
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateDayCounterWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, DayCounterWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(480, 260, colors)

        val today = LocalDate.now()
        val targetDate = try {
            LocalDate.parse(settings.counterDateIso)
        } catch (_: Exception) {
            today.plusDays(30)
        }
        val diff = ChronoUnit.DAYS.between(today, targetDate)
        val displayDays = if (settings.counterCountUp) abs(ChronoUnit.DAYS.between(targetDate, today)) else diff.coerceAtLeast(0)
        val dateFormatted = targetDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        val subtitle = if (settings.counterCountUp) {
            "${pluralDays(displayDays)} прошло • с $dateFormatted"
        } else {
            if (diff < 0) "Событие прошло • $dateFormatted"
            else "${pluralDays(displayDays)} осталось • $dateFormatted"
        }

        val views = RemoteViews(context.packageName, R.layout.widget_day_counter).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextViewText(R.id.tv_counter_title, settings.counterTitle.ifBlank { "Событие" })
            setTextViewText(R.id.tv_counter_days, displayDays.toString())
            setTextColor(R.id.tv_counter_days, colors.accentArgb)
            setTextViewText(R.id.tv_counter_sub, subtitle)
            setOnClickPendingIntent(R.id.widget_root, openWidgetEditorPendingIntent(context, 105, WidgetKind.DAY_COUNTER))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateNotesWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, NotesWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(560, 420, colors)
        val notes = settings.notes
        val doneCount = notes.count { it.done }

        val rowIds = intArrayOf(
            R.id.tv_note_0,
            R.id.tv_note_1,
            R.id.tv_note_2,
            R.id.tv_note_3,
            R.id.tv_note_4
        )
        val openEditor = openWidgetEditorPendingIntent(context, 106, WidgetKind.NOTES)

        val views = RemoteViews(context.packageName, R.layout.widget_notes).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextViewText(R.id.tv_notes_header, "Заметки • $doneCount/${notes.size}")
            setTextColor(R.id.tv_notes_header, colors.accentArgb)
            setOnClickPendingIntent(R.id.btn_notes_add, openEditor)
            setOnClickPendingIntent(R.id.tv_notes_header, openEditor)

            if (notes.isEmpty()) {
                setViewVisibility(rowIds[0], View.VISIBLE)
                setTextViewText(rowIds[0], "Нажмите «+ Добавить» для создания задачи")
                setTextColor(rowIds[0], Color.argb(170, 203, 213, 225))
                setOnClickPendingIntent(rowIds[0], openEditor)
                for (i in 1 until rowIds.size) {
                    setViewVisibility(rowIds[i], View.GONE)
                }
            } else {
                for (i in rowIds.indices) {
                    val item = notes.getOrNull(i)
                    if (item == null) {
                        setViewVisibility(rowIds[i], View.GONE)
                    } else {
                        setViewVisibility(rowIds[i], View.VISIBLE)
                        val prefix = if (item.done) "☑  " else "☐  "
                        setTextViewText(rowIds[i], prefix + item.text)
                        setTextColor(
                            rowIds[i],
                            if (item.done) Color.argb(135, 148, 163, 184) else Color.WHITE
                        )
                        val toggleIntent = Intent(context, NotesWidgetProvider::class.java).apply {
                            action = ACTION_TOGGLE_NOTE
                            putExtra(EXTRA_NOTE_INDEX, i)
                        }
                        val togglePi = PendingIntent.getBroadcast(
                            context,
                            300 + i,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        setOnClickPendingIntent(rowIds[i], togglePi)
                    }
                }
            }
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateCalendarWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val calBmp = GlassBitmapRenderer.renderCalendarBitmap(colors, 560, 520)

        val views = RemoteViews(context.packageName, R.layout.widget_calendar).apply {
            setImageViewBitmap(R.id.iv_calendar, calBmp)
            setOnClickPendingIntent(R.id.widget_root, openWidgetEditorPendingIntent(context, 107, WidgetKind.CALENDAR))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateSystemWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SystemWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(560, 260, colors)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 85
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 85
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRamGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val usedRamGb = (mi.totalMem - mi.availMem) / (1024.0 * 1024.0 * 1024.0)

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeStorageGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)

        val ringBmp = GlassBitmapRenderer.renderBatteryRing(pct, isCharging, colors, 220)

        val refreshPi = PendingIntent.getBroadcast(
            context,
            208,
            Intent(context, SystemWidgetProvider::class.java).apply { action = ACTION_REFRESH_SYSTEM },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_system).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setImageViewBitmap(R.id.iv_battery_ring, ringBmp)
            setTextColor(R.id.tv_sys_title, colors.accentArgb)
            setTextViewText(R.id.tv_battery_status, if (isCharging) "Заряжается ⚡" else "От батареи")
            setTextViewText(R.id.tv_ram_info, String.format(Locale.US, "ОЗУ: %.1f / %.1f ГБ", usedRamGb, totalRamGb))
            setTextViewText(R.id.tv_storage_info, String.format(Locale.US, "Свободно: %.1f ГБ  •  ↻", freeStorageGb))
            setOnClickPendingIntent(R.id.widget_root, refreshPi)
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateQuoteWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, QuoteWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(560, 260, colors)
        val quotes = WidgetPreferences.getAllQuotes(settings)
        val quote = quotes[settings.quoteIndex.coerceIn(0, quotes.lastIndex)]

        val nextPi = PendingIntent.getBroadcast(
            context,
            209,
            Intent(context, QuoteWidgetProvider::class.java).apply { action = ACTION_NEXT_QUOTE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_quote).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextColor(R.id.tv_quote_header, colors.accentArgb)
            setTextViewText(R.id.tv_quote_body, "«$quote»")
            setOnClickPendingIntent(R.id.btn_quote_next, nextPi)
            setOnClickPendingIntent(R.id.tv_quote_body, nextPi)
            setOnClickPendingIntent(R.id.tv_quote_header, openWidgetEditorPendingIntent(context, 109, WidgetKind.QUOTE))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateWeatherWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(560, 260, colors)

        val (emoji, desc) = WeatherService.describeWeatherCode(settings.weatherCode)
        val tempPrefix = if (settings.weatherTempC > 0) "+" else ""
        val feelsPrefix = if (settings.weatherFeelsC > 0) "+" else ""

        val refreshPi = PendingIntent.getBroadcast(
            context,
            210,
            Intent(context, WeatherWidgetProvider::class.java).apply { action = ACTION_REFRESH_WEATHER },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openEditor = openWidgetEditorPendingIntent(context, 110, WidgetKind.WEATHER)

        val views = RemoteViews(context.packageName, R.layout.widget_weather).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextViewText(R.id.tv_weather_emoji, emoji)
            setTextViewText(R.id.tv_weather_city, settings.weatherCity.uppercase(Locale.getDefault()))
            setTextColor(R.id.tv_weather_city, colors.accentArgb)
            setTextViewText(R.id.tv_weather_desc, desc)
            setTextViewText(
                R.id.tv_weather_extra,
                String.format(Locale.US, "Ощущ. %s%d° • Ветер %.1f м/с", feelsPrefix, settings.weatherFeelsC, settings.weatherWindMs)
            )
            setTextViewText(R.id.tv_weather_temp, "$tempPrefix${settings.weatherTempC}°")
            setOnClickPendingIntent(R.id.btn_weather_refresh, refreshPi)
            setOnClickPendingIntent(R.id.tv_weather_temp, refreshPi)
            setOnClickPendingIntent(R.id.widget_root, openEditor)
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun updateHabitWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, HabitWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val settings = WidgetPreferences.load(context)
        val colors = settings.resolveColors()
        val bg = GlassBitmapRenderer.renderGlassPanel(520, 260, colors)

        val goal = settings.habitGoal.coerceAtLeast(1)
        val pct = ((settings.habitCount * 100) / goal).coerceAtMost(999)

        val incPi = PendingIntent.getBroadcast(
            context,
            211,
            Intent(context, HabitWidgetProvider::class.java).apply { action = ACTION_HABIT_INC },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val decPi = PendingIntent.getBroadcast(
            context,
            212,
            Intent(context, HabitWidgetProvider::class.java).apply { action = ACTION_HABIT_DEC },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_habit).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextViewText(R.id.tv_habit_title, settings.habitTitle.uppercase(Locale.getDefault()))
            setTextColor(R.id.tv_habit_title, colors.accentArgb)
            setTextViewText(R.id.tv_habit_value, "${settings.habitCount} / $goal")
            setTextViewText(R.id.tv_habit_sub, "${settings.habitUnit} • $pct%")
            setTextColor(R.id.btn_habit_inc, colors.accentArgb)
            setOnClickPendingIntent(R.id.btn_habit_inc, incPi)
            setOnClickPendingIntent(R.id.btn_habit_dec, decPi)
            setOnClickPendingIntent(R.id.tv_habit_value, openWidgetEditorPendingIntent(context, 111, WidgetKind.HABIT))
            setOnClickPendingIntent(R.id.tv_habit_title, openWidgetEditorPendingIntent(context, 111, WidgetKind.HABIT))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    private fun pluralDays(n: Long): String {
        val mod100 = (n % 100).toInt()
        val mod10 = (n % 10).toInt()
        return when {
            mod100 in 11..19 -> "дней"
            mod10 == 1 -> "день"
            mod10 in 2..4 -> "дня"
            else -> "дней"
        }
    }
}
