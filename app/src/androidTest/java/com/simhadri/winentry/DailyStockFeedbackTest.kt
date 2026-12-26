package com.simhadri.winentry

import android.app.Application
import androidx.lifecycle.Observer
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.data.entity.DailyStock
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.Purchase
import com.simhadri.winentry.ui.dailystock.DailyStockViewModel
import com.simhadri.winentry.ui.dailystock.DayReconciliationViewModel
import com.simhadri.winentry.ui.products.ProductViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Purchased products always show, products with no stock are hidden only on request, and unsaved work survives leaving. */
@RunWith(AndroidJUnit4::class)
class DailyStockFeedbackTest {

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val app get() = instr.targetContext.applicationContext as Application
    private lateinit var db: AppDatabase
    private var realInstance: Any? = null
    private val instanceField = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
    private val prefs get() = app.getSharedPreferences("inventory_prefs", 0)
    private val d0 = "2026-12-19"
    private val d = "2026-12-20"

    private lateinit var vm: DailyStockViewModel
    private val productsObserver = Observer<List<Product>> { if (it.isNotEmpty()) vm.initializeEntries(it) }

    @Before
    fun setUp() {
        realInstance = instanceField.get(null)
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        instanceField.set(null, db)
        prefs.edit().remove(DailyStockViewModel.PREF_HIDE_ZERO_STOCK).remove(DailyStockViewModel.PREF_HIDE_ASKED_AT).commit()
    }

    @After
    fun tearDown() {
        if (::vm.isInitialized) instr.runOnMainSync { vm.allProducts.removeObserver(productsObserver) }
        prefs.edit().remove(DailyStockViewModel.PREF_HIDE_ZERO_STOCK).remove(DailyStockViewModel.PREF_HIDE_ASKED_AT).commit()
        instanceField.set(null, realInstance)
        db.close()
    }

    private fun product(code: String, key: Int, active: Boolean = true) = Product(
        productName = code, productType = "W", brandCode = code,
        qqCode = "W${code}QQ", ppCode = "W${code}PP", nnCode = "W${code}NN", ddCode = "W${code}DD",
        qqSalePrice = 100.0, displayName = code, isActive = active, dailySortKey = key)

    private fun closing(code: String, date: String, open: Int, close: Int) = DailyStock(
        date = date, productCode = "W$code", openQq = open, closeQq = close, saleQq = open - close,
        priceQq = 100.0, amountQq = (open - close) * 100.0, saleAmount = (open - close) * 100.0, isCommitted = true)

    private suspend fun purchase(code: String, date: String, received: String = "") = db.purchaseDao().insert(Purchase(
        purchaseDate = date, receivedDate = received, productId = id(code), productCode = "W$code",
        productName = code, invoiceNumber = "INV1", qqLoose = 12, qqTotalUnits = 12))

    private suspend fun id(code: String) = db.productDao().getAllProductsSync().first { it.brandCode == code }.id
    private fun shown() = vm.dailyEntries.value.orEmpty().map { it.product.brandCode }

    private fun open(date: String) = instr.runOnMainSync {
        vm = DailyStockViewModel(app)
        vm.setDate(date)
        vm.allProducts.observeForever(productsObserver)
    }

    @Test
    fun inactiveProductWithPurchase_isTurnedOn_inItsOrder() {
        runBlocking {
            db.productDao().insertProducts(listOf(
                product("A", 1), product("DCP", 2, active = false), product("C", 3), product("OLD", 4, active = false)))
            db.dailyStockDao().upsertCommittedBatch(listOf(
                closing("A", d0, 10, 8), closing("C", d0, 10, 8), closing("OLD", "2026-12-21", 12, 0)))
            purchase("DCP", d0, received = d)
            purchase("OLD", d)          // sold out and closed later, then turned off on purpose
        }
        open(d)
        waitUntil { shown() == listOf("A", "DCP", "C") }
        val byCode = runBlocking { db.productDao().getAllProductsSync() }.associateBy { it.brandCode }
        assertTrue(byCode.getValue("DCP").isActive)
        assertFalse(byCode.getValue("OLD").isActive)
        assertEquals(12, vm.dailyEntries.value!!.first { it.product.brandCode == "DCP" }.closing.qq)
    }

    @Test
    fun productsWithNoStock_showUntilUserHidesThem_andStayExportedAndSearchable() {
        runBlocking {
            db.productDao().insertProducts(listOf(product("A", 1), product("EMPTY", 2), product("SOLD", 3)))
            db.dailyStockDao().upsertCommittedBatch(listOf(
                closing("A", d0, 10, 8), closing("SOLD", d0, 5, 5), closing("SOLD", d, 5, 0)))
        }
        open(d)
        waitUntil { shown() == listOf("A", "EMPTY", "SOLD") }
        assertEquals(1, vm.zeroStockCount.value)
        instr.runOnMainSync { vm.hideZeroStock = true }
        assertEquals(listOf("A", "SOLD"), shown())   // sold out today: still today's card
        assertEquals(1, vm.zeroStockCount.value)
        assertEquals(3, vm.entriesForExport().size)
        instr.runOnMainSync { vm.setSearchQuery("emp") }
        assertEquals(listOf("EMPTY"), shown())
        instr.runOnMainSync { vm.setSearchQuery(""); vm.hideZeroStock = false }
        assertEquals(listOf("A", "EMPTY", "SOLD"), shown())
    }

