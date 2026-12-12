package com.hrsthrt74.qstile.ui.screens

import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.log.formatBytes
import com.hrsthrt74.qstile.ui.AppTopBar
import com.hrsthrt74.qstile.ui.LocalAppTopBarGlass
import com.hrsthrt74.qstile.ui.TopBarIconButton
import com.hrsthrt74.qstile.ui.components.AppDialog
import com.hrsthrt74.qstile.ui.components.LocalOverlayBackdrop
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import com.hrsthrt74.qstile.ui.components.SymbolIconButtonSize
import com.hrsthrt74.qstile.ui.components.rememberDialogState
import com.hrsthrt74.qstile.ui.contentBottomPadding
import com.hrsthrt74.qstile.ui.rememberBlurBackdrop
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import com.hrsthrt74.qstile.viewmodel.LogUiState
import com.hrsthrt74.qstile.viewmodel.LogViewModel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 日志页：本地日志的「记录开关 → 占用查看 → 导出 → 清空」一站式管理。
 *
 * 与 afdian 的日志页同一套工作流，按本项目的要求做了两处简化：
 * - **运行日志恒定落盘**，不再提供「写入日志文件」开关——用户报问题时手机里一定有东西可交；
 * - **崩溃报告始终记录**（不受任何开关控制、不参与 3 天淘汰，只做 10 份数量上限），
 *   这是崩溃排查的最后防线，不能因为某个开关关着就丢证据。
 *
 * 因此本页只剩一个开关：**调试日志**（D 级明细，release 默认关）。
 * 它与「导出日志」是同一套排查工作流，所以放在同一页，而不是散落在设置页里。
 *
 * 单 Activity 架构下本页是 [com.hrsthrt74.qstile.ui.navigation.AppRoute.Logs] 路由对应的
 * 应用内页面，「返回」通过 [onBack] 交给导航器出栈。
 *
 * @param onBack 返回回调（关闭本页、回到上一页）
 */
