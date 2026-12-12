package com.hrsthrt74.qstile.shizuku

import android.content.Context
import android.content.Intent
import android.os.Build
import com.hrsthrt74.qstile.AppLog
import com.hrsthrt74.qstile.root.RootHelper

/**
 * 特权通道的「可用性」判定与外部跳转入口。
 *
 * 本应用写系统设置有三条互不替代的通道：
 * 1. 应用自己持有 `WRITE_SECURE_SETTINGS`（用户用 adb 或权限卡授权过）——最稳，Shizuku 可有可无；
 * 2. Shizuku 已运行且已授权本应用——用它执行 `settings put` 等 shell 命令；
 * 3. Root (su)——兜底通道，可用性只在用户主动点「Root 授权」时探测并缓存。
 *
 * 各业务失败时只有一条判断要问：**「现在到底还有没有通道可用」**——
 * - 没有任何通道 → 说明是权限问题，弹「需要权限」弹窗引导用户去授权并重试；
 * - 还有通道 → 说明是别的故障（绑定超时、系统拒绝等），保留原有的失败 Toast。
 *
 * 这样失败提示不会撒谎：有权限却提示「需要权限」比不提示更糟。
 *
 * @see com.hrsthrt74.qstile.ui.components.PermissionRequiredDialog
 */
object Privilege {

    private const val TAG = "Privilege"

    /**
     * 当前是否**至少有一条**可用的特权通道。
     *
     * 三个判断都是轻量的：前两个是本地权限位与 Shizuku binder ping，
     * 第三个只读 [RootHelper] 的会话级缓存（`probe = false` 语义），
     * **不会**执行 su、不会弹 Magisk 等管理器的授权框——失败提示这种时机不适合打扰用户。
     *
     * **WRITE_SECURE_SETTINGS 只在 Android 13 上算独立通道**：
     * Android 14 起系统会按 targetSdkVersion 屏蔽 `sysui_qs_tiles` 的直接读写
     * （本应用 targetSdk=36），此时权限位即使是 granted，`Settings.Secure.getString`
     * 依然抛 SecurityException。真机上「有权限 + 没开 Shizuku」时创造模式报
     * 「读取系统磁贴配置失败」，就是因为早先把这个权限位当成了可用通道。
     *
     * @param context Context
     * @return true 表示有通道可用；false 表示三条通道当前都不可用
     */
    fun hasAnyChannel(context: Context): Boolean {
        // 1. Shizuku：必须「运行中 + 已授权」才算可用（只运行但没授权执行不了命令）
        if (ShizukuHelper.isShizukuRunning() && ShizukuHelper.checkPermission()) return true
        // 2. Root：只读缓存，未探测过视为不可用（探测只在权限卡「Root 授权」点击时发生）
        if (RootHelper.cachedRootAvailability() == true) return true
        // 3. 应用自身权限：仅在系统不做 targetSdk 限制的 Android 13 上等价于可用通道。
        //    Android 14+ 上它读不到 sysui_qs_tiles，不能当成「还有别的办法」，
        //    否则失败提示会退化成一句误导人的 Toast，而不是引导用户去开 Shizuku。
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            ShizukuHelper.hasWriteSecureSettingsPermission(context)
    }

    /**
     * Shizuku 是否已安装。
     *
     * 注意只认官方包名：市面上已有多个 Shizuku 实现（分叉），包名不同就无法拉起，
     * 因此「需要权限」弹窗在未安装时**直接不显示**「打开 Shizuku」按钮，
     * 避免把用户引向一个装不上的官方版本。
     *
     * @param context Context
     */
    fun isShizukuInstalled(context: Context): Boolean = ShizukuHelper.isShizukuInstalled(context)

    /**
     * 打开 Shizuku 应用（让用户去启动服务 / 授予本应用权限）。
     *
     * 调用方需先确认 [isShizukuInstalled]；未安装时本方法返回 false（不会打开任何下载页）。
     *
     * @param context Context（Activity 上下文最佳；application 上下文也能拉起，已加 NEW_TASK）
     * @return 是否成功发起跳转
     */
    fun openShizuku(context: Context): Boolean {
        val launchIntent: Intent = context.packageManager
            .getLaunchIntentForPackage(ShizukuHelper.SHIZUKU_PACKAGE)
            ?: run {
                AppLog.w(TAG, "openShizuku failed: launch intent not found")
                return false
            }
        return runCatching {
            // application 上下文启动 Activity 必须带 NEW_TASK，Activity 上下文带了也无害
            context.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            AppLog.e(TAG, "openShizuku failed", it)
        }.isSuccess
    }
}
