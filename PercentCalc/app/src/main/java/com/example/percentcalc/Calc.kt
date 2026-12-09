package com.example.percentcalc

/** Чистая математика без UI — легко проверять и менять. */
object Calc {

    /** Принимает и "12,5", и "12.5". Возвращает null, если введено не число. */
    fun parse(s: String): Double? =
        s.trim().replace(',', '.').toDoubleOrNull()

    /** Формат для вывода: 2 знака после запятой. */
    fun fmt(v: Double): String =
        if (v.isFinite()) "%.2f".format(v) else "—"

    /** Сколько будет p% от n. */
    fun percentOf(p: Double, n: Double): Double =
        n * p / 100.0

    /** n увеличенное (или уменьшенное) на p%. */
    fun change(n: Double, p: Double, increase: Boolean): Double =
        if (increase) n * (1 + p / 100.0) else n * (1 - p / 100.0)

    /** Сколько процентов составляет part от whole. */
    fun whatPercent(part: Double, whole: Double): Double? =
        if (whole == 0.0) null else part / whole * 100.0

    /** Возвращает (цена со скидкой, сумма экономии). */
    fun discount(price: Double, p: Double): Pair<Double, Double> {
        val saved = price * p / 100.0
        return (price - saved) to saved
    }

    /** По цене со скидкой находит исходную цену. */
    fun originalPrice(finalPrice: Double, p: Double): Double? =
        if (p >= 100.0) null else finalPrice / (1 - p / 100.0)

    /** Стоимость товара, если цена указана за 1 кг. */
    fun weightCost(pricePerKg: Double, grams: Double): Double =
        pricePerKg * grams / 1000.0

    /** Сколько граммов можно купить на сумму budget. */
    fun gramsFor(pricePerKg: Double, budget: Double): Double? =
        if (pricePerKg <= 0.0) null else budget / pricePerKg * 1000.0
}
