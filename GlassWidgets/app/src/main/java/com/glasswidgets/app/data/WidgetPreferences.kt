package com.glasswidgets.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

object WidgetPreferences {
    private const val PREFS_NAME = "glass_widgets_prefs"

    private const val KEY_PALETTE = "palette"
    private const val KEY_GLASS_STYLE = "glass_style"
    private const val KEY_USE_CUSTOM_HUE = "use_custom_hue"
    private const val KEY_CUSTOM_HUE = "custom_hue"
    private const val KEY_CUSTOM_SAT = "custom_sat"
    private const val KEY_GLASS_OPACITY = "glass_opacity"
    private const val KEY_CORNER_RADIUS = "corner_radius"
    private const val KEY_BORDER_GLOW = "border_glow"

    private const val KEY_CLOCK_24H = "clock_24h"
    private const val KEY_CLOCK_SECONDS = "clock_seconds"
    private const val KEY_CLOCK_SHOW_DATE = "clock_show_date"
    private const val KEY_CLOCK_FONT_SIZE = "clock_font_size"
    private const val KEY_CLOCK_LABEL = "clock_label"

    private const val KEY_STATIC_PHOTO = "static_photo"
    private const val KEY_PHOTO_SHAPE = "photo_shape"
    private const val KEY_PHOTO_CAPTION = "photo_caption"
    private const val KEY_PHOTO_DIM = "photo_dim"

    private const val KEY_SLIDESHOW_PATHS = "slideshow_paths"
    private const val KEY_SLIDESHOW_INDEX = "slideshow_index"
    private const val KEY_SLIDESHOW_INTERVAL = "slideshow_interval"
    private const val KEY_SLIDESHOW_SHUFFLE = "slideshow_shuffle"

    private const val KEY_COUNTER_TITLE = "counter_title"
    private const val KEY_COUNTER_DATE = "counter_date"
    private const val KEY_COUNTER_UP = "counter_up"

    private const val KEY_NOTES_JSON = "notes_json"

    private const val KEY_QUOTES_JSON = "quotes_json"
    private const val KEY_QUOTE_INDEX = "quote_index"

    private const val KEY_WEATHER_CITY = "weather_city"
    private const val KEY_WEATHER_LAT = "weather_lat"
    private const val KEY_WEATHER_LON = "weather_lon"
    private const val KEY_WEATHER_TEMP = "weather_temp"
    private const val KEY_WEATHER_FEELS = "weather_feels"
    private const val KEY_WEATHER_WIND = "weather_wind"
    private const val KEY_WEATHER_CODE = "weather_code"
    private const val KEY_WEATHER_LOADED = "weather_loaded"

    private const val KEY_HABIT_TITLE = "habit_title"
    private const val KEY_HABIT_UNIT = "habit_unit"
    private const val KEY_HABIT_COUNT = "habit_count"
    private const val KEY_HABIT_GOAL = "habit_goal"
    private const val KEY_HABIT_AUTO_RESET = "habit_auto_reset"
    private const val KEY_HABIT_LAST_DATE = "habit_last_date"

    val DEFAULT_QUOTES = listOf(
        "Маленькие шаги каждый день ведут к большим результатам.",
        "Твоё настроение сегодня создаёт твоё завтра.",
        "Сделай паузу, вдохни глубже и продолжай сиять.",
        "Лучший момент начать — прямо сейчас.",
        "Красота в деталях, которые ты замечаешь.",
        "Фокус на главном приносит спокойствие и силу.",
        "Всё, что тебе нужно для старта, уже внутри тебя.",
        "Сегодня отличный день, чтобы сделать что-то классное.",
        "Смелость — это шаг вперёд, даже когда не виден весь путь.",
        "Береги свою энергию для того, что действительно важно.",
        "Каждый новый день — чистый лист и новые возможности.",
        "Не жди идеального момента — создай его сам."
    )

