package com.glasswidgets.app.ui

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasswidgets.app.data.GlassPalette
import com.glasswidgets.app.data.NoteItem
import com.glasswidgets.app.data.PhotoShape
import com.glasswidgets.app.data.ResolvedGlassColors
import com.glasswidgets.app.data.WidgetPreferences
import com.glasswidgets.app.data.WidgetSettings
import com.glasswidgets.app.widget.AnalogClockWidgetProvider
import com.glasswidgets.app.widget.CalendarWidgetProvider
import com.glasswidgets.app.widget.DayCounterWidgetProvider
import com.glasswidgets.app.widget.DigitalClockWidgetProvider
import com.glasswidgets.app.widget.NotesWidgetProvider
import com.glasswidgets.app.widget.PhotoWidgetProvider
import com.glasswidgets.app.widget.QuoteWidgetProvider
import com.glasswidgets.app.widget.SlideshowWidgetProvider
import com.glasswidgets.app.widget.SystemWidgetProvider
import com.glasswidgets.app.widget.WidgetScheduler
import com.glasswidgets.app.widget.WidgetUpdater
import java.io.File
import java.time.LocalDate
import java.util.UUID

private data class WidgetCatalogEntry(
    val title: String,
    val subtitle: String,
    val sizeBadge: String,
    val icon: ImageVector,
    val providerClass: Class<*>
)

