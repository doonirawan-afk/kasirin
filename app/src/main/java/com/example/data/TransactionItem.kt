package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transaction_items")
data class TransactionItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val transactionId: Long, // References Transaction.id
    val productId: Int,
    val productName: String,
    val productPrice: Double,
    val quantity: Int,
    val purchasePrice: Double = 0.0
)
