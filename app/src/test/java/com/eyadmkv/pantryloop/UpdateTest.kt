package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.UpdateState
import com.eyadmkv.pantryloop.domain.Version
import com.eyadmkv.pantryloop.domain.evaluateUpdate
import com.eyadmkv.pantryloop.domain.normaliseTag
import com.eyadmkv.pantryloop.domain.tagNameFromRelease
import com.eyadmkv.pantryloop.domain.updateCheckFor
import com.eyadmkv.pantryloop.ui.components.newerVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The rule that decides whether the notice appears at all. A render cannot prove
 * this: the numbers have to be compared, and the failure case has to be shown to
 * fall through rather than to block.
 */
class UpdateTest {

    @Test
    fun aNewerRequiredVersionPutsTheAppBehind() {
        assertEquals(UpdateState.BEHIND, evaluateUpdate("0.2.0", "0.3.0").state)
        assertEquals(UpdateState.BEHIND, evaluateUpdate("0.2.0", "1.0.0").state)
        assertEquals(UpdateState.BEHIND, evaluateUpdate("0.9.9", "0.10.0").state)
    }

    @Test
    fun tenIsNewerThanNineNotOlder() {
        // The one comparison a string sort gets wrong.
        assertEquals(1, Version.parse("0.10.0")!!.compareTo(Version.parse("0.9.0")!!))
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("0.10.0", "0.9.0").state)
    }

    @Test
    fun equalOrNewerIsUpToDate() {
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("0.3.0", "0.3.0").state)
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("0.4.0", "0.3.0").state)
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("1.2", "1.2.0").state)
    }

    @Test
    fun anythingUnreadableFallsThroughAndNeverBlocks() {
        // No published requirement, an empty body, a timeout's empty string, junk.
        assertEquals(UpdateState.UNKNOWN, evaluateUpdate("0.2.0", null).state)
        assertEquals(UpdateState.UNKNOWN, evaluateUpdate("0.2.0", "").state)
        assertEquals(UpdateState.UNKNOWN, evaluateUpdate("0.2.0", "   ").state)
        assertEquals(UpdateState.UNKNOWN, evaluateUpdate("0.2.0", "latest").state)
        assertEquals(UpdateState.UNKNOWN, evaluateUpdate("0.2.0", "<html>").state)
        // And an unreadable current version is not a reason to hold anyone out either.
        assertEquals(UpdateState.UNKNOWN, evaluateUpdate("", "0.3.0").state)
    }

    @Test
    fun withTheSettingOffNothingIsEverShown() {
        // The setting is read before the check: a required version that would
        // otherwise put the app behind produces no answer at all.
        assertEquals(UpdateState.UNKNOWN, updateCheckFor("0.2.0", "0.3.0", checkForUpdates = false).state)
        // And with it on, the same inputs behave exactly as before.
        assertEquals(UpdateState.BEHIND, updateCheckFor("0.2.0", "0.3.0", checkForUpdates = true).state)
        assertEquals(UpdateState.UP_TO_DATE, updateCheckFor("0.3.0", "0.3.0", checkForUpdates = true).state)
    }

    @Test
    fun theNoticeAppearsOnlyForAReadableNewerVersion() {
        assertEquals("0.3.0", newerVersion("0.2.0", "0.3.0"))
        // Not newer, or nothing to compare: no notice, and the row stays quiet.
        assertNull(newerVersion("0.3.0", "0.3.0"))
        assertNull(newerVersion("0.4.0", "0.3.0"))
        assertNull(newerVersion("0.2.0", null))
        assertNull(newerVersion("0.2.0", ""))
        assertNull(newerVersion("0.2.0", "latest"))
    }

    @Test
    fun aVersionReadsWithOrWithoutALeadingV() {
        assertEquals(Version.parse("0.2.0"), Version.parse("v0.2.0"))
        assertNull(Version.parse(null))
        assertNull(Version.parse("x.y"))
    }

    // The feed the app actually reads, in the shape GitHub documents it.
    private val releaseBody = """
        {
          "url": "https://api.github.com/repos/eyadmkv/pantry-loop/releases/1",
          "tag_name": "v0.4.0",
          "name": "0.4.0",
          "draft": false,
          "prerelease": false
        }
    """.trimIndent()

    @Test
    fun theTagIsReadFromAReleaseBodyAndLosesItsV() {
        assertEquals("0.4.0", tagNameFromRelease(releaseBody))
        assertEquals("0.4.0", normaliseTag("v0.4.0"))
        assertEquals("0.4.0", normaliseTag(" 0.4.0 "))
        // And the parsed tag then goes through the same comparison as anything else.
        assertEquals("0.4.0", newerVersion("0.3.0", tagNameFromRelease(releaseBody)))
        assertNull(newerVersion("0.4.0", tagNameFromRelease(releaseBody)))
        assertNull(newerVersion("0.5.0", tagNameFromRelease(releaseBody)))
    }

    @Test
    fun aPrereleaseTagIsNotOfferedAsAnUpdate() {
        // A release candidate is not what a person should be pointed at.
        assertNull(normaliseTag("v0.4.0-rc1"))
        assertNull(tagNameFromRelease("""{"tag_name": "0.4.0-beta.2"}"""))
        assertNull(tagNameFromRelease("""{"tag_name": "0.4.0+build2"}"""))
    }

    @Test
    fun aMalformedOrEmptyAnswerIsSilence() {
        assertNull(tagNameFromRelease(null))
        assertNull(tagNameFromRelease(""))
        assertNull(tagNameFromRelease("   "))
        assertNull(tagNameFromRelease("not json at all"))
        assertNull(tagNameFromRelease("<html><body>502</body></html>"))
        // A JSON object without the field, or with a field that is not a version.
        assertNull(tagNameFromRelease("""{"message": "Not Found"}"""))
        assertNull(tagNameFromRelease("""{"tag_name": "latest"}"""))
        assertNull(tagNameFromRelease("""{"tag_name": ""}"""))
        assertNull(tagNameFromRelease("""{"tag_name": null}"""))
    }

    @Test
    fun theComparisonHoldsInBothDirections() {
        assertEquals(UpdateState.BEHIND, evaluateUpdate("0.3.0", "0.4.0").state)
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("0.4.0", "0.3.0").state)
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("0.3.0", "0.3.0").state)
        assertEquals(UpdateState.BEHIND, evaluateUpdate("0.3.0", "0.10.0").state)
        assertEquals(UpdateState.UP_TO_DATE, evaluateUpdate("0.10.0", "0.3.0").state)
    }
}
