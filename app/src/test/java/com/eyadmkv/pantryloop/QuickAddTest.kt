package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.MAX_QUICK_ADD_LINES
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.parseQuickAdd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a typed list means is a rule, so it is tested rather than trusted. */
class QuickAddTest {

    @Test
    fun oneItemPerLineAndNothingElseRequired() {
        val lines = parseQuickAdd("Milk\nEggs\nBread")
        assertEquals(3, lines.size)
        assertEquals("Milk", lines[0].name)
        assertNull(lines[0].quantity)
        assertNull(lines[0].unit)
    }

    @Test
    fun aQuantityAndAUnitAreReadWhenTheyAreThere() {
        val lines = parseQuickAdd("Milk 2 L\nRice 1 kg\nEggs 12")
        assertEquals("Milk", lines[0].name)
        assertEquals(2.0, lines[0].quantity!!, 0.0001)
        assertEquals(MeasureUnit.LITER, lines[0].unit)
        assertEquals(MeasureUnit.KILOGRAM, lines[1].unit)
        assertEquals("Eggs", lines[2].name)
        assertEquals(12.0, lines[2].quantity!!, 0.0001)
        assertNull(lines[2].unit)
    }

    @Test
    fun caseAndSpacingAndBlankLinesDoNotMatter() {
        val lines = parseQuickAdd("  milk   2   l \n\n\n  EGGS  \n")
        assertEquals(2, lines.size)
        assertEquals("milk", lines[0].name)
        assertEquals(MeasureUnit.LITER, lines[0].unit)
        assertEquals("EGGS", lines[1].name)
    }

    @Test
    fun aNameThatEndsInAUnitWordKeepsIt() {
        // "pack" alone is a unit only when something precedes it, and a name that is
        // just a unit word is still a name.
        val lines = parseQuickAdd("pack")
        assertEquals("pack", lines[0].name)
        assertNull(lines[0].unit)
    }

    @Test
    fun aLineThatIsOnlyANumberIsNotAnItem() {
        assertTrue(parseQuickAdd("2\n3").isEmpty())
    }

    @Test
    fun arabicDigitsReadAsTheSameNumbersAndPrintAsWesternLater() {
        val lines = parseQuickAdd("حليب ٢ لتر".replace("لتر", "l"))
        assertEquals("حليب", lines[0].name)
        assertEquals(2.0, lines[0].quantity!!, 0.0001)
        assertEquals(MeasureUnit.LITER, lines[0].unit)
    }

    @Test
    fun aHugePasteIsCappedRatherThanSavedInOneGo() {
        val text = (1..(MAX_QUICK_ADD_LINES + 20)).joinToString("\n") { "Item $it" }
        assertEquals(MAX_QUICK_ADD_LINES, parseQuickAdd(text).size)
    }
}
