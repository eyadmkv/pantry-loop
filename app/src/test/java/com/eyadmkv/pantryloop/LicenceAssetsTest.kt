package com.eyadmkv.pantryloop

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The licence texts are assets, so nothing in the build fails if one is dropped or
 * renamed: the screen would simply draw a section with no body. This turns that
 * into a red suite instead of a quiet gap in what the app owes the people using it.
 */
@RunWith(RobolectricTestRunner::class)
class LicenceAssetsTest {

    @Test
    fun everyLicenceAssetIsPresent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expected = mapOf(
            "licences/apache-2.0.txt" to "END OF TERMS AND CONDITIONS",
            "licences/ofl-1.1.txt" to "SIL OPEN FONT LICENSE Version 1.1",
            "licences/isc-lucide.txt" to "Permission to use, copy, modify",
            "licences/mit-feather.txt" to "Copyright (c) 2013-present Cole Bemis",
        )
        expected.forEach { (name, marker) ->
            val text = context.assets.open(name).bufferedReader().use { it.readText() }
            assertTrue("$name is missing or too short", text.length > 200)
            assertTrue("$name lost its marker", text.contains(marker))
        }
    }
}
