package com.simhadri.winentry

import com.simhadri.winentry.data.entity.*
import com.simhadri.winentry.utils.SizeNames
import org.junit.Assert.*
import org.junit.Test

class SizeNamesTest {

    @Test fun blankMeansTheCode() {
        assertEquals(SizeNames.CODES, SizeNames().labels)
        assertFalse(SizeNames().isCustom)
        assertEquals(listOf("Qts", "PP", "NN", "DD"), SizeNames(qq = " Qts ", pp = "  ").labels)
        assertEquals("650ML", SizeNames("Qts").of("650ML"))
    }

    @Test fun duplicatesAreFound() {
        assertTrue(SizeNames("Large", "large").hasDuplicates)
        assertTrue(SizeNames(qq = "PP").hasDuplicates)
        SizeNames.PRESETS.forEach {
            assertFalse(it.hasDuplicates)
            assertTrue(it.labels.all { n -> n.length <= SizeNames.MAX_LENGTH })
        }
    }

    @Test fun namesAreEscapedInReports() =
        assertEquals("<th>&lt;b&gt;&amp;</th><th>PP</th><th>NN</th><th>DD</th>", SizeNames("<b>&").htmlHeaders())

    private val product = Product(productName = "P", productType = "W", brandCode = "1", displayName = "P",
        qqCode = "W1QQ", ppCode = "W1PP", nnCode = "W1NN", ddCode = "W1DD", qqSalePrice = 700.0, ppSalePrice = 350.0)

    private fun entry(sale: ProductSizeQty, amounts: ProductSizeAmounts?) = DailyEntry(product, "2026-10-14",
        ProductSizeQty(), ProductSizeQty(), sale, ProductSizeQty(), amounts)

    @Test fun rateIsTheSavedOneForSoldSizesElseTheCurrentPrice() {
        val saved = entry(ProductSizeQty(qq = 3), ProductSizeAmounts(qq = 1950.0))
        assertEquals(ProductSizeAmounts(650.0, 350.0, 0.0, 0.0), saved.saleRates)
        assertEquals(saved.saleAmount, saved.sale.qq * saved.saleRates.qq, 0.001)
        assertEquals(700.0, saved.copy(committedAmounts = null).saleRates.qq, 0.0)
    }
}
