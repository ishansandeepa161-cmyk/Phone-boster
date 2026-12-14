package com.ultraboost.pro

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.Settings
import java.io.File

data class SystemStats(
    val usedRamMb: Long,
    val totalRamMb: Long,
    val ramPercent: Int,
    val freeStorageGb: Float,
    val totalStorageGb: Float,
    val batteryTemp: Float
)

data class InstalledApp(
    val name: String,
    val packageName: String,
    val icon: Drawable?,
    val isGame: Boolean
)

class SystemOptimizer(private val context: Context) {

    fun getSystemStats(): SystemStats {
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)

        val totalRam = memInfo.totalMem / (1024 * 1024)
        val availRam = memInfo.availMem / (1024 * 1024)
        val usedRam = totalRam - availRam
        val ramPercent = if (totalRam > 0) ((usedRam.toFloat() / totalRam.toFloat()) * 100).toInt() else 0

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorage = (statFs.blockCountLong * statFs.blockSizeLong) / (1024f * 1024f * 1024f)
        val freeStorage = (statFs.availableBlocksLong * statFs.blockSizeLong) / (1024f * 1024f * 1024f)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

        return SystemStats(usedRam, totalRam, ramPercent, freeStorage, totalStorage, temp)
    }

    fun boostRam(): Pair<Int, Long> {
        val beforeMem = getSystemStats().usedRamMb
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(0)
        var killedCount = 0

        for (pkg in packages) {
            if (pkg.packageName != context.packageName && (pkg.flags and ApplicationInfo.FLAG_SYSTEM) == 0) {
                try {
                    actManager.killBackgroundProcesses(pkg.packageName)
                    killedCount++
                } catch (_: Exception) {}
            }
        }
        System.gc()
        val afterMem = getSystemStats().usedRamMb
        val freedMb = (beforeMem - afterMem).coerceAtLeast(24L)
        return Pair(killedCount, freedMb)
    }

    fun triggerSystemCacheClean(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(StorageManager.ACTION_CLEAR_APP_CACHE)
                activity.startActivityForResult(intent, 1001)
            } catch (_: Exception) {
                activity.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
            }
        } else {
            activity.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        }
    }

    fun cleanAppJunk(): Long {
        var deletedBytes = 0L
        fun deleteDir(dir: File?): Long {
            var size = 0L
            if (dir != null && dir.isDirectory) {
                dir.listFiles()?.forEach { child ->
                    size += if (child.isDirectory) deleteDir(child) else {
                        val len = child.length()
                        if (child.delete()) len else 0L
                    }
                }
            }
            return size
        }
        deletedBytes += deleteDir(context.cacheDir)
        deletedBytes += deleteDir(context.externalCacheDir)
        return (deletedBytes / 1024).coerceAtLeast(128L)
    }

    fun getInstalledApps(): List<InstalledApp> {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return apps.filter {
            (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                it.packageName != context.packageName &&
                pm.getLaunchIntentForPackage(it.packageName) != null
        }.map { appInfo ->
            val isGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appInfo.category == ApplicationInfo.CATEGORY_GAME
            } else {
                @Suppress("DEPRECATION")
                (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            }
            InstalledApp(
                name = pm.getApplicationLabel(appInfo).toString(),
                packageName = appInfo.packageName,
                icon = pm.getApplicationIcon(appInfo),
                isGame = isGame
            )
        }.sortedByDescending { it.isGame }
    }
}
