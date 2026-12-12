package com.hrsthrt74.qstile

import android.app.Application
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.data.log.LogStore
import com.microsoft.clarity.Clarity
import com.microsoft.clarity.ClarityConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 自定义 Application 类。
 *
 * 主要职责：
 * - 装配日志管线（日志落盘 + 崩溃捕获 + 调试日志开关订阅）
 * - 管理 MS Clarity 的生命周期初始化
 * - 根据用户隐私同意状态决定是否启用 Clarity
 *
 * **日志管线的装配顺序有意如此，均为关键路径**：
 * 1. `LogStore` 单例创建 + writer 线程启动——后续所有日志先入队，线程没启动也不会丢；
 * 2. `AppLog.sink` 接通——从此 AppLog 的每条日志都会尝试落盘；
 * 3. `CrashHandler.install`——兜住包括启动阶段在内的一切未捕获异常；
 * 4. 订阅「调试日志」开关——DataStore 读出后写入 AppLog，进程内即时生效。
 *
 * 之所以把日志放在 Application 而不是 MainActivity：
 * 崩溃可能发生在 MainActivity 之前的任何阶段（Application / 首个 Activity 创建），
 * 而本项目还有两类「根本不开界面」的入口——QS 磁贴服务（ExTileService，控制中心里点磁贴
 * 直接进本进程）与长按跳转的幽灵 Activity。挂在 Activity 上会漏掉这些路径上的崩溃，
 * 而这恰恰是用户最需要被记录的。
 *
 * Clarity 初始化策略：
 * - 默认不初始化（保护用户隐私）
 * - 仅在用户明确同意隐私政策后才初始化
 * - 仅在前台启动时初始化，后台 TileService 启动时不初始化
 * - 用户撤销同意后，需要重启应用才能停止数据收集（Clarity SDK 限制）
 *
 * 注意：本类越轻越好，严禁在这里做耗时初始化（会影响冷启动）。
 */
class ExTileApplication : Application() {
    /** Application 级别的协程作用域，用于 DataStore 读写 */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Clarity 是否已初始化的标志，避免重复初始化 */
    private var clarityInitialized = false

    companion object {
        private const val TAG = "ExTileApplication"
        /** MS Clarity 项目 ID */
        private const val CLARITY_PROJECT_ID = "y2ktagi3yy"
    }

    override fun onCreate() {
        super.onCreate()

        // ===== 1) 日志存储：单例 + writer 线程启动（内部含启动时的过期日志清理）=====
        val logStore = LogStore.get(this)
        logStore.start()

        // ===== 2) 接通日志落盘：AppLog 保持零依赖，落盘实现在 LogStore =====
        // 此后（含下面所有初始化）的日志都会被异步写入 files/logs/
        AppLog.sink = logStore::enqueue

        // ===== 3) 崩溃捕获：必须早于一切业务初始化，兜住启动阶段崩溃 =====
        // 注意顺序：先接 sink 再装 handler，崩溃时才能把队列里已有的日志一并冲刷进文件
        CrashHandler.install(this, logStore)

        AppLog.d(TAG, "Application 初始化完成，日志管线已接通")

        // ===== 4) 订阅「调试日志」开关（DataStore）=====
        // collect 首帧就会发出当前值（debug 包默认开、release 包默认关），冷启动无需等待。
        // runCatching 兜住 DataStore 读取异常，绝不能让初始化协程炸掉进程。
        applicationScope.launch {
            runCatching {
                ConfigRepository.getDebugLoggingFlow(this@ExTileApplication).collect { enabled ->
                    AppLog.debugEnabled = enabled
                }
            }.onFailure { error ->
                // 走 AppLog.w 而不是 e：落盘不一定已接通（collect 失败通常意味着 DataStore 损坏），
                // 至少保证 Logcat 有据可查
                AppLog.w(TAG, "订阅「调试日志」开关失败", error)
            }
        }

        // 不自动初始化 Clarity，由 MainActivity 负责前台初始化
    }

    /**
     * 检查用户隐私同意状态，如果已同意则初始化 Clarity。
     * 此方法是幂等的，多次调用不会重复初始化。
     * 使用协程读取 DataStore，不阻塞主线程。
     */
    fun initClarityIfNeeded() {
        if (clarityInitialized) return

        applicationScope.launch {
            val consent = ConfigRepository.getClarityConsent(this@ExTileApplication)
            if (consent) {
                initClarity()
            }
        }
    }

    /**
     * 初始化 MS Clarity SDK。
     * 此方法是幂等的，多次调用不会重复初始化。
     */
    fun initClarity() {
        if (clarityInitialized) return

        try {
            val config = ClarityConfig(
                projectId = CLARITY_PROJECT_ID
            )
            Clarity.initialize(applicationContext, config)
            clarityInitialized = true
            AppLog.d(TAG, "MS Clarity 初始化成功")
        } catch (e: Exception) {
            AppLog.e(TAG, "MS Clarity 初始化失败", e)
        }
    }

    /**
     * 上传自定义统计数据到 Clarity。
     * 只在前台时调用，后台不调用。
     *
     * 统计口径已从「展开 / 收起两个计数器」合并为单一的「使用次数」，
     * 因此这里只上传一个标签 `total_usage`（旧的 `total_expand` / `total_collapse` 不再写入）。
     *
     * @param usageCount 本地累计使用次数
     */
    fun sendStatsToClarity(usageCount: Long) {
        if (!clarityInitialized) return

        try {
            Clarity.setCustomTag("total_usage", usageCount.toString())
            AppLog.d(TAG, "统计数据已上传到 Clarity: usage=$usageCount")
        } catch (e: Exception) {
            AppLog.e(TAG, "上传统计数据到 Clarity 失败", e)
        }
    }

    /**
     * 停止 MS Clarity 数据收集。
     * 注意：Clarity SDK 不支持运行时停止，此方法主要用于状态标记。
     * 用户撤销同意后，需要重启应用才能完全停止数据收集。
     */
    fun shutdownClarity() {
        // Clarity SDK 目前没有提供运行时停止的 API
        // 标记状态，提醒用户重启应用
        clarityInitialized = false
        AppLog.d(TAG, "MS Clarity 已标记为停止状态，需要重启应用才能完全停止数据收集")
    }
}
