package com.example.data

import android.graphics.drawable.Drawable

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isAppBlocked: Boolean,
    val isInternetBlocked: Boolean
)
