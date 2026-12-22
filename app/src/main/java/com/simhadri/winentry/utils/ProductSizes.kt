package com.simhadri.winentry.utils

import android.content.Context
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.getAllBrandCodes
import com.simhadri.winentry.data.entity.stockCode

/**
 * What the four size slots mean for each product, for display only.
 *
 * A brand sold in more than four sizes has a second product whose brand code is the main code
 * plus L (1199 and 1199L). Its slots hold 1000, 500 and 250 ml instead of 750, 375 and 180.
 * Beer holds 650 ml under QQ and 500 or 330 ml under PP. The stored codes never change.
 */
class ProductSizes(private val names: SizeNames, products: List<Product> = emptyList()) {

    enum class Kind { STANDARD, LITRE, BEER }

    private val byCode = HashMap<String, Product>()
    private val byStockCode = products.associateBy { it.stockCode.uppercase() }

    init {
        // Main codes win over another product's alias
        for (p in products) p.getAllBrandCodes().drop(1).forEach { byCode.putIfAbsent(key(p.productType, it), p) }
        for (p in products) byCode[key(p.productType, p.brandCode)] = p
    }

    // Codes are zero-padded in some lists (0064) and not in others (64)
    private fun key(type: String, code: String) =
        type.trim().uppercase() + "|" + code.trim().uppercase().trimStart('0')

    /** The main brand a litre code belongs to: 1199L or 1199LL gives 1199. */
    private fun mainOf(type: String, brandCode: String): Product? {
        var code = brandCode.trim().uppercase()
        repeat(2) {
            if (!code.endsWith("L") || code.length < 2) return null
            code = code.dropLast(1)
            byCode[key(type, code)]?.takeIf { !it.brandCode.equals(brandCode.trim(), true) }?.let { return it }
        }
        return null
    }

    fun mainProduct(p: Product): Product? =
        if (p.productType.equals("B", true)) null else mainOf(p.productType, p.brandCode)

    fun kind(p: Product): Kind = kind(p.productType, p.brandCode, p.productName + " " + p.displayName)

    /** Some brands sell only a litre bottle, so the name counts too when there is no main brand. */
    fun kind(type: String, brandCode: String, name: String): Kind = when {
        type.equals("B", true) -> Kind.BEER
        !brandCode.trim().endsWith("L", true) -> Kind.STANDARD
        mainOf(type, brandCode) != null || name.contains("1000") -> Kind.LITRE
        else -> Kind.STANDARD
    }

    fun litreProductOf(main: Product): Product? =
        byStockCode.values.firstOrNull { it.stockCode != main.stockCode && mainProduct(it)?.stockCode == main.stockCode }

    fun label(p: Product?, code: String): String =
        if (p == null) names.of(code) else label(kind(p), code, p.productName + " " + p.displayName)

    fun label(kind: Kind, code: String, name: String = ""): String = when (kind) {
        Kind.STANDARD -> names.of(code)
        // "ml" keeps the headings apart from the Rate and OB numbers below them
        Kind.LITRE -> when (code) { "QQ" -> "1000ml"; "PP" -> "500ml"; "NN" -> "250ml"; else -> code }
        // Price lists put 330 ml and 500 ml beer in the same slot
        Kind.BEER -> when (code) {
            "QQ" -> "650"
            "PP" -> if (name.contains("330")) "330" else if (name.contains("500")) "500" else "500/330"
            else -> code
        }
    }

    fun labels(p: Product?): List<String> = SizeNames.CODES.map { label(p, it) }

    fun labelFor(stockCode: String, code: String): String = label(byStockCode[stockCode.uppercase()], code)

    /** False for a slot this kind of product has no bottle for. A price still makes it usable. */
    fun isUsed(p: Product, code: String): Boolean = when (kind(p)) {
        Kind.STANDARD -> true
        Kind.LITRE -> code != "DD" || hasPrice(p, code)
        Kind.BEER -> code == "QQ" || code == "PP" || hasPrice(p, code)
    }

    private fun hasPrice(p: Product, code: String) = when (code) {
        "QQ" -> p.qqSalePrice > 0 || p.qqPurchasePrice > 0
        "PP" -> p.ppSalePrice > 0 || p.ppPurchasePrice > 0
        "NN" -> p.nnSalePrice > 0 || p.nnPurchasePrice > 0
        else -> p.ddSalePrice > 0 || p.ddPurchasePrice > 0
    }

    private fun soldSizes(p: Product): List<String> {
        val used = SizeNames.CODES.filter { isUsed(p, it) }
        return used.filter { hasPrice(p, it) }.ifEmpty { used }.map { label(p, it) }
    }

    /** Card title: a litre product goes by its main brand's name plus the sizes it is sold in. */
    fun title(p: Product): String = if (kind(p) == Kind.LITRE) withSizes(p) else p.displayName

    /**
     * Name for a list whose size headings are shared by all products, so any product with other
     * bottles says which. [maxName] trims only the name, never the sizes.
     */
    fun withSizes(p: Product, maxName: Int = Int.MAX_VALUE): String {
        val kind = kind(p)
        if (kind == Kind.STANDARD) return p.displayName.take(maxName)
        val main = mainProduct(p)
        val sizes = soldSizes(p).map { it.removeSuffix("ml") }
        val name = (main ?: p).displayName
        // "BRAND 1000ml" already says it
        if (kind == Kind.LITRE && main == null && sizes == listOf("1000") && name.contains("1000")) return name
        return name.take(maxName).trimEnd() + " (" + sizes.joinToString("/") + ")"
    }

    companion object {
        suspend fun load(context: Context) = ProductSizes(
            SizeNames.load(context), AppDatabase.getInstance(context).productDao().getAllProductsSync())

        /** The product holding the 1000, 500 and 250 ml bottles of [main]; prices are filled in by the caller. */
        fun newLitreProduct(main: Product, sortKey: Int): Product {
            val code = main.brandCode.trim().uppercase() + "L"
            val stock = main.productType + code
            return Product(
                productName = "${main.productName} 1000ml", productType = main.productType,
                category = main.category, brandCode = code,
                qqCode = "${stock}QQ", ppCode = "${stock}PP", nnCode = "${stock}NN", ddCode = "${stock}DD",
                displayName = "${main.displayName} 1000ml", serialNo = main.serialNo, isActive = main.isActive,
                dailySortKey = sortKey,
                aliases = main.aliases.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",") { "${it}L" })
        }

        /**
         * Sort keys to change so that a new product can sit directly after [main]: only the run
         * of products numbered straight after it moves, up to the first free number.
         */
        fun sortKeysToMakeRoom(main: Product, products: List<Product>): Map<Long, Int> {
            if (main.dailySortKey !in 1..997) return emptyMap()
            val byKey = products.filter { it.dailySortKey in 1..998 }.groupBy { it.dailySortKey }
            val moves = HashMap<Long, Int>()
            var key = main.dailySortKey + 1
            while (byKey.containsKey(key)) {
                if (key >= 998) return emptyMap()
                byKey.getValue(key).forEach { moves[it.id] = key + 1 }
                key++
            }
            return moves
        }
    }
}
