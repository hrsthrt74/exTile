package com.hrsthrt74.qstile.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.BackupRepository
import com.hrsthrt74.qstile.ui.components.AppDialog
import com.hrsthrt74.qstile.ui.components.DialogState
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 本地备份的恢复确认框：说清楚「会覆盖当前配置、无法撤销」。
 *
 * 为什么要点一下再确认：备份列表是一排几乎一样的条目（只有日期不同），手指一滑就可能点错；
 * 而恢复会**直接覆盖**当前配置（含创造模式的两层），点错没有撤销路径。
 * 确认框的正文带上该条备份的日期，让用户能核对「我点的是哪一份」。
 *
 * 与 [DeleteBackupDialog] 同一套结构：目标存在 `viewModel.restoreTargetBackup`，
 * 确认后才真正恢复，关闭（含取消）时清掉目标。
 *
 * @param state 弹窗显示状态（由页面 `rememberDialogState()` 创建）
 * @param viewModel 设置页 ViewModel（待恢复的备份与恢复动作都在它上面）
 * @param scope 页面级协程作用域。**不要**用组件内 `rememberCoroutineScope()`：
 *        `AppDialog` 点确认后会立刻关闭，组件内作用域会把 `restoreFromBackup` 当场取消
 * @param onRestoreResult 统一的恢复结果提示
 * @param onRestored 恢复成功后回调（由调用方关闭「备份与恢复」Sheet）
 */
@Composable
fun RestoreBackupDialog(
    state: DialogState,
    viewModel: SettingsViewModel,
    scope: CoroutineScope,
    onRestoreResult: (SettingsViewModel.RestoreResult) -> Unit,
    onRestored: () -> Unit,
) {
    val context = LocalContext.current

    AppDialog(
        state = state,
        title = stringResource(R.string.settings_restore_confirm_title),
        summary = stringResource(
            R.string.settings_restore_confirm_summary,
            viewModel.restoreTargetBackup?.let { BackupRepository.formatDate(it.createdAt) } ?: ""
        ),
        // 按钮用「恢复」而不是「确认」：动作本身叫什么就写什么
        confirmText = stringResource(R.string.common_restore),
        onConfirm = {
            // 目标在点条目时就写进 ViewModel 了；为空说明状态已被清掉，直接忽略
            val target = viewModel.restoreTargetBackup ?: return@AppDialog
            scope.launch {
                val result = viewModel.restoreFromBackup(context, target)
                onRestoreResult(result)
                // 读文件失败（文件被删 / 损坏）不关 Sheet，用户可以换一个备份再试
                if (result != SettingsViewModel.RestoreResult.LoadFailed) {
                    onRestored()
                }
            }
            viewModel.clearRestoreTargetBackup()
        },
        onDismissed = { viewModel.clearRestoreTargetBackup() },
    )
}
