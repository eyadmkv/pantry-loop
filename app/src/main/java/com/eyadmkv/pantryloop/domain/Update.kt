package com.eyadmkv.pantryloop.domain

/**
 * A dotted version, compared number by number.
 *
 * "0.10.0" is newer than "0.9.0", which a string comparison gets wrong, so the
 * parts are read as numbers and the shorter one is padded with zeros: "1.2" and
 * "1.2.0" are the same version.
 */
data class Version(val parts: List<Int>) : Comparable<Version> {

    override fun compareTo(other: Version): Int {
        val size = maxOf(parts.size, other.parts.size)
        for (index in 0 until size) {
            val left = parts.getOrElse(index) { 0 }
            val right = other.parts.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }

    companion object {
        /** Null when the text is not a version at all, which is not the same as "old". */
        fun parse(text: String?): Version? {
            val trimmed = text?.trim()?.removePrefix("v")?.removePrefix("V") ?: return null
            if (trimmed.isEmpty()) return null
            val parts = trimmed.split('.').map { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull() ?: return null
            }
            return if (parts.isEmpty()) null else Version(parts)
        }
    }
}

/** What a version check came back with. */
enum class UpdateState {
    /** The version in force is new enough. */
    UP_TO_DATE,

    /** A newer version is required. The screen may say so; it never blocks. */
    BEHIND,

    /**
     * No usable answer: offline, a timeout, a malformed body, or no required
     * version published. The app launches normally and says nothing.
     */
    UNKNOWN,
}

data class UpdateCheck(
    val state: UpdateState,
    val current: String,
    val required: String?,
)

/**
 * The one rule for the update gate.
 *
 * A failed check is not a reason to hold anyone out of their kitchen: anything
 * the app cannot read falls through to launching. Only a version it can parse and
 * compare, and which is genuinely newer than the one installed, produces BEHIND.
 */
fun evaluateUpdate(currentVersionName: String, requiredVersion: String?): UpdateCheck {
    val current = Version.parse(currentVersionName)
    val required = Version.parse(requiredVersion)
    val state = when {
        current == null || required == null -> UpdateState.UNKNOWN
        current < required -> UpdateState.BEHIND
        else -> UpdateState.UP_TO_DATE
    }
    return UpdateCheck(state = state, current = currentVersionName, required = requiredVersion)
}

/**
 * The check, with the setting in front of it.
 *
 * Off is not a third kind of answer: it means the question is never asked, so the
 * result is UNKNOWN and nothing can be shown. Reading the setting before the check
 * keeps the state enum about what the check found, and keeps a disabled app from
 * making the request at all.
 */
fun updateCheckFor(
    currentVersionName: String,
    requiredVersion: String?,
    checkForUpdates: Boolean,
): UpdateCheck = if (!checkForUpdates) {
    UpdateCheck(state = UpdateState.UNKNOWN, current = currentVersionName, required = null)
} else {
    evaluateUpdate(currentVersionName, requiredVersion)
}

/**
 * The tag a release feed names, cleaned up, or null when there is nothing usable.
 *
 * A GitHub release answers with an object whose `tag_name` is the tag; it is read
 * here without a JSON library, because one field from a documented shape does not
 * need one and this way the parser is testable off the device.
 */
fun tagNameFromRelease(body: String?): String? {
    val text = body ?: return null
    val match = TAG_NAME.find(text) ?: return null
    return normaliseTag(match.groupValues[1])
}

private val TAG_NAME = Regex("\"tag_name\"\\s*:\\s*\"([^\"]*)\"")

/**
 * "v0.3.0" and "0.3.0" both mean 0.3.0.
 *
 * A prerelease or a build-metadata tag ("0.4.0-rc1", "0.4.0+build2") comes back as
 * null on purpose: a release candidate is not something to point a user at as the
 * newer version, and GitHub's latest-release endpoint should never offer one.
 */
fun normaliseTag(tag: String?): String? {
    val trimmed = tag?.trim()?.removePrefix("v")?.removePrefix("V") ?: return null
    if (trimmed.isEmpty()) return null
    if (trimmed.contains('-') || trimmed.contains('+')) return null
    return if (Version.parse(trimmed) == null) null else trimmed
}