    private val DEFAULT_NOTES = listOf(
        NoteItem("n1", "Выпить воды и размяться", false),
        NoteItem("n2", "Настроить любимый цвет виджетов", true),
        NoteItem("n3", "Добавить фото на главный экран", false)
    )

    fun load(context: Context): WidgetSettings {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val slideshowPaths = decodeStringList(sp.getString(KEY_SLIDESHOW_PATHS, null))
            .filter { File(it).exists() }
        val staticPhoto = sp.getString(KEY_STATIC_PHOTO, null)?.takeIf { File(it).exists() }
        val notes = decodeNotes(sp.getString(KEY_NOTES_JSON, null))
        val customQuotes = decodeStringList(sp.getString(KEY_QUOTES_JSON, null))

        val todayIso = LocalDate.now().toString()
        val autoReset = sp.getBoolean(KEY_HABIT_AUTO_RESET, true)
        val savedHabitDate = sp.getString(KEY_HABIT_LAST_DATE, todayIso) ?: todayIso
        var habitCount = sp.getInt(KEY_HABIT_COUNT, 4)
        if (autoReset && savedHabitDate != todayIso) {
            habitCount = 0
            sp.edit().putInt(KEY_HABIT_COUNT, 0).putString(KEY_HABIT_LAST_DATE, todayIso).apply()
        }

        return WidgetSettings(
            palette = GlassPalette.fromId(sp.getString(KEY_PALETTE, GlassPalette.SAKURA_PINK.id)),
            glassStyle = GlassStyle.fromId(sp.getString(KEY_GLASS_STYLE, GlassStyle.FROSTED.id)),
            useCustomHue = sp.getBoolean(KEY_USE_CUSTOM_HUE, false),
            customHue = sp.getFloat(KEY_CUSTOM_HUE, 330f),
            customSaturation = sp.getFloat(KEY_CUSTOM_SAT, 0.80f),
            glassOpacity = sp.getFloat(KEY_GLASS_OPACITY, 0.72f),
            cornerRadiusDp = sp.getFloat(KEY_CORNER_RADIUS, 24f),
            borderGlow = sp.getBoolean(KEY_BORDER_GLOW, true),

            clockUse24Hour = sp.getBoolean(KEY_CLOCK_24H, true),
            clockShowSeconds = sp.getBoolean(KEY_CLOCK_SECONDS, false),
            clockShowDate = sp.getBoolean(KEY_CLOCK_SHOW_DATE, true),
            clockFontSizeSp = sp.getFloat(KEY_CLOCK_FONT_SIZE, 46f),
            clockLabel = sp.getString(KEY_CLOCK_LABEL, "GLASS STUDIO") ?: "GLASS STUDIO",

            staticPhotoPath = staticPhoto,
            photoShape = PhotoShape.fromId(sp.getString(KEY_PHOTO_SHAPE, PhotoShape.ROUNDED.id)),
            photoCaption = sp.getString(KEY_PHOTO_CAPTION, "") ?: "",
            photoDimPercent = sp.getInt(KEY_PHOTO_DIM, 0),

            slideshowPaths = slideshowPaths,
            slideshowIndex = sp.getInt(KEY_SLIDESHOW_INDEX, 0),
            slideshowIntervalMinutes = sp.getInt(KEY_SLIDESHOW_INTERVAL, 30),
            slideshowShuffle = sp.getBoolean(KEY_SLIDESHOW_SHUFFLE, false),

            counterTitle = sp.getString(KEY_COUNTER_TITLE, "До отпуска") ?: "До отпуска",
            counterDateIso = sp.getString(KEY_COUNTER_DATE, "2027-07-01") ?: "2027-07-01",
            counterCountUp = sp.getBoolean(KEY_COUNTER_UP, false),

            notes = notes,
            customQuotes = customQuotes,
            quoteIndex = sp.getInt(KEY_QUOTE_INDEX, 0),

            weatherCity = sp.getString(KEY_WEATHER_CITY, "Москва") ?: "Москва",
            weatherLat = sp.getString(KEY_WEATHER_LAT, "55.7558")?.toDoubleOrNull() ?: 55.7558,
            weatherLon = sp.getString(KEY_WEATHER_LON, "37.6173")?.toDoubleOrNull() ?: 37.6173,
            weatherTempC = sp.getInt(KEY_WEATHER_TEMP, 21),
            weatherFeelsC = sp.getInt(KEY_WEATHER_FEELS, 19),
            weatherWindMs = sp.getFloat(KEY_WEATHER_WIND, 3.2f).toDouble(),
            weatherCode = sp.getInt(KEY_WEATHER_CODE, 2),
            weatherHasLoaded = sp.getBoolean(KEY_WEATHER_LOADED, false),

            habitTitle = sp.getString(KEY_HABIT_TITLE, "💧 Вода за день") ?: "💧 Вода за день",
            habitUnit = sp.getString(KEY_HABIT_UNIT, "стаканов") ?: "стаканов",
            habitCount = habitCount,
            habitGoal = sp.getInt(KEY_HABIT_GOAL, 8).coerceAtLeast(1),
            habitAutoResetDaily = autoReset,
            habitLastDateIso = todayIso
        )
    }

