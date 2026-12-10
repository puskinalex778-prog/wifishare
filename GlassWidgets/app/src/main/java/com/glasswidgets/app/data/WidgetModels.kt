package com.glasswidgets.app.data

import android.graphics.Color as AndroidColor

enum class GlassPalette(
    val id: String,
    val displayName: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val bgTintHex: Long,
    val defaultHue: Float
) {
    SAKURA_PINK("sakura_pink", "Розовая сакура", 0xFFF472B6, 0xFFFBCFE8, 0xFF1D0C19, 330f),
    HOT_MAGENTA("hot_magenta", "Неон Пинк", 0xFFEC4899, 0xFFFF2E93, 0xFF220818, 336f),
    BUBBLEGUM_PINK("bubblegum_pink", "Пастель Роуз", 0xFFF9A8D4, 0xFFE879F9, 0xFF1E1020, 322f),
    ROSE_GOLD("rose_gold", "Розовое золото", 0xFFFB7185, 0xFFFDA4AF, 0xFF1F0E13, 350f),
    LAVENDER_DREAM("lavender_dream", "Лаванда", 0xFFC084FC, 0xFF818CF8, 0xFF150E26, 270f),
    VIOLET_GLASS("violet_glass", "Кибер Фиолет", 0xFFA855F7, 0xFFE879F9, 0xFF130A22, 274f),
    OBSIDIAN_ICE("obsidian_ice", "Ледяной Циан", 0xFF38BDF8, 0xFF818CF8, 0xFF091424, 199f),
    EMERALD_MIST("emerald_mist", "Мятный Изумруд", 0xFF34D399, 0xFF2DD4BF, 0xFF071B16, 158f),
    SUNSET_AMBER("sunset_amber", "Персиковый Закат", 0xFFFB923C, 0xFFF43F5E, 0xFF20100A, 25f),
    RUBY_VELVET("ruby_velvet", "Рубиновый", 0xFFF43F5E, 0xFFFB7185, 0xFF220910, 352f),
    LUX_GOLD("lux_gold", "Золотой Люкс", 0xFFFBBF24, 0xFFF59E0B, 0xFF1D1608, 43f),
    CRYSTAL_MONO("crystal_mono", "Матовый Графит", 0xFFE2E8F0, 0xFF94A3B8, 0xFF101218, 215f);

    companion object {
        fun fromId(id: String?): GlassPalette =
            entries.firstOrNull { it.id == id } ?: SAKURA_PINK
    }
}

enum class GlassStyle(val id: String, val displayName: String) {
    FROSTED("frosted", "Тёмное стекло"),
    OLED_BLACK("oled", "OLED Обсидиан"),
    NEON_TINT("neon_tint", "Цветной тинт"),
    CRYSTAL_CLEAR("clear", "Кристалл");

    companion object {
        fun fromId(id: String?): GlassStyle =
            entries.firstOrNull { it.id == id } ?: FROSTED
    }
}

enum class PhotoShape(val id: String, val displayName: String) {
    ROUNDED("rounded", "Стекло"),
    CIRCLE("circle", "Круг"),
    HEART("heart", "Сердце"),
    ARCH("arch", "Арка"),
    HEXAGON("hexagon", "Гексагон"),
    POLAROID("polaroid", "Полароид");

