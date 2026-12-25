package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.data.CrashInfo
import com.eyadmkv.pantryloop.data.CrashReport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * The report is the only thing a person can send when the app dies, so it has to
 * carry enough to identify the build and the failure without anyone asking a follow
 * up question (DEC-051).
 */
class CrashReportTest {

    private val info = CrashInfo(
        versionName = "0.9.0",
        versionCode = 900,
        gitSha = "885b0c8",
        androidRelease = "14",
        sdk = 34,
        device = "Google Pixel 7",
        at = Instant.parse("2026-12-25T14:00:00Z"),
    )

    @Test
    fun `it names the build the crash came from`() {
        val text = CrashReport.format(info, Thread.currentThread(), IllegalStateException("boom"))

        assertTrue(text.contains("0.9.0"))
        assertTrue(text.contains("900"))
        assertTrue(text.contains("885b0c8"))
        assertTrue(text.contains("Google Pixel 7"))
        assertTrue(text.contains("API 34"))
        assertTrue(text.contains("2026-12-25 14:00:00 UTC"))
    }

    @Test
    fun `it prints the exception and its top frame`() {
        val error = IllegalStateException("boom")
        val text = CrashReport.format(info, Thread.currentThread(), error)

        assertTrue(text.contains("java.lang.IllegalStateException: boom"))
        assertTrue(text.contains("at com.eyadmkv.pantryloop.CrashReportTest"))
    }

    @Test
    fun `a throwable with no message does not read as null`() {
        val text = CrashReport.format(info, Thread.currentThread(), NullPointerException())

        assertTrue(text.contains("java.lang.NullPointerException"))
        assertFalse("a message-less throwable must not print \"null\"", text.contains(": null"))
    }

    @Test
    fun `the cause chain is kept, because the cause is usually the answer`() {
        val cause = IllegalArgumentException("no such column: madeOn")
        val error = RuntimeException("while opening the database", cause)

        val text = CrashReport.format(info, Thread.currentThread(), error)

        assertTrue(text.contains("java.lang.RuntimeException: while opening the database"))
        assertTrue(text.contains("Caused by: java.lang.IllegalArgumentException: no such column: madeOn"))
    }

    @Test
    fun `it says what happens to the file`() {
        val text = CrashReport.format(info, Thread.currentThread(), RuntimeException("x"))

        assertTrue("the report must say it is not sent automatically", text.contains("unless this file is sent by hand"))
    }
}
