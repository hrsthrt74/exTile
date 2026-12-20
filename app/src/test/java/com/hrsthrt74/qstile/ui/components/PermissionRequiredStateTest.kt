package com.hrsthrt74.qstile.ui.components

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test

/** 模拟授权挂起时关闭或替换弹窗，不依赖动画时长。 */
class PermissionRequiredStateTest {
    @Test fun dismissalCancelsPendingAction() = runBlocking {
        val state = PermissionRequiredState()
        val waiting = CompletableDeferred<Unit>()
        var writes = 0
        state.show {
            waiting.await()
            writes++
            true
        }
        val retry = launch(start = CoroutineStart.UNDISPATCHED) { state.retry() }
        assertTrue(state.isRetrying)
        state.dialog.dismiss()
        waiting.complete(Unit)
        retry.join()
        assertTrue(retry.isCancelled)
        assertFalse(state.isRetrying)
        assertFalse(state.retry())
        assertEquals(0, writes)
    }

    @Test fun lateResultCannotClearNewRequest() = runBlocking {
        val state = PermissionRequiredState()
        val old = CompletableDeferred<Unit>()
        val next = CompletableDeferred<Unit>()
        state.show {
            // 模拟外部服务无法立即中断，晚于新弹窗返回。
            withContext(NonCancellable) { old.await() }
            true
        }
        val first = launch(start = CoroutineStart.UNDISPATCHED) { state.retry() }
        state.show {
            next.await()
            false
        }
        val second = launch(start = CoroutineStart.UNDISPATCHED) { assertFalse(state.retry()) }
        old.complete(Unit)
        first.join()
        assertTrue(first.isCancelled)
        assertTrue(state.isRetrying)
        next.complete(Unit)
        second.join()
        assertFalse(state.isRetrying)
        assertTrue(state.dialog.show)
    }

    @Test fun onlySuccessConsumesAction() = runBlocking {
        val state = PermissionRequiredState()
        var attempts = 0
        state.show { ++attempts == 2 }
        assertFalse(state.retry())
        assertTrue(state.retry())
        assertFalse(state.retry())
        assertEquals(2, attempts)
    }
}
