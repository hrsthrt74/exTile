package com.hrsthrt74.qstile.root

import android.content.Context
import com.hrsthrt74.qstile.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Root (su) 特权命令执行通道，作为 Shizuku 的替代方案。
 *
 * 与 [com.hrsthrt74.qstile.shizuku.SecureSettingsHelper] 的命令执行约定保持一致：
 * - 命令成功时返回 stdout（可能为空串）；
 * - 失败时返回以 "ERROR" 开头的字符串（或 null 表示通道完全不可用）；
 * - 调用方以「输出非 null 且不以 "ERROR" 开头」判定成功。
 *
 * 设计要点：
 * - **会话级缓存**：首次需要 Root 时执行 `su -c "id -u"`，缓存结果以避免重复弹框。
 * - **超时控制**：管理器授权对话框会阻塞 su 进程退出，统一 30 秒超时（覆盖用户慢慢掏手机
 *   点「允许」的场景），超时强制结束进程并视为不可用。
 */
object RootHelper {
    private const val TAG = "RootHelper"

    /** 单条命令的执行超时（秒）。管理器授权弹框会阻塞进程退出，需要留足用户响应时间 */
    private const val COMMAND_TIMEOUT_SECONDS = 30L

    /** Root 可用性检测结果（会话级缓存）：null = 尚未检测过 */
    @Volatile
    private var cachedResult: Boolean? = null

    /** 只串行化探测，普通磁贴读写无需等待其他业务命令执行完毕。 */
    private val probeMutex = Mutex()

    /** 仅供界面同步查询，null 表示本进程尚未探测，读取缓存不会触发授权。 */
    fun cachedRootAvailability(): Boolean? = cachedResult

    /**
     * 首次使用时验证 su 的实际身份。常规调用复用成功和失败结果，
     * 用户主动授权或重试时通过 forceRefresh 重新确认管理器中的授权变化。
     */
    suspend fun isRootAvailable(forceRefresh: Boolean = false): Boolean = probeMutex.withLock {
        // 等待中的调用必须在拿到锁后读取缓存，避免并发首次访问反复请求授权。
        if (!forceRefresh) cachedResult?.let { return@withLock it }

        // 直接执行底层命令，避免递归进入需要检查权限的业务入口。
        val available = executeSafely("id -u") == "0"
        cachedResult = available
        AppLog.d(TAG, "isRootAvailable probe result: $available")
        available
    }

    /**
     * 业务命令只执行一次。非零退出码也可能来自 settings 或 pm 本身，
     * 因此失败时单独验证身份，保留原始错误供调用方判断。
     */
    suspend fun executeCommand(command: String): String? {
        if (!isRootAvailable()) return null
        val result = executeSafely(command)
        if (result == null || result.startsWith("ERROR")) {
            isRootAvailable(forceRefresh = true)
        }
        return result
    }

    /** su 缺失或进程启动失败时记录原因，协程取消仍由调用方处理。 */
    private suspend fun executeSafely(command: String): String? = withContext(Dispatchers.IO) {
        try {
            executeCommandInternal(command)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.e(TAG, "executeCommand failed: $command", error)
            null
        }
    }

    /**
     * 以 Root 执行 `pm grant`，为本应用授予 WRITE_SECURE_SETTINGS。
     * 与 [com.hrsthrt74.qstile.shizuku.ShizukuHelper.grantWriteSecureSettings] 对齐：
     * 同样的命令、同样的成功判定，仅执行通道不同（su 而非 Shizuku shell）。
     *
     * @return true 表示授权成功
     */
    suspend fun grantWriteSecureSettings(context: Context): Boolean {
        val command = "pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
        val result = executeCommand(command)
        AppLog.d(TAG, "grantWriteSecureSettings result: $result")
        // pm grant 成功时 shell 无输出（空串也算成功），失败时以 "ERROR" 开头
        return result != null && !result.startsWith("ERROR")
    }

    /**
     * 实际执行 su 命令的内部实现（须在 IO 线程调用）。
     * @return 命令 stdout；命令失败返回 "ERROR: <stderr>"；超时返回 "ERROR: timeout"
     */
    private fun executeCommandInternal(command: String): String? {
        val process = ProcessBuilder("su", "-c", command).start()
        try {
            // 先等进程退出（带超时）：管理器授权弹框场景下进程会一直挂起，
            // 超时则强制结束并按失败处理；进程已退出后读流不会阻塞
            val exited = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!exited) {
                process.destroyForcibly()
                AppLog.w(TAG, "executeCommand timeout: $command")
                return "ERROR: timeout"
            }
            val output = process.inputStream.bufferedReader().readText().trim()
            val error = process.errorStream.bufferedReader().readText().trim()
            AppLog.d(TAG, "executeCommand($command): $output")
            if (error.isNotEmpty()) {
                AppLog.e(TAG, "Command error: $error")
            }
            // 与 CommandService 的返回约定一致：退出码非 0 时把 stderr 以 "ERROR" 前缀带回
            return if (process.exitValue() == 0) output else "ERROR: $error"
        } finally {
            process.destroy()
        }
    }
}
