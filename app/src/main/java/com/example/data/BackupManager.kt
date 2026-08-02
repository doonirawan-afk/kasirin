package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.*

data class BackupFileInfo(
    val file: File,
    val fileName: String,
    val formattedDate: String,
    val fileSizeBytes: Long,
    val formattedSize: String,
    val productCount: Int,
    val transactionCount: Int
)

object BackupManager {

    private fun getBackupDir(context: Context): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Create a backup JSON file in internal app storage (`context.filesDir/backups/`).
     */
    suspend fun createBackupFile(
        context: Context,
        database: AppDatabase,
        storeName: String = "Kasir Pintar"
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val productDao = database.productDao()
            val transactionDao = database.transactionDao()

            val products = productDao.getAllProductsList()
            val transactions = transactionDao.getAllTransactionsList()
            val transactionItems = transactionDao.getAllTransactionItemsList()

            val rootJson = JSONObject().apply {
                put("app", "KasirPintarPOS")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("backupDateFormatted", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("id", "ID")).format(Date()))
                put("storeName", storeName)

                // Products
                val productsArr = JSONArray()
                for (p in products) {
                    val pObj = JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("price", p.price)
                        put("stock", p.stock)
                        put("category", p.category)
                        put("sku", p.sku)
                        put("purchasePrice", p.purchasePrice)
                        put("imageUri", p.imageUri ?: JSONObject.NULL)
                    }
                    productsArr.put(pObj)
                }
                put("products", productsArr)

                // Transactions
                val transArr = JSONArray()
                for (t in transactions) {
                    val tObj = JSONObject().apply {
                        put("id", t.id)
                        put("timestamp", t.timestamp)
                        put("totalAmount", t.totalAmount)
                        put("discountAmount", t.discountAmount)
                        put("cashPaid", t.cashPaid)
                        put("changeAmount", t.changeAmount)
                        put("customerName", t.customerName)
                    }
                    transArr.put(tObj)
                }
                put("transactions", transArr)

