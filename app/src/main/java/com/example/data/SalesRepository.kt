package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SalesRepository(
    private val productDao: ProductDao,
    private val transactionDao: TransactionDao
) {
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val allTransactions: Flow<List<TransactionWithItems>> = transactionDao.getAllTransactions()

    suspend fun insertProduct(product: Product): Long = withContext(Dispatchers.IO) {
        productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.deleteProduct(product)
    }

    suspend fun checkout(
        transaction: Transaction,
        items: List<TransactionItem>
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            // 1. Insert transaction header to get its primary key ID
            val transactionId = transactionDao.insertTransaction(transaction)

            // 2. Set the transaction ID for all sold items and save them
            val itemsToInsert = items.map { it.copy(transactionId = transactionId) }
            transactionDao.insertTransactionItems(itemsToInsert)

            // 3. Deduct stock for each sold item
            for (item in itemsToInsert) {
                val currentProduct = productDao.getProductById(item.productId)
                if (currentProduct != null) {
                    val updatedStock = (currentProduct.stock - item.quantity).coerceAtLeast(0)
                    productDao.updateStock(item.productId, updatedStock)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
