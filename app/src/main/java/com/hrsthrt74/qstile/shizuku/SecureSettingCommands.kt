package com.hrsthrt74.qstile.shizuku

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** 两条特权通道都由 shell 解释。把键和值分别作为单个参数传入，保留括号、空串和引号。 */
internal class SecureSettingCommands(
    private val shizuku: suspend (String) -> String?,
    private val root: suspend (String, Boolean) -> String?,
) {
    private fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    // 命令返回空串或字面量 "null" 都说明执行成功，仅通道失败才继续向下尝试。
    private suspend fun execute(command: String, allowRootProbe: Boolean): String? {
        val output = shizuku(command)
        if (output != null && !output.startsWith("ERROR")) return output
        currentCoroutineContext().ensureActive()
        return root(command, allowRootProbe)?.takeUnless { it.startsWith("ERROR") }
    }

    suspend fun read(key: String, allowRootProbe: Boolean): String? =
        execute("settings get secure ${quote(key)}", allowRootProbe)?.takeUnless { it == "null" }

    suspend fun write(key: String, value: String, allowRootProbe: Boolean): Boolean =
        execute("settings put secure ${quote(key)} ${quote(value)}", allowRootProbe) != null
}
