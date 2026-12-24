package com.eyadmkv.pantryloop.domain

/**
 * The shopping list as plain text, for sending to someone who does not have the app.
 *
 * A list that cannot leave the phone is only useful to the person holding the phone,
 * and in a household that is rarely the person doing the shopping. This is the whole
 * feature: no account, no link, no server, just text a person can paste into a
 * message. What it says is decided here rather than in the screen, so it can be
 * tested without rendering anything.
 */
fun shoppingListText(
    title: String,
    toBuy: List<ShoppingItem>,
    bought: List<ShoppingItem>,
    needs: List<ShoppingNeed>,
    needsTitle: String,
    quantityLabel: (ShoppingItem) -> String,
): String {
    val lines = mutableListOf(title)

    toBuy.forEach { item ->
        val amount = quantityLabel(item).takeIf { it.isNotBlank() }
        lines += if (amount == null) "- ${item.name}" else "- ${item.name} $amount"
    }
    bought.forEach { item ->
        val amount = quantityLabel(item).takeIf { it.isNotBlank() }
        lines += if (amount == null) "x ${item.name}" else "x ${item.name} $amount"
    }
    if (needs.isNotEmpty()) {
        lines += ""
        lines += needsTitle
        needs.forEach { need -> lines += "- ${need.name}" }
    }
    return lines.joinToString("\n")
}
