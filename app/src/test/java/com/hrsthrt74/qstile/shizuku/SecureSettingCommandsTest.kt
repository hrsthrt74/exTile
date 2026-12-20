package com.hrsthrt74.qstile.shizuku

import com.hrsthrt74.qstile.root.RootSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** 验证两条通道的输出约定，特别区分 null、"null" 与空字符串。 */
class SecureSettingCommandsTest {
    @Test fun missingSettingIsNotAPermissionFailure() = runBlocking {
        val commands = SecureSettingCommands({ "null" }, { _, _ -> error("无需申请 Root") })
        assertNull(commands.read("wordless_mode", true))
        assertNull(commands.read("sysui_qs_tiles", true))
    }

    @Test fun emptyOutputIsASuccessfulWrite() = runBlocking {
        val commands = SecureSettingCommands({ "" }, { _, _ -> error("不能重复写入") })
        assertTrue(commands.write("wordless_mode", "0", true))
    }

    @Test fun nullOrErrorFallsBackWithOriginalProbePolicy() = runBlocking {
        for (failure in listOf(null, "ERROR: unavailable")) {
            val calls = mutableListOf<Boolean>()
            val commands = SecureSettingCommands({ failure }, { _, allowed ->
                calls += allowed
                if (allowed) "" else null
            })
            assertFalse(commands.write("wordless_mode", "0", false))
            assertTrue(commands.write("wordless_mode", "0", true))
            assertEquals(listOf(false, true), calls)
        }
    }

    @Test fun retryProbesOnlyIfShizukuActuallyFails() = runBlocking {
        var granted = false
        var probes = 0
        val session = RootSession {
            if (it == "id -u") {
                probes++
                if (granted) "0" else "ERROR"
            } else "wifi,bt"
        }
        var response = "ERROR: unavailable"
        val commands = SecureSettingCommands({ response }, session::execute)
        assertNull(commands.read("sysui_qs_tiles", true))
        granted = true
        session.invalidateDenial()
        response = "wifi"
        assertEquals("wifi", commands.read("sysui_qs_tiles", true))
        assertEquals(1, probes)
        response = "ERROR: unavailable"
        assertEquals("wifi,bt", commands.read("sysui_qs_tiles", true))
        assertEquals(2, probes)
    }

    @Test fun tileListIsOneQuotedArgumentOnBothChannels() = runBlocking {
        val calls = mutableListOf<String>()
        val commands = SecureSettingCommands(
            shizuku = { command ->
                calls.add(command)
                null
            },
            root = { command, _ ->
                calls.add(command)
                ""
            },
        )
        // 同时覆盖第三方磁贴、空格、单引号、美元符号以及空值。
        val tiles = "wifi,custom(com.demo/.Service),a b,o'h,\$x,edit"
        assertTrue(commands.write("sysui_qs_tiles", tiles, true))
        val expected = "settings put secure 'sysui_qs_tiles' 'wifi,custom(com.demo/.Service),a b,o'\\''h,\$x,edit'"
        assertEquals(listOf(expected, expected), calls)
        calls.clear()
        assertTrue(commands.write("key", "", true))
        assertEquals("settings put secure 'key' ''", calls.first())
    }
}
