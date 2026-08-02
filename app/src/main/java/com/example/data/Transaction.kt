package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val totalAmount: Double,
    val cashPaid: Double,
    val changeAmount: Double,
    val discountAmount: Double = 0.0,
    val customerName: String = ""
)
