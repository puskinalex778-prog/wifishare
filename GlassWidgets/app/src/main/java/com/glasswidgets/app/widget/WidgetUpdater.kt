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
import android.view.View
import android.widget.RemoteViews
import com.glasswidgets.app.MainActivity
import com.glasswidgets.app.R
import com.glasswidgets.app.data.WidgetPreferences
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

object WidgetUpdater {

    const val ACTION_SLIDESHOW_NEXT = "com.glasswidgets.app.ACTION_SLIDESHOW_NEXT"
    const val ACTION_TOGGLE_NOTE = "com.glasswidgets.app.ACTION_TOGGLE_NOTE"
    const val EXTRA_NOTE_INDEX = "note_index"
    const val ACTION_REFRESH_SYSTEM = "com.glasswidgets.app.ACTION_REFRESH_SYSTEM"
    const val ACTION_NEXT_QUOTE = "com.glasswidgets.app.ACTION_NEXT_QUOTE"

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

    private fun openAppPendingIntent(context: Context, requestCode: Int, tabIndex: Int = 0): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", tabIndex)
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

        val views = RemoteViews(context.packageName, R.layout.widget_digital_clock).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextViewText(R.id.tv_clock_label, settings.clockLabel.ifBlank { "GLASS STUDIO" }.uppercase(Locale.getDefault()))
            setTextColor(R.id.tv_clock_label, colors.accentArgb)

            if (settings.clockUse24Hour) {
                setCharSequence(R.id.tc_time, "setFormat12Hour", "HH:mm")
                setCharSequence(R.id.tc_time, "setFormat24Hour", "HH:mm")
            } else {
                setCharSequence(R.id.tc_time, "setFormat12Hour", "hh:mm a")
                setCharSequence(R.id.tc_time, "setFormat24Hour", "hh:mm a")
            }
            setTextColor(R.id.tc_time, Color.WHITE)
            setTextColor(R.id.tc_date, GlassBitmapRenderer.blendWithAlpha(colors.secondaryArgb, 235))
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 101, 2))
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
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 102, 1))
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
            sizePx = 520
        )

        val views = RemoteViews(context.packageName, R.layout.widget_photo).apply {
            setImageViewBitmap(R.id.iv_photo, photoBmp)
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 103, 2))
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
            sizePx = 540
        )

        val nextIntent = Intent(context, SlideshowWidgetProvider::class.java).apply {
            action = ACTION_SLIDESHOW_NEXT
        }
        val nextPi = PendingIntent.getBroadcast(
            context,
            204,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_slideshow).apply {
            setImageViewBitmap(R.id.iv_slideshow_photo, photoBmp)
            if (list.isNotEmpty()) {
                setViewVisibility(R.id.tv_slideshow_badge, View.VISIBLE)
                setTextViewText(R.id.tv_slideshow_badge, "${currentIdx + 1} / ${list.size}  ↻")
                setTextColor(R.id.tv_slideshow_badge, colors.accentArgb)
                setOnClickPendingIntent(R.id.widget_root, nextPi)
            } else {
                setViewVisibility(R.id.tv_slideshow_badge, View.GONE)
                setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 104, 2))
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
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 105, 2))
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

        val views = RemoteViews(context.packageName, R.layout.widget_notes).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextViewText(R.id.tv_notes_header, "Заметки • $doneCount/${notes.size}")
            setTextColor(R.id.tv_notes_header, colors.accentArgb)
            setOnClickPendingIntent(R.id.btn_notes_add, openAppPendingIntent(context, 106, 2))

            if (notes.isEmpty()) {
                setViewVisibility(rowIds[0], View.VISIBLE)
                setTextViewText(rowIds[0], "Нажмите «+ Добавить» для создания задачи")
                setTextColor(rowIds[0], Color.argb(170, 203, 213, 225))
                setOnClickPendingIntent(rowIds[0], openAppPendingIntent(context, 106, 2))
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
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 107, 1))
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

        // Battery info
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 85
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 85
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        // RAM info
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRamGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val usedRamGb = (mi.totalMem - mi.availMem) / (1024.0 * 1024.0 * 1024.0)

        // Storage info
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeStorageGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)

        val ringBmp = GlassBitmapRenderer.renderBatteryRing(pct, isCharging, colors, 220)

        val refreshIntent = Intent(context, SystemWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_SYSTEM
        }
        val refreshPi = PendingIntent.getBroadcast(
            context,
            208,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_system).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setImageViewBitmap(R.id.iv_battery_ring, ringBmp)
            setTextColor(R.id.tv_sys_title, colors.accentArgb)
            setTextViewText(
                R.id.tv_battery_status,
                if (isCharging) "Заряжается ⚡" else "От батареи"
            )
            setTextViewText(
                R.id.tv_ram_info,
                String.format(Locale.US, "ОЗУ: %.1f / %.1f ГБ", usedRamGb, totalRamGb)
            )
            setTextViewText(
                R.id.tv_storage_info,
                String.format(Locale.US, "Свободно: %.1f ГБ  •  ↻", freeStorageGb)
            )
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

        val nextIntent = Intent(context, QuoteWidgetProvider::class.java).apply {
            action = ACTION_NEXT_QUOTE
        }
        val nextPi = PendingIntent.getBroadcast(
            context,
            209,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val views = RemoteViews(context.packageName, R.layout.widget_quote).apply {
            setImageViewBitmap(R.id.widget_bg, bg)
            setTextColor(R.id.tv_quote_header, colors.accentArgb)
            setTextViewText(R.id.tv_quote_body, "«$quote»")
            setOnClickPendingIntent(R.id.btn_quote_next, nextPi)
            setOnClickPendingIntent(R.id.tv_quote_body, nextPi)
            setOnClickPendingIntent(R.id.tv_quote_header, openAppPendingIntent(context, 109, 2))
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
