package com.hrsthrt74.qstile.ui.screens.settings

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.shizuku.Privilege
import com.hrsthrt74.qstile.ui.components.AppDialog
import com.hrsthrt74.qstile.ui.components.DialogState
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 「从系统导入磁贴」确认 Dialog。
 *
 * 由原 `SettingsScreen` 的页内局部函数 `ImportSystemTilesDialog` 拆分而来：
 * 确认后读取系统 `sysui_qs_tiles` 并写入普通配置，成功弹「已导入」。
 * 创造模式下设置页的这个入口本身就是禁用状态（见 `AdvancedCategoryCard`），所以这里不需要额外判断。
 *
 * 读取失败时分两种情况：
 * - 还有可用的特权通道 → 原来的「无法读取」Toast（说明是别的故障）；
 * - 一条通道都没有 → 等本弹窗关闭后弹「需要权限」，重试就是再导入一次。
 *
 * @param state Dialog 显示状态（由页面 `rememberDialogState()` 创建）
 * @param viewModel 设置页 ViewModel（导入动作在它上面）
 * @param scope 页面级协程作用域。**不要**改用本组件内的 rememberCoroutineScope：
 *        `AppDialog` 在 onConfirm 返回后会立刻关闭，Dialog 内容随之离开组合，
 *        组件内作用域会把 importFromSystem 这个 suspend 调用当场取消。
 * @param onPermissionRequired 请求页面弹出「需要权限」弹窗（参数为「重试」要执行的操作）
 */
@Composable
fun ImportSystemTilesDialog(
    state: DialogState,
    viewModel: SettingsViewModel,
    scope: CoroutineScope,
    onPermissionRequired: (suspend () -> Boolean) -> Unit,
) {
    val context = LocalContext.current
    // 文案在 Composable 上下文预解析，避免在 onConfirm lambda 里读资源（lint: 非配置感知）
    val importedToast = stringResource(R.string.settings_imported_toast)
    val readFailedToast = stringResource(R.string.settings_read_failed_toast)

    /**
     * 确认框是否已经彻底关完（`onDismissed` 之后为 true）。
     *
     * 导入是异步的（Shizuku 绑定可能要几秒），失败结果可能**晚于**关闭动画：
     * - 失败来得早（关动画还没结束）→ 先置 [pendingPermission]，等 `onDismissed` 再弹，避免两层遮罩叠加；
     * - 失败来得晚（此时弹窗早就关完了）→ 直接弹，否则会错过 `onDismissed` 永远不显示。
     */
    var dialogClosed by remember { mutableStateOf(true) }
    var pendingPermission by remember { mutableStateOf(false) }

    /**
     * 权限弹窗的「重试」动作：重新导入一次。
     *
     * 成功时把「已导入」提示补上——用户在权限弹窗里点重试成功，看到的应该是
     * 和正常导入完全一样的结果，而不是只有一个弹窗悄悄消失。
     */
    suspend fun retryImport(): Boolean {
        val success = viewModel.importFromSystem(context)
        if (success) {
            Toast.makeText(context, importedToast, Toast.LENGTH_SHORT).show()
        }
        return success
    }

    AppDialog(
        state = state,
        title = stringResource(R.string.settings_import_system_title),
        summary = stringResource(R.string.settings_import_system_dialog_summary),
        confirmText = stringResource(R.string.common_confirm),
        onConfirm = {
            dialogClosed = false
            scope.launch {
                val success = viewModel.importFromSystem(context)
                when {
                    success -> Toast.makeText(context, importedToast, Toast.LENGTH_SHORT).show()
                    // 有通道还失败：保留原来的「无法读取」，提示不要撒谎
                    Privilege.hasAnyChannel(context) ->
                        Toast.makeText(context, readFailedToast, Toast.LENGTH_SHORT).show()
                    // 没有任何通道：弹窗已关完就直接弹，否则等 onDismissed
                    dialogClosed -> onPermissionRequired { retryImport() }
                    else -> pendingPermission = true
                }
            }
        },
        onDismissed = {
            dialogClosed = true
            if (pendingPermission) {
                pendingPermission = false
                onPermissionRequired { retryImport() }
            }
        }
    )
}
