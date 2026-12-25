package com.eyadmkv.pantryloop.ui

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * The app's own scheme (DEC-046). No https App Link: that needs a domain and a
 * verification file hosted on it, and neither exists for this build.
 */
const val DEEP_LINK_SCHEME = "pantryloop"

/**
 * What a link asks for: the screen, and the screens under it, so back goes
 * somewhere a person would expect rather than out of the app.
 */
data class DeepLink(
    val route: Route,
    val back: List<Route>,
) {
    /** The whole stack, bottom first. */
    val stack: List<Route> get() = back + route
}

/** A link to the month's Home. */
fun homeLink(): String = "$DEEP_LINK_SCHEME://home"

/** A link to the inventory list. */
fun inventoryLink(): String = "$DEEP_LINK_SCHEME://inventory"

/** A link to one item by lot id. */
fun itemLink(lotId: String): String = "$DEEP_LINK_SCHEME://item/" + encode(lotId)

/** A link to one place by id. */
fun placeLink(placeId: String): String = "$DEEP_LINK_SCHEME://place/" + encode(placeId)

private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

private fun decode(value: String): String =
    runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)

/**
 * Reads a `pantryloop://` link into the stack it should land on.
 *
 * Anything the app does not recognise - a null, another scheme, an empty path, an
 * unknown destination, an item or place with no id - lands on Home with an empty
 * back stack and says nothing. A bad link is not the person's mistake and there is
 * nothing useful to tell them about it; the worst outcome would be a blank screen
 * or a crash, and this cannot produce either.
 */
fun deepLinkFor(raw: String?): DeepLink {
    val home = DeepLink(Route.Home, emptyList())
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return home
    val prefix = "$DEEP_LINK_SCHEME://"
    if (!text.startsWith(prefix, ignoreCase = true)) return home
    val path = text.substring(prefix.length)
        .substringBefore('?')
        .substringBefore('#')
    val segments = path.split('/').filter { it.isNotEmpty() }
    val destination = segments.firstOrNull()?.lowercase() ?: return home
    val id = segments.getOrNull(1)?.let(::decode)
    return when (destination) {
        "home" -> home
        "inventory" -> DeepLink(Route.Inventory, listOf(Route.Home))
        "shopping" -> DeepLink(Route.Shopping, listOf(Route.Home))
        "settings" -> DeepLink(Route.Settings, listOf(Route.Home))
        "item" -> if (id.isNullOrBlank()) home else DeepLink(Route.Details(id), listOf(Route.Inventory))
        "place" -> if (id.isNullOrBlank()) home else DeepLink(Route.Place(id), listOf(Route.Settings))
        else -> home
    }
}
