package com.eyadmkv.pantryloop.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.eyadmkv.pantryloop.MainActivity
import com.eyadmkv.pantryloop.ui.homeLink
import com.eyadmkv.pantryloop.ui.inventoryLink
import com.eyadmkv.pantryloop.ui.itemLink
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.AppDatabase
import com.eyadmkv.pantryloop.data.InventoryRepository
import com.eyadmkv.pantryloop.data.PreferencesStore
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.Urgency
import com.eyadmkv.pantryloop.domain.UrgencyTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

/**
 * The home-screen widget: what needs attention, and nothing else.
 *
 * It reads the same local database the app does, off the main thread, and it never
 * shows an empty widget on failure: if the read fails it shows the app's name and
 * opens the app, because a blank widget looks like a bug rather than a state.
 */
class PantryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        Thread {
            try {
                val views = build(context)
                appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
            } catch (t: Throwable) {
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, WidgetViews.fallback(context))
                }
            } finally {
                pending.finish()
            }
        }.start()
    }

    private fun build(context: Context): RemoteViews {
        val db = AppDatabase.build(context)
        val repository = InventoryRepository(db)
        val prefs = runBlocking { PreferencesStore(context).prefs.first() }
        val entries = runBlocking { repository.observeInventory().first() }
        val model = WidgetContent.model(entries, LocalDate.now(), prefs.windowDays)
        return WidgetViews.bind(context, model, prefs.windowDays)
    }

    companion object {
        /** Ask every widget to refresh, after the data changed. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PantryWidgetProvider::class.java))
            if (ids.isEmpty()) return
            context.sendBroadcast(
                Intent(context, PantryWidgetProvider::class.java)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
            )
        }
    }
}

/**
 * Model to pixels. Kept apart from the provider so a render test can draw the
 * exact views the home screen gets.
 */
object WidgetViews {

    private val ROW_IDS = intArrayOf(R.id.widget_row_1, R.id.widget_row_2)

    fun bind(context: Context, model: WidgetModel, windowDays: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pantry)
        views.setTextViewText(
            R.id.widget_title,
            if (model.isEmpty) {
                context.getString(R.string.widget_all_clear)
            } else {
                context.resources.getQuantityString(
                    R.plurals.widget_attention,
                    model.count,
                    model.count,
                )
            },
        )
        // The empty state says how much there is, so it reads as a widget that
        // knows something rather than one that failed to load.
        if (model.isEmpty) {
            views.setViewVisibility(R.id.widget_subtitle, android.view.View.VISIBLE)
            views.setTextViewText(
                R.id.widget_subtitle,
                context.resources.getQuantityString(
                    R.plurals.widget_pantry_total,
                    model.total,
                    model.total,
                ),
            )
        } else {
            views.setViewVisibility(R.id.widget_subtitle, android.view.View.GONE)
        }
        ROW_IDS.forEachIndexed { index, id ->
            val entry = model.rows.getOrNull(index)
            if (entry == null) {
                views.setViewVisibility(id, android.view.View.GONE)
            } else {
                views.setViewVisibility(id, android.view.View.VISIBLE)
                views.setTextViewText(id, rowText(context, entry, windowDays))
                // A row opens the item it names, not the app's front door (DEC-046).
                views.setOnClickPendingIntent(
                    id,
                    open(context, itemLink(entry.lotId), requestCode = index + 1),
                )
            }
        }
        if (model.overflow > 0) {
            views.setViewVisibility(R.id.widget_more, android.view.View.VISIBLE)
            views.setTextViewText(
                R.id.widget_more,
                context.resources.getQuantityString(R.plurals.widget_more, model.overflow, model.overflow),
            )
        } else {
            views.setViewVisibility(R.id.widget_more, android.view.View.GONE)
        }
        views.setOnClickPendingIntent(R.id.widget_root, open(context, homeLink()))
        // "3 more" opens the list that holds them.
        views.setOnClickPendingIntent(R.id.widget_more, open(context, inventoryLink(), requestCode = 3))
        return views
    }

    fun fallback(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pantry)
        views.setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
        (ROW_IDS.toList() + listOf(R.id.widget_more, R.id.widget_subtitle))
            .forEach { views.setViewVisibility(it, android.view.View.GONE) }
        views.setOnClickPendingIntent(R.id.widget_root, open(context, homeLink()))
        return views
    }

    fun rowText(context: Context, entry: InventoryEntry, windowDays: Int): String {
        val tier = tierLabel(context, entry, windowDays)
        return if (tier.isEmpty()) entry.name else entry.name + "  ·  " + tier
    }

    /**
     * Why this item is on the widget, in one word. The widget has no room to
     * explain a date, so it says the tier and a tap opens the screen that does.
     */
    private fun tierLabel(context: Context, entry: InventoryEntry, windowDays: Int): String =
        when (Urgency.tier(entry, LocalDate.now(), windowDays)) {
            UrgencyTier.EXPIRED -> context.getString(R.string.expiry_expired)
            UrgencyTier.EXPIRING_SOON -> context.getString(R.string.widget_expiring_soon)
            UrgencyTier.OUT -> context.getString(R.string.stock_out)
            UrgencyTier.LOW -> context.getString(R.string.stock_low)
            UrgencyTier.LATER, UrgencyTier.NO_DATE -> ""
        }

    /**
     * A tap sends a link rather than a bare launch, so the widget opens what it is
     * showing. Distinct request codes keep the row intents from overwriting each
     * other, which a single code would do silently (DEC-046).
     */
    private fun open(context: Context, link: String, requestCode: Int = 0): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = android.net.Uri.parse(link)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
