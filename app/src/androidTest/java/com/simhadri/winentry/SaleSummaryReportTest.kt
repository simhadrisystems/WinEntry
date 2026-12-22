package com.simhadri.winentry

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.data.entity.DailyStock
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.Purchase
import com.simhadri.winentry.data.entity.stockCode
import com.simhadri.winentry.ui.products.LitreSizesDialog
import com.simhadri.winentry.ui.products.ProductViewModel
import com.simhadri.winentry.ui.reports.ReportViewerFragment
import com.simhadri.winentry.ui.reports.ReportViewerViewModel
import com.simhadri.winentry.utils.SaleSummaryGroups
import com.simhadri.winentry.utils.SaleSummaryGroups.Slot
import com.simhadri.winentry.utils.SizeNames
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Daily Sale Summary groups OB / receipts / CB / sale by IML, BEER, RTD and the
 * user-named extra group, following the saved type assignment.
 */
@RunWith(AndroidJUnit4::class)
class SaleSummaryReportTest {

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val ctx get() = instr.targetContext
    private lateinit var db: AppDatabase
    private var realInstance: Any? = null
    private val instanceField = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
    private val prev = "2026-10-13"
    private val d    = "2026-10-14"
    private val next = "2026-10-15"

    @Before
    fun setUp() {
        realInstance = instanceField.get(null)
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        instanceField.set(null, db)
        ctx.getSharedPreferences("sale_summary_groups", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("size_names", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("business_info", Context.MODE_PRIVATE).edit()
            .putString("business_name", "SIMHADRI WINES").putString("licence_no", "GSND-07 GBL").commit()
        seed()
    }

    @After
    fun tearDown() {
        instanceField.set(null, realInstance)
        db.close()
        ctx.getSharedPreferences("sale_summary_groups", Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("size_names", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun product(type: String, code: String, active: Boolean = true) = Product(
        productName = "$type$code", productType = type, brandCode = code,
        qqCode = "$type${code}QQ", ppCode = "$type${code}PP", nnCode = "$type${code}NN", ddCode = "$type${code}DD",
        displayName = "$type$code", isActive = active)

    private fun row(date: String, code: String, ob: IntArray, cb: IntArray) = DailyStock(
        date = date, productCode = code,
        openQq = ob[0], openPp = ob[1], openNn = ob[2], openDd = ob[3],
        closeQq = cb[0], closePp = cb[1], closeNn = cb[2], closeDd = cb[3],
        isCommitted = true)

    private fun seed() = runBlocking {
        db.productDao().insertProducts(listOf(
            product("W", "A1"), product("Y", "B1"), product("B", "K1"),
            product("R", "C1"), product("E", "W1"), product("V", "X1", active = false),
            product("M", "M1"), product("W", "A2L")))
        val z = IntArray(4)
        db.dailyStockDao().upsertCommittedBatch(listOf(
            row(prev, "WA1", z, intArrayOf(100, 80, 200, 50)),
            row(prev, "YB1", z, intArrayOf(20, 0, 0, 0)),
            row(prev, "BK1", z, intArrayOf(300, 100, 0, 0)),
            row(prev, "RC1", z, intArrayOf(10, 0, 0, 0)),
            row(prev, "EW1", z, intArrayOf(5, 0, 0, 0)),
            row(prev, "VX1", z, intArrayOf(7, 0, 0, 0)),
            row(prev, "MM1", z, intArrayOf(6, 0, 0, 0)),
            row(prev, "WA2L", z, intArrayOf(30, 0, 0, 0)),
            // EW1 untouched on d: no committed row, so CB = OB and sale 0
            row(d, "WA1", intArrayOf(100, 80, 200, 50), intArrayOf(95, 70, 190, 45)),
            row(d, "YB1", intArrayOf(20, 0, 0, 0), intArrayOf(18, 0, 0, 0)),
            row(d, "BK1", intArrayOf(300, 100, 0, 0), intArrayOf(280, 90, 0, 0)),
            row(d, "RC1", intArrayOf(10, 0, 0, 0), intArrayOf(9, 0, 0, 0)),
            row(d, "MM1", intArrayOf(6, 0, 0, 0), intArrayOf(4, 0, 0, 0)),
            row(d, "WA2L", intArrayOf(30, 0, 0, 0), intArrayOf(27, 0, 0, 0)),
        ))
        val w = db.productDao().getAllProductsSync().first { it.stockCode == "WA1" }
        db.purchaseDao().insert(Purchase(purchaseDate = d, productId = w.id, productCode = "WA1",
            productName = w.productName, qqTotalUnits = 12, invoiceNumber = "INV1"))
    }

    private fun load(date: String, type: String = ReportViewerFragment.TYPE_SALE_SUMMARY, rates: Boolean = false): ReportViewerViewModel {
        lateinit var vm: ReportViewerViewModel
        instr.runOnMainSync {
            vm = ReportViewerViewModel(ctx.applicationContext as Application)
            vm.loadReport(Bundle().apply {
                putString(ReportViewerFragment.ARG_REPORT_TYPE, type)
                putBoolean(ReportViewerFragment.ARG_SHOW_RATES, rates)
                putString(ReportViewerFragment.ARG_DATE, date)
                putString(ReportViewerFragment.ARG_TITLE, "Daily Sale Report")
            })
        }
        val end = System.currentTimeMillis() + 10_000
        while (vm.state.value !is ReportViewerViewModel.ReportState.Ready) {
            check(vm.state.value !is ReportViewerViewModel.ReportState.Error) { "report error: ${vm.state.value}" }
            check(System.currentTimeMillis() < end) { "timed out, state=${vm.state.value}" }
            Thread.sleep(50)
        }
        File(ctx.getExternalFilesDir(null), "${type}_$date$rates.html").writeText(vm.cachedHtml)
        File(ctx.getExternalFilesDir(null), "${type}_$date$rates.txt").writeText(vm.cachedText)
        return vm
    }

    /** OB, Rcpt, CB, Sale on the text line whose label is [label]. */
    private fun nums(text: String, label: String): List<Int> {
        val line = text.lines().firstOrNull { it.trimEnd().startsWith(label) && it.substring(label.length).trim().firstOrNull()?.isDigit() == true }
            ?: error("no line '$label' in:\n$text")
        return line.substring(label.length).trim().split(Regex("\\s+")).map { it.toInt() }
    }

    @Test
    fun defaultGroups_everythingIsImlExceptMixer() {
        val t = load(d).cachedText
        assertTrue(t.contains("SIMHADRI WINES") && t.contains("Licence: GSND-07 GBL") && t.contains("14/10/2026"))
        // whisky (incl. 1000ml) + brandy + rum + untouched wine; inactive vodka excluded
        assertEquals(listOf(165, 12, 154, 23), nums(t, " QQ"))
        assertEquals(listOf(80, 0, 70, 10), nums(t, " PP"))
        assertEquals(listOf(200, 0, 190, 10), nums(t, " NN"))
        assertEquals(listOf(50, 0, 45, 5), nums(t, " DD"))
        assertEquals(listOf(495, 12, 459, 48), nums(t, " Total"))
        assertEquals(listOf(400, 0, 370, 30), nums(t, "BEER"))
        assertEquals(listOf(6, 0, 4, 2), nums(t, "RTD"))
        assertFalse(t.contains("OTHERS"))
        assertFalse(t.contains("not yet entered"))
    }

    @Test
    fun customGroups_rumToIml_wineToNamedExtra_vodkaNotReported() {
        SaleSummaryGroups.save(ctx, SaleSummaryGroups(
            extraName  = "WINE",
            assignment = mapOf("W" to Slot.IML, "Y" to Slot.IML, "R" to Slot.IML,
                               "E" to Slot.EXTRA, "V" to Slot.NONE),
            bySize     = mapOf(Slot.IML to true)))
        val t = load(d).cachedText
        assertEquals(listOf(160, 12, 149, 23), nums(t, " QQ"))
        assertEquals(listOf(400, 0, 370, 30), nums(t, "BEER"))
        // mixer not in the saved map: still defaults to RTD
        assertEquals(listOf(6, 0, 4, 2), nums(t, "RTD"))
        assertEquals(listOf(5, 0, 5, 0), nums(t, "WINE"))
    }

    @Test
    fun dateWithNoClosingEntered_warns() {
        val vm = load(next)
        assertTrue(vm.cachedText.contains("closing stock not yet entered"))
        assertTrue(vm.cachedHtml.contains("Closing stock has not been entered"))
        assertEquals(listOf(459, 0, 459, 0), nums(vm.cachedText, " Total"))
    }

    @Test
    fun beerSizeBreakup_usesBottleSizes() {
        SaleSummaryGroups.save(ctx, SaleSummaryGroups("", emptyMap(), mapOf(Slot.IML to true, Slot.BEER to true)))
        val vm = load(d)
        val t = vm.cachedText
        assertEquals(listOf(300, 0, 280, 20), nums(t, " 650ML"))
        assertEquals(listOf(100, 0, 90, 10), nums(t, " 500ML"))
        assertEquals(listOf(0, 0, 0, 0), nums(t, " 330ML"))
        assertEquals(listOf(400, 0, 370, 30), nums(t.substringAfter("BEER\n"), " Total"))
        assertTrue(vm.cachedHtml.contains("<td class=\"l\">650ML</td>"))
    }

    /** Size-wise table: OB, Rcpt, Total stock, Sale, CB per column. */
    @Test
    fun sizeWiseTable_splitsLiquorBySizeBeerByBottleAnd1000ml() {
        val vm = load(d)
        val t = vm.cachedText
        assertEquals(listOf(50, 0, 50, 5, 45), nums(t, "DD"))
        assertEquals(listOf(200, 0, 200, 10, 190), nums(t, "NN"))
        assertEquals(listOf(80, 0, 80, 10, 70), nums(t, "PP"))
        assertEquals(listOf(141, 12, 153, 22, 131), nums(t, "QQ"))
        assertEquals(listOf(30, 0, 30, 3, 27), nums(t, "LL"))
        assertEquals(listOf(300, 0, 300, 20, 280), nums(t, "650ML"))
        assertEquals(listOf(100, 0, 100, 10, 90), nums(t, "500ML"))
        assertEquals(listOf(0, 0, 0, 0, 0), nums(t, "330ML"))
        assertEquals(listOf(901, 12, 913, 80, 833), nums(t, "TOTAL"))
        assertTrue(vm.cachedHtml.contains("CLOSING BALANCE") && vm.cachedHtml.contains("14/10/26"))
    }

    @Test
    fun ownSizeNames_showInMessageAndReport_beerAndLitreUnchanged() {
        SizeNames.save(ctx, SizeNames("Quarters", "Pints", "Nips", "Mini"))
        val vm = load(d)
        val t = vm.cachedText
        assertEquals(listOf(165, 12, 154, 23), nums(t, " Quarters"))
        assertEquals(listOf(141, 12, 153, 22, 131), nums(t, "Quarters"))
        assertEquals(listOf(30, 0, 30, 3, 27), nums(t, "LL"))
        assertEquals(listOf(300, 0, 300, 20, 280), nums(t, "650ML"))
        assertFalse(Regex("\\b(QQ|PP|NN|DD)\\b").containsMatchIn(t + vm.cachedHtml))
        val block = t.substringAfter("*SIZE-WISE*").substringAfter("```\n").substringBefore("```").trimEnd().lines()
        assertEquals("columns must line up", 1, block.map { it.length }.toSet().size)
    }

    @Test
    fun dailySheet_ratesColumnsOnlyWhenAsked() {
        runBlocking {
            db.productDao().updateProduct(db.productDao().getAllProductsSync().first { it.stockCode == "WA1" }
                .copy(qqSalePrice = 650.0, ppSalePrice = 330.5))
        }
        val type = ReportViewerFragment.TYPE_DAILY_SHEET
        fun cells(html: String, marker: String) =
            Regex("<t[dh][ >]").findAll(html.substringAfter(marker).substringBefore("</tr>")).count()
        SizeNames.save(ctx, SizeNames.PRESETS[1])
        val off = load(d, type).cachedHtml
        val on  = load(d, type, rates = true).cachedHtml
        assertFalse(off.contains("Sale Rate"))
        assertTrue(on.contains("<th colspan=\"4\">Sale Rate</th>"))
        assertTrue(on.contains("<td class=\"n\">650</td><td class=\"n\">330.50</td><td class=\"n\">-</td>"))
        // the row for WA1: everything after its name cell
        assertEquals(17, cells(off, "<td>WA1</td>")); assertEquals(21, cells(on, "<td>WA1</td>"))
        val names = "<th>Qts</th><th>Pints</th><th>Nips</th><th>Dips</th>"
        assertEquals(4, off.split(names).size - 1); assertEquals(5, on.split(names).size - 1)
    }

    /** 1199 / 1199L as in the shop's product list: 1000, 500 and 250 ml must not all count as litres. */
    @Test
    fun litreProduct_countsEachBottleSize_andTakesTheMainName() {
        runBlocking {
            db.productDao().insertProducts(listOf(
                product("W", "1199").copy(displayName = "MC NO.1 LUXURY", qqSalePrice = 730.0),
                product("W", "1199L").copy(displayName = "MC NO.1 1000ml", qqSalePrice = 950.0, ppSalePrice = 480.0, nnSalePrice = 250.0)))
            db.dailyStockDao().upsertCommittedBatch(listOf(
                row(d, "W1199L", intArrayOf(10, 20, 30, 0), intArrayOf(9, 18, 27, 0))))
        }
        val vm = load(d)
        val t = vm.cachedText
        assertEquals(listOf(40, 0, 40, 4, 36), nums(t, "LL"))
        assertEquals(listOf(20, 0, 20, 2, 18), nums(t, "LL 500"))
        assertEquals(listOf(30, 0, 30, 3, 27), nums(t, "LL 250"))
        assertEquals(listOf(961, 12, 973, 86, 887), nums(t, "TOTAL"))
        for (type in listOf(ReportViewerFragment.TYPE_DAILY_SHEET, ReportViewerFragment.TYPE_CLOSING_BALANCES,
                ReportViewerFragment.TYPE_BRAND_WISE_REPORT)) {
            val html = load(d, type).cachedHtml
            assertTrue(type, html.contains("MC NO.1 LUXURY (1000/500/250)"))
            assertFalse(type, html.contains("MC NO.1 1000ml"))
        }
    }

    @Test
    fun addLitreProduct_sitsAfterMain_andRefusesASecondOne() = runBlocking {
        db.productDao().insertProducts(listOf(
            product("W", "1199").copy(displayName = "MC NO.1 LUXURY", dailySortKey = 13, aliases = "A214, C214"),
            product("W", "900").copy(dailySortKey = 14), product("W", "901").copy(dailySortKey = 16)))
        val dao = db.productDao()
        val main = dao.getAllProductsSync().first { it.brandCode == "1199" }
        lateinit var vm: ProductViewModel
        instr.runOnMainSync { vm = ProductViewModel(ctx.applicationContext as Application) }
        val sizes = listOf(LitreSizesDialog.Size(900.0, 950.0, 9), LitreSizesDialog.Size(0.0, 0.0, 24), LitreSizesDialog.Size(240.0, 250.0, 24))
        assertEquals(null, vm.addLitreProduct(main, sizes))
        val l = dao.getAllProductsSync().first { it.brandCode == "1199L" }
        assertEquals(listOf(14, "W1199LQQ", "A214L,C214L", 950.0, 9, 250.0),
            listOf(l.dailySortKey, l.qqCode, l.aliases, l.qqSalePrice, l.qqUnitsPerBox, l.nnSalePrice))
        val keys = dao.getAllProductsSync().associate { it.brandCode to it.dailySortKey }
        assertEquals(listOf(13, 15, 16), listOf("1199", "900", "901").map { keys[it] })
        assertTrue(vm.addLitreProduct(main, sizes)!!.contains("already used"))
    }
}