@Composable
fun LogsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // 主题设置由 ExTileTheme 通过 LocalThemeSettings 同步提供（数据就绪后才组合到这里）
    val themeSettings = LocalThemeSettings.current
    // 应用风格开关（复用「渐进模糊」开关）：true=Glass 全套组件，false=经典组件
    val glassStyle = themeSettings.progressiveBlur
    // 顶栏模糊的采样源：只挂在滚动内容那个 Box 上（覆盖不到顶栏区域），供 AppTopBar 采样。
    // 模糊关闭或 RuntimeShader 不支持时返回 null，组件回退纯色
    val backdrop = rememberBlurBackdrop(enabled = themeSettings.enableBlur)
    // 玻璃弹窗专用的第二个 backdrop：挂在 Scaffold 根节点上，录制**含顶栏在内**的整页。
    // 不能把上面那个直接给弹窗（照 TileConfigScreen 的 pageBackdrop 做法）：
    // 它只录了顶栏以下的滚动内容，顶栏区域是空的，弹窗居中放大动画采样到缺失区域时
    // 材质会跳变、糊成一块（就是「玻璃弹窗背景模糊炸了」的观感）
    val pageBackdrop = rememberBlurBackdrop(enabled = themeSettings.enableBlur)

    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(state = topAppBarState)
    val listState = rememberLazyListState()

    // AndroidViewModel：内部需要 Application 才能拿到 LogStore 与 contentResolver。
    // 这里显式给工厂，不走「默认工厂自动推断」——本页是 miuix-nav 的导航目的地，
    // 条目自带的默认工厂不保证能构造两个参数的 AndroidViewModel（拿不到 Application 时
    // 会在运行时抛 "Cannot create an instance of class LogViewModel"），
    // 与 afdian 日志页同一写法：用 AndroidViewModelFactory 显式绑定 Application
    val viewModel: LogViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(
            LocalContext.current.applicationContext as Application
        )
    )

    val uiState by viewModel.uiState.collectAsState()
    val debugLogging by viewModel.debugLogging.collectAsState()
    // 是否有可导出的日志：导出 / 清空按钮的可用性都看它。
    // 注意括号：`as?` 的 elvis 与 `>` 混写会变成 `x ?: (0 > 0)`，必须显式括起来
    val hasLogs = ((uiState as? LogUiState.Content)?.fileCount ?: 0) > 0

    // 导出进行中标志：分享 / 保存共用，防连点重复生成导出文件
    var exporting by remember { mutableStateOf(false) }
    // 清空确认弹窗（破坏性动作，单独确认）
    val clearDialogState = rememberDialogState()

    // Toast 文案在 Composable 上下文预解析，避免在回调 / 协程 lambda 内
    // 调 context.getString 触发 lint（LocalContextGetResourceValueCall）
    val clearedToast = stringResource(R.string.logs_toast_cleared)
    val clearFailedToast = stringResource(R.string.logs_toast_clear_failed)
    val savedToast = stringResource(R.string.logs_toast_saved)
    val saveFailedToast = stringResource(R.string.logs_toast_save_failed)
    val exportFailedToast = stringResource(R.string.logs_toast_export_failed)

    // 「保存到本地」：SAF 另存为，用户选定位置后在回调里合并日志并写入 uri，
    // 不需要任何存储权限（与备份「另存为」同一套 ActivityResultContracts）
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        // 用户取消了文件选择器时 uri 为 null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            exporting = true
            val ok = viewModel.saveTo(uri)
            exporting = false
            Toast.makeText(context, if (ok) savedToast else saveFailedToast, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        // 弹窗专用 backdrop 挂在页面根节点，覆盖含顶栏的整页，供玻璃弹窗采样。
        // 弹窗本身由根 Scaffold 的弹窗宿主承载，不在本子树内，不会出现「采样包含自己」的成环
        modifier = if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.logs_title),
                largeTitle = stringResource(R.string.logs_title),
                // 独立子页面没有宽屏 LocalIsWideScreen，一律保留可折叠大标题
                useLargeTitle = true,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                progressive = glassStyle,
                navigationIcon = {
                    // 返回按钮跟随顶栏形态切换图标（见 DocsScreen / DebugToolsScreen 同一写法）
                    TopBarIconButton(onClick = onBack) {
                        if (LocalAppTopBarGlass.current) {
                            SymbolIcon(
                                symbol = MiuixIcons.Symbol.ChevronBackward,
                                contentDescription = stringResource(R.string.common_back),
                                weight = SymbolWeights.Normal,
                                modifier = Modifier.size(SymbolIconButtonSize),
                            )
                        } else {
                            SymbolIcon(
                                symbol = MiuixIcons.Symbol.Back,
                                contentDescription = stringResource(R.string.common_back),
                                weight = SymbolWeights.Demibold,
                                modifier = Modifier.size(SymbolIconButtonSize),
                            )
                        }
                    }
                },
            )
        }
    ) { paddingValues ->
        // 顶栏高度作为滚动内容的 contentPadding.top（不能用 Box padding 把内容推下去，
        // 否则内容进不了顶栏背面、模糊采样不到任何东西）
        val topContentPadding = paddingValues.calculateTopPadding() + 8.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .scrollEndHaptic(HapticFeedbackType.TextHandleMove),
                contentPadding = PaddingValues(
                    top = topContentPadding,
                    bottom = contentBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // ===== 记录 =====
                // 小标题与它下面的卡片放在**同一个 item** 里：LazyColumn 的 spacedBy 只负责
                // 「组与组」之间的间距。若把标题单独拆成 item，标题与卡片之间会多出一份
                // spacedBy 的 12dp，再叠加 SmallTitle 自带的上下留白，看起来就格外松
                // （与调试工具页 / 设置页「小标题 + 卡片同块」的写法一致）。
                // 标题也不再额外加 padding：SmallTitle 的 insideMargin 已经代管了左右与上下留白
                item(key = "record") {
                    SmallTitle(text = stringResource(R.string.logs_section_record))
                    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        SwitchPreference(
                            title = stringResource(R.string.logs_debug_title),
                            summary = stringResource(R.string.logs_debug_summary),
                            checked = debugLogging,
                            onCheckedChange = { enabled ->
                                // DataStore 写入后由 ExTileApplication 的订阅推进 AppLog，
                                // 进程内即时生效，无需重启（见 AppLog.debugEnabled 的注释）
                                viewModel.setDebugLogging(enabled)
                            },
                        )
                    }
                }

                // ===== 状态 =====（小标题与卡片同块，理由同上）
                item(key = "status") {
                    SmallTitle(text = stringResource(R.string.logs_section_status))
                    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        when (val state = uiState) {
                            // 首次统计中：占位文案，避免闪一下 0 B / 0 个
                            is LogUiState.Loading -> {
                                BasicComponent(
                                    title = stringResource(R.string.logs_counting),
                                    summary = null,
                                )
                            }

                            is LogUiState.Error -> {
                                BasicComponent(
                                    title = stringResource(R.string.logs_count_failed),
                                    summary = state.message,
                                    onClick = { viewModel.refresh() },
                                )
                            }

                            is LogUiState.Content -> {
                                // 占用大小
                                BasicComponent(
                                    title = stringResource(R.string.logs_total_size),
                                    summary = stringResource(R.string.logs_total_size_summary),
                                    endActions = {
                                        Text(
                                            text = formatBytes(state.totalBytes),
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        )
                                    },
                                )
                                // 文件数（运行日志 + 崩溃报告 + 导出文件）
                                BasicComponent(
                                    title = stringResource(R.string.logs_file_count),
                                    summary = stringResource(R.string.logs_file_count_summary),
                                    endActions = {
                                        Text(
                                            text = stringResource(R.string.logs_file_count_value, state.fileCount),
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                // ===== 导出 =====（小标题与卡片同块，理由同上）
                item(key = "export") {
                    SmallTitle(text = stringResource(R.string.logs_section_export))
                    // 无日志时禁用导出：灰色不可点比「点了弹 Toast」更能说明状态
                    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        ArrowPreference(
                            title = stringResource(R.string.logs_share),
                            summary = stringResource(R.string.logs_share_summary),
                            enabled = hasLogs && !exporting,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    exporting = true
                                    // 在 IO 线程合并日志并生成导出文件（带变体名与时间戳）
                                    val file = viewModel.buildExportFile()
                                    exporting = false
                                    if (file == null) {
                                        Toast.makeText(context, exportFailedToast, Toast.LENGTH_SHORT).show()
                                    } else {
                                        shareLogFile(context, file)
                                    }
                                    // 分享会在 logs/ 下留下导出文件，占用变了，重扫一次
                                    viewModel.refreshAfterExport()
                                }
                            },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.logs_save_local),
                            summary = stringResource(R.string.logs_save_local_summary),
                            enabled = hasLogs && !exporting,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                // 拉起系统文件选择器；写入在回调里完成
                                saveLauncher.launch(viewModel.suggestedExportName())
                            },
                        )
                    }
                }

                // ===== 清空（破坏性动作，单独一行 + 二次确认）=====
                item(key = "clear_all") {
                    TextButton(
                        text = stringResource(
                            if (exporting) R.string.logs_exporting else R.string.logs_clear
                        ),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Reject)
                            clearDialogState.show()
                        },
                        enabled = hasLogs && !exporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                }

                // ===== 说明小字 =====
                item(key = "hint") {
                    // 交代用户猜不到的规则：记录策略 / 保留天数 / 清空后重建 / 脱敏
                    Text(
                        text = stringResource(R.string.logs_hint),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp)
                            .padding(bottom = 12.dp),
                    )
                }
            }
        }
    }

    // 本页不是主界面 Pager 里的页面，没有根部下发 LocalOverlayBackdrop，
    // 显式提供弹窗专用的那份（pageBackdrop，含顶栏的整页），玻璃弹窗才有正确的模糊可采样
    CompositionLocalProvider(LocalOverlayBackdrop provides pageBackdrop) {
        AppDialog(
            state = clearDialogState,
            title = stringResource(R.string.logs_clear_dialog_title),
            summary = stringResource(R.string.logs_clear_dialog_summary),
            confirmText = stringResource(R.string.logs_clear),
            // 破坏性动作：确认按钮变红
            destructive = true,
            onConfirm = { viewModel.clearLogs() },
        )
    }
}

/**
 * 通过系统分享面板发送导出文件。
 *
 * 细节（照抄 afdian 的踩坑结论）：
 * - mimeType 用 `text/plain`（`application/octet-stream` 会被微信等拒收）；
 * - ClipData 携带 uri + `FLAG_GRANT_READ_URI_PERMISSION` 双保险——
 *   `createChooser` 场景下部分系统不会把 intent 的 grant 传递给目标 app，
 *   缺 ClipData 会出现 Permission Denial。
 *
 * @param context 上下文
 * @param file [com.hrsthrt74.qstile.data.log.LogStore.writeExportFile] 产出的合并文件
 */
private fun shareLogFile(context: Context, file: java.io.File) {
    // authority 由 manifest 里的 `${applicationId}.fileprovider` 决定，
    // 这里用 packageName 拼接，debug 变体的 .debug 后缀自动带上
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        // 关键：chooser 传递读权限的兜底通道
        clipData = ClipData.newRawUri("log", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "导出日志"))
}
