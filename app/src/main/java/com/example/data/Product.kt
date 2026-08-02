package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Double,
    val stock: Int,
    val category: String,
    val sku: String = "",
    val purchasePrice: Double = 0.0,
    val imageUri: String? = null
)
