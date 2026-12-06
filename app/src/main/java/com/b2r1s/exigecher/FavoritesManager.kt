package com.b2r1s.exigecher

import android.content.Context
import android.content.SharedPreferences

class FavoritesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("exigecher_favorites", Context.MODE_PRIVATE)

    fun getFavorite(slotIndex: Int): Pair<String, String>? {
        val pkg = prefs.getString("fav_pkg_$slotIndex", null)
        val cls = prefs.getString("fav_cls_$slotIndex", null)
        return if (!pkg.isNullOrEmpty() && !cls.isNullOrEmpty()) {
            Pair(pkg, cls)
        } else {
            null
        }
    }

    fun setFavorite(slotIndex: Int, packageName: String, activityName: String) {
        prefs.edit()
            .putString("fav_pkg_$slotIndex", packageName)
            .putString("fav_cls_$slotIndex", activityName)
            .commit()
    }

    fun clearFavorite(slotIndex: Int) {
        prefs.edit()
            .remove("fav_pkg_$slotIndex")
            .remove("fav_cls_$slotIndex")
            .apply()
    }

    fun initializeDefaultsIfFirstRun(installedApps: List<AppInfo>) {
        if (prefs.getBoolean("has_initialized_defaults", false)) return

        val slotCategoryMap = mapOf(
            0 to listOf("dialer", "phone"),
            1 to listOf("messaging", "mms", "chat", "sms"),
            2 to listOf("chrome", "browser"),
            3 to listOf("camera")
        )

        for ((slot, keywords) in slotCategoryMap) {
            if (getFavorite(slot) == null) {
                val match = installedApps.firstOrNull { app ->
                    keywords.any { keyword ->
                        app.packageName.lowercase().contains(keyword) ||
                                app.label.lowercase().contains(keyword)
                    }
                }
                if (match != null) {
                    setFavorite(slot, match.packageName, match.activityName)
                }
            }
        }

        prefs.edit().putBoolean("has_initialized_defaults", true).apply()
    }
}
