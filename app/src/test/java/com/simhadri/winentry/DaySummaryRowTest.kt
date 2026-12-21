package com.simhadri.winentry

import com.simhadri.winentry.data.entity.DayReconciliation
import com.simhadri.winentry.data.entity.SyncStatus
import com.simhadri.winentry.sync.daySummaryFromCells
import com.simhadri.winentry.sync.toDaySummaryRow
import org.junit.Assert.assertEquals
import org.junit.Test

class DaySummaryRowTest {

    private fun parse(vararg cells: Any?) =
        daySummaryFromCells("2026-12-01", cells.toList(), SyncStatus.SYNCED)

    @Test
    fun roundTrip_keepsEveryField() {
        val rec = DayReconciliation(date = "2026-12-01", totalDaySales = 1000.0, upiReceipts = 300.0,
            dayExpenses = 50.0, cashForDeposit = 675.0, deposits = 600.0, notes = "ok",
            miscReceipts1 = 20.0, miscReceipts2 = 5.0, syncStatus = SyncStatus.SYNCED)
        val back = parse(*rec.toDaySummaryRow().toTypedArray())
        assertEquals(rec, back.copy(lastModified = rec.lastModified))
        assertEquals(1025.0, back.totalReceipts, 0.0)
    }

    @Test
    fun rowWithoutMisc_keepsDepositAndNotes() {
        val r = parse("2026-12-01", 1000, 300, 50, 650, 600, "paid")
        assertEquals(600.0, r.deposits, 0.0)
        assertEquals("paid", r.notes)
        assertEquals(0.0, r.miscReceipts1, 0.0)
        assertEquals(1000.0, r.totalReceipts, 0.0)
    }

    @Test
    fun depositWithTrailingBlankNotesDropped_isNotReadAsNotes() {
        val r = parse("2026-12-01", 1000, 300, 50, 650, 600)
        assertEquals(600.0, r.deposits, 0.0)
        assertEquals("", r.notes)
    }

    @Test
    fun oldestRowWithNotesInF_isReadAsNotes() {
        val r = parse("2026-04-01", 1000, 300, 50, 650, "short by 20")
        assertEquals(0.0, r.deposits, 0.0)
        assertEquals("short by 20", r.notes)
    }
}
