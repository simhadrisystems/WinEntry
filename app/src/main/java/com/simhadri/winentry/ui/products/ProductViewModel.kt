package com.simhadri.winentry.ui.products

import androidx.room.withTransaction
import com.simhadri.winentry.utils.ProductSizes
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.data.entity.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.simhadri.winentry.data.entity.stockCode
import com.simhadri.winentry.ui.auth.ErrorLogger

class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).productDao()

    // Sort order selection
    private val _sortOrder = MutableLiveData<SortOrder>(SortOrder.SERIAL)

    // Switch LiveData based on sort order
    val allProducts: LiveData<List<Product>> = _sortOrder.switchMap { sortOrder ->
        when (sortOrder) {
            SortOrder.SERIAL -> dao.getAllProductsBySerial()
            SortOrder.NAME -> dao.getAllProductsByName()
            SortOrder.TYPE -> dao.getAllProductsByType()
            else -> dao.getAllProductsBySerial()
        }
    }
    
    // Save result for observing errors
    private val _saveResult = MutableLiveData<SaveResult?>()
    val saveResult: LiveData<SaveResult?> = _saveResult

    fun setSortOrder(sortOrder: SortOrder) {
        _sortOrder.value = sortOrder
    }

    fun insert(product: Product) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao.insertProduct(product)
                _saveResult.postValue(SaveResult.Success)
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                if (e.message?.contains("brandCode") == true) {
                    _saveResult.postValue(SaveResult.DuplicateBrandCode(product.brandCode))
                } else {
                    _saveResult.postValue(SaveResult.Error(e.message ?: "Database constraint error"))
                }
            } catch (e: Exception) {
                ErrorLogger.log(getApplication(), "Products", "Insert failed product=${product.brandCode}", e)
                _saveResult.postValue(SaveResult.Error(e.message ?: "Unknown error"))
            }
        }
    }

    /** Creates the code + L product directly after [main]. Returns why it could not, or null when done. */
    suspend fun addLitreProduct(main: Product, sizes: List<LitreSizesDialog.Size>): String? =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                val products = dao.getAllProductsSync()
                val current = products.firstOrNull { it.id == main.id } ?: return@withContext "Product not found"
                val draft = ProductSizes.newLitreProduct(current, 0)
                products.firstOrNull { it.brandCode.equals(draft.brandCode, true) }?.let {
                    return@withContext "Brand code ${draft.brandCode} is already used by ${it.displayName}"
                }
                val moves = ProductSizes.sortKeysToMakeRoom(current, products)
                val taken = products.any { it.dailySortKey == current.dailySortKey + 1 }
                val sortKey = if (current.dailySortKey >= 998 || (taken && moves.isEmpty())) current.dailySortKey
                    else current.dailySortKey + 1
                val (l, half, quarter) = sizes
                com.simhadri.winentry.data.AppDatabase.getInstance(getApplication()).withTransaction {
                    dao.setSortKeys(moves)
                    dao.insertProduct(draft.copy(
                        dailySortKey = sortKey,
                        qqPurchasePrice = l.purchase, qqSalePrice = l.sale, qqUnitsPerBox = l.unitsPerBox,
                        ppPurchasePrice = half.purchase, ppSalePrice = half.sale, ppUnitsPerBox = half.unitsPerBox,
                        nnPurchasePrice = quarter.purchase, nnSalePrice = quarter.sale, nnUnitsPerBox = quarter.unitsPerBox))
                }
                null
            } catch (e: Exception) {
                ErrorLogger.log(getApplication(), "Products", "Litre product failed main=${main.brandCode}", e)
                e.message ?: "Unknown error"
            }
        }

    fun update(product: Product) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val current = dao.getProductById(product.id)
                if (current?.isActive == true && !product.isActive &&
                    AppDatabase.getInstance(getApplication()).dailyStockDao()
                        .hasNonZeroClosingBalance(current.stockCode) > 0) {
                    _saveResult.postValue(SaveResult.DeactivateBlocked(current.displayName))
                    return@launch
                }
                dao.updateProduct(product)
                _saveResult.postValue(SaveResult.Success)
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                if (e.message?.contains("brandCode") == true) {
                    _saveResult.postValue(SaveResult.DuplicateBrandCode(product.brandCode))
                } else {
                    _saveResult.postValue(SaveResult.Error(e.message ?: "Database constraint error"))
                }
            } catch (e: Exception) {
                ErrorLogger.log(getApplication(), "Products", "Update failed product=${product.brandCode}", e)
                _saveResult.postValue(SaveResult.Error(e.message ?: "Unknown error"))
            }
        }
    }

    /** Purchases or committed stock refer to this product; deleting it would orphan them. */
    suspend fun hasHistory(product: Product): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val db = com.simhadri.winentry.data.AppDatabase.getInstance(getApplication())
        db.purchaseDao().countForProduct(product.id, product.stockCode) > 0 ||
            db.dailyStockDao().countForProduct(product.stockCode) > 0
    }

    /** Deletes products without history; returns the ones kept because they have history. */
    suspend fun deleteProducts(products: List<Product>): List<Product> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val kept = products.filter { hasHistory(it) }
        products.filterNot { it in kept }.forEach { dao.deleteProduct(it) }
        kept
    }

    suspend fun getAllProductsSync(): List<Product> =
        kotlinx.coroutines.withContext(Dispatchers.IO) { dao.getAllProductsSync() }

    /** An imported file cannot turn off products with past stock entries. Returns the list to save and those kept active. */
    suspend fun keepActiveWithHistory(imported: List<Product>, existing: List<Product>): Pair<List<Product>, List<Product>> {
        val active = existing.filter { it.isActive }.associateBy { it.id }
        val withStock = AppDatabase.getInstance(getApplication()).dailyStockDao().codesWithNonZeroClosing().toSet()
        val kept = imported.filter { !it.isActive && active[it.id]?.stockCode in withStock }
        val ids = kept.map { it.id }.toSet()
        return imported.map { if (it.id in ids) it.copy(isActive = true) else it } to kept
    }

    suspend fun insertAllAwait(products: List<Product>) =
        kotlinx.coroutines.withContext(Dispatchers.IO) { dao.insertProducts(products) }

    fun insertAll(products: List<Product>) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertProducts(products)
        }
    }
    
    fun clearSaveResult() {
        _saveResult.value = null
    }

    enum class SortOrder {
        SERIAL, NAME, TYPE
    }
    
    sealed class SaveResult {
        object Success : SaveResult()
        /** The product has past stock entries; inactive products are missing from past daily reports. */
        data class DeactivateBlocked(val productName: String) : SaveResult()
        data class DuplicateBrandCode(val brandCode: String) : SaveResult()
        data class Error(val message: String) : SaveResult()
    }
}
