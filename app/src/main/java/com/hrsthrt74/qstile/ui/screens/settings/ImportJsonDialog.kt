package com.hrsthrt74.qstile.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.components.AppDialog
import com.hrsthrt74.qstile.ui.components.AppTextField
import com.hrsthrt74.qstile.ui.components.DialogState
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 「从剪贴板导入」弹窗：粘贴 JSON + 恢复。
 *
 * 原来这块是「恢复」页签里常驻的一段输入框，现在收进弹窗——恢复页签的主体是本地备份列表，
 * 粘贴属于低频兜底手段，不该长期占着一屏里的 100dp。
 *
 * 行为：
 * - 点「恢复」后走与「从文件导入」完全相同的 `restoreFromJson`（含创造模式处理），
 *   结果统一交给页面的 [onRestoreResult] 提示；
 * - 成功（含「层数据已恢复、系统布局没写进去」）→ 清空粘贴内容并关掉整个「备份与恢复」Sheet；
 * - 格式错误 → 只弹「格式错误」，**输入内容保留在 ViewModel 里**，再点一次「从剪贴板导入」
 *   就能接着改（`AppDialog` 点确认后必然关闭，所以做不到就地保持打开）。
 *
 * @param state 弹窗显示状态（由页面 `rememberDialogState()` 创建）
 * @param viewModel 设置页 ViewModel（粘贴内容与恢复动作）
 * @param scope 页面级协程作用域。**不要**用组件内 `rememberCoroutineScope()`：
 *        `AppDialog` 点确认后会立刻关闭，组件内作用域会把 `restoreFromJson` 当场取消
 * @param onRestoreResult 统一的恢复结果提示
 * @param onRestored 恢复成功后回调（由调用方关闭「备份与恢复」Sheet）
 */
@Composable
fun ImportJsonDialog(
    state: DialogState,
    viewModel: SettingsViewModel,
    scope: CoroutineScope,
    onRestoreResult: (SettingsViewModel.RestoreResult) -> Unit,
    onRestored: () -> Unit,
) {
    val context = LocalContext.current

    AppDialog(
        state = state,
        title = stringResource(R.string.settings_import_json_title),
        confirmText = stringResource(R.string.common_restore),
        onConfirm = {
            scope.launch {
                val result = viewModel.restoreFromJson(context, viewModel.importBackupJson)
                onRestoreResult(result)
                // 只有格式错误保留输入（方便用户改了再试），其余情况都算「这次粘贴用完了」
                if (result != SettingsViewModel.RestoreResult.InvalidFormat) {
                    viewModel.clearImportBackupJson()
                    onRestored()
                }
            }
        },
    ) {
        // 粘贴框：高度固定，对话框不会因为内容长短而跳动
        AppTextField(
            value = viewModel.importBackupJson,
            onValueChange = { viewModel.importBackupJson = it },
            label = stringResource(R.string.settings_restore_paste_label),
            useLabelAsPlaceholder = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        )
    }
}
