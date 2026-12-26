package com.simhadri.winentry.ui.dailystock

import com.simhadri.winentry.utils.SizeNames
import com.simhadri.winentry.utils.ProductSizes
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.simhadri.winentry.R
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.data.entity.DailyEntry
import com.simhadri.winentry.data.entity.Product
import com.simhadri.winentry.data.entity.stockCode
import com.simhadri.winentry.data.repository.DailyStockRepository
import com.simhadri.winentry.databinding.FooterDayReconciliationBinding
import com.simhadri.winentry.utils.MiscReceiptNames
import com.simhadri.winentry.databinding.FragmentDailyStockBinding
import com.simhadri.winentry.sync.SyncCoordinator
import com.simhadri.winentry.sync.SyncHelper
import com.simhadri.winentry.ui.util.ScrollNavigationHelper
import com.simhadri.winentry.ui.products.ProductFormDialog
import com.simhadri.winentry.utils.AppDialogs
import com.simhadri.winentry.utils.AppStrings
import com.simhadri.winentry.utils.LangPrefs
import com.simhadri.winentry.ui.auth.UserRole
import com.simhadri.winentry.utils.DailyStockExcelHelper
import com.simhadri.winentry.utils.DailyStockImportHelper
import com.simhadri.winentry.utils.exportToDownloadsAndShare
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.simhadri.winentry.utils.xlsx.FillPatternType
import com.simhadri.winentry.utils.xlsx.XlsxWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

private const val PRODUCT_FORM_TAG = "ProductFormDialog"
private const val PREF_CB_ENTRY_USED = "cb_entry_used"
private const val CB_HINT_UNTIL_USED = 3
private const val CB_HINT_MS = 6_000L
private const val BASELINE_CLEAR_NOTE = "This is a baseline date: closing entries will be cleared; the opening stock is kept."

class DailyStockFragment : Fragment() {

    private var _binding: FragmentDailyStockBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DailyStockViewModel by viewModels()
    private val dataViewModel: DailyStockDataViewModel by viewModels()
    private lateinit var adapter: DailyEntryAdapter
    private lateinit var reconciliationFooterAdapter: StaticFooterAdapter
    private lateinit var zeroStockAdapter: ZeroStockRowAdapter
    private var currentTotalSale: Double = 0.0
    private var currentPriceTotalSale: Double = 0.0
    // Direct reference to footer views — set in wireFooter, used to push
    // live total immediately without waiting for LiveData re-emission.
    private var footerTextTotal:           android.widget.TextView? = null
    private var footerTextCash:            android.widget.TextView? = null
    private var footerFormatRupee:         ((Double) -> String)?    = null
    private var footerSetTotalSale:        ((Double, Double) -> Unit)? = null
    private var footerTextPurchaseSummary: android.widget.TextView? = null
    private var footerTextSoldUnits:       android.widget.TextView? = null
    private var footerTextClosingUnits:    android.widget.TextView? = null
    private var footerTextClosingValue:    android.widget.TextView? = null
    private lateinit var excelHelper: DailyStockExcelHelper
    private lateinit var importHelper: DailyStockImportHelper

    private val reconciliationViewModel: DayReconciliationViewModel by viewModels() // ← NEW: ViewModel for the reconciliation dialog

    // ── Animation-aware first load ────────────────────────────────
    // DB load starts immediately (parallel with the enter animation).
    // Results are buffered here and applied only after the animation
    // completes — so RecyclerView layout never competes with the transition.
    private var holdForAnimation = false
    private var pendingEntries: List<DailyEntry>? = null
    private lateinit var concatAdapter: ConcatAdapter
    private var footerAdded = false

    private val repository by lazy {
        val db = AppDatabase.getInstance(requireContext())
        DailyStockRepository(
            productDao    = db.productDao(),
            dailyStockDao = db.dailyStockDao()
        )
    }

