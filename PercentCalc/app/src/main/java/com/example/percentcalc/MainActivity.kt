package com.example.percentcalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

// ---------- Палитра ----------

private val AppColors = darkColorScheme(
    primary = Color(0xFF9D7BFF),
    onPrimary = Color.White,
    secondary = Color(0xFF26E0C1),
    background = Color(0xFF0E0B1F),
    onBackground = Color.White,
    surface = Color(0xFF1C1733),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2A2347),
    onSurfaceVariant = Color(0xFFB9B3D6),
)

private val BgBrush = Brush.verticalGradient(
    listOf(Color(0xFF1E1447), Color(0xFF0E0B1F))
)

private val AccentBrush = Brush.linearGradient(
    listOf(Color(0xFF7C5CFF), Color(0xFF26E0C1))
)

private val tabTitles = listOf(
    "От числа",
    "Увеличить / уменьшить",
    "Скидка",
    "Сколько %",
    "Цена за вес"
)

// ---------- Activity ----------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = AppColors) {
                App()
            }
        }
    }
}

@Composable
fun App() {
    var tab by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize().background(BgBrush)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Text(
                "Проценты",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp)
            )
            Text(
                "Считаем быстро и точно",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, top = 2.dp, bottom = 8.dp)
            )

            ScrollableTabRow(
                selectedTabIndex = tab,
                containerColor = Color.Transparent,
                edgePadding = 16.dp,
                divider = {}
            ) {
                tabTitles.forEachIndexed { i, title ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        selectedContentColor = MaterialTheme.colorScheme.secondary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = {
                            Text(
                                title,
                                fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (tab) {
                    0 -> PercentOfScreen()
                    1 -> ChangeScreen()
                    2 -> DiscountScreen()
                    3 -> WhatPercentScreen()
                    else -> WeightScreen()
                }
            }
        }
    }
}

// ---------- Общие компоненты ----------

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun NumField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    unit: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { if (unit.isNotEmpty()) Text(unit) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Result(rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(AccentBrush)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEachIndexed { i, (label, value) ->
            Text(
                label,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                value,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = if (i == 0) 32.sp else 22.sp
            )
        }
    }
}

// ---------- Экраны ----------

@Composable
private fun PercentOfScreen() {
    var p by remember { mutableStateOf("") }
    var n by remember { mutableStateOf("") }

    Panel {
        NumField("Процент", p, { p = it }, "%")
        NumField("Число", n, { n = it })
    }

    val pv = Calc.parse(p)
    val nv = Calc.parse(n)
    if (pv != null && nv != null) {
        Result(
            listOf(
                "${Calc.fmt(pv)}% от ${Calc.fmt(nv)}" to Calc.fmt(Calc.percentOf(pv, nv))
            )
        )
    }
}

@Composable
private fun ChangeScreen() {
    var n by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var increase by remember { mutableStateOf(true) }

    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = increase,
                onClick = { increase = true },
                label = { Text("Увеличить") }
            )
            FilterChip(
                selected = !increase,
                onClick = { increase = false },
                label = { Text("Уменьшить") }
            )
        }
        NumField("Исходное число", n, { n = it })
        NumField("Процент", p, { p = it }, "%")
    }

    val nv = Calc.parse(n)
    val pv = Calc.parse(p)
    if (nv != null && pv != null) {
        val res = Calc.change(nv, pv, increase)
        Result(
            listOf(
                "Результат" to Calc.fmt(res),
                "Разница" to (if (increase) "+" else "−") + Calc.fmt(abs(res - nv))
            )
        )
    }
}

@Composable
private fun DiscountScreen() {
    var price by remember { mutableStateOf("") }
    var disc by remember { mutableStateOf("") }
    var finalPrice by remember { mutableStateOf("") }
    var disc2 by remember { mutableStateOf("") }

    Panel {
        Text("Цена со скидкой", fontWeight = FontWeight.SemiBold)
        NumField("Цена до скидки", price, { price = it })
        NumField("Скидка", disc, { disc = it }, "%")
    }
    val pr = Calc.parse(price)
    val d = Calc.parse(disc)
    if (pr != null && d != null) {
        val (newPrice, saved) = Calc.discount(pr, d)
        Result(
            listOf(
                "Цена со скидкой" to Calc.fmt(newPrice),
                "Вы экономите" to Calc.fmt(saved)
            )
        )
    }

    Panel {
        Text("Исходная цена по цене со скидкой", fontWeight = FontWeight.SemiBold)
        NumField("Цена со скидкой", finalPrice, { finalPrice = it })
        NumField("Скидка", disc2, { disc2 = it }, "%")
    }
    val fp = Calc.parse(finalPrice)
    val d2 = Calc.parse(disc2)
    if (fp != null && d2 != null) {
        Calc.originalPrice(fp, d2)?.let { original ->
            Result(listOf("Цена до скидки" to Calc.fmt(original)))
        }
    }
}

@Composable
private fun WhatPercentScreen() {
    var part by remember { mutableStateOf("") }
    var whole by remember { mutableStateOf("") }

    Panel {
        NumField("Часть", part, { part = it })
        NumField("Целое", whole, { whole = it })
    }

    val a = Calc.parse(part)
    val b = Calc.parse(whole)
    if (a != null && b != null) {
        Calc.whatPercent(a, b)?.let { r ->
            Result(
                listOf(
                    "${Calc.fmt(a)} от ${Calc.fmt(b)} составляет" to "${Calc.fmt(r)}%",
                    "Остаток" to "${Calc.fmt(100 - r)}%"
                )
            )
        }
    }
}

@Composable
private fun WeightScreen() {
    var perKg by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }

    Panel {
        Text("Цена за 1 кг", fontWeight = FontWeight.SemiBold)
        NumField("Цена за 1 кг", perKg, { perKg = it })
    }

    val pk = Calc.parse(perKg)

    Panel {
        Text("Сколько стоит вес", fontWeight = FontWeight.SemiBold)
        NumField("Вес", grams, { grams = it }, "г")
    }
    val g = Calc.parse(grams)
    if (pk != null && g != null) {
        Result(
            listOf(
                "Стоимость ${Calc.fmt(g)} г" to Calc.fmt(Calc.weightCost(pk, g)),
                "Цена за 100 г" to Calc.fmt(pk / 10.0)
            )
        )
    }

    Panel {
        Text("Сколько граммов на сумму", fontWeight = FontWeight.SemiBold)
        NumField("Сумма", budget, { budget = it })
    }
    val bud = Calc.parse(budget)
    if (pk != null && bud != null) {
        Calc.gramsFor(pk, bud)?.let { gr ->
            Result(listOf("Можно купить" to "${Calc.fmt(gr)} г"))
        }
    }
}
