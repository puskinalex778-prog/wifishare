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
    OBSIDIAN_ICE(
        id = "obsidian_ice",
        displayName = "Ледяной неон",
        accentHex = 0xFF38BDF8,
        secondaryHex = 0xFF818CF8,
        bgTintHex = 0xFF0A1220,
        defaultHue = 199f
    ),
    VIOLET_GLASS(
        id = "violet_glass",
        displayName = "Фиолетовое стекло",
        accentHex = 0xFFA855F7,
        secondaryHex = 0xFFE879F9,
        bgTintHex = 0xFF130B20,
        defaultHue = 271f
    ),
    SAKURA_PINK(
        id = "sakura_pink",
        displayName = "Розовая сакура",
        accentHex = 0xFFF472B6,
        secondaryHex = 0xFFFBCFE8,
        bgTintHex = 0xFF1C0C18,
        defaultHue = 330f
    ),
    HOT_MAGENTA(
        id = "hot_magenta",
        displayName = "Неоновый розовый",
        accentHex = 0xFFEC4899,
        secondaryHex = 0xFFFF2E93,
        bgTintHex = 0xFF210918,
        defaultHue = 335f
    ),
    ROSE_GOLD(
        id = "rose_gold",
        displayName = "Розовое золото",
        accentHex = 0xFFFB7185,
        secondaryHex = 0xFFFDA4AF,
        bgTintHex = 0xFF1E0E12,
        defaultHue = 350f
    ),
    EMERALD_MIST(
        id = "emerald_mist",
        displayName = "Изумруд",
        accentHex = 0xFF34D399,
        secondaryHex = 0xFF2DD4BF,
        bgTintHex = 0xFF081A16,
        defaultHue = 158f
    ),
    SUNSET_AMBER(
        id = "sunset_amber",
        displayName = "Янтарный закат",
        accentHex = 0xFFFB923C,
        secondaryHex = 0xFFF43F5E,
        bgTintHex = 0xFF1E100A,
        defaultHue = 26f
    ),
    CRYSTAL_MONO(
        id = "crystal_mono",
        displayName = "Чистое стекло",
        accentHex = 0xFFE2E8F0,
        secondaryHex = 0xFF94A3B8,
        bgTintHex = 0xFF0F1117,
        defaultHue = 215f
    );

    companion object {
        fun fromId(id: String?): GlassPalette =
            entries.firstOrNull { it.id == id } ?: SAKURA_PINK
    }
}

enum class PhotoShape(val id: String, val displayName: String) {
    ROUNDED("rounded", "Стекло"),
    CIRCLE("circle", "Круг"),
    HEART("heart", "Сердце"),
    POLAROID("polaroid", "Полароид");

    companion object {
        fun fromId(id: String?): PhotoShape =
            entries.firstOrNull { it.id == id } ?: ROUNDED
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
    val borderGlow: Boolean
)

data class WidgetSettings(
    val palette: GlassPalette = GlassPalette.SAKURA_PINK,
    val useCustomHue: Boolean = false,
    val customHue: Float = 330f,
    val customSaturation: Float = 0.78f,
    val glassOpacity: Float = 0.68f,
    val cornerRadiusDp: Float = 24f,
    val borderGlow: Boolean = true,

    // Clock
    val clockUse24Hour: Boolean = true,
    val clockLabel: String = "GLASS STUDIO",

    // Static Photo
    val staticPhotoPath: String? = null,
    val photoShape: PhotoShape = PhotoShape.ROUNDED,
    val photoCaption: String = "",

    // Slideshow
    val slideshowPaths: List<String> = emptyList(),
    val slideshowIndex: Int = 0,
    val slideshowIntervalMinutes: Int = 30,

    // Day Counter
    val counterTitle: String = "До отпуска",
    val counterDateIso: String = "2027-07-01",
    val counterCountUp: Boolean = false,

    // Notes
    val notes: List<NoteItem> = emptyList(),

    // Quotes
    val customQuotes: List<String> = emptyList(),
    val quoteIndex: Int = 0
) {
    fun resolveColors(): ResolvedGlassColors {
        return if (useCustomHue) {
            val accent = AndroidColor.HSVToColor(floatArrayOf(customHue, customSaturation.coerceIn(0.2f, 1f), 0.96f))
            val secHue = (customHue + 28f) % 360f
            val secondary = AndroidColor.HSVToColor(floatArrayOf(secHue, (customSaturation * 0.85f).coerceIn(0.15f, 1f), 0.98f))
            val darkTint = AndroidColor.HSVToColor(floatArrayOf(customHue, 0.55f, 0.12f))
            ResolvedGlassColors(
                accentArgb = accent,
                secondaryArgb = secondary,
                darkTintArgb = darkTint,
                glassAlpha = glassOpacity.coerceIn(0.25f, 0.92f),
                cornerRadiusDp = cornerRadiusDp.coerceIn(10f, 34f),
                borderGlow = borderGlow
            )
        } else {
            ResolvedGlassColors(
                accentArgb = palette.accentHex.toInt(),
                secondaryArgb = palette.secondaryHex.toInt(),
                darkTintArgb = palette.bgTintHex.toInt(),
                glassAlpha = glassOpacity.coerceIn(0.25f, 0.92f),
                cornerRadiusDp = cornerRadiusDp.coerceIn(10f, 34f),
                borderGlow = borderGlow
            )
        }
    }
}
