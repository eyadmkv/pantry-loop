package com.eyadmkv.pantryloop.domain

/**
 * The key two strings are compared on when someone is searching or when the app
 * asks "is this the same food I already have". It is deliberately more forgiving
 * than equality on the raw text, because Arabic is written with options:
 *
 * - alef with hamza above, below, or bare are the same letter to a reader;
 * - taa marbuta and haa at the end of a word are typed interchangeably;
 * - alef maqsura and yaa likewise;
 * - the short vowels (tashkeel) are optional in ordinary writing, and a keyboard
 *   rarely produces them;
 * - tatweel is decoration, not a letter;
 * - Arabic-Indic digits and Latin digits mean the same number.
 *
 * Nothing here changes what is stored. The name a person typed stays exactly as
 * they typed it; only the comparison is folded.
 */
fun searchKey(text: String): String {
    val folded = StringBuilder(text.length)
    for (ch in text) {
        val mapped = when (ch) {
            // Alef: bare, with hamza above, with hamza below, and the wasla form.
            '\u0622', '\u0623', '\u0625', '\u0671' -> '\u0627'
            '\u0629' -> '\u0647' // taa marbuta -> haa
            '\u0649' -> '\u064A' // alef maqsura -> yaa
            '\u0640' -> null // tatweel
            in '\u064B'..'\u0652' -> null // tashkeel
            in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660')) // Arabic-Indic digits
            in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0')) // Extended Arabic-Indic digits
            else -> ch
        }
        if (mapped != null) folded.append(mapped)
    }
    return folded.toString()
        .lowercase()
        .replace(Regex("\\s+"), " ")
        .trim()
}

/** True when [haystack] contains [needle], compared on [searchKey]. */
fun matchesSearch(haystack: String, needle: String): Boolean {
    val query = searchKey(needle)
    if (query.isEmpty()) return true
    return searchKey(haystack).contains(query)
}

/** True when two names are the same thing, compared on [searchKey]. */
fun sameName(a: String, b: String): Boolean {
    val key = searchKey(a)
    return key.isNotEmpty() && key == searchKey(b)
}
