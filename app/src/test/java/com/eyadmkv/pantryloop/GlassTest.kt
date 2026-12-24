package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.ui.components.GlassAlphaBlurred
import com.eyadmkv.pantryloop.ui.components.GlassAlphaFallback
import com.eyadmkv.pantryloop.ui.components.glassSurfaceAlpha
import com.eyadmkv.pantryloop.ui.components.isBackdropBlurSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The capsule's surface must depend on whether the blur actually engaged. A
 * translucent tint without a blur leaves the content behind it legible, which is
 * the defect the glass was meant to fix.
 */
class GlassTest {

    @Test
    fun `without a blur the surface goes near-opaque`() {
        assertFalse(isBackdropBlurSupported(30))
        assertEquals(GlassAlphaFallback, glassSurfaceAlpha(isBackdropBlurSupported(30)), 0.001f)
        assertTrue(GlassAlphaFallback >= 0.95f)
    }

    @Test
    fun `with a blur the surface is translucent`() {
        assertTrue(isBackdropBlurSupported(31))
        assertTrue(isBackdropBlurSupported(34))
        assertEquals(GlassAlphaBlurred, glassSurfaceAlpha(isBackdropBlurSupported(31)), 0.001f)
        assertTrue(GlassAlphaBlurred < GlassAlphaFallback)
    }
}
