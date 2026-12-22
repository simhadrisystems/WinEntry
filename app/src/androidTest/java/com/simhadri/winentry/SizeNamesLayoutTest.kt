package com.simhadri.winentry

import android.content.Intent
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.simhadri.winentry.data.entity.DailyEntry
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.ProductSizeAmounts
import com.simhadri.winentry.data.entity.ProductSizeQty
import com.simhadri.winentry.ui.dailystock.ClosingEntryDialog
import com.simhadri.winentry.ui.dailystock.DailyEntryAdapter
import com.simhadri.winentry.ui.dailystock.DailyStockViewModel
import com.simhadri.winentry.utils.ProductSizes
import com.simhadri.winentry.utils.SizeNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The shop's size names reach every entry screen, and the Daily Stock card shows the rate used. */
@RunWith(AndroidJUnit4::class)
class SizeNamesLayoutTest {

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val themed get() = ContextThemeWrapper(instr.targetContext, instr.targetContext.applicationInfo.theme)
    private val names = SizeNames("Quarters", "Pints", "Nips", "Mini")

    private fun texts(v: View): List<TextView> = when (v) {
        is ViewGroup -> (0 until v.childCount).flatMap { texts(v.getChildAt(it)) }
        is TextView -> listOf(v)
        else -> emptyList()
    }

    @Test
    fun everyEntryLayoutIsRenamed_andLabelsFit() = instr.runOnMainSync {
        for (id in listOf(R.layout.item_daily_entry, R.layout.item_quick_sale_entry, R.layout.dialog_closing_entry,
            R.layout.fragment_purchase_entry, R.layout.dialog_product_form)) {
            val name = themed.resources.getResourceEntryName(id)
            val root = LayoutInflater.from(themed).inflate(id, FrameLayout(themed), false)
            names.applyTo(root)
            val shown = texts(root).filter { it !is EditText }
            assertTrue(name, shown.none { it.text.toString() in SizeNames.CODES })
            for (label in names.labels) {
                val v = shown.single { it.text.toString() == label }
                val w = v.layoutParams.width
                if (w > 0) assertTrue("$name $label", v.paint.measureText(label) <= w)
            }
        }
    }

    @Test
    fun card_showsSavedRateForSoldSizes_andCurrentPriceOtherwise() = instr.runOnMainSync {
        val entry = DailyEntry(
            product = Product(id = 1, productName = "A", productType = "W", brandCode = "1",
                qqCode = "W1QQ", ppCode = "W1PP", nnCode = "W1NN", ddCode = "W1DD",
                qqSalePrice = 700.0, ppSalePrice = 330.5, displayName = "A"),
            date = "2026-12-21",
            opening = ProductSizeQty(qq = 50), purchase = ProductSizeQty(pp = 1),
            sale = ProductSizeQty(qq = 2), closing = ProductSizeQty(qq = 48),
            committedAmounts = ProductSizeAmounts(qq = 1300.0))
        val adapter = DailyEntryAdapter(
            onPurchaseChanged = { _, _, _ -> }, onClosingChanged = { _, _, _ -> },
            getEntryMode = { DailyStockViewModel.EntryMode.BALANCE },
            onNextFromLastField = {}, onDataChanged = {}, onEditClosing = {},
            isProductDirty = { false }, getLiveEntry = { null })
        adapter.sizes = ProductSizes(names)
        adapter.submitList(listOf(entry))
        val holder = adapter.onCreateViewHolder(FrameLayout(themed), 0)
        adapter.onBindViewHolder(holder, 0)
        fun text(id: Int) = holder.itemView.findViewById<TextView>(id).text.toString()
        // No rate for NN and DD: nothing in stock
        assertEquals(listOf("650", "330.50", "", ""),
            listOf(R.id.textRateQQ, R.id.textRatePP, R.id.textRateNN, R.id.textRateDD).map(::text))
        assertTrue(texts(holder.itemView).any { it.text.toString() == "Quarters" })
    }

