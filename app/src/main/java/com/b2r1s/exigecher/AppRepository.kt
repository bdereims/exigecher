package com.b2r1s.exigecher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.collection.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val iconCache = LruCache<String, Drawable>(100)

    suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfoList = packageManager.queryIntentActivities(launcherIntent, 0)
        val ownPackageName = context.packageName

        val apps = mutableListOf<AppInfo>()
        for (resolveInfo in resolveInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            if (packageName == ownPackageName) continue

            val label = resolveInfo.loadLabel(packageManager).toString()
            val activityName = resolveInfo.activityInfo.name
            val iconKey = "$packageName/$activityName"

            var icon = iconCache.get(iconKey)
            if (icon == null) {
                icon = resolveInfo.loadIcon(packageManager)
                if (icon != null) {
                    iconCache.put(iconKey, icon)
                }
            }

            apps.add(AppInfo(label, packageName, activityName, icon))
        }

        apps.sortBy { it.label.lowercase() }
        apps
    }

    fun getAppIcon(packageName: String, activityName: String): Drawable? {
        val iconKey = "$packageName/$activityName"
        val cached = iconCache.get(iconKey)
        if (cached != null) return cached

        return try {
            val intent = Intent().apply {
                setClassName(packageName, activityName)
            }
            val resolveInfo = packageManager.resolveActivity(intent, 0)
            val icon = resolveInfo?.loadIcon(packageManager)
            if (icon != null) {
                iconCache.put(iconKey, icon)
            }
            icon
        } catch (e: Exception) {
            null
        }
    }
}
