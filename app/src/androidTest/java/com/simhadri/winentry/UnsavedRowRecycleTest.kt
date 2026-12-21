package com.simhadri.winentry

import android.view.ContextThemeWrapper
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.simhadri.winentry.data.entity.DailyEntry
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.ProductSizeQty
import com.simhadri.winentry.ui.dailystock.DailyEntryAdapter
import com.simhadri.winentry.ui.dailystock.DailyStockViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** A card with an unsaved closing keeps showing it when it is recycled and bound again. */
@RunWith(AndroidJUnit4::class)
class UnsavedRowRecycleTest {

    @Test
    fun rebind_showsUnsavedValues_andLoadedValuesOnceClean() {
        val instr = InstrumentationRegistry.getInstrumentation()
        instr.runOnMainSync {
            val loaded = DailyEntry(
                product = Product(id = 1, productName = "A", productType = "W", brandCode = "1",
                    qqCode = "W1QQ", ppCode = "W1PP", nnCode = "W1NN", ddCode = "W1DD",
                    qqSalePrice = 100.0, displayName = "A"),
                date = "2026-12-21",
                opening = ProductSizeQty(qq = 50), purchase = ProductSizeQty(),
                sale = ProductSizeQty(), closing = ProductSizeQty(qq = 50))
            val live = loaded.copy(closing = ProductSizeQty(qq = 43), sale = ProductSizeQty(qq = 7))
            var dirty = true
            val adapter = DailyEntryAdapter(
                onPurchaseChanged = { _, _, _ -> }, onClosingChanged = { _, _, _ -> },
                getEntryMode = { DailyStockViewModel.EntryMode.BALANCE },
                onNextFromLastField = {}, onDataChanged = {}, onEditClosing = {},
                isProductDirty = { dirty }, getLiveEntry = { live })
            adapter.submitList(listOf(loaded))
            val ctx = ContextThemeWrapper(instr.targetContext, instr.targetContext.applicationInfo.theme)
            val holder = adapter.onCreateViewHolder(FrameLayout(ctx), 0)
            fun closing() = holder.itemView.findViewById<EditText>(R.id.editClosingQQ).text.toString()
            fun sale() = holder.itemView.findViewById<TextView>(R.id.textSaleQQ).text.toString()
            fun amount() = holder.itemView.findViewById<TextView>(R.id.textSaleAmount).text.toString()

            adapter.onBindViewHolder(holder, 0)
            assertEquals(listOf("43", "7", "₹700.00"), listOf(closing(), sale(), amount()))
            dirty = false
            adapter.onBindViewHolder(holder, 0)
            assertEquals(listOf("50", "–", "₹0.00"), listOf(closing(), sale(), amount()))
        }
    }
}
