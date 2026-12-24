package com.eyadmkv.pantryloop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.widget.WidgetContent
import com.eyadmkv.pantryloop.widget.WidgetModel
import com.eyadmkv.pantryloop.widget.WidgetViews
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

/**
 * Draws the widget's real views, the ones the home screen gets, at a 4x2 size.
 *
 * The layout is RemoteViews, so the only way to know a row is not clipped or that
 * a hidden row left no gap is to draw it and look at the pixels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetRenderTest {

    private val today = LocalDate.now()

    private fun lot(id: String, name: String, days: Long?) = InventoryEntry(
        lotId = id,
        foodId = "food-$id",
        name = name,
        trackingMode = TrackingMode.QUANTITY,
        quantity = 2.0,
        unit = MeasureUnit.PIECE,
        stockState = null,
        lowThreshold = null,
        expiryDate = days?.let { today.plusDays(it) },
        locationKey = null,
        locationName = null,
        notes = null,
        openedAt = null,
        createdAt = 0L,
    )

    private fun dark() = org.robolectric.RuntimeEnvironment.setQualifiers("+night")

    private fun draw(name: String, model: WidgetModel) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val views = WidgetViews.bind(context, model, 3)
        val root: View = views.apply(context, null)
        val density = context.resources.displayMetrics.density
        val width = (250 * density).toInt()
        val height = (110 * density).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFF7F7F2.toInt())
        root.draw(canvas)
        val dir = File("../screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun widgetFullEnglish() {
        Locale.setDefault(Locale.ENGLISH)
        val entries = listOf(
            lot("a", "Greek yogurt", -1),
            lot("b", "Whole milk", 1),
            lot("c", "Spinach", 2),
            lot("d", "Bread", 2),
            lot("e", "Eggs", 3),
        )
        draw("widget-full.png", WidgetContent.model(entries, today, 3))
    }

    @Test
    fun widgetEmptyEnglish() {
        Locale.setDefault(Locale.ENGLISH)
        // A real pantry, nothing urgent: the state most people see most days.
        val calm = (1..24).map { lot("c$it", "Item $it", 30L + it) }
        draw("widget-empty.png", WidgetContent.model(calm, today, 3))
    }

    @Test
    fun widgetFullDark() {
        Locale.setDefault(Locale.ENGLISH)
        dark()
        val entries = listOf(
            lot("a", "Greek yogurt", -1),
            lot("b", "Whole milk", 1),
            lot("c", "Spinach", 2),
            lot("d", "Bread", 2),
            lot("e", "Eggs", 3),
        )
        draw("widget-full-dark.png", WidgetContent.model(entries, today, 3))
    }

    @Test
    fun widgetEmptyDark() {
        Locale.setDefault(Locale.ENGLISH)
        dark()
        val calm = (1..24).map { lot("c$it", "Item $it", 30L + it) }
        draw("widget-empty-dark.png", WidgetContent.model(calm, today, 3))
    }

    @Test
    fun widgetSingleRowEnglish() {
        Locale.setDefault(Locale.ENGLISH)
        draw("widget-one.png", WidgetContent.model(listOf(lot("a", "Greek yogurt", -1)), today, 3))
    }

    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun widgetFullArabic() {
        Locale.setDefault(Locale("ar", "EG"))
        val entries = listOf(
            lot("a", "زبادي يوناني", -1),
            lot("b", "لبن كامل", 1),
            lot("c", "سبانخ", 2),
            lot("d", "خبز بلدي", 2),
            lot("e", "بيض", 3),
        )
        draw("widget-full-ar.png", WidgetContent.model(entries, today, 3))
    }
}
