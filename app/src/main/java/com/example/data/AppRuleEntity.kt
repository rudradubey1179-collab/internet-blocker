package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey
    val packageName: String,
    val isAppBlocked: Boolean = false,
    val isInternetBlocked: Boolean = false
)
