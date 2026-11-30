package com.renqingshigu.app.reminder

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import java.util.Locale

object ReminderPermissions {

    fun notificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        return alarmManager.canScheduleExactAlarms()
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            openAppDetails(context)
            return
        }
        val intent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent)
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent)
    }

    /**
     * 国产 ROM 的路径差异很大，这里只给品牌相关的大致步骤，
     * 不直接跳转厂商隐藏页面（版本一变就容易失效）。
     */
    fun backgroundGuidance(): Pair<String, List<String>> {
        val brand = (Build.MANUFACTURER + " " + Build.BRAND).lowercase(Locale.ROOT)
        return when {
            "oppo" in brand || "oneplus" in brand || "realme" in brand -> {
                "ColorOS / OxygenOS" to listOf(
                    "设置 → 电池 → 应用耗电管理 → 人情世故簿 → 允许后台运行",
                    "设置 → 通知与状态栏 → 通知管理 → 人情世故簿 → 允许通知",
                    "最近任务里下拉应用卡片，选择「锁定」"
                )
            }

            "vivo" in brand || "iqoo" in brand -> {
                "OriginOS" to listOf(
                    "设置 → 电池 → 后台耗电管理 → 允许后台高耗电",
                    "i 管家 → 应用管理 → 权限管理 → 自启动 → 允许",
                    "设置 → 通知与状态栏 → 应用通知管理 → 人情世故簿 → 允许"
                )
            }

            "honor" in brand || "huawei" in brand -> {
                "MagicOS / HarmonyOS" to listOf(
                    "设置 → 电池 → 启动管理 → 人情世故簿 → 手动管理",
                    "打开「自启动」「关联启动」「后台活动」",
                    "设置 → 通知 → 应用通知 → 人情世故簿 → 允许"
                )
            }

            "xiaomi" in brand || "redmi" in brand -> {
                "HyperOS / MIUI" to listOf(
                    "设置 → 应用设置 → 应用管理 → 人情世故簿 → 权限管理 → 自启动",
                    "省电策略 → 无限制",
                    "设置 → 通知与控制中心 → 应用通知 → 人情世故簿 → 允许"
                )
            }

            else -> {
                "Android" to listOf(
                    "允许通知，并在电池设置中允许应用后台运行",
                    "如果系统有「自启动」开关，请一并允许",
                    "不同品牌的路径可能不同，可在系统设置中搜索应用名称"
                )
            }
        }
    }

    private fun startSafely(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { openAppDetailsFallback(context) }
    }

    private fun openAppDetailsFallback(context: Context) {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}