                // Transaction Items
                val itemsArr = JSONArray()
                for (ti in transactionItems) {
                    val tiObj = JSONObject().apply {
                        put("id", ti.id)
                        put("transactionId", ti.transactionId)
                        put("productId", ti.productId)
                        put("productName", ti.productName)
                        put("productPrice", ti.productPrice)
                        put("quantity", ti.quantity)
                        put("purchasePrice", ti.purchasePrice)
                    }
                    itemsArr.put(tiObj)
                }
                put("transactionItems", itemsArr)
            }

            val timeStampStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "backup_kasir_$timeStampStr.json"
            val backupFile = File(getBackupDir(context), fileName)

            FileOutputStream(backupFile).use { fos ->
                OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                    writer.write(rootJson.toString(2))
                }
            }

            Result.success(backupFile)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Export JSON content directly to a user chosen SAF document URI (e.g. Downloads or SD Card).
     */
    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        database: AppDatabase,
        storeName: String = "Kasir Pintar"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val productDao = database.productDao()
            val transactionDao = database.transactionDao()

            val products = productDao.getAllProductsList()
            val transactions = transactionDao.getAllTransactionsList()
            val transactionItems = transactionDao.getAllTransactionItemsList()

            val rootJson = JSONObject().apply {
                put("app", "KasirPintarPOS")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("backupDateFormatted", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("id", "ID")).format(Date()))
                put("storeName", storeName)

                val productsArr = JSONArray()
                for (p in products) {
                    productsArr.put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("price", p.price)
                        put("stock", p.stock)
                        put("category", p.category)
                        put("sku", p.sku)
                        put("purchasePrice", p.purchasePrice)
                        put("imageUri", p.imageUri ?: JSONObject.NULL)
                    })
                }
                put("products", productsArr)

                val transArr = JSONArray()
                for (t in transactions) {
                    transArr.put(JSONObject().apply {
                        put("id", t.id)
                        put("timestamp", t.timestamp)
                        put("totalAmount", t.totalAmount)
                        put("discountAmount", t.discountAmount)
                        put("cashPaid", t.cashPaid)
                        put("changeAmount", t.changeAmount)
                        put("customerName", t.customerName)
                    })
                }
                put("transactions", transArr)

                val itemsArr = JSONArray()
                for (ti in transactionItems) {
                    itemsArr.put(JSONObject().apply {
                        put("id", ti.id)
                        put("transactionId", ti.transactionId)
                        put("productId", ti.productId)
                        put("productName", ti.productName)
                        put("productPrice", ti.productPrice)
                        put("quantity", ti.quantity)
                        put("purchasePrice", ti.purchasePrice)
                    })
                }
                put("transactionItems", itemsArr)
            }

            context.contentResolver.openOutputStream(uri)?.use { os ->
                OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                    writer.write(rootJson.toString(2))
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Restore database from JSON file string content.
     */
    suspend fun restoreFromJsonString(
        jsonString: String,
        database: AppDatabase,
        replaceExisting: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val rootJson = JSONObject(jsonString)
            if (!rootJson.has("products") && !rootJson.has("transactions")) {
                return@withContext Result.failure(IllegalArgumentException("Format file backup tidak valid. Data produk / transaksi tidak ditemukan."))
            }

            val productDao = database.productDao()
            val transactionDao = database.transactionDao()

            val productsList = mutableListOf<Product>()
            val productsArr = rootJson.optJSONArray("products") ?: JSONArray()
            for (i in 0 until productsArr.length()) {
                val obj = productsArr.getJSONObject(i)
                val imgUriStr = if (obj.isNull("imageUri")) null else obj.optString("imageUri", null)
                productsList.add(
                    Product(
                        id = obj.optInt("id", 0),
                        name = obj.optString("name", "Produk"),
                        price = obj.optDouble("price", 0.0),
                        stock = obj.optInt("stock", 0),
                        category = obj.optString("category", "Umum"),
                        sku = obj.optString("sku", ""),
                        purchasePrice = obj.optDouble("purchasePrice", 0.0),
                        imageUri = imgUriStr
                    )
                )
            }

            val transList = mutableListOf<Transaction>()
            val transArr = rootJson.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until transArr.length()) {
                val obj = transArr.getJSONObject(i)
                transList.add(
                    Transaction(
                        id = obj.optLong("id", 0L),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        totalAmount = obj.optDouble("totalAmount", 0.0),
                        discountAmount = obj.optDouble("discountAmount", 0.0),
                        cashPaid = obj.optDouble("cashPaid", 0.0),
                        changeAmount = obj.optDouble("changeAmount", 0.0),
                        customerName = obj.optString("customerName", obj.optString("paymentMethod", ""))
                    )
                )
            }

            val itemsList = mutableListOf<TransactionItem>()
            val itemsArr = rootJson.optJSONArray("transactionItems") ?: JSONArray()
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.getJSONObject(i)
                itemsList.add(
                    TransactionItem(
                        id = obj.optLong("id", 0L),
                        transactionId = obj.optLong("transactionId", 0L),
                        productId = obj.optInt("productId", 0),
                        productName = obj.optString("productName", "Item"),
                        productPrice = obj.optDouble("productPrice", 0.0),
                        quantity = obj.optInt("quantity", 1),
                        purchasePrice = obj.optDouble("purchasePrice", 0.0)
                    )
                )
            }

            if (replaceExisting) {
                transactionDao.deleteAllTransactionItems()
                transactionDao.deleteAllTransactions()
                productDao.deleteAllProducts()
            }

            if (productsList.isNotEmpty()) {
                productDao.insertProducts(productsList)
            }
            if (transList.isNotEmpty()) {
                transactionDao.insertTransactions(transList)
            }
            if (itemsList.isNotEmpty()) {
                transactionDao.insertTransactionItems(itemsList)
            }

            val summaryMsg = "Berhasil memulihkan ${productsList.size} produk dan ${transList.size} transaksi."
            Result.success(summaryMsg)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Restore database from a File object.
     */
    suspend fun restoreFromFile(
        file: File,
        database: AppDatabase,
        replaceExisting: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val content = file.readText(Charsets.UTF_8)
            restoreFromJsonString(content, database, replaceExisting)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Restore database from Uri chosen via Document Picker.
     */
    suspend fun restoreFromUri(
        context: Context,
        uri: Uri,
        database: AppDatabase,
        replaceExisting: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stringBuilder = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                InputStreamReader(inputStream, Charsets.UTF_8).use { reader ->
                    reader.forEachLine { line -> stringBuilder.append(line) }
                }
            }
            restoreFromJsonString(stringBuilder.toString(), database, replaceExisting)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * List all saved backup files in internal app storage directory.
     */
    suspend fun getSavedBackupFiles(context: Context): List<BackupFileInfo> = withContext(Dispatchers.IO) {
        val dir = getBackupDir(context)
        val files = dir.listFiles { _, name -> name.endsWith(".json") } ?: emptyArray()

        files.sortedByDescending { it.lastModified() }.map { file ->
            val size = file.length()
            val formattedSize = formatFileSize(size)
            val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(file.lastModified()))

            var prodCount = 0
            var transCount = 0
            try {
                val content = file.readText(Charsets.UTF_8)
                val json = JSONObject(content)
                prodCount = json.optJSONArray("products")?.length() ?: 0
                transCount = json.optJSONArray("transactions")?.length() ?: 0
            } catch (_: Exception) {}

            BackupFileInfo(
                file = file,
                fileName = file.name,
                formattedDate = date,
                fileSizeBytes = size,
                formattedSize = formattedSize,
                productCount = prodCount,
                transactionCount = transCount
            )
        }
    }

    /**
     * Delete a local backup file.
     */
    fun deleteBackupFile(file: File): Boolean {
        return if (file.exists()) file.delete() else false
    }

    /**
     * Share a backup file via Android Share Intent using FileProvider.
     */
    fun shareBackupFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "com.example.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "File Cadangan Data POS Kasir Pintar - ${file.name}")
                putExtra(Intent.EXTRA_TEXT, "File cadangan data produk & transaksi POS Kasir Pintar.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan File Cadangan via"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
            bytes >= 1024 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024f)
            else -> "$bytes B"
        }
    }
}
