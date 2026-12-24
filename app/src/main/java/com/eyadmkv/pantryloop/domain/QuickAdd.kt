package com.eyadmkv.pantryloop.domain

/**
 * Several items typed at once, one per line.
 *
 * The slowest part of first use is that every item asks for a name, a mode, a
 * quantity, a unit and a date. For the shop you have just carried in, that is five
 * decisions per bag. This reads a plain list instead: one item per line, a quantity
 * and a unit if there is one, and nothing else required.
 *
 * The format is deliberately forgiving, because it is typed by a person:
 * "Milk", "Milk 2", "Milk 2 L" and "milk 2 l" all mean the same thing, and Arabic
 * digits are read as their Western values even though the app prints Western digits
 * everywhere (DEC-030).
 */
data class QuickAddLine(
    val name: String,
    val quantity: Double?,
    val unit: MeasureUnit?,
)

/** Lines longer than this are not a shop, they are a mistake. */
const val MAX_QUICK_ADD_LINES = 50

fun parseQuickAdd(text: String): List<QuickAddLine> {
    val lines = text.lines()
        .map { it.trim().replace(Regex("\\s+"), " ") }
        .filter { it.isNotEmpty() }
        .take(MAX_QUICK_ADD_LINES)

    return lines.mapNotNull { line ->
        val parts = line.split(" ").toMutableList()

        // A trailing unit, then a trailing quantity, in that order: "Milk 2 L".
        var unit: MeasureUnit? = null
        val last = parts.lastOrNull()
        val lastAsUnit = last?.let { MeasureUnit.fromCode(it.lowercase()) }
        if (lastAsUnit != null && parts.size > 1) {
            unit = lastAsUnit
            parts.removeAt(parts.lastIndex)
        }

        var quantity: Double? = null
        val lastNumber = parts.lastOrNull()?.let { toNumber(it) }
        if (lastNumber != null && parts.size > 1) {
            quantity = lastNumber
            parts.removeAt(parts.lastIndex)
        }

        val name = parts.joinToString(" ").trim()
        // A line that is only a number has nothing to buy, so it is not an item.
        if (name.isEmpty() || toNumber(name) != null) return@mapNotNull null
        QuickAddLine(name = name, quantity = quantity, unit = unit)
    }
}

/** Digits, a decimal point, and the Arabic-Indic digits read as the same numbers. */
private fun toNumber(raw: String): Double? {
    val western = raw.map { char ->
        when (char) {
            in '٠'..'٩' -> ('0' + (char - '٠'))
            '٫' -> '.'
            else -> char
        }
    }.joinToString("")
    if (western.isEmpty() || western.any { it !in "0123456789." }) return null
    return western.toDoubleOrNull()?.takeIf { it >= 0.0 }
}