    fun save(context: Context, settings: WidgetSettings) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString(KEY_PALETTE, settings.palette.id)
            .putString(KEY_GLASS_STYLE, settings.glassStyle.id)
            .putBoolean(KEY_USE_CUSTOM_HUE, settings.useCustomHue)
            .putFloat(KEY_CUSTOM_HUE, settings.customHue)
            .putFloat(KEY_CUSTOM_SAT, settings.customSaturation)
            .putFloat(KEY_GLASS_OPACITY, settings.glassOpacity)
            .putFloat(KEY_CORNER_RADIUS, settings.cornerRadiusDp)
            .putBoolean(KEY_BORDER_GLOW, settings.borderGlow)

            .putBoolean(KEY_CLOCK_24H, settings.clockUse24Hour)
            .putBoolean(KEY_CLOCK_SECONDS, settings.clockShowSeconds)
            .putBoolean(KEY_CLOCK_SHOW_DATE, settings.clockShowDate)
            .putFloat(KEY_CLOCK_FONT_SIZE, settings.clockFontSizeSp)
            .putString(KEY_CLOCK_LABEL, settings.clockLabel)

            .putString(KEY_STATIC_PHOTO, settings.staticPhotoPath)
            .putString(KEY_PHOTO_SHAPE, settings.photoShape.id)
            .putString(KEY_PHOTO_CAPTION, settings.photoCaption)
            .putInt(KEY_PHOTO_DIM, settings.photoDimPercent)

            .putString(KEY_SLIDESHOW_PATHS, encodeStringList(settings.slideshowPaths))
            .putInt(KEY_SLIDESHOW_INDEX, settings.slideshowIndex)
            .putInt(KEY_SLIDESHOW_INTERVAL, settings.slideshowIntervalMinutes)
            .putBoolean(KEY_SLIDESHOW_SHUFFLE, settings.slideshowShuffle)

            .putString(KEY_COUNTER_TITLE, settings.counterTitle)
            .putString(KEY_COUNTER_DATE, settings.counterDateIso)
            .putBoolean(KEY_COUNTER_UP, settings.counterCountUp)

            .putString(KEY_NOTES_JSON, encodeNotes(settings.notes))
            .putString(KEY_QUOTES_JSON, encodeStringList(settings.customQuotes))
            .putInt(KEY_QUOTE_INDEX, settings.quoteIndex)

            .putString(KEY_WEATHER_CITY, settings.weatherCity)
            .putString(KEY_WEATHER_LAT, settings.weatherLat.toString())
            .putString(KEY_WEATHER_LON, settings.weatherLon.toString())
            .putInt(KEY_WEATHER_TEMP, settings.weatherTempC)
            .putInt(KEY_WEATHER_FEELS, settings.weatherFeelsC)
            .putFloat(KEY_WEATHER_WIND, settings.weatherWindMs.toFloat())
            .putInt(KEY_WEATHER_CODE, settings.weatherCode)
            .putBoolean(KEY_WEATHER_LOADED, settings.weatherHasLoaded)

