package com.simhadri.winentry.ui.dailystock

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.simhadri.winentry.R
import com.simhadri.winentry.utils.AppStrings
import com.simhadri.winentry.utils.LangPrefs

/** One row under the product cards: how many products with no stock are hidden, and a tap to show or hide them. */
class ZeroStockRowAdapter(private val onToggle: () -> Unit) : RecyclerView.Adapter<ZeroStockRowAdapter.RowHolder>() {

    private var count = 0
    private var shown = false

    fun update(count: Int, shown: Boolean) {
        if (count == this.count && shown == this.shown) return
        val had = itemCount
        this.count = count
        this.shown = shown
        when {
            had == 0 && itemCount == 1 -> notifyItemInserted(0)
            had == 1 && itemCount == 0 -> notifyItemRemoved(0)
            had == 1                   -> notifyItemChanged(0)
        }
    }

    override fun getItemCount() = if (count > 0) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_zero_stock_row, parent, false) as TextView
        view.setOnClickListener { onToggle() }
        return RowHolder(view)
    }

    override fun onBindViewHolder(holder: RowHolder, position: Int) {
        val text = if (shown) AppStrings.dailyZeroStockShown else AppStrings.dailyZeroStockHidden
        holder.view.text = text.get(LangPrefs.get(holder.view.context)).replace("{n}", count.toString())
    }

    class RowHolder(val view: TextView) : RecyclerView.ViewHolder(view)
}
