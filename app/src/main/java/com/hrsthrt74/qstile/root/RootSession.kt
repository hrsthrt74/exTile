package com.hrsthrt74.qstile.root

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 只串行化身份探测。每次探测生成独立结果，避免过期命令覆盖后来的授权。 */
internal class RootSession(private val runCommand: suspend (String) -> String?) {
    private class Probe(val granted: Boolean)
    private val mutex = Mutex()

    @Volatile
    private var probe: Probe? = null
    val cached: Boolean? get() = probe?.granted

    // 调用者已持锁。被取消的授权请求不得更新缓存。
    private suspend fun checkIdentity(): Probe {
        val granted = runCommand("id -u") == "0"
        currentCoroutineContext().ensureActive()
        return Probe(granted).also { probe = it }
    }

    /** 用户主动授权时跳过旧缓存。 */
    suspend fun refresh(): Boolean = mutex.withLock { checkIdentity().granted }

    /** 重试只作废拒绝记录，真正用到 Root 时才探测，避免抢在系统 API 和 Shizuku 前面弹框。 */
    suspend fun invalidateDenial() {
        if (cached != false) return
        mutex.withLock {
            if (cached == false) probe = null
        }
    }

    /** 被动刷新和后台任务仅复用本进程已验证的授权，绝不主动探测。 */
    suspend fun execute(command: String, allowProbe: Boolean): String? {
        val permission = if (allowProbe) {
            mutex.withLock { probe ?: checkIdentity() }
        } else {
            probe ?: return null
        }
        if (!permission.granted) return null
        currentCoroutineContext().ensureActive()
        val result = runCommand(command)
        // 失败可能只是命令本身出错。主动请求重新验明身份，静默任务只清缓存，均不重放写入。
        if (result == null || result.startsWith("ERROR")) {
            mutex.withLock {
                if (probe === permission) {
                    if (allowProbe) {
                        checkIdentity()
                    } else {
                        probe = null
                    }
                }
            }
        }
        return result
    }
}
