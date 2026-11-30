package com.hrsthrt74.qstile.ui.screens.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.components.ExpandableSettingsCard
import com.hrsthrt74.qstile.ui.components.PreferenceLeadingIcon
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.AllSdCardData
import top.yukonga.miuix.kmp.icon.symbol.PhoneIcon
import top.yukonga.miuix.kmp.preference.ArrowPreference

/**
 * 数据分类卡片：备份与恢复 / 查看系统磁贴配置。
 *
 * 「备份」「恢复」已合并为**一个条目**，点击打开同一个 [BackupRestoreSheet]
 * （内部用页签切换），页签默认停在上次用过的那一个：
 * 这里不再预设页签，所以「进来就看备份」是首次打开的默认行为，
 * 之后跟着用户的最后一次选择走，避免每次都被强行拉回某个页签。
 *
 * 「从系统导入磁贴」已迁到「高级」分类。
 *
 * @param viewModel 设置页 ViewModel（当前页签、分类展开状态都在它上面）
 * @param backupRestoreSheetState 备份与恢复 Sheet 的显示状态
 * @param systemTilesSheetState 查看系统磁贴 Sheet 状态
 */
@Composable
fun DataCategoryCard(
    viewModel: SettingsViewModel,
    backupRestoreSheetState: SheetState,
    systemTilesSheetState: SheetState,
) {
    ExpandableSettingsCard(
        title = stringResource(R.string.settings_cat_data),
        icon = MiuixIcons.Symbol.AllSdCardData,
        containerColor = Color(0xFFFA382E),
        expanded = viewModel.expandedCategory == SettingsViewModel.SettingsCategory.DATA,
        onToggle = { viewModel.toggleCategory(SettingsViewModel.SettingsCategory.DATA) }
    ) {
        ArrowPreference(
            title = stringResource(R.string.settings_backup_restore_title),
            onClick = {
                // 不预设页签：保留上次停留的那个（首次打开是「备份」）。
                // 顺手清掉上次残留的粘贴内容。
                viewModel.clearImportBackupJson()
                backupRestoreSheetState.show()
            },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.Backup) }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        ArrowPreference(
            title = stringResource(R.string.settings_view_sysui_title),
            onClick = { systemTilesSheetState.show() },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.PhoneIcon) }
        )
    }
}
