package com.hrsthrt74.qstile.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.components.AppBottomSheet
import com.hrsthrt74.qstile.ui.components.AppTextField
import com.hrsthrt74.qstile.ui.components.SheetOkAction
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.ui.sheetBottomPadding
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel

/**
 * 自定义磁贴名输入 Sheet。
 *
 * 由原 `SettingsScreen` 的页内局部函数 `CustomTileLabelSheet` 拆分而来。
 * 关闭动画结束后清空临时输入；保存时去掉首尾空白，空内容视为未设置（显示时回退到预设文案）。
 *
 * 确认动作放在**标题栏右槽位**（[SheetOkAction]，Ok 图标按钮），内容区只留输入框：
 * - 以前是内容底部一个通栏「保存」大按钮，Sheet 因此比输入框高出一截；
 * - 搬到标题栏后 Sheet 只包住输入框，右手拇指也更顺（关闭在左、确认在右，与系统输入类弹窗一致）。
 *
 * 保存后照常 `dismiss()`；`onDismissed` 再统一清空临时输入，所以这里不需要提前清。
 *
 * @param state Sheet 显示状态（由页面 `rememberSheetState()` 创建）
 * @param viewModel 设置页 ViewModel（临时输入与保存都走它）
 */
@Composable
fun CustomTileLabelSheet(
    state: SheetState,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current

    AppBottomSheet(
        state = state,
        title = stringResource(R.string.settings_sheet_custom_label_title),
        // 标题栏右槽位：Ok 图标 = 保存（玻璃风格自动换成头部玻璃胶囊按钮）
        endAction = {
            SheetOkAction(
                onClick = {
                    // 去掉首尾空白后保存；空内容则视为未设置（显示时会回退到「更多磁贴」）
                    val name = viewModel.customTileLabelInput.trim()
                    viewModel.saveTileLabelCustom(context, name)
                    state.dismiss()
                },
            )
        },
        // 关闭动画完成后清空临时输入，避免下次打开残留
        onDismissed = { viewModel.clearCustomTileLabelInput() },
    ) {
        // 内容只剩输入框：底部留出系统导航条避让，不再需要按钮那一整段高度
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = sheetBottomPadding())
        ) {
            AppTextField(
                value = viewModel.customTileLabelInput,
                onValueChange = { viewModel.customTileLabelInput = it },
                label = stringResource(R.string.settings_custom_label_hint),
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