    /** One recycled card shows a normal, a litre and a beer product in turn. */
    @Test
    fun card_headingsFollowTheProduct_whenRecycled() = instr.runOnMainSync {
        fun p(id: Long, type: String, code: String, name: String) = Product(id = id, productName = name, productType = type,
            brandCode = code, qqCode = "", ppCode = "", nnCode = "", ddCode = "", qqSalePrice = 100.0, displayName = name)
        val main = p(1, "W", "1199", "MC NO.1 LUXURY"); val litre = p(2, "W", "1199L", "MC NO.1 1000ml"); val beer = p(3, "B", "5", "KF")
        fun entry(p: Product, dd: Int = 0) = DailyEntry(p, "2026-12-21", ProductSizeQty(qq = 5, dd = dd), ProductSizeQty(), ProductSizeQty(), ProductSizeQty(qq = 5, dd = dd))
        val adapter = DailyEntryAdapter({ _, _, _ -> }, { _, _, _ -> }, { DailyStockViewModel.EntryMode.BALANCE }, {}, {}, {})
        adapter.sizes = ProductSizes(SizeNames.PRESETS[1], listOf(main, litre, beer))
        adapter.submitList(listOf(entry(main), entry(litre), entry(beer), entry(litre, dd = 4)))
        val holder = adapter.onCreateViewHolder(FrameLayout(themed), 0)
        val labels = SizeNames.labelViews(holder.itemView)
        fun show(i: Int): List<Any> {
            adapter.onBindViewHolder(holder, i)
            val dd = holder.itemView.findViewById<View>(R.id.editClosingDD).visibility == View.VISIBLE
            return listOf("QQ", "PP", "NN").map { labels.getValue(it).text.toString() } +
                holder.itemView.findViewById<TextView>(R.id.textProductName).text.toString() + dd
        }
        assertEquals(listOf("Qts", "Pints", "Nips", "MC NO.1 LUXURY", true), show(0))
        assertEquals(listOf("1000ml", "500ml", "250ml", "MC NO.1 LUXURY (1000)", false), show(1))
        assertEquals(listOf("650", "500/330"), show(2).take(2))
        assertEquals(View.INVISIBLE, labels.getValue("NN").visibility)
        assertEquals("stock is never hidden", true, show(3).last())
        assertEquals(listOf("Qts", "Pints", "Nips", "MC NO.1 LUXURY", true), show(0))
        assertEquals(View.VISIBLE, labels.getValue("NN").visibility)
    }

    @Test
    fun closingDialog_usesTheProductsSizes_andLeavesOutTheUnusedOne() {
        val main = Product(id = 1, productName = "MC", productType = "W", brandCode = "1199", qqCode = "", ppCode = "",
            nnCode = "", ddCode = "", displayName = "MC NO.1 LUXURY")
        val litre = main.copy(id = 2, brandCode = "1199L", displayName = "MC NO.1 1000ml", qqSalePrice = 950.0, qqUnitsPerBox = 9)
        val entry = DailyEntry(litre, "2026-12-21", ProductSizeQty(qq = 18), ProductSizeQty(), ProductSizeQty(), ProductSizeQty(qq = 16))
        val activity = instr.startActivitySync(Intent(instr.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        val dialog = ClosingEntryDialog.newInstance(entry, "2026-12-21", ProductSizes(names, listOf(main, litre)))
        instr.runOnMainSync { dialog.showNow(activity.supportFragmentManager, "closing") }
        instr.waitForIdleSync()
        Thread.sleep(1500)
        val shot = instr.uiAutomation.takeScreenshot()
        java.io.File(instr.targetContext.getExternalFilesDir(null), "closing.png").outputStream()
            .use { shot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        instr.runOnMainSync {
            val root = dialog.requireDialog().window!!.decorView
            assertTrue(dialog.requireDialog().isShowing)
            val shown = texts(root).filter { it.isShown }.map { it.text.toString() }
            assertTrue(shown.toString(), shown.containsAll(listOf("1000ml", "500ml", "250ml", "MC NO.1 LUXURY (1000)")))
            assertEquals(View.GONE, root.findViewById<View>(R.id.rowDD).visibility)
            dialog.dismiss(); activity.finish()
        }
    }
}
