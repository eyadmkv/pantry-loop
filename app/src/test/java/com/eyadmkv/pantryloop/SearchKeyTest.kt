package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.matchesSearch
import com.eyadmkv.pantryloop.domain.sameName
import com.eyadmkv.pantryloop.domain.searchKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The comparison behind search and behind "is this the same food". */
class SearchKeyTest {

    @Test
    fun `alef with and without hamza is the same letter`() {
        assertTrue(matchesSearch("أرز", "ارز"))
        assertTrue(matchesSearch("ارز", "أرز"))
        assertTrue(matchesSearch("إبريق", "ابريق"))
    }

    @Test
    fun `taa marbuta and haa match at the end of a word`() {
        assertTrue(matchesSearch("زبدة", "زبده"))
    }

    @Test
    fun `alef maqsura and yaa match`() {
        assertTrue(matchesSearch("مصطلى", "مصطلي"))
    }

    @Test
    fun `short vowels are ignored`() {
        assertTrue(matchesSearch("حَلِيب", "حليب"))
        assertTrue(matchesSearch("حليب", "حَلِيب"))
    }

    @Test
    fun `tatweel is decoration, not a letter`() {
        assertTrue(matchesSearch("لبـــن", "لبن"))
    }

    @Test
    fun `arabic-indic digits match latin ones`() {
        assertTrue(matchesSearch("حليب ٢", "حليب 2"))
    }

    @Test
    fun `latin matching ignores case and extra spaces`() {
        assertTrue(matchesSearch("Olive  Oil", "olive oil"))
        assertEquals("olive oil", searchKey("  Olive   Oil "))
    }

    @Test
    fun `different things stay different`() {
        assertFalse(matchesSearch("Milk", "bread"))
        assertFalse(sameName("Milk", "Milk powder"))
        assertTrue(sameName("حَلِيب", "حليب"))
    }

    @Test
    fun `an empty query matches everything`() {
        assertTrue(matchesSearch("anything", ""))
        assertTrue(matchesSearch("anything", "   "))
    }
}