            .putString(KEY_HABIT_TITLE, settings.habitTitle)
            .putString(KEY_HABIT_UNIT, settings.habitUnit)
            .putInt(KEY_HABIT_COUNT, settings.habitCount)
            .putInt(KEY_HABIT_GOAL, settings.habitGoal.coerceAtLeast(1))
            .putBoolean(KEY_HABIT_AUTO_RESET, settings.habitAutoResetDaily)
            .putString(KEY_HABIT_LAST_DATE, LocalDate.now().toString())
            .apply()
    }

    fun getAllQuotes(settings: WidgetSettings): List<String> {
        val merged = settings.customQuotes + DEFAULT_QUOTES
        return if (merged.isEmpty()) DEFAULT_QUOTES else merged
    }

    fun stepSlideshow(context: Context, delta: Int): WidgetSettings {
        val current = load(context)
        val size = current.slideshowPaths.size
        if (size == 0) return current
        val nextIndex = if (current.slideshowShuffle && size > 1) {
            var r = Random.nextInt(size)
            if (r == current.slideshowIndex) r = (r + 1) % size
            r
        } else {
            ((current.slideshowIndex + delta) % size + size) % size
        }
        val updated = current.copy(slideshowIndex = nextIndex)
        save(context, updated)
        return updated
    }

    fun advanceSlideshow(context: Context): WidgetSettings = stepSlideshow(context, 1)

    fun advanceQuote(context: Context): WidgetSettings {
        val current = load(context)
        val total = getAllQuotes(current).size
        val nextIndex = if (total > 0) (current.quoteIndex + 1) % total else 0
        val updated = current.copy(quoteIndex = nextIndex)
        save(context, updated)
        return updated
    }

    fun toggleNote(context: Context, noteIndex: Int): WidgetSettings {
        val current = load(context)
        if (noteIndex !in current.notes.indices) return current
        val updatedNotes = current.notes.mapIndexed { idx, item ->
            if (idx == noteIndex) item.copy(done = !item.done) else item
        }
        val updated = current.copy(notes = updatedNotes)
        save(context, updated)
        return updated
    }

    fun adjustHabit(context: Context, delta: Int): WidgetSettings {
        val current = load(context)
        val updated = current.copy(habitCount = (current.habitCount + delta).coerceIn(0, 999))
        save(context, updated)
        return updated
    }

    fun importPhotoToInternal(context: Context, uri: Uri, folderName: String): String? {
        return try {
            val dir = File(context.filesDir, folderName).apply { mkdirs() }
            val outFile = File(dir, "img_${UUID.randomUUID().toString().take(8)}.jpg")
            val decoded = decodeSampledBitmap(context, uri, 840, 840) ?: return null
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            decoded.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var inSampleSize = 1
        while (boundsOpts.outWidth / (inSampleSize * 2) >= reqW &&
            boundsOpts.outHeight / (inSampleSize * 2) >= reqH
        ) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val maxSide = maxOf(raw.width, raw.height)
        if (maxSide <= reqW) return raw
        val scale = reqW.toFloat() / maxSide.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).toInt().coerceAtLeast(1),
            (raw.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled != raw) raw.recycle()
        return scaled
    }

    private fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeNotes(notes: List<NoteItem>): String {
        val arr = JSONArray()
        notes.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("done", item.done)
            })
        }
        return arr.toString()
    }

    private fun decodeNotes(json: String?): List<NoteItem> {
        if (json == null) return DEFAULT_NOTES
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                NoteItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    text = obj.optString("text", ""),
                    done = obj.optBoolean("done", false)
                )
            }
        } catch (_: Exception) {
            DEFAULT_NOTES
        }
    }
}
