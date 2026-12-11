package com.glasswidgets.app.ui

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasswidgets.app.data.CitySearchResult
import com.glasswidgets.app.data.GlassPalette
import com.glasswidgets.app.data.GlassStyle
import com.glasswidgets.app.data.NoteItem
import com.glasswidgets.app.data.PhotoShape
import com.glasswidgets.app.data.ResolvedGlassColors
import com.glasswidgets.app.data.WeatherService
import com.glasswidgets.app.data.WidgetKind
import com.glasswidgets.app.data.WidgetPreferences
import com.glasswidgets.app.data.WidgetSettings
import com.glasswidgets.app.widget.AnalogClockWidgetProvider
import com.glasswidgets.app.widget.CalendarWidgetProvider
import com.glasswidgets.app.widget.DayCounterWidgetProvider
import com.glasswidgets.app.widget.DigitalClockWidgetProvider
import com.glasswidgets.app.widget.GlassBitmapRenderer
import com.glasswidgets.app.widget.HabitWidgetProvider
import com.glasswidgets.app.widget.NotesWidgetProvider
import com.glasswidgets.app.widget.PhotoWidgetProvider
import com.glasswidgets.app.widget.QuoteWidgetProvider
import com.glasswidgets.app.widget.SlideshowWidgetProvider
import com.glasswidgets.app.widget.SystemWidgetProvider
import com.glasswidgets.app.widget.WeatherWidgetProvider
import com.glasswidgets.app.widget.WidgetScheduler
import com.glasswidgets.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private data class WidgetCatalogCardData(
    val kind: WidgetKind,
    val subtitle: String,
    val sizeBadge: String,
    val icon: ImageVector,
    val providerClass: Class<*>
)

private val ALL_WIDGET_CARDS = listOf(
    WidgetCatalogCardData(
        WidgetKind.DIGITAL_CLOCK,
        "Время 24ч/12ч, секунды, дата, размер шрифта и своя подпись",
        "4×2",
        Icons.Rounded.AccessTime,
        DigitalClockWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.WEATHER,
        "Погода онлайн для любого города без ключей: температура, ветер, статус",
        "4×2",
        Icons.Rounded.Cloud,
        WeatherWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.PHOTO,
        "Любое фото в 6 формах: стекло, круг, сердце, арка, гексагон, полароид",
        "2×2",
        Icons.Rounded.Image,
        PhotoWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.SLIDESHOW,
        "Автосмена выбранных фото по таймеру + кнопки ◀ и ▶ прямо на виджете",
        "3×3",
        Icons.Rounded.Collections,
        SlideshowWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.HABIT,
        "Счётчик стаканов воды или любой цели с кнопками + и − на экране",
        "4×2",
        Icons.Rounded.WaterDrop,
        HabitWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.NOTES,
        "Интерактивный список задач с отметкой галочек на рабочем столе",
        "4×3",
        Icons.Rounded.CheckBox,
        NotesWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.DAY_COUNTER,
        "Сколько дней осталось до отпуска/события или прошло с важной даты",
        "3×2",
        Icons.Rounded.Event,
        DayCounterWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.CALENDAR,
        "Стеклянная сетка текущего месяца с подсветкой сегодняшнего числа",
        "4×3",
        Icons.Rounded.CalendarMonth,
        CalendarWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.ANALOG_CLOCK,
        "Минималистичный круглый стеклянный циферблат с плавными стрелками",
        "2×2",
        Icons.Rounded.Schedule,
        AnalogClockWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.SYSTEM,
        "Кольцо заряда батареи, статус питания, ОЗУ и свободная память",
        "4×2",
        Icons.Rounded.BatteryChargingFull,
        SystemWidgetProvider::class.java
    ),
    WidgetCatalogCardData(
        WidgetKind.QUOTE,
        "Вдохновляющие фразы + ваши собственные цитаты со сменой по нажатию",
        "4×2",
        Icons.Rounded.FormatQuote,
        QuoteWidgetProvider::class.java
    )
)

