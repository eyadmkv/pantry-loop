package com.eyadmkv.pantryloop.data

import com.eyadmkv.pantryloop.domain.tagNameFromRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * The one network question the app asks about itself: what is the newest release?
 *
 * Three rules hold everywhere in this file. It only runs when the person has the
 * check switched on, because the caller decides whether to call it at all. It runs
 * off the main thread. And every failure, a bad status, a timeout, no network, a
 * body that is not the expected shape, ends as null: an answer nobody could read
 * is not a reason to say anything or to hold anyone out of their kitchen.
 *
 * Nothing is downloaded and nothing is installed. The answer only ever feeds the
 * version row in Settings, which links to the releases page.
 */
object UpdateFeed {

    const val URL = "https://api.github.com/repos/eyadmkv/pantry-loop/releases/latest"

    private const val TIMEOUT_MS = 4_000

    /** The newest release tag as a plain version, or null for anything unusable. */
    suspend fun latestTag(url: String = URL): String? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                // The answer is a small object; the cap only stops a surprising body
                // from being read into memory whole.
                val body = connection.inputStream.bufferedReader().use { reader ->
                    val buffer = CharArray(64 * 1024)
                    val read = reader.read(buffer)
                    if (read <= 0) "" else String(buffer, 0, read)
                }
                tagNameFromRelease(body)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
