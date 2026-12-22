package com.simhadri.winentry.ui.products

import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.simhadri.winentry.utils.AppDialogs
import com.simhadri.winentry.utils.AppStrings
import com.simhadri.winentry.utils.LangPrefs

/** Prices and box size for the 1000, 500 and 250 ml bottles of a brand. */
object LitreSizesDialog {

    data class Size(val purchase: Double, val sale: Double, val unitsPerBox: Int)

    // Usual case sizes in the APSBCL price list
    private val SIZES = listOf("1000" to 9, "500" to 24, "250" to 24)

    fun show(context: Context, typed: List<List<String>>? = null, onAdd: (List<Size>) -> Unit) {
        val lang = LangPrefs.get(context)
        val dp = context.resources.displayMetrics.density
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((24 * dp).toInt(), (8 * dp).toInt(), (24 * dp).toInt(), 0)
        }
        fun row(build: LinearLayout.() -> Unit) = root.addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; build()
        })
        fun LinearLayout.cell(view: TextView, weight: Float) =
            addView(view, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight))

        root.addView(TextView(context).apply { text = AppStrings.addLitreNote.get(lang) })
        row {
            cell(TextView(context).apply { text = "ml" }, 0.8f)
            for (h in listOf("Purchase ₹", "Sale ₹", "Per box"))
                cell(TextView(context).apply { text = h; textSize = 12f; gravity = Gravity.CENTER }, 1f)
        }
        val fields = SIZES.mapIndexed { r, (ml, box) ->
            val start = typed?.get(r) ?: listOf("", "", box.toString())
            val cells = start.mapIndexed { c, value ->
                EditText(context).apply {
                    setText(value)
                    gravity = Gravity.CENTER
                    contentDescription = "$ml ml " + listOf("purchase price", "sale price", "bottles per box")[c]
                    inputType = if (c == 2) InputType.TYPE_CLASS_NUMBER
                        else InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                }
            }
            row {
                cell(TextView(context).apply { text = ml; textSize = 16f }, 0.8f)
                cells.forEach { cell(it, 1f) }
            }
            cells
        }
        val scroll = android.widget.ScrollView(context).apply { addView(root) }
        AppDialogs.custom(context, AppStrings.addLitreSizes.get(lang), scroll, "Add") {
            val text = fields.map { cells -> cells.map { it.text.toString() } }
            val sizes = text.mapIndexed { r, c ->
                Size(c[0].toDoubleOrNull() ?: 0.0, c[1].toDoubleOrNull() ?: 0.0,
                    c[2].toIntOrNull()?.takeIf { it > 0 } ?: SIZES[r].second)
            }
            if (sizes.none { it.sale > 0 }) {
                show(context, text, onAdd)
                AppDialogs.info(context, AppStrings.addLitreSizes.get(lang), AppStrings.addLitreNeedsPrice.get(lang))
            } else onAdd(sizes)
        }
    }
}
