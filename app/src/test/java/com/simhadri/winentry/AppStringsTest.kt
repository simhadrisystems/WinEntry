package com.simhadri.winentry

import com.simhadri.winentry.utils.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStringsTest {
    private val all: Map<String, AppStrings.L> = AppStrings::class.java.declaredFields
        .filter { it.type == AppStrings.L::class.java }
        .associate { f -> f.isAccessible = true; f.name to f.get(AppStrings) as AppStrings.L }

    @Test
    fun everyTeluguTextAlsoHasHindi() {
        assertTrue(all.size > 100)
        val missing = all.filter { (_, l) -> l.te != l.en && l.hi == l.en }.keys
        assertEquals(emptySet<String>(), missing)
    }

    @Test
    fun getPicksTheLanguage() {
        val l = AppStrings.L(en = "a", te = "b", hi = "c")
        assertEquals(listOf("a", "b", "c"), AppStrings.Lang.entries.map { l.get(it) })
        assertEquals("a", AppStrings.L(en = "a").get(AppStrings.Lang.HI))
    }
}