    @Test
    fun newShopWithNoStock_seesEveryProduct() {
        runBlocking { db.productDao().insertProducts(listOf(product("A", 1), product("B", 2))) }
        open(d)
        waitUntil { shown() == listOf("A", "B") }
        assertEquals(0, vm.zeroStockCount.value)
    }

    @Test
    fun editingProductOrOrder_keepsUnsavedClosing() {
        val (a, b) = runBlocking {
            db.productDao().insertProducts(listOf(product("A", 1), product("B", 2)))
            db.dailyStockDao().upsertCommittedBatch(listOf(closing("A", d0, 10, 10), closing("B", d0, 10, 10)))
            id("A") to id("B")
        }
        open(d)
        waitUntil { shown() == listOf("A", "B") }
        instr.runOnMainSync { vm.updateClosing(a, "QQ", 7) }
        runBlocking {
            db.productDao().updateProduct(db.productDao().getProductById(a)!!.copy(qqSalePrice = 150.0, displayName = "A new"))
            db.productDao().setSortKeys(mapOf(a to 2, b to 1))
        }
        waitUntil { shown() == listOf("B", "A") }
        val e = vm.dailyEntries.value!!.last()
        assertEquals(listOf("A new", 7, 3, 450.0), listOf(e.product.displayName, e.closing.qq, e.sale.qq, e.saleAmount))
        assertTrue(vm.isProductDirty(a))
    }

    @Test
    fun reconciliationValues_areSavedOnLeavingTheDate() {
        lateinit var rec: DayReconciliationViewModel
        instr.runOnMainSync { rec = DayReconciliationViewModel(app); rec.loadForDate(d) }
        instr.waitForIdleSync(); Thread.sleep(300)
        instr.runOnMainSync {
            assertFalse("nothing typed yet", rec.saveIfChanged())
            rec.setTotalDaySales(1000.0)
            rec.updateUpi(250.0)
            rec.updateNotes("n")
            assertTrue(rec.loadForDate(d0))
        }
        waitUntil { runBlocking { db.dayReconciliationDao().getByDate(d) } != null }
        val r = runBlocking { db.dayReconciliationDao().getByDate(d)!! }
        assertEquals(listOf(1000.0, 250.0, 750.0, "n"), listOf(r.totalDaySales, r.upiReceipts, r.cashForDeposit, r.notes))
        Thread.sleep(300)
        assertEquals(null, runBlocking { db.dayReconciliationDao().getByDate(d0) })

        // Reopened at once by a new screen: it waits for the write and shows the values
        instr.runOnMainSync {
            rec.loadForDate(d)
        }
        waitUntil { rec.reconciliation.value?.upiReceipts == 250.0 }
        lateinit var next: DayReconciliationViewModel
        instr.runOnMainSync {
            rec.updateUpi(300.0)
            rec.saveIfChanged()
            next = DayReconciliationViewModel(app)
            next.loadForDate(d)
        }
        waitUntil { next.reconciliation.value?.upiReceipts == 300.0 }
    }

    @Test
    fun productWithPastStock_cannotBeTurnedOff_byFormOrImport() {
        runBlocking {
            db.productDao().insertProducts(listOf(product("SOLD", 1), product("NEW", 2), product("OFF", 3, active = false)))
            db.dailyStockDao().upsertCommittedBatch(listOf(
                closing("SOLD", d0, 5, 5), closing("SOLD", d, 5, 0), closing("OFF", d0, 5, 5)))
        }
        val before = runBlocking { db.productDao().getAllProductsSync() }.associateBy { it.brandCode }
        lateinit var pvm: ProductViewModel
        instr.runOnMainSync { pvm = ProductViewModel(app) }

        pvm.update(before.getValue("SOLD").copy(isActive = false, displayName = "x"))
        waitUntil { pvm.saveResult.value is ProductViewModel.SaveResult.DeactivateBlocked }
        assertEquals(before.getValue("SOLD"), runBlocking { db.productDao().getProductById(before.getValue("SOLD").id) })
        pvm.update(before.getValue("NEW").copy(isActive = false))
        waitUntil { pvm.saveResult.value is ProductViewModel.SaveResult.Success }

        val (saved, kept) = runBlocking {
            pvm.keepActiveWithHistory(before.values.map { it.copy(isActive = false) }, before.values.toList())
        }
        assertEquals(listOf("SOLD"), kept.map { it.brandCode })
        assertEquals(listOf("SOLD"), saved.filter { it.isActive }.map { it.brandCode })
    }

    @Test
    fun hidingIsSuggestedEveryTwoWeeks_untilChosen() {
        runBlocking {
            db.productDao().insertProducts(listOf(product("A", 0)) + (1..5).map { product("E$it", it) })
            db.dailyStockDao().upsertCommittedBatch(listOf(closing("A", d0, 10, 8)))
        }
        open(d)
        waitUntil { vm.zeroStockCount.value == 5 }
        val start = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(d0)!!.time
        val day = 24L * 60 * 60 * 1000
        fun ask(at: Long) = runBlocking { vm.shouldSuggestHiding(start + at * day) }
        assertEquals(listOf(false, true, false, false, true),
            listOf(ask(13), ask(14), ask(15), ask(27), ask(28)))
        instr.runOnMainSync { vm.hideZeroStock = true }
        assertFalse(ask(4000))
    }

    private fun waitUntil(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "timed out; shown=${if (::vm.isInitialized) shown() else null}" }
            Thread.sleep(50)
        }
    }
}
