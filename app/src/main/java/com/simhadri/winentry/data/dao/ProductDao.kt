package com.simhadri.winentry.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.simhadri.winentry.data.entity.Product

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY serialNo ASC, displayName ASC")
    fun getAllProductsBySerial(): LiveData<List<Product>>
    
    @Query("SELECT * FROM products ORDER BY displayName ASC")
    fun getAllProductsByName(): LiveData<List<Product>>
    
    @Query("SELECT * FROM products ORDER BY productType ASC, serialNo ASC, displayName ASC")
    fun getAllProductsByType(): LiveData<List<Product>>
    
    @Query("SELECT * FROM products ORDER BY displayName")
    fun getAllProducts(): LiveData<List<Product>>
    
    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY displayName")
    fun getActiveProducts(): LiveData<List<Product>>

    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY dailySortKey ASC, displayName ASC")
    fun getActiveProductsByDailySortKey(): LiveData<List<Product>>

    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY dailySortKey ASC, displayName ASC")
    suspend fun getActiveProductsByDailySortKeySync(): List<Product>

    @Query("SELECT * FROM products WHERE isActive = 0 ORDER BY displayName ASC")
    suspend fun getInactiveProductsSync(): List<Product>

    @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY displayName")
    suspend fun getAllActiveProductsSync(): List<Product>
    
    /**
     * Get active products sorted by a specific key (LiveData version)
     * Used by Daily Stock module for UI observation
     */
    @Query("""
        SELECT * FROM products 
        WHERE isActive = 1 
        ORDER BY 
            CASE :sortKey
                WHEN 'serial' THEN serialNo
                WHEN 'type' THEN productType
                ELSE displayName
            END ASC,
            displayName ASC
    """)
    fun getActiveProductsBySortKey(sortKey: String): LiveData<List<Product>>
    
    /**
     * Get active products sorted by a specific key (Sync version)
     * Used for one-time queries without observation
     */
    @Query("""
        SELECT * FROM products 
        WHERE isActive = 1 
        ORDER BY 
            CASE :sortKey
                WHEN 'serial' THEN serialNo
                WHEN 'type' THEN productType
                ELSE displayName
            END ASC,
            displayName ASC
    """)
    suspend fun getActiveProductsBySortKeySync(sortKey: String): List<Product>
    
    @Query("SELECT * FROM products ORDER BY displayName")
    suspend fun getAllProductsSync(): List<Product>

    @Query("SELECT * FROM products ORDER BY dailySortKey ASC, displayName ASC")
    suspend fun getAllProductsByDailySortKeySync(): List<Product>
    
    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): Product?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)
    
    @Update
    suspend fun updateProduct(product: Product)

    @Update
    suspend fun updateProducts(products: List<Product>)
    
    @Delete
    suspend fun deleteProduct(product: Product)
    
    @Query("SELECT COUNT(*) FROM products")
    suspend fun getCount(): Int

    @Query("DELETE FROM products")
    suspend fun deleteAll()

    @Query("UPDATE products SET isActive = 1 WHERE id IN (:ids)")
    suspend fun activateByIds(ids: List<Long>)

    /**
     * Inactive products with a purchase on [date] that no committed day has accounted for yet.
     * Daily Stock lists active products only, so that stock would be invisible.
     */
    @Query("""
        SELECT p.id FROM products p
        WHERE p.isActive = 0
          AND EXISTS (
              SELECT 1 FROM purchases u
              WHERE u.isDeleted = 0
                AND COALESCE(NULLIF(u.receivedDate,''), u.purchaseDate) = :date
                AND (u.productId = p.id OR u.productCode = p.productType || p.brandCode)
                AND (u.qqTotalUnits + u.ppTotalUnits + u.nnTotalUnits + u.ddTotalUnits) > 0)
          AND NOT EXISTS (
              SELECT 1 FROM daily_stock d
              WHERE d.productCode = p.productType || p.brandCode
                AND d.isCommitted = 1 AND d.date >= :date)
    """)
    suspend fun inactiveIdsWithOpenPurchase(date: String): List<Long>

    @Query("UPDATE products SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("UPDATE products SET dailySortKey = :sortKey WHERE id = :id")
    suspend fun setSortKey(id: Long, sortKey: Int)

    /** Writes only the sort order, so price edits made elsewhere meanwhile are kept. */
    @Transaction
    suspend fun setSortKeys(keys: Map<Long, Int>) {
        keys.forEach { (id, key) -> setSortKey(id, key) }
    }
}
