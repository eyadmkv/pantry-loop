package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.ui.Route
import com.eyadmkv.pantryloop.ui.deepLinkFor
import com.eyadmkv.pantryloop.ui.homeLink
import com.eyadmkv.pantryloop.ui.inventoryLink
import com.eyadmkv.pantryloop.ui.itemLink
import com.eyadmkv.pantryloop.ui.placeLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The link parser (DEC-046). Every case here is a string in and a stack out, so the
 * cold start, the warm start and the notification all land the same way by using it.
 */
class DeepLinkTest {

    @Test
    fun homeLinkLandsOnHomeWithNothingUnderIt() {
        val link = deepLinkFor("pantryloop://home")
        assertEquals(Route.Home, link.route)
        assertEquals(emptyList<Route>(), link.back)
        assertEquals(listOf<Route>(Route.Home), link.stack)
    }

    @Test
    fun theThreeListsLandOnThemselvesWithHomeUnderThem() {
        assertEquals(
            listOf<Route>(Route.Home, Route.Inventory),
            deepLinkFor("pantryloop://inventory").stack,
        )
        assertEquals(
            listOf<Route>(Route.Home, Route.Shopping),
            deepLinkFor("pantryloop://shopping").stack,
        )
        assertEquals(
            listOf<Route>(Route.Home, Route.Settings),
            deepLinkFor("pantryloop://settings").stack,
        )
    }

    @Test
    fun anItemLandsOnTheItemWithTheInventoryUnderIt() {
        val link = deepLinkFor("pantryloop://item/lot-42")
        assertEquals(Route.Details("lot-42"), link.route)
        // Back goes to the list the item belongs to, not out of the app.
        assertEquals(listOf<Route>(Route.Inventory), link.back)
        assertEquals(listOf<Route>(Route.Inventory, Route.Details("lot-42")), link.stack)
    }

    @Test
    fun aPlaceLandsOnThePlaceWithSettingsUnderIt() {
        val link = deepLinkFor("pantryloop://place/loc-fridge")
        assertEquals(Route.Place("loc-fridge"), link.route)
        assertEquals(listOf<Route>(Route.Settings), link.back)
    }

    @Test
    fun theLinkBuildersRoundTrip() {
        assertEquals(Route.Details("lot-42"), deepLinkFor(itemLink("lot-42")).route)
        assertEquals(Route.Place("loc-fridge"), deepLinkFor(placeLink("loc-fridge")).route)
        assertEquals(Route.Home, deepLinkFor(homeLink()).route)
        assertEquals(Route.Inventory, deepLinkFor(inventoryLink()).route)
    }

    @Test
    fun anIdWithAwkwardCharactersSurvivesTheRoundTrip() {
        val awkward = "lot with spaces/and slashes"
        val link = itemLink(awkward)
        assertTrue(link.startsWith("pantryloop://item/"))
        assertEquals(Route.Details(awkward), deepLinkFor(link).route)
    }

    @Test
    fun aTrailingSlashAndACaseChangeStillLand() {
        assertEquals(Route.Inventory, deepLinkFor("pantryloop://inventory/").route)
        assertEquals(Route.Inventory, deepLinkFor("PANTRYLOOP://INVENTORY").route)
        assertEquals(Route.Settings, deepLinkFor("  pantryloop://settings  ").route)
    }

    @Test
    fun aQueryOrFragmentIsIgnored() {
        assertEquals(Route.Details("lot-1"), deepLinkFor("pantryloop://item/lot-1?from=widget").route)
        assertEquals(Route.Details("lot-1"), deepLinkFor("pantryloop://item/lot-1#top").route)
    }

    // ---- the bad cases: home, silently, never a crash and never a blank screen ----

    private fun assertLandsHome(raw: String?) {
        val link = deepLinkFor(raw)
        assertEquals(raw, Route.Home, link.route)
        assertEquals(raw, emptyList<Route>(), link.back)
    }

    @Test
    fun aNullLinkLandsHome() = assertLandsHome(null)

    @Test
    fun anEmptyOrBlankLinkLandsHome() {
        assertLandsHome("")
        assertLandsHome("   ")
    }

    @Test
    fun anotherSchemeLandsHome() {
        assertLandsHome("https://github.com/eyadmkv/pantry-loop")
        assertLandsHome("intent://item/lot-1")
        assertLandsHome("pantryloops://item/lot-1")
    }

    @Test
    fun theSchemeWithNoDestinationLandsHome() {
        assertLandsHome("pantryloop://")
        assertLandsHome("pantryloop:///")
    }

    @Test
    fun anUnknownDestinationLandsHome() {
        assertLandsHome("pantryloop://recipes")
        assertLandsHome("pantryloop://item")   // no id
        assertLandsHome("pantryloop://place/")  // empty id
        assertLandsHome("pantryloop://place//")
    }

    @Test
    fun aDestinationWithAnEmptyIdIsNotAnItem() {
        // The id has to be there: an item screen with no lot would open on nothing.
        assertLandsHome("pantryloop://item/")
        assertLandsHome("pantryloop://item/%20")
    }
}
