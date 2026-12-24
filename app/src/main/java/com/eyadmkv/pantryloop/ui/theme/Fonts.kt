package com.eyadmkv.pantryloop.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.eyadmkv.pantryloop.R

/**
 * Arabic face: Almarai, a geometric sans drawn for Arabic UI work.
 *
 * Chosen by measurement, not by eye. At the same font size the row rhythm in
 * Arabic now matches the Latin one: separator gaps of 134 px plain and 169 px with
 * a status line, against 134 and 174 in English, where Noto Sans Arabic gave 170
 * and 265 and IBM Plex Sans Arabic gave 138 and 206. Its vertical metrics are the
 * reason: Noto's ascent plus descent is about 2.3em, and Trim.Both cannot trim
 * below the glyph box.
 */
val ArabicFontFamily = FontFamily(
    Font(resId = R.font.almarai_regular, weight = FontWeight.Normal),
    Font(resId = R.font.almarai_bold, weight = FontWeight.SemiBold),
)