@Composable
fun GlassStudioScreen(
    settings: WidgetSettings,
    editingWidget: WidgetKind?,
    isSystemConfigureMode: Boolean,
    onOpenWidgetEditor: (WidgetKind) -> Unit,
    onCloseWidgetEditor: () -> Unit,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val resolved = settings.resolveColors()
    val accent = Color(resolved.accentArgb)
    val secondary = Color(resolved.secondaryArgb)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070E))
    ) {
        // Modern atmospheric multi-orb background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.10f),
                    radius = size.width * 0.88f
                ),
                radius = size.width * 0.88f,
                center = Offset(size.width * 0.12f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.82f),
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = Offset(size.width * 0.90f, size.height * 0.82f)
            )
        }

        AnimatedContent(targetState = editingWidget, label = "editor_transition") { currentEditing ->
            if (currentEditing != null) {
                BackHandler { onCloseWidgetEditor() }
                FocusedWidgetEditorScreen(
                    kind = currentEditing,
                    settings = settings,
                    resolved = resolved,
                    isSystemConfigureMode = isSystemConfigureMode,
                    onBack = onCloseWidgetEditor,
                    onSettingsChange = onSettingsChange
                )
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        ModernTopHeader(settings = settings, accent = accent)
                    },
                    bottomBar = {
                        ModernBottomBar(
                            selectedTab = selectedTab,
                            accent = accent,
                            onSelect = { selectedTab = it }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            0 -> WidgetsCatalogTab(
                                settings = settings,
                                resolved = resolved,
                                onOpenEditor = onOpenWidgetEditor,
                                onSettingsChange = onSettingsChange
                            )
                            else -> GlassDesignStudioTab(
                                settings = settings,
                                resolved = resolved,
                                onSettingsChange = onSettingsChange
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernTopHeader(settings: WidgetSettings, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "GlassWidgets",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "2.1",
                        color = Color(0xFF07070E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "11 виджетов • живая настройка",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (settings.useCustomHue) "Свой спектр" else settings.palette.displayName,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ModernBottomBar(
    selectedTab: Int,
    accent: Color,
    onSelect: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "Виджеты (11)", Icons.Rounded.Widgets),
        Triple(1, "Стиль и цвет", Icons.Rounded.Palette)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xD911111E))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color.White.copy(alpha = 0.22f), accent.copy(alpha = 0.5f), Color.White.copy(alpha = 0.16f))
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEach { (idx, title, icon) ->
                val active = selectedTab == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (active) accent.copy(alpha = 0.24f) else Color.Transparent)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 8.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (active) accent else Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = title,
                        color = if (active) Color.White else Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassSurfaceCard(
    resolved: ResolvedGlassColors,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val accent = Color(resolved.accentArgb)
    val secondary = Color(resolved.secondaryArgb)
    val shape = RoundedCornerShape(resolved.cornerRadiusDp.coerceIn(14f, 28f).dp)

    val bgColors = when (resolved.glassStyle) {
        GlassStyle.OLED_BLACK -> listOf(Color(0xEB05050A), Color(0xF2030306))
        GlassStyle.NEON_TINT -> listOf(accent.copy(alpha = 0.22f), Color(resolved.darkTintArgb).copy(alpha = 0.85f))
        GlassStyle.CRYSTAL_CLEAR -> listOf(Color(0x77161828), Color(0x660B0D18))
        GlassStyle.FROSTED -> listOf(
            Color(resolved.darkTintArgb).copy(alpha = 0.76f),
            Color(0xFF0C0C17).copy(alpha = 0.85f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(bgColors))
            .border(
                width = if (resolved.borderGlow) 1.3.dp else 0.9.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.30f),
                        accent.copy(alpha = if (resolved.borderGlow) 0.62f else 0.26f),
                        secondary.copy(alpha = 0.34f)
                    )
                ),
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun QuickPaletteBar(
    settings: WidgetSettings,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassPalette.entries.forEach { pal ->
            val selected = !settings.useCustomHue && settings.palette == pal
            val col = Color(pal.accentHex)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) col.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) col else Color.White.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
                    .clickable {
                        onSettingsChange(settings.copy(palette = pal, useCustomHue = false, customHue = pal.defaultHue))
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(pal.accentHex), Color(pal.secondaryHex))))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = pal.displayName,
                    color = if (selected) Color.White else Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun WidgetsCatalogTab(
    settings: WidgetSettings,
    resolved: ResolvedGlassColors,
    onOpenEditor: (WidgetKind) -> Unit,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    val context = LocalContext.current
    val accent = Color(resolved.accentArgb)
    val categories = listOf("Все", "Часы", "Фото", "Полезные", "Система")
    var selectedCategory by remember { mutableStateOf("Все") }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "Все") ALL_WIDGET_CARDS
        else ALL_WIDGET_CARDS.filter { it.kind.category == selectedCategory }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick 1-tap color strip right at the top
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Быстрая смена оттенка всех виджетов:",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                QuickPaletteBar(settings = settings, onSettingsChange = onSettingsChange)
            }
        }

        // Category filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val active = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) accent else Color.White.copy(alpha = 0.07f))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            color = if (active) Color(0xFF07070E) else Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Widget cards — tap card or "Настроить" to open live editor for THAT widget!
        items(filtered, key = { it.kind.id }) { card ->
            GlassSurfaceCard(
                resolved = resolved,
                onClick = { onOpenEditor(card.kind) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(accent.copy(alpha = 0.18f))
                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = card.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = card.kind.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = card.sizeBadge,
                                    color = accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = card.subtitle,
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Live status chip + 2 clear action buttons ("Настроить" & "На экран")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildWidgetLiveSummary(card.kind, settings),
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onOpenEditor(card.kind) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Настроить", color = Color.White, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = {
                                val ok = WidgetUpdater.requestPinWidget(context, card.providerClass)
                                if (ok) {
                                    Toast.makeText(context, "Добавляем «${card.kind.title}» на экран", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Удерживайте рабочий стол → Виджеты → GlassWidgets → «${card.kind.title}»",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("На экран", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

private fun buildWidgetLiveSummary(kind: WidgetKind, s: WidgetSettings): String {
    return when (kind) {
        WidgetKind.DIGITAL_CLOCK -> "${if (s.clockUse24Hour) "24ч" else "12ч"}${if (s.clockShowSeconds) ":сек" else ""} • ${s.clockFontSizeSp.toInt()}sp"
        WidgetKind.ANALOG_CLOCK -> "Стиль: ${s.glassStyle.displayName}"
        WidgetKind.PHOTO -> "Рамка: ${s.photoShape.displayName} • ${if (s.staticPhotoPath != null) "Фото выбрано" else "Нет фото"}"
        WidgetKind.SLIDESHOW -> "Фото: ${s.slideshowPaths.size} шт. • каждые ${s.slideshowIntervalMinutes} мин"
        WidgetKind.WEATHER -> {
            val (em, _) = WeatherService.describeWeatherCode(s.weatherCode)
            val sign = if (s.weatherTempC > 0) "+" else ""
            "$em ${s.weatherCity}: $sign${s.weatherTempC}°"
        }
        WidgetKind.HABIT -> "${s.habitTitle}: ${s.habitCount} / ${s.habitGoal}"
        WidgetKind.NOTES -> "Выполнено: ${s.notes.count { it.done }} из ${s.notes.size}"
        WidgetKind.DAY_COUNTER -> "${s.counterTitle} • ${s.counterDateIso}"
        WidgetKind.CALENDAR -> "Автообновление даты • Пн–Вс"
        WidgetKind.SYSTEM -> "Аккумулятор, ОЗУ и накопитель"
        WidgetKind.QUOTE -> "Цитат в базе: ${WidgetPreferences.getAllQuotes(s).size}"
    }
}

/**
 * Dedicated per-widget interactive editor with real-time WYSIWYG preview at the top!
 */
@Composable
private fun FocusedWidgetEditorScreen(
    kind: WidgetKind,
    settings: WidgetSettings,
    resolved: ResolvedGlassColors,
    isSystemConfigureMode: Boolean,
    onBack: () -> Unit,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    val context = LocalContext.current
    val accent = Color(resolved.accentArgb)
    val scope = rememberCoroutineScope()
    val cardMeta = remember(kind) { ALL_WIDGET_CARDS.first { it.kind == kind } }

    var newNoteText by remember { mutableStateOf("") }
    var newQuoteText by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }
    var cityResults by remember { mutableStateOf<List<CitySearchResult>>(emptyList()) }
    var isSearchingWeather by remember { mutableStateOf(false) }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = WidgetPreferences.importPhotoToInternal(context, uri, "photos")
            if (saved != null) {
                onSettingsChange(settings.copy(staticPhotoPath = saved))
                Toast.makeText(context, "Фото сохранено!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val imported = uris.mapNotNull { WidgetPreferences.importPhotoToInternal(context, it, "slideshow") }
            if (imported.isNotEmpty()) {
                val merged = (settings.slideshowPaths + imported).takeLast(40)
                onSettingsChange(settings.copy(slideshowPaths = merged, slideshowIndex = 0))
                WidgetScheduler.scheduleSlideshow(context)
                Toast.makeText(context, "Добавлено фото: ${imported.size}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accent,
        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = accent,
        unfocusedLabelColor = Color(0xFF94A3B8),
        cursorColor = accent
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White)
                    }
                    Column {
                        Text(
                            text = kind.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Живой предпросмотр и настройка",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }
                if (isSystemConfigureMode) {
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Готово", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            val ok = WidgetUpdater.requestPinWidget(context, cardMeta.providerClass)
                            if (ok) {
                                Toast.makeText(context, "Добавляем «${kind.title}» на экран", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Удерживайте рабочий стол → Виджеты → GlassWidgets → «${kind.title}»",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("На экран", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live WYSIWYG Widget Preview Box
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ПРЕДПРОСМОТР НА ЭКРАНЕ",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    LiveWidgetPreviewBox(kind = kind, settings = settings, resolved = resolved)
                }
            }

            // 2. Quick Theme Palette Strip inside every editor
            item {
                GlassSurfaceCard(resolved = resolved) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Цвет стекла и акцентов", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        QuickPaletteBar(settings = settings, onSettingsChange = onSettingsChange)
                    }
                }
            }

            // 3. Specific Controls for THIS Widget
            when (kind) {
                WidgetKind.DIGITAL_CLOCK -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Настройки цифровых часов", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                            SettingToggleRow("24-часовой формат времени", settings.clockUse24Hour, accent) {
                                onSettingsChange(settings.copy(clockUse24Hour = it))
                            }
                            SettingToggleRow("Показывать секунды", settings.clockShowSeconds, accent) {
                                onSettingsChange(settings.copy(clockShowSeconds = it))
                            }
                            SettingToggleRow("Показывать дату и день недели", settings.clockShowDate, accent) {
                                onSettingsChange(settings.copy(clockShowDate = it))
                            }

                            Text("Размер цифр: ${settings.clockFontSizeSp.toInt()} sp", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            Slider(
                                value = settings.clockFontSizeSp,
                                onValueChange = { onSettingsChange(settings.copy(clockFontSizeSp = it)) },
                                valueRange = 34f..58f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )

                            OutlinedTextField(
                                value = settings.clockLabel,
                                onValueChange = { onSettingsChange(settings.copy(clockLabel = it.take(28))) },
                                label = { Text("Подпись над часами (оставьте пустым, чтобы скрыть)") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                WidgetKind.ANALOG_CLOCK, WidgetKind.CALENDAR, WidgetKind.SYSTEM -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Оформление стеклянной панели", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            GlassStyleSelector(settings = settings, accent = accent, onSettingsChange = onSettingsChange)
                            Text("Плотность стекла: ${(settings.glassOpacity * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            Slider(
                                value = settings.glassOpacity,
                                onValueChange = { onSettingsChange(settings.copy(glassOpacity = it)) },
                                valueRange = 0.20f..0.92f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )
                            SettingToggleRow("Неоновое свечение рамки", settings.borderGlow, accent) {
                                onSettingsChange(settings.copy(borderGlow = it))
                            }
                        }
                    }
                }

                WidgetKind.PHOTO -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Настройка фото в рамке", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Button(
                                onClick = { singlePhotoPicker.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Выбрать фотографию из галереи", fontWeight = FontWeight.Bold)
                            }

                            PhotoShapePickerRow(settings = settings, accent = accent, onSettingsChange = onSettingsChange)

                            Text("Приглушение яркости фото (под тёмную тему): ${settings.photoDimPercent}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            Slider(
                                value = settings.photoDimPercent.toFloat(),
                                onValueChange = { onSettingsChange(settings.copy(photoDimPercent = it.toInt())) },
                                valueRange = 0f..50f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )

                            OutlinedTextField(
                                value = settings.photoCaption,
                                onValueChange = { onSettingsChange(settings.copy(photoCaption = it.take(26))) },
                                label = { Text("Подпись на рамке (необязательно)") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                WidgetKind.SLIDESHOW -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Слайд-шоу (${settings.slideshowPaths.size} фото)", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { multiPhotoPicker.launch("image/*") },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Добавить фото", fontWeight = FontWeight.Bold)
                                }
                                if (settings.slideshowPaths.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val next = (settings.slideshowIndex + 1) % settings.slideshowPaths.size
                                            onSettingsChange(settings.copy(slideshowIndex = next))
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Следующее ▶", color = Color.White)
                                    }
                                }
                            }

                            if (settings.slideshowPaths.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    settings.slideshowPaths.forEachIndexed { idx, path ->
                                        val bmp = remember(path) { BitmapFactory.decodeFile(path)?.asImageBitmap() }
                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(
                                                    if (idx == settings.slideshowIndex) 2.dp else 1.dp,
                                                    if (idx == settings.slideshowIndex) accent else Color.White.copy(alpha = 0.2f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    val updated = settings.slideshowPaths.toMutableList().apply { removeAt(idx) }
                                                    onSettingsChange(settings.copy(slideshowPaths = updated, slideshowIndex = 0))
                                                }
                                        ) {
                                            if (bmp != null) {
                                                Image(bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            }
                                        }
                                    }
                                }
                                Text("Нажмите на миниатюру, чтобы убрать фото из списка", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }

                            PhotoShapePickerRow(settings = settings, accent = accent, onSettingsChange = onSettingsChange)

                            SettingToggleRow("Случайный порядок фото (Shuffle)", settings.slideshowShuffle, accent) {
                                onSettingsChange(settings.copy(slideshowShuffle = it))
                            }

                            Text("Интервал автосмены:", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            val intervals = listOf(15 to "15 мин", 30 to "30 мин", 60 to "1 час", 360 to "6 ч", 1440 to "24 ч")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                intervals.forEach { (mins, label) ->
                                    val selected = settings.slideshowIntervalMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else Color.White.copy(alpha = 0.07f))
                                            .clickable {
                                                onSettingsChange(settings.copy(slideshowIntervalMinutes = mins))
                                                WidgetScheduler.scheduleSlideshow(context)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color(0xFF07070E) else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                WidgetKind.WEATHER -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Город: ${settings.weatherCity}", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                OutlinedButton(
                                    onClick = {
                                        isSearchingWeather = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { WeatherService.fetchAndSaveWeather(context) }
                                            isSearchingWeather = false
                                            if (ok) {
                                                onSettingsChange(WidgetPreferences.load(context))
                                                Toast.makeText(context, "Погода обновлена!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Проверьте подключение к интернету", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isSearchingWeather) {
                                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent)
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Обновить сейчас", color = Color.White, fontSize = 12.sp)
                                }
                            }

                            Text("Быстрый выбор города:", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WeatherService.PRESET_CITIES.forEach { c ->
                                    val active = settings.weatherCity.equals(c.name, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) accent else Color.White.copy(alpha = 0.07f))
                                            .clickable {
                                                val next = settings.copy(weatherCity = c.name, weatherLat = c.lat, weatherLon = c.lon)
                                                onSettingsChange(next)
                                                scope.launch {
                                                    val ok = withContext(Dispatchers.IO) { WeatherService.fetchAndSaveWeather(context) }
                                                    if (ok) onSettingsChange(WidgetPreferences.load(context))
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = c.name,
                                            color = if (active) Color(0xFF07070E) else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = cityQuery,
                                    onValueChange = { cityQuery = it },
                                    label = { Text("Поиск любого города мира") },
                                    singleLine = true,
                                    colors = tfColors,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (cityQuery.trim().length >= 2) {
                                            isSearchingWeather = true
                                            scope.launch {
                                                cityResults = withContext(Dispatchers.IO) { WeatherService.searchCity(cityQuery) }
                                                isSearchingWeather = false
                                                if (cityResults.isEmpty()) {
                                                    Toast.makeText(context, "Город не найден", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Найти")
                                }
                            }

                            cityResults.forEach { found ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.07f))
                                        .clickable {
                                            cityResults = emptyList()
                                            cityQuery = ""
                                            onSettingsChange(settings.copy(weatherCity = found.name, weatherLat = found.lat, weatherLon = found.lon))
                                            scope.launch {
                                                val ok = withContext(Dispatchers.IO) { WeatherService.fetchAndSaveWeather(context) }
                                                if (ok) onSettingsChange(WidgetPreferences.load(context))
                                            }
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${found.name}, ${found.country}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("Выбрать →", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                WidgetKind.HABIT -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Трекер воды и привычек", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                            val presets = listOf(
                                Triple("💧 Вода за день", "стаканов", 8),
                                Triple("☕ Кофе", "чашек", 3),
                                Triple("🏃 Разминка", "раз", 5),
                                Triple("📖 Чтение", "глав", 2)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { (t, u, g) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                onSettingsChange(settings.copy(habitTitle = t, habitUnit = u, habitGoal = g))
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(t, color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = settings.habitTitle,
                                onValueChange = { onSettingsChange(settings.copy(habitTitle = it.take(26))) },
                                label = { Text("Название цели") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = settings.habitUnit,
                                onValueChange = { onSettingsChange(settings.copy(habitUnit = it.take(16))) },
                                label = { Text("Единица измерения (стаканов, раз, мин)") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Дневная цель: ${settings.habitGoal} ${settings.habitUnit}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            Slider(
                                value = settings.habitGoal.toFloat(),
                                onValueChange = { onSettingsChange(settings.copy(habitGoal = it.toInt().coerceAtLeast(1))) },
                                valueRange = 1f..20f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSettingsChange(settings.copy(habitCount = (settings.habitCount - 1).coerceAtLeast(0))) },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("−1", color = Color.White, fontWeight = FontWeight.Bold) }
                                Button(
                                    onClick = { onSettingsChange(settings.copy(habitCount = settings.habitCount + 1)) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("+1 сейчас", fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = { onSettingsChange(settings.copy(habitCount = 0)) },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Сбросить 0", color = Color(0xFF94A3B8)) }
                            }

                            SettingToggleRow("Автосброс счётчика каждый новый день", settings.habitAutoResetDaily, accent) {
                                onSettingsChange(settings.copy(habitAutoResetDaily = it))
                            }
                        }
                    }
                }

                WidgetKind.DAY_COUNTER -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Настройка события", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            OutlinedTextField(
                                value = settings.counterTitle,
                                onValueChange = { onSettingsChange(settings.copy(counterTitle = it.take(30))) },
                                label = { Text("Название события") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Дата: ${settings.counterDateIso}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Button(
                                    onClick = {
                                        val cur = try { LocalDate.parse(settings.counterDateIso) } catch (_: Exception) { LocalDate.now().plusDays(30) }
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d ->
                                                onSettingsChange(settings.copy(counterDateIso = LocalDate.of(y, m + 1, d).toString()))
                                            },
                                            cur.year,
                                            cur.monthValue - 1,
                                            cur.dayOfMonth
                                        ).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Выбрать дату", fontWeight = FontWeight.Bold)
                                }
                            }
                            SettingToggleRow("Считать сколько дней ПРОШЛО с даты", settings.counterCountUp, accent) {
                                onSettingsChange(settings.copy(counterCountUp = it))
                            }
                        }
                    }
                }

                WidgetKind.NOTES -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Список задач на виджете", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newNoteText,
                                    onValueChange = { newNoteText = it.take(55) },
                                    label = { Text("Новая заметка или задача") },
                                    singleLine = true,
                                    colors = tfColors,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val t = newNoteText.trim()
                                        if (t.isNotEmpty()) {
                                            onSettingsChange(settings.copy(notes = settings.notes + NoteItem(UUID.randomUUID().toString(), t, false)))
                                            newNoteText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Добавить")
                                }
                            }

                            settings.notes.forEachIndexed { idx, note ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            val updated = settings.notes.mapIndexed { i, item -> if (i == idx) item.copy(done = !item.done) else item }
                                            onSettingsChange(settings.copy(notes = updated))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (note.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (note.done) accent else Color(0xFF94A3B8)
                                        )
                                    }
                                    Text(
                                        text = note.text,
                                        color = if (note.done) Color(0xFF94A3B8) else Color.White,
                                        textDecoration = if (note.done) TextDecoration.LineThrough else TextDecoration.None,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val updated = settings.notes.toMutableList().apply { removeAt(idx) }
                                            onSettingsChange(settings.copy(notes = updated))
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                WidgetKind.QUOTE -> item {
                    GlassSurfaceCard(resolved = resolved) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Коллекция цитат", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            val allQuotes = WidgetPreferences.getAllQuotes(settings)
                            OutlinedButton(
                                onClick = {
                                    onSettingsChange(settings.copy(quoteIndex = (settings.quoteIndex + 1) % allQuotes.size))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Переключить на следующую цитату ↻", color = accent, fontWeight = FontWeight.Bold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newQuoteText,
                                    onValueChange = { newQuoteText = it.take(140) },
                                    label = { Text("Добавить свою фразу / мотивацию") },
                                    singleLine = true,
                                    colors = tfColors,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val t = newQuoteText.trim()
                                        if (t.isNotEmpty()) {
                                            onSettingsChange(settings.copy(customQuotes = listOf(t) + settings.customQuotes, quoteIndex = 0))
                                            newQuoteText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF07070E)),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Добавить")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun LiveWidgetPreviewBox(
    kind: WidgetKind,
    settings: WidgetSettings,
    resolved: ResolvedGlassColors
) {
    val accent = Color(resolved.accentArgb)
    val secondary = Color(resolved.secondaryArgb)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF141122), Color(0xFF0A1320))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            WidgetKind.DIGITAL_CLOCK -> {
                GlassSurfaceCard(resolved = resolved) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (settings.clockLabel.isNotBlank()) {
                            Text(
                                text = settings.clockLabel.uppercase(Locale.getDefault()),
                                color = accent,
                                fontSize = 10.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val pattern = when {
                            settings.clockUse24Hour && settings.clockShowSeconds -> "HH:mm:ss"
                            settings.clockUse24Hour -> "HH:mm"
                            settings.clockShowSeconds -> "hh:mm:ss a"
                            else -> "hh:mm a"
                        }
                        Text(
                            text = LocalTime.now().format(DateTimeFormatter.ofPattern(pattern)),
                            color = Color.White,
                            fontSize = settings.clockFontSizeSp.coerceIn(32f, 54f).sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (settings.clockShowDate) {
                            Text(
                                text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru"))),
                                color = secondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            WidgetKind.PHOTO, WidgetKind.SLIDESHOW -> {
                val path = if (kind == WidgetKind.PHOTO) settings.staticPhotoPath
                else settings.slideshowPaths.getOrNull(settings.slideshowIndex.coerceAtLeast(0))
                val rendered = remember(
                    path,
                    settings.photoShape,
                    settings.photoCaption,
                    settings.photoDimPercent,
                    resolved
                ) {
                    GlassBitmapRenderer.renderShapedPhoto(
                        photoPath = path,
                        shape = if (kind == WidgetKind.PHOTO) settings.photoShape else settings.photoShape,
                        caption = if (kind == WidgetKind.PHOTO) settings.photoCaption else "",
                        colors = resolved,
                        dimPercent = settings.photoDimPercent,
                        sizePx = 400
                    ).asImageBitmap()
                }
                Image(
                    bitmap = rendered,
                    contentDescription = null,
                    modifier = Modifier.size(190.dp)
                )
            }

            WidgetKind.CALENDAR -> {
                val calBmp = remember(resolved) {
                    GlassBitmapRenderer.renderCalendarBitmap(resolved, 500, 440).asImageBitmap()
                }
                Image(
                    bitmap = calBmp,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp),
                    contentScale = ContentScale.Fit
                )
            }

            WidgetKind.WEATHER -> {
                val (emoji, desc) = WeatherService.describeWeatherCode(settings.weatherCode)
                val sign = if (settings.weatherTempC > 0) "+" else ""
                val fSign = if (settings.weatherFeelsC > 0) "+" else ""
                GlassSurfaceCard(resolved = resolved) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(emoji, fontSize = 36.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(settings.weatherCity.uppercase(), color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(desc, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Ощущ. $fSign${settings.weatherFeelsC}° • Ветер ${String.format(Locale.US, "%.1f", settings.weatherWindMs)} м/с", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        }
                        Text("$sign${settings.weatherTempC}°", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            WidgetKind.HABIT -> {
                val goal = settings.habitGoal.coerceAtLeast(1)
                val pct = (settings.habitCount * 100) / goal
                GlassSurfaceCard(resolved = resolved) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) { Text("−", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(settings.habitTitle.uppercase(), color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${settings.habitCount} / $goal", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text("${settings.habitUnit} • $pct%", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.22f))
                                .border(1.dp, accent, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) { Text("+", color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            WidgetKind.DAY_COUNTER -> {
                val today = LocalDate.now()
                val target = try { LocalDate.parse(settings.counterDateIso) } catch (_: Exception) { today.plusDays(30) }
                val diff = ChronoUnit.DAYS.between(today, target)
                val days = if (settings.counterCountUp) abs(ChronoUnit.DAYS.between(target, today)) else diff.coerceAtLeast(0)
                GlassSurfaceCard(resolved = resolved) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(settings.counterTitle.ifBlank { "Событие" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(days.toString(), color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp)
                        Text(
                            if (settings.counterCountUp) "дней прошло • с ${settings.counterDateIso}" else "дней осталось • ${settings.counterDateIso}",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            WidgetKind.NOTES -> {
                GlassSurfaceCard(resolved = resolved) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Заметки • ${settings.notes.count { it.done }}/${settings.notes.size}", color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        settings.notes.take(4).forEach { n ->
                            Text(
                                text = (if (n.done) "☑  " else "☐  ") + n.text,
                                color = if (n.done) Color(0xFF94A3B8) else Color.White,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            WidgetKind.QUOTE -> {
                val qList = WidgetPreferences.getAllQuotes(settings)
                val q = qList[settings.quoteIndex.coerceIn(0, qList.lastIndex)]
                GlassSurfaceCard(resolved = resolved) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("✦ ЦИТАТА ДНЯ", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("«$q»", color = Color.White, fontSize = 14.sp, fontStyle = FontStyle.Italic)
                    }
                }
            }

            WidgetKind.ANALOG_CLOCK, WidgetKind.SYSTEM -> {
                val ring = remember(resolved) {
                    GlassBitmapRenderer.renderBatteryRing(88, true, resolved, 180).asImageBitmap()
                }
                GlassSurfaceCard(resolved = resolved) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        Image(bitmap = ring, contentDescription = null, modifier = Modifier.size(72.dp))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(kind.title.uppercase(), color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Стиль: ${settings.glassStyle.displayName}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Палитра: ${settings.palette.displayName}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassDesignStudioTab(
    settings: WidgetSettings,
    resolved: ResolvedGlassColors,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    val accent = Color(resolved.accentArgb)
    val secondary = Color(resolved.secondaryArgb)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassSurfaceCard(resolved = resolved) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${settings.glassStyle.displayName.uppercase()} • ${if (settings.useCustomHue) "СВОЙ ЦВЕТ" else settings.palette.displayName.uppercase()}",
                        color = accent,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("14:28", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Пятница, 11 декабря • +21° ⛅", color = secondary, fontSize = 13.sp)
                }
            }
        }

        // 4 Glass Modes
        item {
            GlassSurfaceCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Режим стеклянной поверхности", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    GlassStyleSelector(settings = settings, accent = accent, onSettingsChange = onSettingsChange)
                }
            }
        }

        // 12 Curated Palettes
        item {
            GlassSurfaceCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("12 цветовых гамм (4 розовых оттенка)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    GlassPalette.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { pal ->
                                val selected = !settings.useCustomHue && settings.palette == pal
                                val pCol = Color(pal.accentHex)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) pCol.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) pCol else Color.White.copy(alpha = 0.12f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onSettingsChange(settings.copy(palette = pal, useCustomHue = false, customHue = pal.defaultHue))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Color(pal.accentHex), Color(pal.secondaryHex))))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(pal.displayName, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Hue + Sliders
        item {
            GlassSurfaceCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingToggleRow("Свободный выбор любого оттенка (Hue)", settings.useCustomHue, accent) {
                        onSettingsChange(settings.copy(useCustomHue = it))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFF3B30),
                                        Color(0xFFFFCC00),
                                        Color(0xFF34C759),
                                        Color(0xFF38BDF8),
                                        Color(0xFFA855F7),
                                        Color(0xFFF472B6),
                                        Color(0xFFFF2E93),
                                        Color(0xFFFF3B30)
                                    )
                                )
                            )
                    )

                    Text("Оттенок спектра: ${settings.customHue.toInt()}°", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.customHue,
                        onValueChange = { onSettingsChange(settings.copy(useCustomHue = true, customHue = it)) },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Насыщенность цвета: ${(settings.customSaturation * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.customSaturation,
                        onValueChange = { onSettingsChange(settings.copy(useCustomHue = true, customSaturation = it)) },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Плотность стекла: ${(settings.glassOpacity * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.glassOpacity,
                        onValueChange = { onSettingsChange(settings.copy(glassOpacity = it)) },
                        valueRange = 0.18f..0.92f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Скругление углов: ${settings.cornerRadiusDp.toInt()} dp", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.cornerRadiusDp,
                        onValueChange = { onSettingsChange(settings.copy(cornerRadiusDp = it)) },
                        valueRange = 12f..32f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    SettingToggleRow("Неоновое свечение стеклянной рамки", settings.borderGlow, accent) {
                        onSettingsChange(settings.copy(borderGlow = it))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun GlassStyleSelector(
    settings: WidgetSettings,
    accent: Color,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlassStyle.entries.forEach { st ->
            val selected = settings.glassStyle == st
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent else Color.White.copy(alpha = 0.07f))
                    .clickable { onSettingsChange(settings.copy(glassStyle = st)) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = st.displayName,
                    color = if (selected) Color(0xFF07070E) else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PhotoShapePickerRow(
    settings: WidgetSettings,
    accent: Color,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Форма фоторамки (6 вариантов):", color = Color(0xFFCBD5E1), fontSize = 12.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PhotoShape.entries.forEach { shape ->
                val selected = settings.photoShape == shape
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accent else Color.White.copy(alpha = 0.07f))
                        .clickable { onSettingsChange(settings.copy(photoShape = shape)) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = shape.displayName,
                        color = if (selected) Color(0xFF07070E) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    accent: Color,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF07070E), checkedTrackColor = accent)
        )
    }
}