    companion object {
        fun fromId(id: String?): PhotoShape =
            entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

enum class WidgetKind(val id: String, val title: String, val category: String) {
    DIGITAL_CLOCK("digital_clock", "Цифровые часы", "Часы"),
    ANALOG_CLOCK("analog_clock", "Аналоговые часы", "Часы"),
    PHOTO("photo", "Фото в рамке", "Фото"),
    SLIDESHOW("slideshow", "Слайд-шоу фото", "Фото"),
    WEATHER("weather", "Погода за окном", "Полезные"),
    HABIT("habit", "Трекер воды и целей", "Полезные"),
    NOTES("notes", "Заметки и чек-лист", "Полезные"),
    DAY_COUNTER("day_counter", "Счётчик дней", "Часы"),
    CALENDAR("calendar", "Календарь месяца", "Часы"),
    SYSTEM("system", "Батарея и память", "Система"),
    QUOTE("quote", "Цитата дня", "Полезные");

    companion object {
        fun fromId(id: String?): WidgetKind? = entries.firstOrNull { it.id == id }
    }
}

data class NoteItem(
    val id: String,
    val text: String,
    val done: Boolean
)

data class ResolvedGlassColors(
    val accentArgb: Int,
    val secondaryArgb: Int,
    val darkTintArgb: Int,
    val glassAlpha: Float,
    val cornerRadiusDp: Float,
    val borderGlow: Boolean,
    val glassStyle: GlassStyle
)

data class WidgetSettings(
    val palette: GlassPalette = GlassPalette.SAKURA_PINK,
    val glassStyle: GlassStyle = GlassStyle.FROSTED,
    val useCustomHue: Boolean = false,
    val customHue: Float = 330f,
    val customSaturation: Float = 0.80f,
    val glassOpacity: Float = 0.72f,
    val cornerRadiusDp: Float = 24f,
    val borderGlow: Boolean = true,

    // Clock
    val clockUse24Hour: Boolean = true,
    val clockShowSeconds: Boolean = false,
    val clockShowDate: Boolean = true,
    val clockFontSizeSp: Float = 46f,
    val clockLabel: String = "GLASS STUDIO",

    // Static Photo & Slideshow
    val staticPhotoPath: String? = null,
    val photoShape: PhotoShape = PhotoShape.ROUNDED,
    val photoCaption: String = "",
    val photoDimPercent: Int = 0,

    val slideshowPaths: List<String> = emptyList(),
    val slideshowIndex: Int = 0,
    val slideshowIntervalMinutes: Int = 30,
    val slideshowShuffle: Boolean = false,

    // Day Counter
    val counterTitle: String = "До отпуска",
    val counterDateIso: String = "2027-07-01",
    val counterCountUp: Boolean = false,

    // Notes
    val notes: List<NoteItem> = emptyList(),

    // Quotes
    val customQuotes: List<String> = emptyList(),
    val quoteIndex: Int = 0,

    // Weather
    val weatherCity: String = "Москва",
    val weatherLat: Double = 55.7558,
    val weatherLon: Double = 37.6173,
    val weatherTempC: Int = 21,
    val weatherFeelsC: Int = 19,
    val weatherWindMs: Double = 3.2,
    val weatherCode: Int = 2,
    val weatherHasLoaded: Boolean = false,

    // Habit / Water Tracker
    val habitTitle: String = "💧 Вода за день",
    val habitUnit: String = "стаканов",
    val habitCount: Int = 4,
    val habitGoal: Int = 8,
    val habitAutoResetDaily: Boolean = true,
    val habitLastDateIso: String = ""
) {
    fun resolveColors(): ResolvedGlassColors {
        return if (useCustomHue) {
            val accent = AndroidColor.HSVToColor(floatArrayOf(customHue, customSaturation.coerceIn(0.2f, 1f), 0.96f))
            val secHue = (customHue + 28f) % 360f
            val secondary = AndroidColor.HSVToColor(floatArrayOf(secHue, (customSaturation * 0.85f).coerceIn(0.15f, 1f), 0.98f))
            val darkTint = AndroidColor.HSVToColor(floatArrayOf(customHue, 0.58f, 0.14f))
            ResolvedGlassColors(
                accentArgb = accent,
                secondaryArgb = secondary,
                darkTintArgb = darkTint,
                glassAlpha = glassOpacity.coerceIn(0.18f, 0.94f),
                cornerRadiusDp = cornerRadiusDp.coerceIn(10f, 34f),
                borderGlow = borderGlow,
                glassStyle = glassStyle
            )
        } else {
            ResolvedGlassColors(
                accentArgb = palette.accentHex.toInt(),
                secondaryArgb = palette.secondaryHex.toInt(),
                darkTintArgb = palette.bgTintHex.toInt(),
                glassAlpha = glassOpacity.coerceIn(0.18f, 0.94f),
                cornerRadiusDp = cornerRadiusDp.coerceIn(10f, 34f),
                borderGlow = borderGlow,
                glassStyle = glassStyle
            )
        }
    }
}
