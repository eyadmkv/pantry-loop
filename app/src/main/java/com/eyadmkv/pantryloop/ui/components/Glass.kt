package com.eyadmkv.pantryloop.ui.components

import android.os.Build

/**
 * The capsule's surface, decided in one place.
 *
 * With a real backdrop blur behind it, a 0.72 tint is right: the content shows as
 * colour and movement and no text is readable. Without the blur, the same 0.72
 * leaves that text legible, which is the defect the blur was added to fix, so the
 * surface goes near-opaque and reads as a clean solid pill instead.
 *
 * Blur comes from RenderEffect, available from API 31.
 */
const val GlassAlphaBlurred = 0.72f
const val GlassAlphaFallback = 0.95f

fun glassSurfaceAlpha(blurSupported: Boolean): Float =
    if (blurSupported) GlassAlphaBlurred else GlassAlphaFallback

fun isBackdropBlurSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S
