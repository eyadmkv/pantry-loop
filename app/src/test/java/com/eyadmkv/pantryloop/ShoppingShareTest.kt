package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.NeedReason
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.ShoppingNeed
import com.eyadmkv.pantryloop.domain.shoppingListText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shared list is text someone else reads, so what it says is tested, not eyeballed. */
class ShoppingShareTest {

    private fun item(id: String, name: String, checked: Boolean = false) = ShoppingItem(
        id = id,
        listId = "list",
        name = name,
        quantity = 1.0,
        unit = null,
        isChecked = checked,
        foodId = null,
        createdAt = 0L,
    )

    private fun need(name: String) = ShoppingNeed(
        foodId = "food-$name",
        name = name,
        quantity = null,
        unit = null,
        reason = NeedReason.OUT,
    )

    private fun render(
        toBuy: List<ShoppingItem> = emptyList(),
        bought: List<ShoppingItem> = emptyList(),
        needs: List<ShoppingNeed> = emptyList(),
    ) = shoppingListText(
        title = "Shopping",
        toBuy = toBuy,
        bought = bought,
        needs = needs,
        needsTitle = "Needs",
        quantityLabel = { item -> item.quantity?.let { "1 pc" } ?: "" },
    )

    @Test
    fun toBuyComesFirstThenWhatIsAlreadyBought() {
        val text = render(
            toBuy = listOf(item("1", "Milk")),
            bought = listOf(item("2", "Eggs", checked = true)),
        )
        assertEquals("Shopping\n- Milk 1 pc\nx Eggs 1 pc", text)
    }

    @Test
    fun suggestionsAreSeparateAndNamed() {
        val text = render(toBuy = listOf(item("1", "Milk")), needs = listOf(need("Bread"), need("Rice")))
        assertEquals("Shopping\n- Milk 1 pc\n\nNeeds\n- Bread\n- Rice", text)
    }

    @Test
    fun anEmptyListStillReadsAsAListRatherThanNothing() {
        val text = render()
        assertEquals("Shopping", text)
        assertFalse(text.contains("\n\n"))
    }

    @Test
    fun nothingIsInventedWhenThereIsNoQuantity() {
        val text = shoppingListText(
            title = "Shopping",
            toBuy = listOf(item("1", "Milk")),
            bought = emptyList(),
            needs = emptyList(),
            needsTitle = "Needs",
            quantityLabel = { "" },
        )
        assertEquals("Shopping\n- Milk", text)
        assertFalse(text.contains("  "))
    }

    @Test
    fun everyItemAppearsExactlyOnce() {
        val text = render(
            toBuy = listOf(item("1", "Milk"), item("2", "Bread")),
            bought = listOf(item("3", "Tea", checked = true)),
            needs = listOf(need("Rice")),
        )
        listOf("Milk", "Bread", "Tea", "Rice").forEach { name ->
            assertEquals(name, 1, Regex(Regex.escape(name)).findAll(text).count())
        }
        assertTrue(text.startsWith("Shopping\n"))
    }
}
