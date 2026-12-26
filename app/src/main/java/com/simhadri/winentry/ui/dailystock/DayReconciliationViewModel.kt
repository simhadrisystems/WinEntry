package com.simhadri.winentry.ui.dailystock

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.data.entity.DayReconciliation
import com.simhadri.winentry.data.repository.DayReconciliationRepository
import com.simhadri.winentry.ui.auth.UserRole
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.simhadri.winentry.ui.auth.ErrorLogger

/**
 * ViewModel for the day-end reconciliation footer card.
 *
 * Lifecycle mirrors the DailyStockFragment — one instance shared via
 * the Fragment's viewModelScope so it responds to date changes.
 */
class DayReconciliationViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DayReconciliationRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = DayReconciliationRepository(
            reconciliationDao = db.dayReconciliationDao()
        )
    }

    // ── State ─────────────────────────────────────────────────────────────────

    private val _reconciliation = MutableLiveData<DayReconciliation?>()
    val reconciliation: LiveData<DayReconciliation?> = _reconciliation

    /** Live total day sales pulled from DailyStock for the current date. */
    private val _totalDaySales = MutableLiveData<Double>(0.0)
    val totalDaySales: LiveData<Double> = _totalDaySales

    /** totalDaySales + both misc receipts */
    private val _totalReceipts = MutableLiveData<Double>(0.0)
    val totalReceipts: LiveData<Double> = _totalReceipts

    /** Calculated cash for deposit: totalReceipts - upi - expenses */
    private val _cashForDeposit = MutableLiveData<Double>(0.0)
    val cashForDeposit: LiveData<Double> = _cashForDeposit

    private val _saveStatus = MutableLiveData<SaveStatus?>()
    val saveStatus: LiveData<SaveStatus?> = _saveStatus

    /** The fields the user fills in. */
    private data class Inputs(
        val misc1: Double = 0.0, val misc2: Double = 0.0, val upi: Double = 0.0,
        val expenses: Double = 0.0, val deposits: Double = 0.0, val notes: String = ""
    )

    private var working     = Inputs()
    private var stored      = Inputs()   // what the database holds for currentDate
    private var currentDate = ""

    // ── Load ──────────────────────────────────────────────────────────────────

    /**
     * Called whenever the date changes in DailyStockFragment.
     * Loads any existing reconciliation record and the live total sales figure.
     */
    // Flag set to true when loadForDate() is called — consumed once by Fragment
    // to tell the adapter to force-clear fields on date navigation.
    private var dateChangedPending = false

    /** Returns true once after a date change, then false until the next change. */
    fun consumeDateChanged(): Boolean {
        val v = dateChangedPending
        dateChangedPending = false
        return v
    }

    /** Returns true when unsaved values of the date being left were saved first. */
    fun loadForDate(date: String): Boolean {
        val saved = saveIfChanged()
        dateChangedPending = true
        currentDate = date
        working = Inputs()
        stored  = working
        viewModelScope.launch {
            lastWrite?.join()
            // Total day sales is pushed separately via setTotalDaySales()
            // from the Fragment's dailyEntries observer so it always reflects
            // the live in-memory cache, not the DB saleAmount column.
            val existing = repository.getByDate(date)
            if (currentDate != date) return@launch
            working = existing?.let {
                Inputs(it.miscReceipts1, it.miscReceipts2, it.upiReceipts, it.dayExpenses, it.deposits, it.notes)
            } ?: Inputs()
            stored = working
            _reconciliation.value = existing
            recalculateCashForDeposit()
        }
        return saved
    }

    /**
     * Receive the live total day sales from the Fragment.
     * Called every time dailyEntries LiveData emits — the total is summed
     * directly from the entriesCache so it matches the top-row figure exactly,
     * even on purchase days with uncommitted (draft) entries.
     */
    fun setTotalDaySales(total: Double) {
        _totalDaySales.value = total
        recalculateCashForDeposit()
    }

    // ── Working value updates (called on each EditText change) ────────────────

    fun updateMisc1(value: Double) {
        working = working.copy(misc1 = value)
        recalculateCashForDeposit()
    }

    fun updateMisc2(value: Double) {
        working = working.copy(misc2 = value)
        recalculateCashForDeposit()
    }

    fun updateUpi(value: Double) {
        working = working.copy(upi = value)
        recalculateCashForDeposit()
    }

    fun updateExpenses(value: Double) {
        working = working.copy(expenses = value)
        recalculateCashForDeposit()
    }

    fun updateDeposits(value: Double) {
        working = working.copy(deposits = value)
    }

    fun updateNotes(value: String) {
        working = working.copy(notes = value)
    }

    private fun recalculateCashForDeposit() {
        val total = (_totalDaySales.value ?: 0.0) + working.misc1 + working.misc2
        _totalReceipts.value = total
        _cashForDeposit.value = DayReconciliation.calculateCashForDeposit(
            total, working.upi, working.expenses
        )
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    fun save() {
        if (currentDate.isEmpty()) return
        val date = currentDate
        val values = working
        val total = _totalDaySales.value ?: 0.0
        viewModelScope.launch {
            try {
                _saveStatus.value = SaveStatus.Saving
                lastWrite?.join()
                write(date, values, total)
                showStored(date, values)
                _saveStatus.value = SaveStatus.Success
            } catch (e: Exception) {
                ErrorLogger.log(getApplication(), "DayReconciliation", "Save failed for date=$date", e)
                _saveStatus.value = SaveStatus.Error(e.message ?: "Save failed")
            }
        }
    }

    /**
     * Keeps typed values when the user leaves the date, the screen or the app without tapping
     * Save. Runs outside viewModelScope, which is cancelled as the screen closes.
     * Returns true when there was something to save.
     */
    @OptIn(DelicateCoroutinesApi::class)
    fun saveIfChanged(): Boolean {
        if (currentDate.isEmpty() || working == stored || UserRole.isViewer(getApplication())) return false
        val date = currentDate
        val values = working
        val total = _totalDaySales.value ?: 0.0
        val before = stored
        val previous = lastWrite
        stored = values
        lastWrite = GlobalScope.launch(Dispatchers.Main) {
            previous?.join()
            try {
                write(date, values, total)
                showStored(date, values)
            } catch (e: Exception) {
                ErrorLogger.log(getApplication(), "DayReconciliation", "Auto-save failed for date=$date", e)
                if (currentDate == date && stored == values) stored = before
            }
        }
        return true
    }

    private suspend fun write(date: String, v: Inputs, total: Double) = repository.save(
        date          = date,
        totalDaySales = total,
        upiReceipts   = v.upi,
        dayExpenses   = v.expenses,
        deposits      = v.deposits,
        notes         = v.notes,
        miscReceipts1 = v.misc1,
        miscReceipts2 = v.misc2
    )

    /** Refreshes the card unless the user has moved to another date or typed more since. */
    private suspend fun showStored(date: String, saved: Inputs) {
        val record = repository.getByDate(date)
        if (currentDate != date) return
        stored = saved
        if (working == saved) _reconciliation.value = record
    }

    fun clearSaveStatus() { _saveStatus.value = null }

    companion object {
        /** Last auto-save, shared so that a reopened screen reads after it has finished. */
        private var lastWrite: Job? = null
    }

    // ── Sealed classes ────────────────────────────────────────────────────────

    sealed class SaveStatus {
        object Saving : SaveStatus()
        object Success : SaveStatus()
        data class Error(val message: String) : SaveStatus()
    }
}
