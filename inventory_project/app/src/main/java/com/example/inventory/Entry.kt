package com.example.inventory

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stock: String,
    val supplier: String,
    val bags: Int,
    val price: Double,
    val timestamp: Long = System.currentTimeMillis()
)
