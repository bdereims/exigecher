package com.b2r1s.exigecher

import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    var icon: Drawable? = null
)
