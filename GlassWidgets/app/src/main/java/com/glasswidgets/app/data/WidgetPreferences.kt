package com.glasswidgets.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object WidgetPreferences {
    private const val PREFS_NAME = "glass_widgets_prefs"

    private const val KEY_PALETTE = "palette"
    private const val KEY_USE_CUSTOM_HUE = "use_custom_hue"
    private const val KEY_CUSTOM_HUE = "custom_hue"
    private const val KEY_CUSTOM_SAT = "custom_sat"
    private const val KEY_GLASS_OPACITY = "glass_opacity"
    private const val KEY_CORNER_RADIUS = "corner_radius"
    private const val KEY_BORDER_GLOW = "border_glow"

    private const val KEY_CLOCK_24H = "clock_24h"
    private const val KEY_CLOCK_LABEL = "clock_label"

    private const val KEY_STATIC_PHOTO = "static_photo"
    private const val KEY_PHOTO_SHAPE = "photo_shape"
    private const val KEY_PHOTO_CAPTION = "photo_caption"

    private const val KEY_SLIDESHOW_PATHS = "slideshow_paths"
    private const val KEY_SLIDESHOW_INDEX = "slideshow_index"
    private const val KEY_SLIDESHOW_INTERVAL = "slideshow_interval"

    private const val KEY_COUNTER_TITLE = "counter_title"
    private const val KEY_COUNTER_DATE = "counter_date"
    private const val KEY_COUNTER_UP = "counter_up"

    private const val KEY_NOTES_JSON = "notes_json"

    private const val KEY_QUOTES_JSON = "quotes_json"
    private const val KEY_QUOTE_INDEX = "quote_index"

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

        return WidgetSettings(
            palette = GlassPalette.fromId(sp.getString(KEY_PALETTE, GlassPalette.SAKURA_PINK.id)),
            useCustomHue = sp.getBoolean(KEY_USE_CUSTOM_HUE, false),
            customHue = sp.getFloat(KEY_CUSTOM_HUE, 330f),
            customSaturation = sp.getFloat(KEY_CUSTOM_SAT, 0.78f),
            glassOpacity = sp.getFloat(KEY_GLASS_OPACITY, 0.68f),
            cornerRadiusDp = sp.getFloat(KEY_CORNER_RADIUS, 24f),
            borderGlow = sp.getBoolean(KEY_BORDER_GLOW, true),
            clockUse24Hour = sp.getBoolean(KEY_CLOCK_24H, true),
            clockLabel = sp.getString(KEY_CLOCK_LABEL, "GLASS STUDIO") ?: "GLASS STUDIO",
            staticPhotoPath = staticPhoto,
            photoShape = PhotoShape.fromId(sp.getString(KEY_PHOTO_SHAPE, PhotoShape.ROUNDED.id)),
            photoCaption = sp.getString(KEY_PHOTO_CAPTION, "") ?: "",
            slideshowPaths = slideshowPaths,
            slideshowIndex = sp.getInt(KEY_SLIDESHOW_INDEX, 0),
            slideshowIntervalMinutes = sp.getInt(KEY_SLIDESHOW_INTERVAL, 30),
            counterTitle = sp.getString(KEY_COUNTER_TITLE, "До отпуска") ?: "До отпуска",
            counterDateIso = sp.getString(KEY_COUNTER_DATE, "2027-07-01") ?: "2027-07-01",
            counterCountUp = sp.getBoolean(KEY_COUNTER_UP, false),
            notes = notes,
            customQuotes = customQuotes,
            quoteIndex = sp.getInt(KEY_QUOTE_INDEX, 0)
        )
    }

    fun save(context: Context, settings: WidgetSettings) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString(KEY_PALETTE, settings.palette.id)
            .putBoolean(KEY_USE_CUSTOM_HUE, settings.useCustomHue)
            .putFloat(KEY_CUSTOM_HUE, settings.customHue)
            .putFloat(KEY_CUSTOM_SAT, settings.customSaturation)
            .putFloat(KEY_GLASS_OPACITY, settings.glassOpacity)
            .putFloat(KEY_CORNER_RADIUS, settings.cornerRadiusDp)
            .putBoolean(KEY_BORDER_GLOW, settings.borderGlow)
            .putBoolean(KEY_CLOCK_24H, settings.clockUse24Hour)
            .putString(KEY_CLOCK_LABEL, settings.clockLabel)
            .putString(KEY_STATIC_PHOTO, settings.staticPhotoPath)
            .putString(KEY_PHOTO_SHAPE, settings.photoShape.id)
            .putString(KEY_PHOTO_CAPTION, settings.photoCaption)
            .putString(KEY_SLIDESHOW_PATHS, encodeStringList(settings.slideshowPaths))
            .putInt(KEY_SLIDESHOW_INDEX, settings.slideshowIndex)
            .putInt(KEY_SLIDESHOW_INTERVAL, settings.slideshowIntervalMinutes)
            .putString(KEY_COUNTER_TITLE, settings.counterTitle)
            .putString(KEY_COUNTER_DATE, settings.counterDateIso)
            .putBoolean(KEY_COUNTER_UP, settings.counterCountUp)
            .putString(KEY_NOTES_JSON, encodeNotes(settings.notes))
            .putString(KEY_QUOTES_JSON, encodeStringList(settings.customQuotes))
            .putInt(KEY_QUOTE_INDEX, settings.quoteIndex)
            .apply()
    }

    fun getAllQuotes(settings: WidgetSettings): List<String> {
        val merged = settings.customQuotes + DEFAULT_QUOTES
        return if (merged.isEmpty()) DEFAULT_QUOTES else merged
    }

    fun advanceSlideshow(context: Context): WidgetSettings {
        val current = load(context)
        if (current.slideshowPaths.isEmpty()) return current
        val nextIndex = (current.slideshowIndex + 1) % current.slideshowPaths.size
        val updated = current.copy(slideshowIndex = nextIndex)
        save(context, updated)
        return updated
    }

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
