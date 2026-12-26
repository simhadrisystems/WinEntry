package com.simhadri.winentry.data.repository

import com.simhadri.winentry.data.dao.DailyStockDao
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.stockCode

/**
 * A product list from a file or the master sheet cannot turn off products with past stock entries,
 * because reports list active products only. Returns the list to save and the products kept active.
 */
suspend fun DailyStockDao.keepActiveWithHistory(
    incoming: List<Product>,
    existing: List<Product>
): Pair<List<Product>, List<Product>> {
    val active = existing.filter { it.isActive }.associateBy { it.id }
    val withStock = codesWithNonZeroClosing().toSet()
    val kept = incoming.filter { !it.isActive && active[it.id]?.stockCode in withStock }
    val ids = kept.map { it.id }.toSet()
    return incoming.map { if (it.id in ids) it.copy(isActive = true) else it } to kept
}
