package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.ui.InventoryLayout
import com.eyadmkv.pantryloop.ui.inventoryLayout
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Inventory two-pane rule, away from any screen. */
class InventoryLayoutTest {

    @Test
    fun `a wide window with nothing chosen stays one column`() {
        assertEquals(InventoryLayout.LIST_ONLY, inventoryLayout(widthDp = 1200, hasSelection = false))
    }

    @Test
    fun `a wide window with a chosen item shows the detail pane`() {
        assertEquals(InventoryLayout.LIST_AND_DETAIL, inventoryLayout(widthDp = 1200, hasSelection = true))
    }

    @Test
    fun `below the two-pane width a chosen item is still one column`() {
        // The rail is there at 900dp, but two panes would squeeze both columns.
        assertEquals(InventoryLayout.LIST_ONLY, inventoryLayout(widthDp = 900, hasSelection = true))
        assertEquals(InventoryLayout.LIST_ONLY, inventoryLayout(widthDp = 999, hasSelection = true))
    }

    @Test
    fun `the boundary itself gets the second pane`() {
        assertEquals(InventoryLayout.LIST_AND_DETAIL, inventoryLayout(widthDp = 1000, hasSelection = true))
    }

    @Test
    fun `a narrow window never shows two panes`() {
        assertEquals(InventoryLayout.LIST_ONLY, inventoryLayout(widthDp = 411, hasSelection = true))
        assertEquals(InventoryLayout.LIST_ONLY, inventoryLayout(widthDp = 411, hasSelection = false))
    }
}
