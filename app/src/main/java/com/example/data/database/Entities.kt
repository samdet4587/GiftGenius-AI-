package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "saved_gifts")
data class SavedGift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val price: String,
    val occasion: String = "",
    val relationship: String = "",
    val storeLink: String = "",
    val coupon: String = "",
    val imageUrl: String = "",
    val timestamp: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "gift_reminders")
data class GiftReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val personName: String,
    val relationship: String,
    val dateString: String, // format YYYY-MM-DD
    val occasion: String,
    val notes: String = "",
    val isEnabled: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
