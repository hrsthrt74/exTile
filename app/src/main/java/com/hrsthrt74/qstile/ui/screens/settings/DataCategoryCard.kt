package com.hrsthrt74.qstile.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.AppLog
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.ui.components.ExpandableSettingsCard
import com.hrsthrt74.qstile.ui.components.PreferenceLeadingIcon
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.ui.navigation.LocalAppNavigator
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AllSdCardData
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Maintenance
import top.yukonga.miuix.kmp.icon.symbol.PhoneIcon
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

/**
 * 数据分类卡片：备份与恢复 / 查看系统磁贴配置 / 日志。
 *
 * 「备份」「恢复」已合并为**一个条目**，点击打开同一个 [BackupRestoreSheet]
 * （内部用页签切换），页签默认停在上次用过的那一个：
 * 这里不再预设页签，所以「进来就看备份」是首次打开的默认行为，
 * 之后跟着用户的最后一次选择走，避免每次都被强行拉回某个页签。
 *
 * 「从系统导入磁贴」已迁到「高级」分类。
 *
 * 末尾的「日志」小节（分隔线 + 小标题 + 调试日志开关 + 日志管理入口）是排查问题时的固定出处：
 * 开关本身在日志页也有一个，两处读写同一个 DataStore 键，所以这里**用 Flow 读取状态**、
 * 不用 VM 缓存字段，保证在日志页切完、退回设置页看到的是新值。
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
    val context = LocalContext.current
    // 应用内导航器：在 Composable 上下文取一次局部变量，供 onClick 这类普通 lambda 捕获
    // （LocalAppNavigator.current 是 @Composable 读取，直接在回调里读会编译不过）
    val navigator = LocalAppNavigator.current
    // 「调试日志」开关状态：直接跟随 DataStore，两处入口（本卡片 / 日志页）始终同步。
    // initial 取 AppLog.debugEnabled 而不是 BuildConfig.DEBUG——后者只是「构建类型的默认值」，
    // 用户手动切过之后就对不上了，首帧会先显示默认值再跳到真实值（肉眼可见的一次闪烁）。
    // AppLog.debugEnabled 由 Application 启动时从同一条流同步过来，进设置页时已是真实值。
    val debugLogging by ConfigRepository.getDebugLoggingFlow(context)
        .collectAsState(initial = AppLog.debugEnabled)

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

        ArrowPreference(
            title = stringResource(R.string.settings_view_sysui_title),
            onClick = { systemTilesSheetState.show() },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.PhoneIcon) }
        )

        // ===== 日志小节 =====
        // 分隔线把「日志」与上面的磁贴数据操作分开：前者是排查工具，后者是数据搬移
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        // 卡内分节标题：insideMargin 与 GeneralCategoryCard 的「磁贴联动」小节保持一致
        // （左 20dp 对齐条目图标槽，上 12dp 与上方条目留出呼吸）
        SmallTitle(
            text = stringResource(R.string.settings_section_logs),
            insideMargin = PaddingValues(start = 20.dp, top = 12.dp)
        )

        // 两项都不写 summary：开关与入口本身已经说清了用途，多一行小字只是噪音
        SwitchPreference(
            title = stringResource(R.string.logs_debug_title),
            checked = debugLogging,
            onCheckedChange = { enabled -> viewModel.saveDebugLogging(context, enabled) },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.Maintenance) }
        )

        ArrowPreference(
            title = stringResource(R.string.settings_logs_manage_title),
            onClick = { navigator?.openLogs() },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.Log1) }
        )
    }
}
