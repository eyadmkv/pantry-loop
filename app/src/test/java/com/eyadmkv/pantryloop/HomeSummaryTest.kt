package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.ui.screens.SummaryKind
import com.eyadmkv.pantryloop.ui.screens.summarySegments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Home summary line says only what is true.
 *
 * A zero is not news, and at the largest text size it is the clause that pushes
 * the line onto a second line by itself. So a count of zero is dropped rather than
 * printed, and when every count is zero there is no line at all.
 */
class HomeSummaryTest {

    @Test
    fun allThreeCountsAppearInOrderWhenAllAreReal() {
        assertEquals(
            listOf(SummaryKind.EXPIRED to 1, SummaryKind.SOON to 2, SummaryKind.OUT to 3),
            summarySegments(expired = 1, soon = 2, out = 3),
        )
    }

    @Test
    fun aZeroIsDropped() {
        assertEquals(
            listOf(SummaryKind.EXPIRED to 1, SummaryKind.SOON to 2),
            summarySegments(expired = 1, soon = 2, out = 0),
        )
    }

    @Test
    fun twoZerosLeaveOneClause() {
        assertEquals(
            listOf(SummaryKind.SOON to 4),
            summarySegments(expired = 0, soon = 4, out = 0),
        )
    }

    @Test
    fun nothingToSayIsAnEmptyLineRatherThanAZero() {
        assertTrue(summarySegments(0, 0, 0).isEmpty())
    }
}