    // ── Activity result launchers ─────────────────────────────────
    private val importClosingLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK)
            result.data?.data?.let { uri -> importClosingFromExcel(uri) }
    }

    // ── Lifecycle ─────────────────────────────────────────────────
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding    = FragmentDailyStockBinding.inflate(inflater, container, false)
        excelHelper = DailyStockExcelHelper(requireContext())
        importHelper = DailyStockImportHelper(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (activity as? AppCompatActivity)?.supportActionBar?.hide()
        setupToolbarMenu()
        setupRecyclerView()
        adapter.sizes = ProductSizes(SizeNames.load(requireContext()))
        // A search does not survive leaving the screen: the bar comes back closed, so a kept
        // query would hide products with no visible reason
        binding.searchInput.isSaveEnabled = false
        setupEntryModeSelector()
        setupDateButton()
        setupDateNavArrows()     // ← NEW: ‹ › arrows beside date button
        setupSearchBar()
        setupSaveButton()
        setupBackPressGuard()
        setupClosingDialogResult()   // ← NEW: register FragmentResult listener
        observeViewModel()
        setupReconciliationFooter() // ← NEW: setup for the reconciliation footer included at the bottom of the product list
        setupScrollNavigation()
        setupWindowInsets()
        setupImportObserver()   // ← rotation-safe import progress observer
    }

    override fun onDestroyView() {
        (activity as? AppCompatActivity)?.supportActionBar?.show()
        viewModel.setSearchQuery("")
        // The fragment is reused when the user comes back from Product Display Order; its new
        // view needs its own footer and hint
        footerAdded = false
        hintOffered = false
        _binding = null
        super.onDestroyView()
    }

    override fun onStop() {
        if (reconciliationViewModel.saveIfChanged() && !requireActivity().isChangingConfigurations)
            showReconciliationAutoSaved()
        super.onStop()
    }

    private fun showReconciliationAutoSaved() =
        Toast.makeText(requireContext().applicationContext,
            AppStrings.dailyReconAutoSaved.get(LangPrefs.get(requireContext())), Toast.LENGTH_SHORT).show()

    // ── "Tap to edit Closing Balances" hint ───────────────────────

    private var hintOffered = false
    private var confirmingEdit = false

    /** The reminder comes first and the hint after it closes, so neither can suppress the other. */
    private fun offerHints() {
        if (hintOffered) return
        hintOffered = true
        viewLifecycleOwner.lifecycleScope.launch {
            if (viewModel.shouldSuggestHiding()) suggestHidingZeroStock { offerCbEntryHint() }
            else offerCbEntryHint()
        }
    }

    /** Shown for a few seconds in view mode until the shop has used CB Entry a few times. */
    private fun offerCbEntryHint() {
        if (_binding == null || !isAdded) return
        val used = hintPrefs().getInt(PREF_CB_ENTRY_USED, 0)
        if (used >= CB_HINT_UNTIL_USED || UserRole.isViewer(requireContext()) ||
            viewModel.entryMode.value == DailyStockViewModel.EntryMode.BALANCE) return
        val hint = binding.cbEntryHint
        binding.textCbEntryHint.text = AppStrings.dailyCbEntryHint.get(LangPrefs.get(requireContext()))
        hint.alpha = 0f
        hint.visibility = View.VISIBLE
        hint.animate().alpha(1f).setDuration(250).start()
        hint.setOnClickListener { binding.btnModeToggle.performClick() }
        binding.btnModeToggle.backgroundTintList =
            ContextCompat.getColorStateList(requireContext(), R.color.cb_entry_highlight)
        binding.btnModeToggle.setTextColor(ContextCompat.getColor(requireContext(), R.color.cb_entry_hint_text))
        viewLifecycleOwner.lifecycleScope.launch {
            delay(CB_HINT_MS)
            hideCbEntryHint()
        }
    }

    private fun suggestHidingZeroStock(onClosed: () -> Unit) {
        val lang = LangPrefs.get(requireContext())
        AppDialogs.confirm(
            context     = requireContext(),
            title       = AppStrings.dailySuggestHideTitle.get(lang),
            message     = AppStrings.dailySuggestHideMessage.get(lang)
                .replace("{n}", viewModel.zeroStockCount.value.toString()),
            actionLabel = AppStrings.dailySuggestHideYes.get(lang),
            cancelLabel = AppStrings.dailySuggestHideNo.get(lang),
            onDismiss   = onClosed
        ) { viewModel.hideZeroStock = true }
    }

    private fun hideCbEntryHint() {
        val b = _binding ?: return
        if (b.cbEntryHint.visibility != View.VISIBLE) return
        b.cbEntryHint.visibility = View.GONE
        updateModeToggleButton(viewModel.entryMode.value ?: DailyStockViewModel.EntryMode.VIEW)
    }

    private fun hintPrefs() = requireContext().getSharedPreferences("inventory_prefs", Context.MODE_PRIVATE)

    /**
     * Format a sale total as a SpannableString.
     * When committed and current-price totals differ, appends the current-price
     * amount in 65%-size gray text for reference.
     */
    private fun saleTotalSpan(
        committed: Double,
        currentPrice: Double,
        fmt: (Double) -> String
    ): CharSequence {
        val main = fmt(committed)
        if (kotlin.math.abs(committed - currentPrice) < 0.01) return main
        val secondary = "  ${fmt(currentPrice)}"
        val spannable = android.text.SpannableString("$main$secondary")
        val start = main.length
        spannable.setSpan(
            android.text.style.RelativeSizeSpan(0.65f),
            start, spannable.length,
            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor("#9E9E9E")),
            start, spannable.length,
            android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        return spannable
    }

    // ═══════════════════════════════════════════════════════════════
    // TOOLBAR MENU
    // ═══════════════════════════════════════════════════════════════
    private fun setupToolbarMenu() {
        // Back / home navigation arrow on the toolbar
        binding.toolbar.setNavigationIcon(R.drawable.ic_chevron_left)
        binding.toolbar.setNavigationOnClickListener {
            if (viewModel.hasUnsavedChanges.value == true) {
                showUnsavedChangesDialog(
                    onSave    = { viewModel.saveAllEntries(); findNavController().navigateUp() },
                    onDiscard = { findNavController().navigateUp() }
                )
            } else {
                findNavController().navigateUp()
            }
        }

        // Overflow ⋮ button — shows popup menu with all actions
        binding.menuButton.setOnClickListener { anchor ->
            val popup = androidx.appcompat.widget.PopupMenu(requireContext(), anchor)
            popup.menuInflater.inflate(R.menu.menu_daily_stock, popup.menu)
            popup.menu.findItem(R.id.action_hide_zero_stock).isChecked = viewModel.hideZeroStock
            val RESTORE_FROM_CLOUD_ID  = 0x7fff0002
            popup.menu.add(0, RESTORE_FROM_CLOUD_ID, 0, "☁️ Restore Daily Stock from Cloud")
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    // Neither touches the entries, so unsaved edits stay and need no prompt
                    R.id.action_product_order -> {
                        findNavController().navigate(R.id.action_dailyStock_to_productOrder)
                        true
                    }
                    R.id.action_hide_zero_stock -> {
                        viewModel.hideZeroStock = !viewModel.hideZeroStock
                        true
                    }
                    RESTORE_FROM_CLOUD_ID -> {
                        SyncHelper.downloadDailyStockFromCloud(
                            context    = requireContext(),
                            scope      = lifecycleScope,
                            anchorView = binding.root
                        ) {
                            // Refresh Daily Stock screen after restore
                            viewModel.loadEntriesForDate()
                        }
                        true
                    }
                    else -> {
                        if (viewModel.hasUnsavedChanges.value == true) {
                            showUnsavedChangesDialog(
                                onSave    = { viewModel.saveAllEntries() },
                                onDiscard = { performMenuAction(item.itemId) }
                            )
                            return@setOnMenuItemClickListener true
                        }
                        performMenuAction(item.itemId)
                        true
                    }
                }
            }
            popup.show()
        }
    }

    private fun performMenuAction(itemId: Int): Boolean {
        return when (itemId) {
            R.id.action_export_daily_stock        -> { exportDailyStock();         true }
            R.id.action_export_current_date       -> { exportCurrentDate();        true }
            R.id.action_export_date_range         -> {
                requireInvitation { exportDateRange() }
                true
            }
            R.id.action_download_closing_template -> { downloadClosingTemplate();  true }
            R.id.action_import_closing            -> { importClosing();            true }
            R.id.action_clear_product_data        -> { clearProductForCurrentDate(); true }
            R.id.action_clear_date_data           -> { clearCurrentDateData();      true }
            R.id.action_recalculate_next_day      -> { viewModel.recalculateNextDayOpeningBalance(); true }
            R.id.action_clear_all_daily_stock     -> { clearAllDailyStock();        true }
            else -> false
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // BACK PRESS GUARD
    // ═══════════════════════════════════════════════════════════════
    private fun setupBackPressGuard() {
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            if (viewModel.hasUnsavedChanges.value == true) {
                showUnsavedChangesDialog(
                    onSave    = { viewModel.saveAllEntries() },
                    onDiscard = {
                        isEnabled = false
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    }
                )
            } else {
                isEnabled = false
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun showUnsavedChangesDialog(onSave: () -> Unit, onDiscard: () -> Unit) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Unsaved Changes")
            .setMessage("You have unsaved data entry changes.\nWhat would you like to do?")
            .setPositiveButton("Save Now")    { _, _ -> onSave() }
            .setNegativeButton("Discard")     { _, _ -> onDiscard() }
            .setNeutralButton("Keep Editing", null)
            .setCancelable(true)
            .show()
    }

    // ═══════════════════════════════════════════════════════════════
    // RECYCLERVIEW + ADAPTER
    // ═══════════════════════════════════════════════════════════════
    private fun setupRecyclerView() {
        adapter = DailyEntryAdapter(
            onPurchaseChanged = { productId, size, value ->
                viewModel.updatePurchase(productId, size, value)
            },
            onClosingChanged = { productId, size, value ->
                viewModel.updateClosing(productId, size, value)
            },
            getEntryMode = {
                viewModel.entryMode.value ?: DailyStockViewModel.EntryMode.BALANCE
            },
            onNextFromLastField = { currentPosition ->
                val recycler = binding.productRecyclerView
                val mode     = viewModel.entryMode.value ?: DailyStockViewModel.EntryMode.VIEW
                if (mode == DailyStockViewModel.EntryMode.VIEW) return@DailyEntryAdapter

                // Find the next card (from currentPosition+1 onwards) that has at least
                // one enabled field. Skip cards with no editable stock entirely.
                val list = adapter.currentList
                var targetPosition = -1
                for (pos in (currentPosition + 1)..list.lastIndex) {
                    val entry = list[pos]
                    val hasEditableField = when (mode) {
                        DailyStockViewModel.EntryMode.BALANCE ->
                            (entry.opening.qq + entry.purchase.qq) > 0 ||
                            (entry.opening.pp + entry.purchase.pp) > 0 ||
                            (entry.opening.nn + entry.purchase.nn) > 0 ||
                            (entry.opening.dd + entry.purchase.dd) > 0
                        else -> false
                    }
                    if (hasEditableField) { targetPosition = pos; break }
                }
                if (targetPosition < 0) return@DailyEntryAdapter  // no more editable cards

                val rvPosition = targetPosition

                val fieldIds = when (mode) {
                    DailyStockViewModel.EntryMode.BALANCE ->
                        listOf(R.id.editClosingQQ, R.id.editClosingPP,
                               R.id.editClosingNN, R.id.editClosingDD)
                    else -> emptyList()
                }

                val imm = requireContext()
                    .getSystemService(android.view.inputmethod.InputMethodManager::class.java)

                fun focusFirstField() {
                    val holder = recycler.findViewHolderForAdapterPosition(rvPosition)
                    val item   = holder?.itemView ?: return
                    val target = fieldIds.mapNotNull { item.findViewById<EditText>(it) }
                                         .firstOrNull { it.isEnabled && it.isFocusable }
                                         ?: return
                    target.requestFocus()
                    target.selectAll()
                    // Explicitly keep the keyboard open — clearFocus() or a long scroll
                    // would otherwise dismiss it before the new field claims focus.
                    imm.showSoftInput(target, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
                }

                val lm = recycler.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager
                val firstVisible = lm?.findFirstCompletelyVisibleItemPosition() ?: 0
                val lastVisible  = lm?.findLastCompletelyVisibleItemPosition() ?: 0

                if (rvPosition in firstVisible..lastVisible) {
                    // Card already fully visible — focus immediately
                    recycler.post { focusFirstField() }
                } else {
                    // Card off-screen — scroll then focus once idle
                    recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                        override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                            if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                                rv.removeOnScrollListener(this)
                                rv.post { focusFirstField() }
                            }
                        }
                    })
                    recycler.smoothScrollToPosition(rvPosition)
                }
            },
            onDataChanged     = { productId -> viewModel.markProductDirty(productId) },
            onEditClosing     = { entry -> launchClosingDialog(entry) },
            onSaveProduct     = { productId -> viewModel.saveProductEntry(productId) },
            onDiscardProduct  = { productId -> confirmDiscardProduct(productId) },
            isProductDirty    = { productId -> viewModel.isProductDirty(productId) },
            getLiveEntry      = { productId -> viewModel.entriesCache[productId] },
            onEditProduct     = { productId -> editProduct(productId) }
        )
        // Wait for the entries before restoring the scroll position on the way back
        adapter.stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
        zeroStockAdapter = ZeroStockRowAdapter { viewModel.hideZeroStock = !viewModel.hideZeroStock }

        reconciliationFooterAdapter = StaticFooterAdapter(layoutInflater)

        concatAdapter = ConcatAdapter(
            this@DailyStockFragment.adapter
            // reconciliationFooterAdapter added in applyEntries on first non-empty result
        )
        binding.productRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = concatAdapter
            // Disable the change animation — it causes card shadow/border to flash
            // when values are updated via DiffUtil payloads. Add/remove animations
            // (for search filter) still work because we only suppress changeDuration.
            (itemAnimator as? androidx.recyclerview.widget.SimpleItemAnimator)
                ?.supportsChangeAnimations = false
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // CLOSING ENTRY DIALOG  ← NEW SECTION
    // ═══════════════════════════════════════════════════════════════

    /** Opens the product form over the entry screen; unsaved closings stay as typed. */
    private fun editProduct(productId: Long) {
        if (confirmingEdit || UserRole.isViewer(requireContext()) || childFragmentManager.isStateSaved ||
            childFragmentManager.findFragmentByTag(PRODUCT_FORM_TAG) != null) return
        val product = viewModel.allProducts.value?.find { it.id == productId } ?: return
        val lang = LangPrefs.get(requireContext())
        confirmingEdit = true
        AppDialogs.confirm(
            context     = requireContext(),
            title       = AppStrings.dailyEditProductTitle.get(lang),
            message     = AppStrings.dailyEditProductMessage.get(lang).replace("{name}", product.displayName),
            actionLabel = AppStrings.dailyEditProductYes.get(lang),
            cancelLabel = AppStrings.dailyEditProductNo.get(lang),
            onDismiss   = { confirmingEdit = false }
        ) {
            if (isAdded && !childFragmentManager.isStateSaved)
                ProductFormDialog.newInstance(product).show(childFragmentManager, PRODUCT_FORM_TAG)
        }
    }

    /** Launch the boxes+loose dialog for a single product card. */
    private fun launchClosingDialog(entry: DailyEntry) {
        val liveEntry = viewModel.entriesCache[entry.product.id] ?: entry
        val date = viewModel.selectedDate.value ?: return
        ClosingEntryDialog.newInstance(liveEntry, date, adapter.sizes)
            .show(childFragmentManager, ClosingEntryDialog.TAG)
    }

    /**
     * Listen for the result fired by ClosingEntryDialog on Save.
     * Updates all four CB sizes in the ViewModel and saves immediately —
     * no separate global Save tap needed.
     */
    private fun setupClosingDialogResult() {
        childFragmentManager.setFragmentResultListener(
            ClosingEntryDialog.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val productId = bundle.getLong(ClosingEntryDialog.KEY_PRODUCT_ID)
            viewModel.updateClosing(productId, "QQ", bundle.getInt(ClosingEntryDialog.KEY_QQ))
            viewModel.updateClosing(productId, "PP", bundle.getInt(ClosingEntryDialog.KEY_PP))
            viewModel.updateClosing(productId, "NN", bundle.getInt(ClosingEntryDialog.KEY_NN))
            viewModel.updateClosing(productId, "DD", bundle.getInt(ClosingEntryDialog.KEY_DD))
            // Save only this one product — not all 380 records
            viewModel.saveProductEntry(productId)
        }

        childFragmentManager.setFragmentResultListener(
            ClosingEntryDialog.REQUEST_KEY_CLEAR,
            viewLifecycleOwner
        ) { _, bundle ->
            val date        = bundle.getString(ClosingEntryDialog.KEY_DATE) ?: return@setFragmentResultListener
            val productId   = bundle.getLong(ClosingEntryDialog.KEY_PRODUCT_ID)
            val products = viewModel.allProducts.value ?: emptyList()
            val productCode = products.find { it.id == productId }?.stockCode
                ?: return@setFragmentResultListener
            lifecycleScope.launch {
                val result = dataViewModel.clearProductDataWithCascadeAwait(date, productCode, products)
                viewModel.discardProductEdits(productId)
                viewModel.loadDateStatus()
                Toast.makeText(requireContext(), "Entry cleared", Toast.LENGTH_SHORT).show()
                reportNegativeSales(result)
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // ENTRY MODE SELECTOR
    // ═══════════════════════════════════════════════════════════════
    private fun setupEntryModeSelector() {
        // Mode toggle button cycles: View → CB Entry → View
        updateModeToggleButton(viewModel.entryMode.value ?: DailyStockViewModel.EntryMode.VIEW)
        binding.btnModeToggle.setOnClickListener {
            val current = viewModel.entryMode.value ?: DailyStockViewModel.EntryMode.VIEW
            val next = if (current == DailyStockViewModel.EntryMode.VIEW)
                DailyStockViewModel.EntryMode.BALANCE
            else
                DailyStockViewModel.EntryMode.VIEW

            if (next == DailyStockViewModel.EntryMode.VIEW &&
                viewModel.hasUnsavedChanges.value == true) {
                showUnsavedChangesDialog(
                    onSave    = { viewModel.saveAllEntries(); performModeSwitch(next) },
                    onDiscard = { viewModel.discardAllEdits(); performModeSwitch(next) }
                )
            } else {
                performModeSwitch(next)
            }
        }
    }

    private fun performModeSwitch(mode: DailyStockViewModel.EntryMode) {
        if (mode == DailyStockViewModel.EntryMode.BALANCE) {
            hideCbEntryHint()
            val used = hintPrefs().getInt(PREF_CB_ENTRY_USED, 0)
            if (used < CB_HINT_UNTIL_USED) hintPrefs().edit().putInt(PREF_CB_ENTRY_USED, used + 1).apply()
        }
        viewModel.setEntryMode(mode)
        updateModeToggleButton(mode)
        adapter.notifyDataSetChanged()
    }

    private fun updateModeToggleButton(mode: DailyStockViewModel.EntryMode) {
        // Label shows the ACTION (what tapping will do), not the current state.
        // Green background signals that CB Entry mode is currently active.
        binding.btnModeToggle.apply {
            setTextColor(android.graphics.Color.WHITE)
            when (mode) {
                DailyStockViewModel.EntryMode.BALANCE -> {
                    // Currently in CB Entry mode — tap to go back to view
                    text = "View\nOnly"
                    backgroundTintList = android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#FF388E3C"))
                }
                else -> {
                    // Currently in View mode — tap to enter CB Entry
                    text = "CB\nEntry"
                    backgroundTintList = android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#44FFFFFF"))
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // DATE BUTTON
    // ═══════════════════════════════════════════════════════════════
    private fun setupDateButton() {
        binding.dateButton.setOnClickListener {
            if (viewModel.hasUnsavedChanges.value == true) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Unsaved Changes")
                    .setMessage("Changing the date will discard unsaved changes.\nSave first?")
                    .setPositiveButton("Save First")        { _, _ -> viewModel.saveAllEntries() }
                    .setNegativeButton("Discard & Change")  { _, _ -> openDatePicker() }
                    .setNeutralButton("Cancel", null)
                    .show()
            } else {
                openDatePicker()
            }
        }
    }

    private fun setupDateNavArrows() {
        binding.btnPrevDate.setOnClickListener {
            if (viewModel.hasUnsavedChanges.value == true) {
                showUnsavedChangesDialog(
                    onSave    = { viewModel.saveAllEntries() },
                    onDiscard = { viewModel.goToPreviousDate() }
                )
            } else {
                viewModel.goToPreviousDate()
            }
        }
        binding.btnNextDate.setOnClickListener {
            if (viewModel.hasUnsavedChanges.value == true) {
                showUnsavedChangesDialog(
                    onSave    = { viewModel.saveAllEntries() },
                    onDiscard = { viewModel.goToNextDate() }
                )
            } else {
                viewModel.goToNextDate()
            }
        }

        // Grey out Next button when at or beyond the max allowed date
        viewModel.selectedDate.observe(viewLifecycleOwner) { date ->
            val sdf    = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val maxCal = Calendar.getInstance().also {
                it.add(Calendar.DAY_OF_MONTH, DailyStockViewModel.MAX_FUTURE_DAYS)
            }
            val maxDate = sdf.format(maxCal.time)
            val atMax   = date >= maxDate
            binding.btnNextDate.isEnabled = !atMax
            binding.btnNextDate.alpha     = if (atMax) 0.35f else 1.0f
        }
    }

    private fun openDatePicker() {
        val calendar    = Calendar.getInstance()
        val currentDate = viewModel.selectedDate.value ?: ""
        if (currentDate.isNotEmpty()) {
            try {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(currentDate)
                if (date != null) calendar.time = date
            } catch (e: Exception) { e.printStackTrace() }
        }

        val dlg = DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                viewModel.setDate(String.format("%04d-%02d-%02d", year, month + 1, day))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        // Cap the maximum selectable date to today + MAX_FUTURE_DAYS
        val maxCal = Calendar.getInstance().also {
            it.add(Calendar.DAY_OF_MONTH, DailyStockViewModel.MAX_FUTURE_DAYS)
        }
        dlg.datePicker.maxDate = maxCal.timeInMillis
        dlg.setButton(DatePickerDialog.BUTTON_NEUTRAL, "Today") { _, which ->
            if (which == DatePickerDialog.BUTTON_NEUTRAL)
                viewModel.setDate(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
        }
        dlg.show()
    }

    // ═══════════════════════════════════════════════════════════════
    // SEARCH BAR
    // ═══════════════════════════════════════════════════════════════
    private fun setupSearchBar() {
        binding.searchIcon.setOnClickListener {
            if (binding.searchContainer.visibility == View.GONE) {
                expandSearch()
            } else {
                collapseSearch()
            }
        }

        binding.searchClear.setOnClickListener {
            binding.searchInput.setText("")
            binding.searchClear.visibility = View.GONE
        }

        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString() ?: ""
                binding.searchClear.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                viewModel.setSearchQuery(q)
            }
        })

        binding.searchInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) binding.searchInput.post { binding.searchInput.selectAll() }
        }
        binding.searchInput.setOnClickListener { binding.searchInput.selectAll() }

        // Collapse search when user presses back
        binding.searchInput.setOnEditorActionListener { _, _, _ ->
            collapseSearch(); true
        }
    }

    private fun expandSearch() {
        // Slide the search container over the date + arrows using weight animation.
        // 1. Make the container visible and weight=1 so it fills the date area.
        // 2. Hide date button and prev/next arrows so search gets full space.
        binding.searchContainer.visibility = View.VISIBLE

        // Give searchContainer weight=1 so it expands into the space freed by hiding dateButton
        val containerParams = binding.searchContainer.layoutParams as android.widget.LinearLayout.LayoutParams
        containerParams.weight = 1f
        containerParams.width  = 0
        binding.searchContainer.layoutParams = containerParams

        // Also zero out the spacer weight so it doesn't steal space
        val spacerParams = binding.searchSpacer.layoutParams as android.widget.LinearLayout.LayoutParams
        spacerParams.weight = 0f
        spacerParams.width  = 0
        binding.searchSpacer.layoutParams = spacerParams

        // Hide date navigation to give search the full toolbar width
        binding.dateButton.visibility  = View.GONE
        binding.btnPrevDate.visibility = View.GONE
        binding.btnNextDate.visibility = View.GONE

        // Slide in from right: start off-screen right, animate to position
        binding.searchContainer.translationX = binding.searchContainer.width.toFloat().coerceAtLeast(300f)
        binding.searchContainer.animate()
            .translationX(0f)
            .setDuration(200)
            .start()

        binding.searchInput.requestFocus()
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(binding.searchInput, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun collapseSearch() {
        // Slide out to the right then hide
        binding.searchContainer.animate()
            .translationX(binding.searchContainer.width.toFloat().coerceAtLeast(300f))
            .setDuration(180)
            .withEndAction {
                binding.searchContainer.visibility = View.GONE
                binding.searchContainer.translationX = 0f

                // Restore weight=0 so it takes no space
                val containerParams = binding.searchContainer.layoutParams
                    as android.widget.LinearLayout.LayoutParams
                containerParams.weight = 0f
                binding.searchContainer.layoutParams = containerParams

                // Restore date + arrows
                binding.dateButton.visibility  = View.VISIBLE
                binding.btnPrevDate.visibility = View.VISIBLE
                binding.btnNextDate.visibility = View.VISIBLE
            }
            .start()

        binding.searchInput.setText("")
        viewModel.setSearchQuery("")
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchInput.windowToken, 0)
    }

    // ═══════════════════════════════════════════════════════════════
    // PER-PRODUCT DISCARD
    // ═══════════════════════════════════════════════════════════════
    private fun confirmDiscardProduct(productId: Long) {
        // Look up display name from the adapter's current list — always up to date
        val name = adapter.currentList
            .find { it.product.id == productId }?.product?.displayName ?: "this product"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Discard Changes")
            .setMessage("Discard unsaved CB edits for $name?")
            .setPositiveButton("Discard") { _, _ -> viewModel.discardProductEdits(productId) }
            .setNegativeButton("Keep", null)
            .show()
    }

    // ═══════════════════════════════════════════════════════════════
    // SAVE BUTTON
    // ═══════════════════════════════════════════════════════════════
    private fun setupSaveButton() {
        binding.saveButton.setOnClickListener {
            binding.productRecyclerView.clearFocus()
            binding.saveButton.postDelayed({ viewModel.saveAllEntries() }, 100)
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // VIEWMODEL OBSERVERS
    // ═══════════════════════════════════════════════════════════════
    private fun observeViewModel() {
        viewModel.allProducts.observe(viewLifecycleOwner) { products ->
            if (products.isNotEmpty()) {
                viewLifecycleOwner.lifecycleScope.launch { adapter.sizes = ProductSizes.load(requireContext()) }
                if (viewModel.isCacheEmpty()) {
                    // First navigation to this screen:
                    // Start DB load immediately (runs in parallel with the 300ms animation),
                    // but hold LiveData results until the animation is done so the RecyclerView
                    // never lays out during the slide transition.
                    holdForAnimation = true
                    viewModel.initializeEntries(products)
                    viewLifecycleOwner.lifecycleScope.launch {
                        delay(320)
                        holdForAnimation = false
                        pendingEntries?.let { applyEntries(it); pendingEntries = null }
                    }
                } else {
                    // Rotation or product list change — cache exists, deliver immediately
                    viewModel.initializeEntries(products)
                }
            }
        }

        viewModel.zeroStockCount.observe(viewLifecycleOwner) { count ->
            zeroStockAdapter.update(count, shown = !viewModel.hideZeroStock)
        }

        viewModel.dailyEntries.observe(viewLifecycleOwner) { entries ->
            if (holdForAnimation) {
                pendingEntries = entries   // DB finished early — hold until animation done
            } else {
                applyEntries(entries)
            }
        }

        // When a product becomes dirty (or clean after save), update only that card's
        // name row to show/hide the amber highlight.
        // IMPORTANT: never call notifyDataSetChanged() here — that would rebind every
        // card and destroy any EditText the user is currently typing in.
        var previousDirtyIds = emptySet<Long>()
        viewModel.dirtyProductIds.observe(viewLifecycleOwner) { newDirtyIds ->
            val changed = (newDirtyIds - previousDirtyIds) + (previousDirtyIds - newDirtyIds)
            previousDirtyIds = newDirtyIds
            changed.forEach { productId ->
                binding.productRecyclerView.post {
                    val pos = adapter.currentList.indexOfFirst { it.product.id == productId }
                    if (pos >= 0) adapter.notifyItemChanged(pos, DailyEntryAdapter.PAYLOAD_DIRTY_CHANGED)
                }
            }
        }

        // Force full rebind of a card after discard, so EditText fields revert to DB values.
        // We need notifyItemChanged WITHOUT payload — payload path skips EditText.setText().
        viewModel.discardedProductId.observe(viewLifecycleOwner) { productId ->
            if (productId == null) return@observe
            val pos = adapter.currentList.indexOfFirst { it.product.id == productId }
            if (pos >= 0) adapter.notifyItemChanged(pos)   // no payload = full bind()
        }

        // Red banner removed — Global Save button colour conveys unsaved state instead.
        // Keep banner always gone.
        binding.unsavedBanner.visibility = android.view.View.GONE

        // Global Save button: green + enabled when dirty, grey + disabled when clean
        viewModel.hasUnsavedChanges.observe(viewLifecycleOwner) { hasChanges ->
            binding.saveButton.isEnabled = hasChanges
            binding.saveButton.backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    if (hasChanges)
                        android.graphics.Color.parseColor("#FF388E3C")   // green — unsaved
                    else
                        android.graphics.Color.parseColor("#FF9E9E9E")   // grey  — all saved
                )
        }

        viewModel.selectedDate.observe(viewLifecycleOwner) { date ->
            binding.dateButton.text = formatDateForDisplay(date)
            viewModel.loadDateStatus()
        }

        viewModel.dateStatus.observe(viewLifecycleOwner) { status ->
            updateDateButtonStatus(status)
        }

        viewModel.saveStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                null -> {
                    // Button enabled state is owned by hasUnsavedChanges observer
                    binding.saveButton.text = "SAVE"
                }
                is DailyStockViewModel.SaveStatus.Saving -> {
                    binding.saveButton.isEnabled = false   // temporarily disable during save
                    binding.saveButton.text = "Saving..."
                }
                is DailyStockViewModel.SaveStatus.Success -> {
                    // button state is driven by hasUnsavedChanges observer — don't override here
                    binding.saveButton.text = "SAVE"
                    Toast.makeText(requireContext(), "✓ Saved ${status.count} records", Toast.LENGTH_SHORT).show()
                    viewModel.clearSaveStatus()
                }
                is DailyStockViewModel.SaveStatus.Error -> {
                    binding.saveButton.text = "SAVE"
                    Toast.makeText(requireContext(), "Error: ${status.message}", Toast.LENGTH_LONG).show()
                    viewModel.clearSaveStatus()
                }
                is DailyStockViewModel.SaveStatus.Info -> {
                    Toast.makeText(requireContext(), status.message, Toast.LENGTH_SHORT).show()
                    viewModel.clearSaveStatus()
                }


                is DailyStockViewModel.SaveStatus.CascadeComplete -> {
                    val msg = "${status.updatedCount} subsequent records recalculated"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    viewModel.clearSaveStatus()
                }
                is DailyStockViewModel.SaveStatus.BlockedByIntegrity -> {
                    // Parse violation format: "yyyy-MM-dd|dd/MM/yy|QQ(-5), PP(-2)"
                    val parts     = status.violations.firstOrNull()?.split("|")
                    val nextDate  = parts?.getOrNull(0) ?: ""
                    val nextDisp  = parts?.getOrNull(1) ?: nextDate
                    val sizes     = parts?.getOrNull(2) ?: ""
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("⛔ Save Blocked")
                        .setMessage(
                            "This change worsens the sale on $nextDisp ($sizes).\n\n" +
                            "Increase $nextDisp's closing balance first to reduce the negative, then return here."
                        )
                        .setPositiveButton("Go to $nextDisp") { _, _ ->
                            if (nextDate.isNotEmpty()) viewModel.setDate(nextDate)
                            viewModel.clearSaveStatus()
                        }
                        .setNeutralButton("Cancel Edit") { _, _ ->
                            viewModel.discardAllEdits()
                            viewModel.clearSaveStatus()
                        }
                        .setCancelable(false)
                        .show()
                }
                is DailyStockViewModel.SaveStatus.CascadeWithWarnings -> {
                    val dateList = status.problemDates.joinToString("\n  • ") {
                        try {
                            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            val disp = java.text.SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault())
                            disp.format(sdf.parse(it)!!)
                        } catch (_: Exception) { it }
                    }
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("⚠ Closing Exceeds Stock on ${status.problemDates.size} Day(s)")
                        .setMessage(
                            "${status.updatedCount} record(s) recalculated.\n\n" +
                            "The following day(s) now have a closing balance that exceeds " +
                            "the available stock (opening + purchases). Sale shows as negative " +
                            "which is not valid — please open each day and correct the " +
                            "closing balance:\n\n  • $dateList"
                        )
                        .setPositiveButton("Go to First Problem Day") { _, _ ->
                            // Navigate to the first problem date so user sees the issue directly
                            status.problemDates.firstOrNull()?.let { date ->
                                viewModel.setDate(date)
                            }
                            viewModel.clearSaveStatus()
                        }
                        .setNeutralButton("Fix Later") { _, _ ->
                            viewModel.clearSaveStatus()
                        }
                        .show()
                }
            }
        }

        // Cascade confirmation dialog — registered once, outside saveStatus observer
        viewModel.cascadeRequest.observe(viewLifecycleOwner) { request ->
            if (request == null) return@observe
            val preview = request.preview
            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Next day has committed data")
                .setMessage(
                    preview.dialogMessage + "\n\n" +
                    "Or choose \"Clear Next Day\" to delete the next day's committed entry " +
                    "so you can re-enter it fresh."
                )
                .setPositiveButton("Update OB") { _, _ ->
                    viewModel.confirmCascade(DailyStockViewModel.CascadeChoice.UPDATE)
                }
                .setNeutralButton("Clear Next Day") { _, _ ->
                    viewModel.confirmCascade(DailyStockViewModel.CascadeChoice.CLEAR_NEXT)
                }
                .setNegativeButton("Skip") { _, _ ->
                    viewModel.confirmCascade(DailyStockViewModel.CascadeChoice.SKIP)
                }
                .setCancelable(false)
                .show()
        }
    }

    /** Apply a batch of daily entries to the UI — called from the dailyEntries observer
     *  directly (date changes, saves) or after the animation guard releases on first load. */
    private fun applyEntries(entries: List<DailyEntry>) {
        // Add footer once, here — never in a raw dailyEntries observer — so it
        // only appears after the animation guard releases, together with the list.
        if (!footerAdded && entries.isNotEmpty()) {
            concatAdapter.addAdapter(zeroStockAdapter)
            concatAdapter.addAdapter(reconciliationFooterAdapter)
            footerAdded = true
        }
        if (entries.isNotEmpty()) offerHints()
        adapter.submitList(entries)
        // Day totals (saved to reconciliation) cover every product, not only those the search shows
        val totals = viewModel.allEntriesForTotals()

        val committedTotal = totals.sumOf { entry -> entry.saleAmount }
        val currentPriceTotal = totals.sumOf { entry ->
            entry.sale.qq * entry.product.qqSalePrice +
            entry.sale.pp * entry.product.ppSalePrice +
            entry.sale.nn * entry.product.nnSalePrice +
            entry.sale.dd * entry.product.ddSalePrice
        }
        currentTotalSale = committedTotal
        currentPriceTotalSale = currentPriceTotal
        val indFmt = java.text.NumberFormat.getInstance(java.util.Locale("en", "IN")).apply {
            minimumFractionDigits = 2; maximumFractionDigits = 2
        }
        binding.textTotalSaleStrip.text = saleTotalSpan(committedTotal, currentPriceTotal) { "₹${indFmt.format(it)}" }
        reconciliationViewModel.setTotalDaySales(committedTotal)
        footerSetTotalSale?.invoke(committedTotal, currentPriceTotal)

        val pUnits = totals.sumOf { e ->
            e.purchase.qq + e.purchase.pp + e.purchase.nn + e.purchase.dd }
        val pValue = totals.sumOf { e ->
            e.purchase.qq * e.product.qqPurchasePrice +
            e.purchase.pp * e.product.ppPurchasePrice +
            e.purchase.nn * e.product.nnPurchasePrice +
            e.purchase.dd * e.product.ddPurchasePrice }
        footerTextPurchaseSummary?.let { tv ->
            if (pUnits > 0) {
                val valStr = footerFormatRupee?.invoke(pValue) ?: "₹${pValue.toLong()}"
                tv.text = "Purchase: $pUnits units  $valStr"
                tv.visibility = android.view.View.VISIBLE
            } else {
                tv.visibility = android.view.View.GONE
            }
        }

        val sUnits = totals.sumOf { e ->
            e.sale.qq + e.sale.pp + e.sale.nn + e.sale.dd }
        footerTextSoldUnits?.text =
            if (sUnits > 0) "$sUnits units sold today" else "System calculated"

        val cUnits = totals.sumOf { e ->
            e.closing.qq + e.closing.pp + e.closing.nn + e.closing.dd }
        val cValue = totals.sumOf { e ->
            e.closing.qq * e.product.qqSalePrice +
            e.closing.pp * e.product.ppSalePrice +
            e.closing.nn * e.product.nnSalePrice +
            e.closing.dd * e.product.ddSalePrice }
        footerTextClosingUnits?.text = "$cUnits units in stock"
        footerTextClosingValue?.text = footerFormatRupee?.invoke(cValue) ?: "₹${cValue.toLong()}"
    }

    /**
     * Wire the reconciliation footer card directly — no adapter, no RecyclerView lifecycle.
     * The footer is an <include>d plain View. LiveData observers update its child views
     * directly. TextWatchers are set once here and never re-attached. This eliminates
     * the notifyItemChanged → re-measure → shake cycle that plagued the adapter approach.
     */
    private fun setupReconciliationFooter() {
        reconciliationFooterAdapter.onViewReady = { b ->
            wireFooter(b)
        }
    }

    private fun wireFooter(footer: FooterDayReconciliationBinding) {
        val textDate            = footer.textReconciliationDate
        val textTotal           = footer.textTotalDaySales
        val textCash            = footer.textCashForDeposit
        val textPurchaseSummary = footer.textPurchaseSummary
        val textSoldUnits       = footer.textSoldUnitsSummary
        val textClosingUnits    = footer.textClosingStockUnits
        val textClosingValue    = footer.textClosingStockValue
        // Store refs so dailyEntries observer can push values directly
        footerTextTotal           = textTotal
        footerTextCash            = textCash
        footerTextPurchaseSummary = textPurchaseSummary
        footerTextSoldUnits       = textSoldUnits
        footerTextClosingUnits    = textClosingUnits
        footerTextClosingValue    = textClosingValue
        val textReceipts   = footer.textTotalReceipts
        val editMisc1      = footer.editMiscReceipts1
        val editMisc2      = footer.editMiscReceipts2
        fun showMiscNames() {
            val names = MiscReceiptNames.load(requireContext())
            footer.textMiscLabel1.text = "B   ${names.label1}"
            footer.textMiscLabel2.text = "C   ${names.label2}"
        }
        showMiscNames()
        listOf(footer.layoutMiscLabel1, footer.layoutMiscLabel2).forEach { label ->
            label.setOnClickListener { MiscReceiptNames.showEditor(requireContext()) { showMiscNames() } }
        }
        val editUpi        = footer.editUpiReceipts
        val editExpenses   = footer.editDayExpenses
        val editDeposits   = footer.editDeposits
        val editNotes      = footer.editNotes
        val btnSave        = footer.buttonSaveReconciliation
        val textLastSaved  = footer.textLastSaved

        var defaultCashColor = textCash.currentTextColor

        // ── Format helpers ────────────────────────────────────────────────────
        fun formatRupee(amount: Double): String {
            val abs    = Math.abs(amount).toLong()
            val prefix = if (amount < 0) "-₹ " else "₹ "
            if (abs == 0L) return "₹ 0"
            val s      = abs.toString()
            if (s.length <= 3) return prefix + s
            val last3  = s.takeLast(3)
            var rest   = s.dropLast(3)
            val groups = mutableListOf<String>()
            while (rest.length > 2) { groups.add(0, rest.takeLast(2)); rest = rest.dropLast(2) }
            groups.add(0, rest)
            return prefix + groups.joinToString(",") + ",$last3"
        }
        // Store formatter references so dailyEntries observer can use them
        footerFormatRupee  = ::formatRupee
        footerSetTotalSale = { committed, current ->
            textTotal.text = saleTotalSpan(committed, current, ::formatRupee)
        }

        // Push current values immediately — LiveData may already have emitted
        footerSetTotalSale?.invoke(currentTotalSale, currentPriceTotalSale)
        viewModel.dailyEntries.value?.let { _ ->
            val entries = viewModel.allEntriesForTotals()
            val pu = entries.sumOf { it.purchase.qq + it.purchase.pp + it.purchase.nn + it.purchase.dd }
            val pv = entries.sumOf { it.purchase.qq * it.product.qqPurchasePrice +
                it.purchase.pp * it.product.ppPurchasePrice +
                it.purchase.nn * it.product.nnPurchasePrice +
                it.purchase.dd * it.product.ddPurchasePrice }
            if (pu > 0) {
                textPurchaseSummary.text = "Purchase: $pu units  ${formatRupee(pv)}"
                textPurchaseSummary.visibility = android.view.View.VISIBLE
            }
            val su = entries.sumOf { it.sale.qq + it.sale.pp + it.sale.nn + it.sale.dd }
            textSoldUnits.text = if (su > 0) "$su units sold today" else "System calculated"

            val cu = entries.sumOf { it.closing.qq + it.closing.pp + it.closing.nn + it.closing.dd }
            val cv = entries.sumOf {
                it.closing.qq * it.product.qqSalePrice +
                it.closing.pp * it.product.ppSalePrice +
                it.closing.nn * it.product.nnSalePrice +
                it.closing.dd * it.product.ddSalePrice }
            textClosingUnits.text = "$cu units in stock"
            textClosingValue.text = formatRupee(cv)
        }

        // ── One-time listener setup — never re-attached ───────────────────────

        // Filling the fields from a record is not an edit; amounts are shown without paise, so
        // reading them back would also change the stored value
        var populating = false

        // Currency watcher: formats as ₹ 1,50,000 while typing, passes raw Double up
        fun makeCurrencyWatcher(field: android.widget.EditText, onChange: (Double) -> Unit) =
            object : android.text.TextWatcher {
                private var formatting = false
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: android.text.Editable?) {
                    if (formatting) return
                    formatting = true
                    val raw    = s?.toString()?.replace("₹", "")?.replace(",", "")?.trim() ?: ""
                    val number = raw.toLongOrNull()
                    if (!populating) onChange(number?.toDouble() ?: 0.0)
                    if (number != null && number > 0) {
                        val fmt = formatRupee(number.toDouble())
                        field.setText(fmt)
                        field.setSelection(fmt.length)
                    } else if (raw.isEmpty() && s?.isNotEmpty() == true) {
                        field.setText("")
                    }
                    formatting = false
                }
            }

        editMisc1.addTextChangedListener(makeCurrencyWatcher(editMisc1) { reconciliationViewModel.updateMisc1(it) })
        editMisc2.addTextChangedListener(makeCurrencyWatcher(editMisc2) { reconciliationViewModel.updateMisc2(it) })
        editUpi.addTextChangedListener(makeCurrencyWatcher(editUpi) { reconciliationViewModel.updateUpi(it) })
        editExpenses.addTextChangedListener(makeCurrencyWatcher(editExpenses) { reconciliationViewModel.updateExpenses(it) })
        editDeposits.addTextChangedListener(makeCurrencyWatcher(editDeposits) { reconciliationViewModel.updateDeposits(it) })
        editNotes.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                if (!populating) reconciliationViewModel.updateNotes(s?.toString() ?: "")
            }
        })
        btnSave.setOnClickListener { reconciliationViewModel.save() }

        // ── LiveData observers — update views directly, no RecyclerView involved ──

        // Date display in header
        viewModel.selectedDate.observe(viewLifecycleOwner) { date ->
            textDate.text = try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val out = java.text.SimpleDateFormat("dd MMM yyyy (EEEE)", java.util.Locale.getDefault())
                out.format(sdf.parse(date) ?: java.util.Date())
            } catch (e: Exception) { date }
            if (reconciliationViewModel.loadForDate(date)) showReconciliationAutoSaved()
        }

        // Row A: total sales display.
        // observe() only delivers future emissions. If the value was already emitted
        // before wireFooter() ran (user scrolled to footer after data loaded), the
        // observer would miss it. We push the current value immediately after wiring.
        reconciliationViewModel.totalDaySales.observe(viewLifecycleOwner) { total ->
            textTotal.text = saleTotalSpan(total, currentPriceTotalSale, ::formatRupee)
        }

        reconciliationViewModel.totalReceipts.observe(viewLifecycleOwner) { total ->
            textReceipts.text = formatRupee(total)
        }

        reconciliationViewModel.cashForDeposit.observe(viewLifecycleOwner) { cash ->
            textCash.text = formatRupee(cash)
            if (defaultCashColor == 0) defaultCashColor = textCash.currentTextColor
            if (cash < 0) {
                val tv = android.util.TypedValue()
                requireContext().theme.resolveAttribute(
                    androidx.appcompat.R.attr.colorError, tv, true
                )
                textCash.setTextColor(tv.data)
            } else {
                textCash.setTextColor(defaultCashColor)
            }
        }

        // Populate input fields when saved record loads or date changes
        reconciliationViewModel.reconciliation.observe(viewLifecycleOwner) { record ->
            val forceUpdate = reconciliationViewModel.consumeDateChanged()
            populating = true
            fun setAmount(field: android.widget.EditText, value: Double) {
                if (forceUpdate || !field.isFocused)
                    field.setText(if (value > 0) formatRupee(value) else "")
            }
            fun setText(field: android.widget.EditText, value: String) {
                if (forceUpdate || !field.isFocused) field.setText(value)
            }
            if (record != null) {
                setAmount(editMisc1,    record.miscReceipts1)
                setAmount(editMisc2,    record.miscReceipts2)
                setAmount(editUpi,      record.upiReceipts)
                setAmount(editExpenses, record.dayExpenses)
                setAmount(editDeposits, record.deposits)
                setText(editNotes,      record.notes)
                val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                textLastSaved.text = "Last saved ${sdf.format(java.util.Date(record.lastModified))}"
            } else {
                if (forceUpdate || !editMisc1.isFocused)    editMisc1.setText("")
                if (forceUpdate || !editMisc2.isFocused)    editMisc2.setText("")
                if (forceUpdate || !editUpi.isFocused)      editUpi.setText("")
                if (forceUpdate || !editExpenses.isFocused) editExpenses.setText("")
                if (forceUpdate || !editDeposits.isFocused) editDeposits.setText("")
                if (forceUpdate || !editNotes.isFocused)    editNotes.setText("")
                textLastSaved.text = ""
            }
            populating = false
        }

        // Save button state + toast
        reconciliationViewModel.saveStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is DayReconciliationViewModel.SaveStatus.Saving -> {
                    btnSave.isEnabled = false
                    btnSave.text = "Saving..."
                }
                is DayReconciliationViewModel.SaveStatus.Success -> {
                    btnSave.isEnabled = true
                    btnSave.text = "Save reconciliation"
                    android.widget.Toast.makeText(
                        requireContext(), "Reconciliation saved",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    reconciliationViewModel.clearSaveStatus()
                }
                is DayReconciliationViewModel.SaveStatus.Error -> {
                    btnSave.isEnabled = true
                    btnSave.text = "Save reconciliation"
                    android.widget.Toast.makeText(
                        requireContext(), "Error: ${status.message}",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    reconciliationViewModel.clearSaveStatus()
                }
                null -> {
                    btnSave.isEnabled = true
                    btnSave.text = "Save reconciliation"
                }
            }
        }
    }


    // ── Scroll navigation ────────────────────────────────────────────────────────

    private fun setupScrollNavigation() {
        ScrollNavigationHelper.setup(
            recyclerView   = binding.productRecyclerView,
            fabTop         = binding.fabScrollTop,
            fabBottom      = binding.fabScrollBottom,
            lifecycleOwner = viewLifecycleOwner,
            dataReady      = viewModel.dailyEntries
        )
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            insets
        }
        // stickyHeaders and unsavedBanner are full-width siblings of the AppBarLayout
        // (not inside it or the RecyclerView), so they need their own side padding
        // when the nav bar relocates to a screen edge in landscape.
        ViewCompat.setOnApplyWindowInsetsListener(binding.stickyHeaders) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(left = bars.left, right = bars.right)
            binding.cbEntryHint.translationX = bars.left.toFloat()
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.unsavedBanner) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(left = bars.left, right = bars.right)
            insets
        }
        val basePx = (32 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.productRecyclerView) { v, insets ->
            val bars   = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime    = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            v.updatePadding(bottom = maxOf(bars.bottom, ime) + basePx, left = bars.left, right = bars.right)
            insets
        }
    }
        /** Short form "10-MAR" used in the toolbar title where space is tight. */
    private fun formatDateForDisplay(dateString: String): String {
        return try {
            val inFmt  = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outFmt = SimpleDateFormat("dd-MMM", Locale.getDefault())
            inFmt.parse(dateString)?.let { outFmt.format(it).uppercase() } ?: dateString
        } catch (e: Exception) { dateString }
    }

    /** Long form "10 Mar 2026" used in dialog messages and export labels. */
    private fun formatDateLong(dateString: String): String {
        return try {
            val inFmt  = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            inFmt.parse(dateString)?.let { outFmt.format(it) } ?: dateString
        } catch (e: Exception) { dateString }
    }

    private fun updateDateButtonStatus(status: DailyStockViewModel.DateStatus) {
        binding.dateButton.apply {
            val dateStr = viewModel.selectedDate.value?.let { formatDateForDisplay(it) } ?: "Select Date"
            // A baseline date (original setup or a re-baseline point) gets a distinct
            // colour so it's visually obvious this day doesn't continue an opening
            // balance from the previous day — it starts a fresh count. No emoji/badge
            // text here — this button's width is shared with 5 other toolbar controls
            // on the same row, and a prefix pushed the date text out of view entirely.
            setTextColor(
                if (status.isOpeningStockBaseline) android.graphics.Color.parseColor("#FFD54F")
                else android.graphics.Color.WHITE
            )
            text = dateStr
            // No compound drawable — the date IS the title
            setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // EXPORT — DAILY STOCK (full sheet)
    // ═══════════════════════════════════════════════════════════════
    private fun exportDailyStock() {
        val date    = viewModel.selectedDate.value ?: return
        val entries = viewModel.entriesForExport()
        if (entries.isEmpty()) {
            Toast.makeText(requireContext(), "No data to export for this date", Toast.LENGTH_SHORT).show()
            return
        }
        val input = EditText(requireContext()).apply { hint = "Enter title (e.g., Shop Name)" }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Export Daily Stock")
            .setMessage("Enter a custom title for the Excel sheet:")
            .setView(input)
            .setPositiveButton("Export") { _, _ ->
                val title = input.text.toString().ifBlank { "DAILY STOCK REPORT" }
                performExport(date, entries, title)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performExport(date: String, entries: List<DailyEntry>, customTitle: String) {
        try {
            val fileName = "DailyStock_${date.replace("-", "")}.xlsx"
            val uri = excelHelper.exportDailySaleSheet(date, entries, customTitle, fileName)
            exportToDownloadsAndShare(uri, fileName, "Share Daily Stock")
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // EXPORT — CLOSING BALANCES FOR CURRENT DATE
    // ═══════════════════════════════════════════════════════════════
    private fun exportCurrentDate() {
        val date    = viewModel.selectedDate.value ?: return
        val entries = viewModel.entriesForExport()

        if (entries.isEmpty()) {
            Toast.makeText(requireContext(), "No data for $date", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val workbook = XlsxWorkbook()
            val sheet    = workbook.createSheet("Closing")

            val headerStyle = workbook.createCellStyle()
            val headerFont  = workbook.createFont()
            headerFont.bold = true
            headerStyle.setFont(headerFont)

            val headerRow = sheet.createRow(0)
            arrayOf("DATE_CLOSING","PRODUCT_TYPE","BRAND_CODE","PRODUCT_NAME",
                "QQ_CLOSING","PP_CLOSING","NN_CLOSING","DD_CLOSING")
                .forEachIndexed { col, h ->
                    headerRow.createCell(col).apply { setCellValue(h); cellStyle = headerStyle }
                }

            var rowIndex = 1
            entries.forEach { entry ->
                val type        = entry.product.productType
                val brand       = entry.product.brandCode
                val productName = entry.product.displayName

                val qqClosing = entry.closing.qq
                val ppClosing = entry.closing.pp
                val nnClosing = entry.closing.nn
                val ddClosing = entry.closing.dd

                if (qqClosing > 0 || ppClosing > 0 || nnClosing > 0 || ddClosing > 0) {
                    val row = sheet.createRow(rowIndex++)
                    row.createCell(0).setCellValue(date)
                    row.createCell(1).setCellValue(type)
                    row.createCell(2).setCellValue(brand)
                    row.createCell(3).setCellValue(productName)
                    row.createCell(4).setCellValue(qqClosing.toDouble())
                    row.createCell(5).setCellValue(ppClosing.toDouble())
                    row.createCell(6).setCellValue(nnClosing.toDouble())
                    row.createCell(7).setCellValue(ddClosing.toDouble())
                }
            }

            sheet.setColumnWidth(0, 3200)
            sheet.setColumnWidth(1, 2800)
            sheet.setColumnWidth(2, 3200)
            sheet.setColumnWidth(3, 7000)
            sheet.setColumnWidth(4, 2800)
            sheet.setColumnWidth(5, 2800)
            sheet.setColumnWidth(6, 2800)
            sheet.setColumnWidth(7, 2800)

            val fileName = "ClosingBalance_${date.replace("-", "")}.xlsx"
            val file = File(requireContext().getExternalFilesDir(null), fileName)
            FileOutputStream(file).use { workbook.write(it) }
            workbook.close()

            val uri = FileProvider.getUriForFile(requireContext(),
                "${requireContext().packageName}.fileprovider", file)

            exportToDownloadsAndShare(uri, fileName, "Share Closing Balances")
            Toast.makeText(requireContext(), "✓ Exported ${rowIndex - 1} products", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            android.util.Log.e("DailyStock", "exportCurrentDate error", e)
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // EXPORT — CLOSING BALANCES DATE RANGE
    // ═══════════════════════════════════════════════════════════════
    private fun exportDateRange() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Export Date Range")
            .setMessage("Select start and end dates for export")
            .setPositiveButton("Select Start Date") { dialog, _ ->
                dialog.dismiss()
                showDatePickerForExport("Start Date") { startDate ->
                    showDatePickerForExport("End Date") { endDate ->
                        confirmDateRangeExport(startDate, endDate)
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDatePickerForExport(title: String, onDateSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val dlg = DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                onDateSelected(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        )
        dlg.setTitle(title)
        dlg.setButton(DatePickerDialog.BUTTON_NEUTRAL, "Today") { _, which ->
            if (which == DatePickerDialog.BUTTON_NEUTRAL)
                onDateSelected(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
        }
        dlg.show()
    }

    private fun confirmDateRangeExport(startDate: String, endDate: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Export")
            .setMessage("Export closing balances from:\n${formatDateLong(startDate)} to ${formatDateLong(endDate)}?")
            .setPositiveButton("Export") { _, _ -> performDateRangeExport(startDate, endDate) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performDateRangeExport(startDate: String, endDate: String) {
        lifecycleScope.launch {
            try {
                // Read all closing data directly from DB — no LiveData, no delay(), no race condition.
                val rows = dataViewModel.getClosingRowsForExport(startDate, endDate)

                if (rows.isEmpty()) {
                    Toast.makeText(requireContext(), "No data in range", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val workbook = XlsxWorkbook()
                val sheet    = workbook.createSheet("Closing_Balances")

                val headerStyle = workbook.createCellStyle()
                val headerFont  = workbook.createFont()
                headerFont.bold = true
                headerStyle.setFont(headerFont)

                val headerRow = sheet.createRow(0)
                arrayOf("DATE_CLOSING","PRODUCT_TYPE","BRAND_CODE","PRODUCT_NAME",
                    "QQ_CLOSING","PP_CLOSING","NN_CLOSING","DD_CLOSING")
                    .forEachIndexed { col, h ->
                        headerRow.createCell(col).apply { setCellValue(h); cellStyle = headerStyle }
                    }

                var rowIndex   = 1
                var lastDate   = ""
                rows.forEach { row ->
                    // Blank separator row between dates for readability
                    if (lastDate.isNotEmpty() && row.date != lastDate) {
                        sheet.createRow(rowIndex++)  // blank separator
                    }
                    lastDate = row.date

                    val excelRow = sheet.createRow(rowIndex++)
                    excelRow.createCell(0).setCellValue(row.date)
                    excelRow.createCell(1).setCellValue(row.productType)
                    excelRow.createCell(2).setCellValue(row.brandCode)
                    excelRow.createCell(3).setCellValue(row.productName)
                    excelRow.createCell(4).setCellValue(row.qq.toDouble())
                    excelRow.createCell(5).setCellValue(row.pp.toDouble())
                    excelRow.createCell(6).setCellValue(row.nn.toDouble())
                    excelRow.createCell(7).setCellValue(row.dd.toDouble())
                }

                listOf(3200, 2800, 3200, 7000, 2800, 2800, 2800, 2800)
                    .forEachIndexed { i, w -> sheet.setColumnWidth(i, w) }

                val fileName = "ClosingBalance_${startDate.replace("-","")}_to_${endDate.replace("-","")}.xlsx"
                val file = File(requireContext().getExternalFilesDir(null), fileName)
                FileOutputStream(file).use { workbook.write(it) }
                workbook.close()

                val uri = FileProvider.getUriForFile(requireContext(),
                    "${requireContext().packageName}.fileprovider", file)

                exportToDownloadsAndShare(uri, fileName, "Share Closing Balances")
                val dateCount = rows.map { it.date }.toSet().size
                Toast.makeText(requireContext(),
                    "✓ Exported ${rows.size} entries across $dateCount date(s)",
                    Toast.LENGTH_LONG).show()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                android.util.Log.e("DailyStock", "performDateRangeExport error", e)
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // TEMPLATES
    // ═══════════════════════════════════════════════════════════════
    private fun downloadClosingTemplate() {
        val products = viewModel.allProducts.value
        if (products.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "No products available", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val fileName = "DailyStock_Closing_Template.xlsx"
            val uri = importHelper.generateClosingTemplate(products, fileName)
            exportToDownloadsAndShare(uri, fileName, "Share Closing Template")
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // IMPORT — CLOSING BALANCE
    // ═══════════════════════════════════════════════════════════════
    private fun importClosing() {
        importClosingLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            addCategory(Intent.CATEGORY_OPENABLE)
        })
    }

    private fun importClosingFromExcel(uri: Uri) {
        // All parsing, DB anomaly analysis, and confirmation handled in ViewModel
        // Fragment observes pendingImport LiveData to show the confirmation dialog
        dataViewModel.prepareClosingImport(uri, importHelper)
    }

    private fun showImportIssuesDialog(
        unknownList: List<String>,
        anomalyList: List<String>,
        result:      DailyStockImportHelper.ImportResult,
        products:    List<Product>,
        @Suppress("UNUSED_PARAMETER") dateRange: String
    ) {
        val sb = StringBuilder()

        if (unknownList.isNotEmpty()) {
            sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            sb.appendLine("⚠️  UNKNOWN PRODUCTS — ${unknownList.size} will be skipped")
            sb.appendLine("No matching product found in app.")
            sb.appendLine("Check PRODUCT_TYPE + BRAND_CODE in your Excel file.")
            sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            unknownList.forEachIndexed { i, entry -> sb.appendLine("${i + 1}. $entry") }
            sb.appendLine()
        }

        if (anomalyList.isNotEmpty()) {
            sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            sb.appendLine("🔴  NEGATIVE SALES — ${anomalyList.size} anomaly(ies)")
            sb.appendLine("CB > OB + PQ for these sizes. Values will be imported as-is.")
            sb.appendLine("These will show as RED sales in Daily Stock for your review.")
            sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            anomalyList.forEachIndexed { i, entry -> sb.appendLine("${i + 1}. $entry") }
        }

        val scrollView = android.widget.ScrollView(requireContext())
        val textView = android.widget.TextView(requireContext()).apply {
            text = sb.toString()
            setPadding(48, 32, 48, 32)
            textSize = 12f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scrollView.addView(textView)

        val title = buildString {
            if (unknownList.isNotEmpty()) append("⚠️ ${unknownList.size} Unknown")
            if (unknownList.isNotEmpty() && anomalyList.isNotEmpty()) append("  •  ")
            if (anomalyList.isNotEmpty()) append("🔴 ${anomalyList.size} Anomaly")
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(scrollView)
            .setPositiveButton("Proceed with Import") { dialog, _ ->
                dialog.dismiss()
                dataViewModel.clearPendingImport()
                dataViewModel.applyImportedClosingData(result, products)
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Copy List") { _, _ ->
                val clipboard = requireContext()
                    .getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(
                    android.content.ClipData.newPlainText("Import Issues", sb.toString())
                )
                Toast.makeText(requireContext(), "List copied to clipboard", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    // ═══════════════════════════════════════════════════════════════
    // IMPORT — CLOSING BALANCE (CB)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Registers the import observer once in onViewCreated.
     * Re-registers automatically after rotation — receives current Running/Success/Error state.
     */
    private fun setupImportObserver() {
        // Lazy progress dialog — shown while ViewModel is Running
        var progressDialog: android.app.Dialog? = null
        fun getOrCreateDialog(): android.app.Dialog =
            progressDialog ?: MaterialAlertDialogBuilder(requireContext())
                .setTitle("Importing...")
                .setMessage("Please wait…")
                .setCancelable(false)
                .create().also { progressDialog = it }

        // ── Stage 1: pending import ready — show confirmation dialog ──────────
        // Re-shows on rotation if user hadn't confirmed yet
        dataViewModel.pendingImport.observe(viewLifecycleOwner) { pending ->
            if (pending == null) return@observe
            val result      = pending.result
            val products    = pending.products
            val anomalyList = pending.anomalyList
            val dateRange   = pending.dateRange

            val dateBreakdown = result.closingData.values
                .groupBy { it.date }.toSortedMap()
                .entries.joinToString("\n") { (date, recs) ->
                    "  ${formatDateForDisplay(date)}: ${recs.size} product(s)"
                }
            val hasIssues = result.unknownProducts.isNotEmpty() || anomalyList.isNotEmpty()
            val summaryMsg = buildString {
                if (pending.isFirstUse) {
                    appendLine("💡 No prior stock history found.")
                    appendLine("Tip: For a cleaner setup, use Settings → Opening Stock")
                    appendLine("to enter initial quantities without an Excel file.")
                    appendLine()
                }
                appendLine("Dates found in file:")
                appendLine(dateBreakdown)
                appendLine()
                appendLine("Existing CB values will be overwritten.")
                if (result.unknownProducts.isNotEmpty())
                    appendLine("\n⚠️ ${result.unknownProducts.size} unknown product(s) will be skipped.")
                if (anomalyList.isNotEmpty())
                    appendLine("\n🔴 ${anomalyList.size} anomaly(ies): CB would produce negative sales.")
                if (hasIssues) append("\nTap 'Show Issues' to review before importing.")
            }

            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Import Closing Balances")
                .setMessage(summaryMsg.trim())
                .setPositiveButton("Import") { dialog, _ ->
                    dialog.dismiss()
                    dataViewModel.clearPendingImport()
                    dataViewModel.applyImportedClosingData(result, products)
                }
                .setNegativeButton("Cancel") { _, _ ->
                    dataViewModel.clearPendingImport()
                }
                .apply {
                    if (hasIssues) {
                        setNeutralButton("Show Issues") { dialog, _ ->
                            dialog.dismiss()
                            showImportIssuesDialog(result.unknownProducts, anomalyList,
                                result, products, dateRange)
                        }
                    }
                }
                .show()
        }

        // ── Stage 2: import running/done — show progress / success / error ────
        dataViewModel.importStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is DailyStockDataViewModel.ImportStatus.Idle -> {
                    progressDialog?.dismiss()
                }
                is DailyStockDataViewModel.ImportStatus.Running -> {
                    val dlg = getOrCreateDialog()
                    if (!dlg.isShowing) dlg.show()
                }
                is DailyStockDataViewModel.ImportStatus.Success -> {
                    progressDialog?.dismiss()
                    Toast.makeText(requireContext(),
                        "✓ Imported ${status.count} record(s) across ${status.dates} date(s)",
                        Toast.LENGTH_LONG).show()
                    if (status.negativeDates.isNotEmpty()) reportNegativeSales(
                        com.simhadri.winentry.data.repository.CascadeResult(0, status.negativeDates.toSet()))
                    viewModel.loadEntriesForDate()
                    dataViewModel.clearImportStatus()
                }
                is DailyStockDataViewModel.ImportStatus.Error -> {
                    progressDialog?.dismiss()
                    Toast.makeText(requireContext(), "✗ ${status.message}",
                        Toast.LENGTH_LONG).show()
                    dataViewModel.clearImportStatus()
                }
            }
        }
    }

    private fun showProgressAndApplyImport(result: DailyStockImportHelper.ImportResult) {
        // Legacy entry point — delegates directly to ViewModel
        val products = viewModel.allProducts.value ?: emptyList()
        dataViewModel.applyImportedClosingData(result, products)
    }




    // ═══════════════════════════════════════════════════════════════
    // CLEAR DATA
    // ═══════════════════════════════════════════════════════════════
    private fun clearProductForCurrentDate() {
        val date = viewModel.selectedDate.value ?: return
        lifecycleScope.launch {
            val rows = repository.getAllDailyStockForDate(date).filter { it.isCommitted }
            if (rows.isEmpty()) {
                Toast.makeText(requireContext(), "No committed entries for $date", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val products    = viewModel.allProducts.value ?: emptyList()
            val productMap  = products.associateBy { it.stockCode }
            val displayList = rows.mapNotNull { row ->
                val name = productMap[row.productCode]?.displayName ?: row.productCode
                Pair(row.productCode, name)
            }.sortedBy { it.second }

            val labels = displayList.map { it.second }.toTypedArray()
            var selected = -1
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Product to Clear (${formatDateForDisplay(date)})")
                .setSingleChoiceItems(labels, -1) { _, which -> selected = which }
                .setPositiveButton("Clear Entry") { _, _ ->
                    if (selected < 0) return@setPositiveButton
                    val (productCode, name) = displayList[selected]
                    val isBaseline = rows.find { it.productCode == productCode }?.isOpeningStock == true
                    AppDialogs.destructive(
                        requireContext(),
                        "Clear Entry",
                        if (isBaseline) "Clear the closing entry for\n$name on $date?\n\n$BASELINE_CLEAR_NOTE"
                        else "Delete committed entry for\n$name on $date?\n\nThis cannot be undone."
                    ) {
                        lifecycleScope.launch {
                            val products = viewModel.allProducts.value ?: emptyList()
                            val result = dataViewModel.clearProductDataWithCascadeAwait(date, productCode, products)
                            val productId = products.find { it.stockCode == productCode }?.id
                            if (productId != null) viewModel.discardProductEdits(productId)
                            else viewModel.loadEntriesForDate()
                            viewModel.loadDateStatus()
                            Toast.makeText(requireContext(), "Cleared: $name", Toast.LENGTH_SHORT).show()
                            reportNegativeSales(result)
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun clearCurrentDateData() {
        val date = viewModel.selectedDate.value ?: return
        lifecycleScope.launch {
            val isBaseline = dataViewModel.isBaselineDate(date)
            AppDialogs.destructive(
                requireContext(),
                "Clear Current Date Data",
                if (isBaseline) "Clear all closing entries for $date?\n\n$BASELINE_CLEAR_NOTE"
                else "Delete all stock entries for $date?\nThis cannot be undone."
            ) { doClearCurrentDateData(date) }
        }
    }

    private fun doClearCurrentDateData(date: String) {
        lifecycleScope.launch {
            val result = dataViewModel.clearDateDataAwait(date)
            viewModel.clearDirty()
            viewModel.loadEntriesForDate()
            Toast.makeText(requireContext(), "Cleared data for $date", Toast.LENGTH_SHORT).show()
            reportNegativeSales(result)
        }
    }

    private fun reportNegativeSales(result: com.simhadri.winentry.data.repository.CascadeResult) {
        if (!result.hasNegatives || !isAdded) return
        AppDialogs.info(requireContext(), "Check These Dates",
            "After this change the following date(s) show a negative sale. Correct the closing " +
                "balance there:\n\n" + result.negativeSaleDates.sorted().joinToString("\n") { formatDateForDisplay(it) })
    }

    private fun clearAllDailyStock() {
        // Stage 1 — initial warning; stage 2 requires typing "DELETE ALL"
        AppDialogs.destructive(
            requireContext(),
            "⚠ Clear ALL Daily Stock Data",
            "This will permanently delete the ENTIRE stock history across ALL dates.\n\n" +
            "This action cannot be undone.",
            actionLabel = "Continue…"
        ) { showClearAllConfirmation() }
    }

    /** Stage 2 — user must type DELETE ALL to unlock the confirm button. */
    private fun showClearAllConfirmation() {
        val density = resources.displayMetrics.density
        val input = android.widget.EditText(requireContext()).apply {
            hint = "Type  DELETE ALL"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                        android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            gravity = android.view.Gravity.CENTER
            textSize = 15f
        }
        val container = android.widget.FrameLayout(requireContext()).apply {
            val px = (20 * density).toInt()
            setPadding(px, (8 * density).toInt(), px, 0)
            addView(input)
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm — Delete All History")
            .setMessage("Type  DELETE ALL  to confirm:")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete All", null)   // null → manual dismiss control
            .show()

        val confirmBtn = dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).also {
            it.isEnabled = false
            it.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.app_color_delete))
        }

        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                confirmBtn.isEnabled =
                    s?.toString()?.trim().equals("DELETE ALL", ignoreCase = true)
            }
        })

        confirmBtn.setOnClickListener {
            dialog.dismiss()
            val clear = { alsoCloud: Boolean ->
                lifecycleScope.launch {
                    dataViewModel.clearAllDataAwait(alsoCloud)
                    viewModel.clearDirty()
                    viewModel.loadEntriesForDate()
                    Toast.makeText(requireContext(),
                        if (alsoCloud) "All daily stock data cleared; cloud copy is removed on next sync"
                        else "All daily stock data cleared on this device",
                        Toast.LENGTH_LONG).show()
                }
            }
            if (SyncCoordinator(requireContext()).isUserSheetReady() && UserRole.isEditor(requireContext())) {
                AppDialogs.choice(requireContext(), "Also remove from cloud?",
                    arrayOf("This device only (cloud copy kept)", "This device and cloud")
                ) { which -> clear(which == 1) }
            } else clear(false)
        }
    }

    private fun requireInvitation(onReady: () -> Unit) {
        if (SyncCoordinator(requireContext()).isUserSheetReady()) {
            onReady()
        } else {
            AppDialogs.confirm(
                context     = requireContext(),
                title       = "Drive Backup Required",
                message     = "This feature is available only after your cloud workspace is set up.\n\n" +
                    "Go to Settings → Drive Backup and request activation from the admin.",
                actionLabel = "Go to Settings"
            ) { findNavController().navigate(R.id.settingsFragment) }
        }
    }
}
