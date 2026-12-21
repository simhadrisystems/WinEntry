package com.simhadri.winentry.utils

import android.content.Context
import android.text.InputFilter
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/** The shop's own names for the two misc receipt fields. Device-local; blank means the default name. */
data class MiscReceiptNames(val name1: String, val name2: String) {

    val label1 get() = name1.ifBlank { "Misc Receipts 01" }
    val label2 get() = name2.ifBlank { "Misc Receipts 02" }

    /** Column headings for the monthly table. */
    val short1 get() = name1.ifBlank { "Misc 01" }
    val short2 get() = name2.ifBlank { "Misc 02" }

    companion object {
        const val MAX_LENGTH = 24
        private const val PREFS = "misc_receipt_names"

        fun load(context: Context): MiscReceiptNames {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return MiscReceiptNames(p.getString("name1", "").orEmpty(), p.getString("name2", "").orEmpty())
        }

        fun save(context: Context, names: MiscReceiptNames) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("name1", names.name1.trim())
                .putString("name2", names.name2.trim())
                .apply()
        }

        fun showEditor(context: Context, onSaved: () -> Unit) {
            val current = load(context)
            val dp = context.resources.displayMetrics.density
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((24 * dp).toInt(), (8 * dp).toInt(), (24 * dp).toInt(), 0)
            }
            fun field(caption: String, value: String): EditText {
                root.addView(TextView(context).apply { text = caption })
                return EditText(context).apply {
                    setText(value)
                    hint = caption
                    contentDescription = "Name for $caption"
                    isSingleLine = true
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
                    filters = arrayOf(InputFilter.LengthFilter(MAX_LENGTH))
                }.also { root.addView(it) }
            }
            val e1 = field("Misc Receipts 01", current.name1)
            val e2 = field("Misc Receipts 02", current.name2)
            root.addView(TextView(context).apply {
                text = "The names apply to every date and to the reports. Leave blank for the default name."
                textSize = 12f
            })
            AppDialogs.custom(context, "Rename misc receipts", root, "Save") {
                save(context, MiscReceiptNames(e1.text.toString(), e2.text.toString()))
                onSaved()
            }
        }
    }
}
