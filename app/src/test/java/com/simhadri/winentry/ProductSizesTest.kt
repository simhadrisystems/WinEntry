package com.simhadri.winentry

import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.utils.ProductSizes
import com.simhadri.winentry.utils.ProductSizes.Kind
import com.simhadri.winentry.utils.SizeNames
import org.junit.Assert.*
import org.junit.Test

class ProductSizesTest {

    private fun p(type: String, code: String, name: String = "N$code", qq: Double = 100.0, pp: Double = 0.0,
                  aliases: String = "", sort: Int = 999, id: Long = 0) = Product(id = id, productName = name, productType = type,
        brandCode = code, qqCode = "", ppCode = "", nnCode = "", ddCode = "", qqSalePrice = qq, ppSalePrice = pp,
        displayName = name, aliases = aliases, dailySortKey = sort)

    private val main = p("W", "1199", "MC LUXURY", aliases = "A214, C214")
    private val litre = p("W", "1199L", "MC 1000ml", aliases = "A214L, C214L")

    @Test fun litreNeedsAMainBrandOfTheSameTypeOr1000InTheName() {
        val s = ProductSizes(SizeNames(), listOf(main, litre, p("W", "0064"), p("W", "C399"), p("Y", "BRL"), p("Y", "BR", type2())))
        assertEquals(Kind.STANDARD, s.kind(main))
        assertEquals(Kind.LITRE, s.kind(litre))
        assertEquals("zero padding", Kind.LITRE, s.kind(p("W", "64L")))
        assertEquals("LL suffix", Kind.LITRE, s.kind(p("W", "C399LL")))
        assertEquals("via alias", main, s.mainProduct(p("W", "A214L")))
        assertEquals("other type", Kind.STANDARD, s.kind(p("R", "1199L")))
        assertEquals("ordinary code ending in L", Kind.STANDARD, s.kind(p("W", "XYL")))
        assertEquals("litre-only brand", Kind.LITRE, s.kind(p("W", "0868L", "BDH EPIC RESERVE 1000ml")))
        assertEquals("just L", Kind.STANDARD, s.kind(p("W", "L")))
        assertEquals(litre, s.litreProductOf(main))
    }
    private fun type2() = "BRANDY"

    @Test fun labelsPerKind_ownNamesOnlyForNormalProducts() {
        val s = ProductSizes(SizeNames.PRESETS[1], listOf(main, litre))
        assertEquals(listOf("Qts", "Pints", "Nips", "Dips"), s.labels(main))
        assertEquals(listOf("1000ml", "500ml", "250ml", "DD"), s.labels(litre))
        assertEquals("titles keep the short form", "${main.displayName} (1000)", s.title(litre))
        assertEquals("650", s.label(p("B", "1"), "QQ"))
        assertEquals("500/330", s.label(p("B", "1"), "PP"))
        assertEquals("330", s.label(p("B", "1", "KF 330ML"), "PP"))
        assertEquals(listOf("Qts", "Pints", "Nips", "Dips"), s.labels(null))
    }

    @Test fun namesInSharedLists() {
        val s = ProductSizes(SizeNames(), listOf(main, litre))
        assertEquals("MC LUXURY", s.withSizes(main))
        assertEquals("MC LUXURY (1000)", s.withSizes(litre))
        assertEquals("MC (1000/500)", s.withSizes(litre.copy(ppSalePrice = 5.0), 3))
        assertEquals("EPIC 1000ml", s.withSizes(p("W", "0868L", "EPIC 1000ml")))
        assertEquals("KF (650)", s.withSizes(p("B", "1", "KF")))
        assertEquals("KF", s.title(p("B", "1", "KF")))
    }

    @Test fun roomIsMadeOnlyUpToTheFirstFreeNumber() {
        val m = p("W", "1", sort = 13, id = 1)
        fun moves(vararg keys: Int) = ProductSizes.sortKeysToMakeRoom(m, listOf(m) + keys.mapIndexed { i, k -> p("W", "9$i", sort = k, id = 10L + i) })
        assertEquals(emptyMap<Long, Int>(), moves(15, 16))
        assertEquals(mapOf(10L to 15, 11L to 16), moves(14, 15, 17, 999))
        assertEquals("unnumbered product", emptyMap<Long, Int>(), ProductSizes.sortKeysToMakeRoom(p("W", "1"), listOf(m)))
    }
}