@Composable
fun GlassStudioScreen(
    settings: WidgetSettings,
    initialTab: Int,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val resolved = settings.resolveColors()
    val accent = Color(resolved.accentArgb)
    val secondary = Color(resolved.secondaryArgb)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080810))
    ) {
        // Ambient glassmorphic glow background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.15f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.78f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.88f, size.height * 0.78f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "GlassWidgets",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Комбайн тёмных стеклянных виджетов",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f))
                                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (settings.useCustomHue) "Свой цвет" else settings.palette.displayName,
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            bottomBar = {
                GlassBottomNav(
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
                    0 -> WidgetsGalleryTab(
                        resolved = resolved,
                        onOpenContentTab = { selectedTab = 2 }
                    )
                    1 -> ThemeStudioTab(
                        settings = settings,
                        resolved = resolved,
                        onSettingsChange = onSettingsChange
                    )
                    else -> ContentStudioTab(
                        settings = settings,
                        resolved = resolved,
                        onSettingsChange = onSettingsChange
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassBottomNav(
    selectedTab: Int,
    accent: Color,
    onSelect: (Int) -> Unit
) {
    val items = listOf(
        Triple(0, "Виджеты", Icons.Rounded.Widgets),
        Triple(1, "Тема и цвет", Icons.Rounded.Palette),
        Triple(2, "Контент", Icons.Rounded.Tune)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xCC12121F))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color.White.copy(alpha = 0.2f), accent.copy(alpha = 0.45f), Color.White.copy(alpha = 0.15f))
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEach { (idx, label, icon) ->
                val active = selectedTab == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (active) accent.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { onSelect(idx) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (active) accent else Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = if (active) Color.White else Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCard(
    resolved: ResolvedGlassColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accent = Color(resolved.accentArgb)
    val secondary = Color(resolved.secondaryArgb)
    val shape = RoundedCornerShape(resolved.cornerRadiusDp.coerceIn(14f, 28f).dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(resolved.darkTintArgb).copy(alpha = 0.72f),
                        Color(0xFF0E0E1A).copy(alpha = 0.82f)
                    )
                )
            )
            .border(
                width = if (resolved.borderGlow) 1.2.dp else 0.8.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        accent.copy(alpha = if (resolved.borderGlow) 0.55f else 0.25f),
                        secondary.copy(alpha = 0.30f)
                    )
                ),
                shape = shape
            )
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun WidgetsGalleryTab(
    resolved: ResolvedGlassColors,
    onOpenContentTab: () -> Unit
) {
    val context = LocalContext.current
    val accent = Color(resolved.accentArgb)

    val catalog = remember {
        listOf(
            WidgetCatalogEntry(
                "Цифровые часы",
                "Время 24ч/12ч, дата, день недели и подпись в стеклянном стиле",
                "4×2",
                Icons.Rounded.AccessTime,
                DigitalClockWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Аналоговые часы",
                "Минималистичный стеклянный циферблат с плавными стрелками",
                "2×2",
                Icons.Rounded.Schedule,
                AnalogClockWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Фото на экран",
                "Любое фото в форме стекла, круга, сердца или полароида",
                "2×2",
                Icons.Rounded.Image,
                PhotoWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Меняющиеся фото",
                "Слайд-шоу из выбранных фото по таймеру + смена по нажатию",
                "3×3",
                Icons.Rounded.Collections,
                SlideshowWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Счётчик дней",
                "Сколько осталось до важного события или прошло со дня X",
                "3×2",
                Icons.Rounded.Event,
                DayCounterWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Заметки и Чек-лист",
                "Отмечайте выполненные дела прямо на рабочем столе",
                "4×3",
                Icons.Rounded.CheckBox,
                NotesWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Календарь",
                "Мини-сетка текущего месяца с подсветкой сегодняшнего дня",
                "4×3",
                Icons.Rounded.CalendarMonth,
                CalendarWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Батарея и Система",
                "Кольцо заряда, статус зарядки, ОЗУ и свободная память",
                "4×2",
                Icons.Rounded.BatteryChargingFull,
                SystemWidgetProvider::class.java
            ),
            WidgetCatalogEntry(
                "Цитата дня",
                "Вдохновляющие цитаты + ваши собственные, смена по тапу",
                "4×2",
                Icons.Rounded.FormatQuote,
                QuoteWidgetProvider::class.java
            )
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(resolved = resolved) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Все 9 виджетов готовы",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Нажмите «На экран» на любом виджете или удерживайте рабочий стол → Виджеты → GlassWidgets.",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    IconButton(onClick = onOpenContentTab) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Настроить", tint = accent)
                    }
                }
            }
        }

        items(catalog) { entry ->
            GlassCard(resolved = resolved) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.title,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = entry.sizeBadge,
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = entry.subtitle,
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val ok = WidgetUpdater.requestPinWidget(context, entry.providerClass)
                            if (ok) {
                                Toast.makeText(context, "Подтвердите добавление виджета «${entry.title}»", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Удерживайте рабочий стол → Виджеты → GlassWidgets",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF0A0A12)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("На экран", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ThemeStudioTab(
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
        // Live glass preview
        item {
            GlassCard(resolved = resolved) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ПРЕДПРОСМОТР СТЕКЛА",
                        color = accent,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "14:28",
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Четверг, 10 декабря",
                        color = secondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Прозрачность ${(settings.glassOpacity * 100).toInt()}% • Радиус ${settings.cornerRadiusDp.toInt()}dp",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Preset Palettes (including 3 Pink/Rose themes!)
        item {
            GlassCard(resolved = resolved) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Цветовые гаммы (от неона до розового)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val rows = GlassPalette.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { pal ->
                                    val selected = !settings.useCustomHue && settings.palette == pal
                                    val pColor = Color(pal.accentHex)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) pColor.copy(alpha = 0.24f)
                                                else Color.White.copy(alpha = 0.06f)
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) pColor else Color.White.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                onSettingsChange(
                                                    settings.copy(
                                                        palette = pal,
                                                        useCustomHue = false,
                                                        customHue = pal.defaultHue
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(pal.accentHex), Color(pal.secondaryHex))
                                                    )
                                                )
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = pal.displayName,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Hue & Glass Controls
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Свободный выбор цвета", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Плавная настройка любого оттенка", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                        Switch(
                            checked = settings.useCustomHue,
                            onCheckedChange = { onSettingsChange(settings.copy(useCustomHue = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF080810), checkedTrackColor = accent)
                        )
                    }

                    // Rainbow bar indicator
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

                    Text("Оттенок (Hue): ${settings.customHue.toInt()}°", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.customHue,
                        onValueChange = { onSettingsChange(settings.copy(useCustomHue = true, customHue = it)) },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Насыщенность: ${(settings.customSaturation * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.customSaturation,
                        onValueChange = { onSettingsChange(settings.copy(useCustomHue = true, customSaturation = it)) },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Плотность тёмного стекла: ${(settings.glassOpacity * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.glassOpacity,
                        onValueChange = { onSettingsChange(settings.copy(glassOpacity = it)) },
                        valueRange = 0.25f..0.90f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Text("Скругление углов: ${settings.cornerRadiusDp.toInt()} dp", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = settings.cornerRadiusDp,
                        onValueChange = { onSettingsChange(settings.copy(cornerRadiusDp = it)) },
                        valueRange = 12f..32f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Неоновое свечение стеклянной рамки", color = Color.White, fontSize = 13.sp)
                        Switch(
                            checked = settings.borderGlow,
                            onCheckedChange = { onSettingsChange(settings.copy(borderGlow = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF080810), checkedTrackColor = accent)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ContentStudioTab(
    settings: WidgetSettings,
    resolved: ResolvedGlassColors,
    onSettingsChange: (WidgetSettings) -> Unit
) {
    val context = LocalContext.current
    val accent = Color(resolved.accentArgb)

    var newNoteText by remember { mutableStateOf("") }
    var newQuoteText by remember { mutableStateOf("") }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = WidgetPreferences.importPhotoToInternal(context, uri, "photos")
            if (savedPath != null) {
                onSettingsChange(settings.copy(staticPhotoPath = savedPath))
                Toast.makeText(context, "Фото обновлено на виджете", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val imported = uris.mapNotNull { WidgetPreferences.importPhotoToInternal(context, it, "slideshow") }
            if (imported.isNotEmpty()) {
                val merged = (settings.slideshowPaths + imported).takeLast(30)
                onSettingsChange(settings.copy(slideshowPaths = merged, slideshowIndex = 0))
                WidgetScheduler.scheduleSlideshow(context)
                Toast.makeText(context, "Добавлено фото: ${imported.size}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accent,
        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = accent,
        unfocusedLabelColor = Color(0xFF94A3B8),
        cursorColor = accent
    )

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clock Settings
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("⏰ Цифровые часы", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("24-часовой формат времени", color = Color.White, fontSize = 13.sp)
                        Switch(
                            checked = settings.clockUse24Hour,
                            onCheckedChange = { onSettingsChange(settings.copy(clockUse24Hour = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF080810), checkedTrackColor = accent)
                        )
                    }
                    OutlinedTextField(
                        value = settings.clockLabel,
                        onValueChange = { onSettingsChange(settings.copy(clockLabel = it.take(28))) },
                        label = { Text("Подпись над часами") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2. Static Photo Settings
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🖼️ Фото на экран (статичное)", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val thumb = remember(settings.staticPhotoPath) {
                            settings.staticPhotoPath?.takeIf { File(it).exists() }?.let {
                                BitmapFactory.decodeFile(it)?.asImageBitmap()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(0xFF64748B))
                            }
                        }
                        Button(
                            onClick = { singlePhotoPicker.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF080810)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Выбрать фото", fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Форма рамки (для фото и слайд-шоу):", color = Color(0xFFCBD5E1), fontSize = 12.sp)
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
                                    .background(if (selected) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                    .border(
                                        1.dp,
                                        if (selected) accent else Color.White.copy(alpha = 0.14f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSettingsChange(settings.copy(photoShape = shape)) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(shape.displayName, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = settings.photoCaption,
                        onValueChange = { onSettingsChange(settings.copy(photoCaption = it.take(26))) },
                        label = { Text("Подпись к фото (необязательно)") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. Slideshow Settings
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "🎞️ Меняющиеся фото (${settings.slideshowPaths.size} шт.)",
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { multiPhotoPicker.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF080810)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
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
                                Text("Следующее ↻", color = Color.White)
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
                                val bmp = remember(path) {
                                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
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
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                        Text("Нажмите на миниатюру, чтобы удалить фото из слайд-шоу", color = Color(0xFF94A3B8), fontSize = 11.sp)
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
                                    .background(if (selected) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSettingsChange(settings.copy(slideshowIntervalMinutes = mins))
                                        WidgetScheduler.scheduleSlideshow(context)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(label, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 4. Day Counter Settings
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("📅 Счётчик дней", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    OutlinedTextField(
                        value = settings.counterTitle,
                        onValueChange = { onSettingsChange(settings.copy(counterTitle = it.take(30))) },
                        label = { Text("Название события") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Дата: ${settings.counterDateIso}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        OutlinedButton(
                            onClick = {
                                val current = try {
                                    LocalDate.parse(settings.counterDateIso)
                                } catch (_: Exception) {
                                    LocalDate.now().plusDays(30)
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = LocalDate.of(y, m + 1, d)
                                        onSettingsChange(settings.copy(counterDateIso = picked.toString()))
                                    },
                                    current.year,
                                    current.monthValue - 1,
                                    current.dayOfMonth
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Выбрать дату", color = accent)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (settings.counterCountUp) "Режим: сколько дней прошло" else "Режим: обратный отсчёт",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp
                        )
                        Switch(
                            checked = settings.counterCountUp,
                            onCheckedChange = { onSettingsChange(settings.copy(counterCountUp = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF080810), checkedTrackColor = accent)
                        )
                    }
                }
            }
        }

        // 5. Notes & Checklist
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("✅ Заметки и Чек-лист", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newNoteText,
                            onValueChange = { newNoteText = it.take(50) },
                            label = { Text("Новая задача") },
                            singleLine = true,
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = newNoteText.trim()
                                if (trimmed.isNotEmpty()) {
                                    val updated = settings.notes + NoteItem(UUID.randomUUID().toString(), trimmed, false)
                                    onSettingsChange(settings.copy(notes = updated))
                                    newNoteText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF080810)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Добавить")
                        }
                    }

                    settings.notes.forEachIndexed { idx, note ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val updated = settings.notes.mapIndexed { i, item ->
                                        if (i == idx) item.copy(done = !item.done) else item
                                    }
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

        // 6. Quotes
        item {
            GlassCard(resolved = resolved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("✦ Цитата дня", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    val allQuotes = WidgetPreferences.getAllQuotes(settings)
                    val currentQuote = allQuotes[settings.quoteIndex.coerceIn(0, allQuotes.lastIndex)]
                    Text(
                        text = "«$currentQuote»",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newQuoteText,
                            onValueChange = { newQuoteText = it.take(120) },
                            label = { Text("Добавить свою цитату") },
                            singleLine = true,
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = newQuoteText.trim()
                                if (trimmed.isNotEmpty()) {
                                    val updatedQuotes = listOf(trimmed) + settings.customQuotes
                                    onSettingsChange(settings.copy(customQuotes = updatedQuotes, quoteIndex = 0))
                                    newQuoteText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF080810)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Добавить")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val next = (settings.quoteIndex + 1) % allQuotes.size
                            onSettingsChange(settings.copy(quoteIndex = next))
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Следующая цитата ↻", color = accent)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}
