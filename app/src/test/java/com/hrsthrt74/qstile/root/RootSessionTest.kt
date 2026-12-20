package com.hrsthrt74.qstile.root

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test

/** 用内存中的命令替身验证缓存和取消逻辑，不需要设备或真实 su。 */
class RootSessionTest {
    @Test fun coldBackgroundDoesNotProbe() = runBlocking {
        val session = RootSession { error("后台不应调用 su") }
        assertNull(session.execute("read", allowProbe = false))
        assertNull(session.execute("write", allowProbe = false))
        assertNull(session.cached)
    }

    @Test fun concurrentRequestsShareFirstProbe() = runBlocking {
        val release = CompletableDeferred<Unit>()
        val calls = mutableListOf<String>()
        val session = RootSession { command ->
            calls += command
            if (command == "id -u") {
                release.await()
                "0"
            } else "ok"
        }
        // 先让所有协程进入等待，再放行首个探测。
        val requests = List(20) {
            async(start = CoroutineStart.UNDISPATCHED) { session.execute("read", allowProbe = true) }
        }
        assertEquals(listOf("id -u"), calls)
        release.complete(Unit)
        assertTrue(requests.awaitAll().all { it == "ok" })
        assertEquals(1, calls.count { it == "id -u" })
        assertEquals(20, calls.count { it == "read" })
    }

    @Test fun manualRefreshOverridesDenial() = runBlocking {
        var uid = "1000"
        val session = RootSession { if (it == "id -u") uid else "ok" }
        assertNull(session.execute("read", true))
        uid = "0"
        assertNull(session.execute("read", true))
        assertTrue(session.refresh())
        assertEquals("ok", session.execute("read", false))
    }

    @Test fun failedCommandIsNotReplayedAndRevocationIsCached() = runBlocking {
        val commands = mutableListOf<String>()
        var granted = true
        val session = RootSession {
            commands += it
            if (it == "id -u" && granted) "0" else "ERROR: denied"
        }
        assertEquals("ERROR: denied", session.execute("write", true))
        assertEquals(listOf("id -u", "write", "id -u"), commands)
        assertEquals(true, session.cached)
        granted = false
        assertEquals("ERROR: denied", session.execute("read", true))
        assertEquals(false, session.cached)
        assertNull(session.execute("read", true))
        assertEquals(5, commands.size)
    }

    @Test fun passiveFailureDoesNotReprobe() = runBlocking {
        val commands = mutableListOf<String>()
        val session = RootSession {
            commands += it
            if (it == "id -u") "0" else null
        }
        assertTrue(session.refresh())
        assertNull(session.execute("write", false))
        assertNull(session.execute("write", false))
        assertEquals(listOf("id -u", "write"), commands)
        assertNull(session.cached)
    }

    @Test fun cancelledProbeDoesNotRunPendingWriteOrCacheFailure() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val session = RootSession {
            check(it == "id -u")
            started.complete(Unit)
            awaitCancellation()
        }
        val request = launch { session.execute("write", true) }
        started.await()
        request.cancelAndJoin()
        assertNull(session.cached)
    }

    @Test fun lateGrantAfterCancellationCannotStartWrite() = runBlocking {
        val grant = CompletableDeferred<String>()
        val calls = mutableListOf<String>()
        val session = RootSession {
            calls += it
            // 授权管理器可能不响应取消，仍然回传成功。
            withContext(NonCancellable) { grant.await() }
        }
        val request = launch(start = CoroutineStart.UNDISPATCHED) { session.execute("write", true) }
        request.cancel()
        grant.complete("0")
        request.join()
        assertEquals(listOf("id -u"), calls)
        assertNull(session.cached)
    }

    @Test fun olderFailureDoesNotInvalidateNewerGrant() = runBlocking {
        val failure = CompletableDeferred<String>()
        val session = RootSession { if (it == "id -u") "0" else failure.await() }
        assertTrue(session.refresh())
        val previous = async(start = CoroutineStart.UNDISPATCHED) { session.execute("write", false) }
        assertTrue(session.refresh())
        failure.complete("ERROR")
        assertEquals("ERROR", previous.await())
        assertEquals(true, session.cached)
    }
}
