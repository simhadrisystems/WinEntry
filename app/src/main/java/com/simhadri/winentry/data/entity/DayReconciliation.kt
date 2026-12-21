package com.simhadri.winentry.data.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

/**
 * Day-end cash reconciliation. One row per date.
 *
 * Records how the day's total sale proceeds were received and what
 * remains as cash for bank deposit.
 *
 * Formula: totalReceipts  = totalDaySales + miscReceipts1 + miscReceipts2
 *          cashForDeposit = totalReceipts - upiReceipts - dayExpenses
 *
 * totalDaySales is a snapshot copied from the DailyStock sum at save time
 * so this record is self-contained even if stock entries are later edited.
 */
@Entity(tableName = "day_reconciliation")
data class DayReconciliation(
    @PrimaryKey
    val date: String,                   // yyyy-MM-dd

    val totalDaySales: Double = 0.0,    // snapshot of DailyStock sum (system)
    val upiReceipts: Double = 0.0,      // UPI / online receipts (user)
    val dayExpenses: Double = 0.0,      // cash expenses paid out (user)
    val cashForDeposit: Double = 0.0,   // totalReceipts - upiReceipts - dayExpenses
    val deposits: Double = 0.0,         // actual cash deposited to bank today (user)
    val notes: String = "",             // optional remarks

    @ColumnInfo(defaultValue = "0.0")
    val miscReceipts1: Double = 0.0,    // other cash received (user)
    @ColumnInfo(defaultValue = "0.0")
    val miscReceipts2: Double = 0.0,    // other cash received (user)

    val syncStatus: String = SyncStatus.PENDING_UPSERT,
    val lastModified: Long = System.currentTimeMillis()
) {
    val totalReceipts: Double
        get() = totalDaySales + miscReceipts1 + miscReceipts2

    companion object {
        fun calculateCashForDeposit(
            totalReceipts: Double,
            upiReceipts: Double,
            dayExpenses: Double
        ): Double = totalReceipts - upiReceipts - dayExpenses
    }
}
