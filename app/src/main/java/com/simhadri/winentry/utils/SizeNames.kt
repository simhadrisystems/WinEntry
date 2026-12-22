package com.simhadri.winentry.utils

import android.content.Context
import android.text.InputFilter
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.simhadri.winentry.R

/**
 * The shop's own names for the four bottle sizes, for display only. Device-local; blank means
 * the code itself. QQ/PP/NN/DD stay the keys in the database, Excel files and cloud sheets,
 * so never write these names to any of those.
 */
data class SizeNames(val qq: String = "", val pp: String = "", val nn: String = "", val dd: String = "") {

    fun of(code: String): String = when (code) {
        "QQ" -> qq.trim().ifEmpty { code }
        "PP" -> pp.trim().ifEmpty { code }
        "NN" -> nn.trim().ifEmpty { code }
        "DD" -> dd.trim().ifEmpty { code }
        else -> code
    }

    val labels: List<String> get() = CODES.map(::of)
    val isCustom: Boolean get() = labels != CODES

    /** Two sizes under one name could not be told apart on a screen or a printout. */
    val hasDuplicates: Boolean get() = labels.map { it.lowercase() }.toSet().size < CODES.size

    /** The four header cells of a report table. */
    fun htmlHeaders(): String = CODES.joinToString("") { "<th>${html(it)}</th>" }

    fun html(code: String): String = of(code)
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** Renames every size label under [root]. */
    fun applyTo(root: View) = labelViews(root).forEach { (code, view) -> setLabel(view, of(code)) }

    companion object {
        val CODES = listOf("QQ", "PP", "NN", "DD")
        const val MAX_LENGTH = 8
        private const val LABEL_WIDTH_DP = 48
        private const val PREFS = "size_names"

        private class Original(val width: Int, val textSize: Float)

        /** The labels under a freshly inflated [root], by code: every text that is exactly a size code. */
        fun labelViews(root: View): Map<String, TextView> {
            val found = LinkedHashMap<String, TextView>()
            fun visit(v: View) {
                if (v is ViewGroup) for (i in 0 until v.childCount) visit(v.getChildAt(i))
                if (v is TextView && v !is EditText && v.text.toString() in CODES) found[v.text.toString()] = v
            }
            visit(root)
            return found
        }

        /** Shows [text] in a size label; safe to call again with another text, as recycled cards do. */
        fun setLabel(view: TextView, text: String) {
            if (view.text.toString() == text) return
            view.text = text
            view.maxLines = 1
            view.ellipsize = TextUtils.TruncateAt.END
            val lp = view.layoutParams ?: return
            val original = view.getTag(R.id.size_label_original) as? Original
                ?: Original(lp.width, view.textSize).also { view.setTag(R.id.size_label_original, it) }
            if (original.width <= 0) return
            // The layouts give a fixed label column sized for two letters
            val metrics = view.resources.displayMetrics
            lp.width = if (text in CODES) original.width
                else maxOf(original.width, (LABEL_WIDTH_DP * metrics.density).toInt())
            view.layoutParams = lp
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, original.textSize)
            val minPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 9f, metrics)
            val room = lp.width - view.paddingLeft - view.paddingRight
            while (view.textSize > minPx && view.paint.measureText(text) > room)
                view.setTextSize(TypedValue.COMPLEX_UNIT_PX, view.textSize - 1f)
        }

        val PRESETS = listOf(
            SizeNames(),
            SizeNames("Qts", "Pints", "Nips", "Dips"),
            SizeNames("750", "375", "180", "90")
        )

        fun load(context: Context): SizeNames {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            fun get(code: String) = p.getString(code, "").orEmpty()
            return SizeNames(get("QQ"), get("PP"), get("NN"), get("DD"))
        }

        fun save(context: Context, names: SizeNames) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("QQ", names.qq.trim()).putString("PP", names.pp.trim())
                .putString("NN", names.nn.trim()).putString("DD", names.dd.trim())
                .apply()
        }

        fun showEditor(context: Context, initial: SizeNames = load(context), onSaved: () -> Unit) {
            val lang = LangPrefs.get(context)
            val dp = context.resources.displayMetrics.density
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((24 * dp).toInt(), (8 * dp).toInt(), (24 * dp).toInt(), 0)
            }
            fun note(value: String) = root.addView(TextView(context).apply { text = value; textSize = 13f })

            note(AppStrings.sizeNamesPresets.get(lang))
            val fields = mutableListOf<EditText>()
            for (preset in PRESETS) {
                root.addView(Button(context, null, android.R.attr.borderlessButtonStyle).apply {
                    text = preset.labels.joinToString("  /  ")
                    isAllCaps = false
                    setOnClickListener {
                        fields.forEachIndexed { i, f -> f.setText(preset.labels[i]) }
                    }
                })
            }
            note(AppStrings.sizeNamesOwn.get(lang))
            CODES.forEach { code ->
                val row = LinearLayout(context).apply { gravity = android.view.Gravity.CENTER_VERTICAL }
                row.addView(TextView(context).apply { text = code; textSize = 15f },
                    LinearLayout.LayoutParams((44 * dp).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT))
                val field = EditText(context).apply {
                    setText(initial.of(code))
                    hint = code
                    contentDescription = "Name for $code"
                    isSingleLine = true
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    filters = arrayOf(InputFilter.LengthFilter(MAX_LENGTH))
                }
                fields += field
                row.addView(field, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                root.addView(row)
            }
            note(AppStrings.sizeNamesNote.get(lang))
            val scroll = android.widget.ScrollView(context).apply { addView(root) }

            AppDialogs.custom(context, AppStrings.settingsSizeNamesTitle.get(lang), scroll, "Save") {
                val v = fields.map { it.text.toString() }
                val names = SizeNames(v[0], v[1], v[2], v[3])
                if (names.hasDuplicates) {
                    showEditor(context, names, onSaved)
                    AppDialogs.info(context, AppStrings.settingsSizeNamesTitle.get(lang),
                        AppStrings.sizeNamesDuplicate.get(lang))
                } else {
                    save(context, names)
                    onSaved()
                }
            }
        }
    }
}
