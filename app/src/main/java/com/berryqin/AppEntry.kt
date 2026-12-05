package com.berryqin

import android.content.Intent
import android.graphics.drawable.Drawable

data class AppEntry(
    val title: String,
    val packageName: String,
    val launchIntent: Intent,
    val icon: Drawable
)
