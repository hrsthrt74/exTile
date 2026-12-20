@file:OptIn(ExperimentalScrollBarApi::class)

package com.hrsthrt74.qstile.ui.screens

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.data.DeviceProfile
import com.hrsthrt74.qstile.data.TileCapabilityFlags
import com.hrsthrt74.qstile.data.TileCatalog
import com.hrsthrt74.qstile.data.TileConfig
import com.hrsthrt74.qstile.data.TileRequirement
import com.hrsthrt74.qstile.data.UpdateChecker
import com.hrsthrt74.qstile.root.RootHelper
import com.hrsthrt74.qstile.shizuku.Privilege
import com.hrsthrt74.qstile.shizuku.SecureSettingsHelper
import com.hrsthrt74.qstile.shizuku.ShizukuHelper
import com.hrsthrt74.qstile.ui.AppTopBar
import com.hrsthrt74.qstile.ui.LocalAppTopBarGlass
import com.hrsthrt74.qstile.ui.TopBarIconButton
import com.hrsthrt74.qstile.ui.components.AppBottomSheet
import com.hrsthrt74.qstile.ui.components.AppCard
import com.hrsthrt74.qstile.ui.components.AppTextField
import com.hrsthrt74.qstile.ui.components.ForwardArrowIcon
import com.hrsthrt74.qstile.ui.components.LocalOverlayBackdrop
import com.hrsthrt74.qstile.ui.components.PermissionRequiredDialog
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import com.hrsthrt74.qstile.ui.components.SymbolIconButtonSize
import com.hrsthrt74.qstile.ui.components.TileGridCell
import com.hrsthrt74.qstile.ui.components.WhatsNewSheet
import com.hrsthrt74.qstile.ui.components.rememberPermissionRequiredState
import com.hrsthrt74.qstile.ui.components.rememberSheetState
import com.hrsthrt74.qstile.ui.components.rememberTileIcon
import com.hrsthrt74.qstile.ui.navigation.LocalAppNavigator
import com.hrsthrt74.qstile.ui.rememberBlurBackdrop
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBarDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.foundation.lazy.grid.items as gridItems

/**
 * 调试工具页。
 *
 * 单 Activity 重构后本页不再是独立 Activity，而是由 `AppOverlayHost` 叠在主界面之上的
 * 全屏覆盖层，「返回」通过 [onBack] 回调交给导航器出栈。
 *
 * @param onBack 返回回调（关闭本页、回到主界面）
 */
@Composable
fun DebugToolsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(state = topAppBarState)

    // 主题设置：由 ExTileTheme 通过 LocalThemeSettings 同步提供（数据就绪后才组合到这里，不会闪烁）
    val themeSettings = LocalThemeSettings.current
    // 应用风格开关（复用「渐进模糊」开关）：true=Glass 全套组件，false=经典组件
    val glassStyle = themeSettings.progressiveBlur
    // 顶栏模糊采样源：模糊关闭或 RuntimeShader 不支持时返回 null，组件回退纯色
    val backdrop = rememberBlurBackdrop(enabled = themeSettings.enableBlur)

    val haptic = LocalHapticFeedback.current
    // 模糊浮现动画演示状态：初始激活（图标常驻显示），「禁用 icon」播放退出动画（模糊缩小消失），「激活 icon」播放进入动画（模糊缩小浮现）
    var demoActive by remember { mutableStateOf(true) }

    var config by remember { mutableStateOf(TileConfig()) }
    var currentSysuiTiles by remember { mutableStateOf("") }
    var currentTiles by remember { mutableStateOf(emptyList<String>()) }
    var shizukuInstalled by remember { mutableStateOf(false) }
    var shizukuRunning by remember { mutableStateOf(false) }
    // Root 可用性（RootHelper 会话级缓存的三态结果：null=本会话未探测过）。
    // 自动刷新只读取缓存。主动添加磁贴时才允许首次探测。
    var rootCached by remember { mutableStateOf<Boolean?>(null) }
    var hasWriteSecureSettings by remember { mutableStateOf(false) }
    var hasQueryAllPackages by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    // 添加磁贴 / 添加自定义磁贴 Sheet 的显示状态（统一由 AppBottomSheet 管理）
    val addTileSheetState = rememberSheetState()
    val addCustomTileSheetState = rememberSheetState()
    // 能力开关（调试）Sheet 的显示状态（统一由 AppBottomSheet 管理）
    val capabilitySheetState = rememberSheetState()
    // 「新特性导览」Sheet 的显示状态（正式入口在版本更新后接入，这里先给调试用，方便随时预览版式）
    val whatsNewSheetState = rememberSheetState()
    // 「需要权限」弹窗的显示状态：仅调试用，手动弹出以预览版式与重试交互
    val permissionRequiredState = rememberPermissionRequiredState()
    var customTileInput by remember { mutableStateOf("") }

    // Toast 文案在 Composable 上下文预解析(带 %1$s 参数的解析为格式模板,回调内用 format 填参),
    // 避免 onClick/协程 lambda 内 context.getString 触发「非配置感知」lint 错误(LocalContextGetResourceValueCall)
    val unavailableText = stringResource(R.string.debug_unavailable)
    val cannotGetTilesToast = stringResource(R.string.debug_cannot_get_tiles_toast)
    val addedToastTemplate = stringResource(R.string.debug_added_toast)
    val addFailedToast = stringResource(R.string.debug_add_failed_toast)
    val operationFailedToastTemplate = stringResource(R.string.debug_operation_failed_toast)
    val inputRequiredToast = stringResource(R.string.debug_input_required_toast)
    // 「已重置导览已读」提示：预解析，避免在协程/回调里调 getString 触发 lint
    val resetWhatsNewToast = stringResource(R.string.debug_reset_whats_new_toast)
    // 「已重置创造模式说明已读」提示：同上
    val resetCreativeIntroToast = stringResource(R.string.debug_reset_creative_intro_toast)

    // 设备能力快照（isXiaomi/isTablet/SDK 等一次性采集并缓存，见 DeviceProfile）
    val profile = remember { DeviceProfile.from(context) }

    // 应用内导航器：在 Composable 上下文取一次局部变量，供 onClick 这类普通 lambda 捕获
    // （LocalAppNavigator.current 是 @Composable 读取，直接在回调里读会编译不过）
    val navigator = LocalAppNavigator.current

    // 获取可用的系统磁贴（排除已添加的和第三方磁贴）
    // xiaomiChinaOverride 参与 key：切换「模拟外版小米」后要重算（vowifi1 / vowifi2 是否出现）
    val availableTiles = remember(currentTiles, profile, TileCapabilityFlags.xiaomiChinaOverride) {
        TileCatalog.getAvailableTiles(profile).filter { it.value !in currentTiles && !it.value.startsWith("custom(") }
    }

    // 磁贴图标统一走通用实现（ui/components/TileGridCell.kt 中的 rememberTileIcon），
    // 与编辑页、添加磁贴 Sheet 保持一致的兜底策略

    fun refreshDebugInfo() {
        scope.launch {
            isLoading = true
            config = ConfigRepository.getConfig(context)
            currentSysuiTiles = SecureSettingsHelper.getSysuiQsTiles(context) ?: unavailableText
            currentTiles = SecureSettingsHelper.getCurrentTiles(context)
            shizukuInstalled = ShizukuHelper.isShizukuInstalled(context)
            shizukuRunning = ShizukuHelper.isShizukuRunning()
            // 只读 RootHelper 会话级缓存（可能为 null=未探测），不执行 su、不弹管理器授权框
            rootCached = RootHelper.cachedRootAvailability()
            hasWriteSecureSettings = ShizukuHelper.hasWriteSecureSettingsPermission(context)
            hasQueryAllPackages = context.checkSelfPermission(android.Manifest.permission.QUERY_ALL_PACKAGES) == android.content.pm.PackageManager.PERMISSION_GRANTED
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshDebugInfo()
    }

    Scaffold(
        topBar = {
            // 统一自适应顶栏：跟随 Glass / 经典风格开关，滚动折叠大标题（与设置页 / 文档页一致）
            AppTopBar(
                title = stringResource(R.string.debug_title),
                largeTitle = stringResource(R.string.debug_title),
                useLargeTitle = true,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                progressive = glassStyle,
                navigationIcon = {
                    // 返回按钮跟随顶栏形态切换图标，照搬官方 demo 的 BackNavigationIcon
                    TopBarIconButton(onClick = onBack) {
                        if (LocalAppTopBarGlass.current) {
                            // 玻璃态：细线 chevron（与官方 demo 的导航返回按钮同一字形）
                            SymbolIcon(
                                symbol = MiuixIcons.Symbol.ChevronBackward,
                                contentDescription = stringResource(R.string.common_back),
                                weight = SymbolWeights.Normal,
                                // 图标按钮统一 28dp（符号字形只占 em-box 的 ~60%，24dp 会显小一号）
                                modifier = Modifier.size(SymbolIconButtonSize),
                            )
                        } else {
                            // 经典态：实心箭头
                            SymbolIcon(
                                symbol = MiuixIcons.Symbol.Back,
                                contentDescription = stringResource(R.string.common_back),
                                weight = SymbolWeights.Demibold,
                                modifier = Modifier.size(SymbolIconButtonSize),
                            )
                        }
                    }
                },
                actions = {
                    // 刷新入口：右上角刷新图标按钮，点击重新加载调试信息
                    TopBarIconButton(onClick = { refreshDebugInfo() }) {
                        // 刷新：玻璃态用细字重，经典态用粗字重（原先是玻璃/实心两套图标）
                        SymbolIcon(
                            symbol = MiuixIcons.Symbol.Refresh,
                            contentDescription = stringResource(R.string.debug_refresh_desc),
                            weight = if (LocalAppTopBarGlass.current) SymbolWeights.Normal
                                     else SymbolWeights.Demibold,
                            modifier = Modifier.size(SymbolIconButtonSize),
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        val listState = rememberLazyListState()
        // 顶栏避让放进 LazyColumn 的 contentPadding.top：内容从 (0,0) 铺满整屏，
        // 滚动时能进入顶栏背后供模糊采样，而不是被推到顶栏下方
        val topContentPadding = paddingValues.calculateTopPadding() + 12.dp
        val bottomContentPadding = NavigationBarDefaults.ItemHeight +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp

        // 内容区挂 backdrop，供顶栏模糊捕获下方滚动内容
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
                    bottom = bottomContentPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // ===== 操作 =====
            // 第一组：两个「创建」入口单独拆成一张卡片，标题染 primary 色突出强调
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column {
                        // 打开「添加系统磁贴」Sheet
                        DebugActionRow(
                            title = stringResource(R.string.debug_add_tile),
                            color = MiuixTheme.colorScheme.primary,
                            onClick = { addTileSheetState.show() }
                        )
                        // 打开「添加自定义磁贴」Sheet（先清空上次输入）
                        DebugActionRow(
                            title = stringResource(R.string.debug_add_custom),
                            color = MiuixTheme.colorScheme.primary,
                            onClick = {
                                customTileInput = ""
                                addCustomTileSheetState.show()
                            }
                        )
                    }
                }
            }

            // 第二组：其余调试入口，常规文字色
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column {
                        // 动作清单：标题 -> 点击回调。逐项渲染，行间不加分割线
                        // （「重置已读」这类的破坏性动作已单独成卡，不混在这里）
                        val actions = listOf<Pair<String, () -> Unit>>(
                            // 打开「能力开关」调试 Sheet
                            stringResource(R.string.debug_capability) to { capabilitySheetState.show() },
                            // 预览「新特性导览」Sheet（正式入口见 App.kt：老用户升级后自动弹一次），
                            // 这里给一个随时可看的入口，方便调版式
                            stringResource(R.string.debug_open_whats_new) to { whatsNewSheetState.show() },
                            // 手动弹出「需要权限」弹窗：预览图标 + 标题版式，以及「重试失败不关闭」的交互。
                            // 重试动作会真实检查一次权限（故意延迟 600ms 模拟写入耗时）：
                            // 有通道时弹窗关闭，没有时弹 Toast 并留在原地
                            stringResource(R.string.debug_show_permission_dialog) to {
                                permissionRequiredState.show {
                                    delay(600)
                                    Privilege.hasAnyChannel(context)
                                }
                            },
                            // 打开「日志」页：查看占用、开关调试日志、导出 / 清空。
                            // 入口只放在这里（不放进设置页）：它属于「出问题了要交日志」的排查路径，
                            // 普通用户不需要看到
                            stringResource(R.string.logs_title) to { navigator?.openLogs() },
                        )

                        actions.forEach { (title, onAction) ->
                            DebugActionRow(title = title, onClick = onAction)
                        }
                    }
                }
            }

            // 第三组：重置已读标记（破坏性动作单独成卡）
            // 与「添加磁贴」那组同款：纯文字行、无右箭头、标题不用常规前景色，
            // 这里用 error 色把「点下去会改变用户既有状态」这件事在视觉上先说明白
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column {
                        // 清除「已看过本轮导览」记录：清掉后杀掉应用重进，会自动弹出导览，
                        // 用来验证「老用户升级后自动弹一次」这条链路
                        DebugActionRow(
                            title = stringResource(R.string.debug_reset_whats_new),
                            color = MiuixTheme.colorScheme.error,
                            onClick = {
                                scope.launch {
                                    ConfigRepository.clearWhatsNewSeenTour(context)
                                    Toast.makeText(
                                        context,
                                        resetWhatsNewToast,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                        // 清除「已看过创造模式说明」记录：清掉后回设置页重新开启一次创造模式
                        // （或先关再开）就会自动弹出说明。说明 Sheet 本身也有常驻入口
                        // （设置 → 高级 → 创造模式开关右侧的 Info），这里只负责验证首次链路
                        DebugActionRow(
                            title = stringResource(R.string.debug_reset_creative_intro),
                            color = MiuixTheme.colorScheme.error,
                            onClick = {
                                scope.launch {
                                    ConfigRepository.clearCreativeIntroSeen(context)
                                    Toast.makeText(
                                        context,
                                        resetCreativeIntroToast,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                }
            }

            // 应用语言：跳系统的「应用语言」设置页，单独占一张卡（与上方调试入口分开）
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    DebugActionRow(
                        title = stringResource(R.string.debug_app_locale),
                        onClick = {
                            try {
                                val intent =
                                    Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                        data = "package:${context.packageName}".toUri()
                                    }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                // 兜底：个别 ROM 缺少该设置页时避免直接崩溃
                                Toast.makeText(context, operationFailedToastTemplate.format(e.message ?: ""), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }

            // ===== 更新检查 =====
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    // 调试开关：无视版本号，只要请求成功就一律按「发现新版本」处理，
                    // 便于验证更新弹窗 / Toast。状态由 UpdateChecker 持有（Compose 状态），
                    // 在设置页检查更新时立即生效；仅本次运行有效。
                    SwitchPreference(
                        title = stringResource(R.string.debug_force_update_title),
                        summary = stringResource(R.string.debug_force_update_summary),
                        checked = UpdateChecker.forceUpdateAvailable,
                        onCheckedChange = { enabled ->
                            UpdateChecker.forceUpdateAvailable = enabled
                        }
                    )
                }
            }

            // ===== 系统信息 / sysui_qs_tiles =====
            item {
                SmallTitle(text = "sysui_qs_tiles")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        modifier = Modifier.padding(16.dp),
                        text = currentSysuiTiles,
                        style = MiuixTheme.textStyles.footnote2.copy(  // 👈 用 copy 保留原有样式
                            lineBreak = LineBreak(
                                strategy = LineBreak.Strategy.HighQuality,  // 高质量换行算法，不这么写会在 / 断开
                                strictness = LineBreak.Strictness.Loose,    // 👈 宽松规则，允许在任意字符处断开
                                wordBreak = LineBreak.WordBreak.Default     // 默认单词断开规则
                            )
                        ),
                        lineHeight = 16.sp
                    )
                }
            }



            // ===== 状态信息 =====
            item {
                SmallTitle(text = stringResource(R.string.debug_section_status))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        if (isLoading) {
                            Text(
                                text = stringResource(R.string.common_loading),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        } else {
                            DebugInfoRow(
                                stringResource(R.string.debug_shizuku_installed),
                                stringResource(if (shizukuInstalled) R.string.debug_yes else R.string.debug_no)
                            )
                            DebugInfoRow(
                                stringResource(R.string.debug_shizuku_running),
                                stringResource(if (shizukuRunning) R.string.debug_yes else R.string.debug_no)
                            )
                            // Root 可用性三态：null=本会话未探测过（探测只发生在权限卡「Root 授权」按钮点击时），
                            // true/false=探测结果缓存。调试者看到「未检测」时应去权限卡点「Root 授权」触发探测
                            DebugInfoRow(
                                stringResource(R.string.debug_root_available),
                                stringResource(
                                    when (rootCached) {
                                        true -> R.string.debug_yes
                                        false -> R.string.debug_no
                                        null -> R.string.debug_not_probed
                                    }
                                )
                            )
                            DebugInfoRow(
                                "WRITE_SECURE_SETTINGS",
                                stringResource(if (hasWriteSecureSettings) R.string.debug_granted else R.string.debug_not_granted)
                            )
                            // 特权通道模式：应用当前实际依赖/可用的特权命令通道。
                            // 判定顺序与应用行为一致——已持有 WSS 时直接 API 生效、不再依赖任何通道；
                            // 否则 Shizuku（运行且已授权本应用，可执行命令）优先，其次 Root（会话缓存），
                            // 都不可用时显示「无可用通道」
                            DebugInfoRow(
                                stringResource(R.string.debug_privilege_mode),
                                stringResource(
                                    when {
                                        hasWriteSecureSettings -> R.string.debug_mode_authorized
                                        shizukuRunning && ShizukuHelper.checkPermission() -> R.string.debug_mode_shizuku
                                        rootCached == true -> R.string.debug_mode_root
                                        else -> R.string.debug_mode_none
                                    }
                                )
                            )
                            DebugInfoRow(
                                "QUERY_ALL_PACKAGES",
                                stringResource(if (hasQueryAllPackages) R.string.debug_granted else R.string.debug_not_granted)
                            )
                            DebugInfoRow(stringResource(R.string.debug_expanded_count), config.expandedTiles.size.toString())
                            DebugInfoRow(stringResource(R.string.debug_collapsed_count), config.collapsedTiles.size.toString())
                            DebugInfoRow(stringResource(R.string.debug_system_tiles_count), currentTiles.size.toString())
                            // 当前机型代号（Build.DEVICE，如 marble / diting）；个别设备该字段为空，回退为「无法获取」
                            DebugInfoRow(
                                stringResource(R.string.debug_device_codename),
                                android.os.Build.DEVICE.ifBlank { unavailableText }
                            )
                        }
                    }
                }
            }


            // ===== 当前配置 =====
            item {
                SmallTitle(text = stringResource(R.string.debug_section_config))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.debug_when_expanded),
                            style = MiuixTheme.textStyles.subtitle,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Text(
                            text = config.expandedTiles.joinToString(","),
                            style = MiuixTheme.textStyles.footnote2.copy(  // 👈 用 copy 保留原有样式
                                lineBreak = LineBreak(
                                    strategy = LineBreak.Strategy.HighQuality,  // 高质量换行算法，不这么写会在 / 断开
                                    strictness = LineBreak.Strictness.Loose,    // 👈 宽松规则，允许在任意字符处断开
                                    wordBreak = LineBreak.WordBreak.Default     // 默认单词断开规则
                                )
                            ),
                            modifier = Modifier.padding(top = 8.dp),
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        HorizontalDivider()

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.debug_when_collapsed),
                            style = MiuixTheme.textStyles.subtitle,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Text(
                            text = config.collapsedTiles.joinToString(","),
                            style = MiuixTheme.textStyles.footnote2.copy(  // 👈 用 copy 保留原有样式
                                lineBreak = LineBreak(
                                    strategy = LineBreak.Strategy.HighQuality,  // 高质量换行算法，不这么写会在 / 断开
                                    strictness = LineBreak.Strictness.Loose,    // 👈 宽松规则，允许在任意字符处断开
                                    wordBreak = LineBreak.WordBreak.Default     // 默认单词断开规则
                                )
                            ),
                            modifier = Modifier.padding(top = 8.dp),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

            // 右侧滚动条：与列表滚动状态联动，拖动时同步驱动顶栏折叠
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(),
                // 轨道顶部避让顶栏，滑块从顶栏下方开始
                trackPadding = PaddingValues(
                    top = topContentPadding,
                    bottom = bottomContentPadding
                ),
                topAppBarScrollBehavior = scrollBehavior,
            )
        }
    }

    // 能力开关（调试）Sheet：集中管理 flag / prop / 硬件特性的调试开关
    // backdrop：本页是独立 Activity，不像主界面那样有 App.kt 下发的 LocalOverlayBackdrop，
    // 必须把自己录制的那份显式交给 Sheet，否则玻璃面板会退化成不透明纯色（和别处样式不一致）
    AppBottomSheet(
        state = capabilitySheetState,
        title = stringResource(R.string.debug_capability),
        // 列表可滚动：视口铺满到面板顶端，条目滑到标题栏下方（与设置页各列表 Sheet 同款）
        contentExtendsUnderHeader = true,
        backdrop = backdrop,
    ) { innerPadding ->
        // 头部让出的高度交给内容自己消费（见 AppBottomSheet 的 contentExtendsUnderHeader）：
        // 作为列表 contentPadding.top，首屏内容从标题栏下方开始，滚动时从标题栏下方滑过
        val headerHeight = innerPadding.calculateTopPadding()
        // 内容可滚动，避免开关过多时超出窗口高度
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .scrollEndHaptic(HapticFeedbackType.TextHandleMove),
            contentPadding = PaddingValues(
                top = headerHeight,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
            )
        ) {

            item {
                Text(
                    text = stringResource(R.string.debug_capability_note),
                    textAlign = TextAlign.Center,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }

            // ===== 能力 flag =====
            item {
                SmallTitle(
                    text = stringResource(R.string.debug_section_flags),
                    insideMargin = PaddingValues(16.dp, 8.dp)
                )
            }

            // 一组开关用一个卡片作为背景容器（圆角/内边距由卡片自动处理）
            // 浮层内走 AppCard：玻璃风格换成 GlassCard（半透明、露出 Sheet 材质，组间靠间距区分），
            // 经典风格仍是 secondaryVariant 实色分组底色
            item {
                AppCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    color = MiuixTheme.colorScheme.secondaryVariant,
                ) {
                    Column {
                        // 调试开关：编辑页「添加磁贴」Sheet 额外显示预设内因设备能力不满足而不可用的磁贴
                        SwitchPreference(
                            title = stringResource(R.string.debug_show_unavailable_tiles),
                            summary = stringResource(R.string.debug_show_unavailable_tiles_summary),
                            checked = TileCapabilityFlags.showUnavailableTiles,
                            onCheckedChange = { enabled ->
                                TileCapabilityFlags.showUnavailableTiles = enabled
                            }
                        )

                        // 调试开关：编辑页「添加磁贴」Sheet 额外显示因拿不到图标而被隐藏的磁贴
                        //（无图标通常意味着系统不支持或对应应用已卸载）
                        SwitchPreference(
                            title = stringResource(R.string.debug_show_no_icon_tiles),
                            summary = stringResource(R.string.debug_show_no_icon_tiles_summary),
                            checked = TileCapabilityFlags.showNoIconTiles,
                            onCheckedChange = { enabled ->
                                TileCapabilityFlags.showNoIconTiles = enabled
                            }
                        )

                        // 调试开关：强制显示「设置 → 高级 → 固定磁贴」选项。
                        // 该项正常只在小米平板出现，开启后任何设备都显示，方便在手机上调这个 UI。
                        // 注意只影响显示，不影响切换后的列表迁移逻辑。
                        SwitchPreference(
                            title = stringResource(R.string.debug_force_show_tablet_fixed_tiles),
                            summary = stringResource(R.string.debug_force_show_tablet_fixed_tiles_summary),
                            checked = TileCapabilityFlags.forceShowTabletFixedTiles,
                            onCheckedChange = { enabled ->
                                TileCapabilityFlags.forceShowTabletFixedTiles = enabled
                            }
                        )

                        SwitchPreference(
                            title = stringResource(R.string.debug_satellite),
                            summary = stringResource(R.string.debug_satellite_summary),
                            checked = TileCapabilityFlags.satelliteOverride ?: profile.hasSatellite,
                            onCheckedChange = { enabled ->
                                TileCapabilityFlags.satelliteOverride = enabled
                            }
                        )

                        SwitchPreference(
                            title = stringResource(R.string.debug_cooling_fan),
                            summary = stringResource(R.string.debug_cooling_fan_summary),
                            checked = TileCapabilityFlags.coolingFanOverride ?: profile.hasCoolingFan,
                            onCheckedChange = { enabled ->
                                TileCapabilityFlags.coolingFanOverride = enabled
                            }
                        )

                        // 调试开关：模拟「非大陆版小米系统」。
                        // 大陆版小米会屏蔽外版专属磁贴（vowifi1 / vowifi2，见 TileCatalog.CHINA_MASKED_TILES），
                        // 打开本开关即把 isXiaomiChina 覆盖为 false，让这两枚磁贴在编辑页/添加磁贴列表中出现，
                        // 便于在大陆版机器上验证它们的可见性、添加与写入流程。
                        // 关闭时恢复真实检测值（override = null），不改变任何持久化数据。
                        SwitchPreference(
                            title = stringResource(R.string.debug_simulate_non_china_miui),
                            summary = stringResource(R.string.debug_simulate_non_china_miui_summary),
                            // 只在「被强制为外版」时显示开启；真实外版设备上开关仍为关（它是模拟开关，不是状态镜像）
                            checked = TileCapabilityFlags.xiaomiChinaOverride == false,
                            onCheckedChange = { enabled ->
                                TileCapabilityFlags.xiaomiChinaOverride = if (enabled) false else null
                            }
                        )
                    }
                }
            }

            // ===== prop 门控 =====
            item {
                SmallTitle(
                    text = stringResource(R.string.debug_section_props),
                    insideMargin = PaddingValues(16.dp, 8.dp)
                )
            }

            item {
                // 浮层内卡片：玻璃风格 = GlassCard，经典风格 = secondaryVariant 实色分组
                AppCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    color = MiuixTheme.colorScheme.secondaryVariant,
                ) {
                    Column {
                        // 遍历注册表自动生成开关：新增 prop 后无需改 UI
                        TileRequirement.gatedPropKeys.forEach { key ->
                            // 注册表持有资源 id,在 Composable 上下文解析为文案
                            val label = TileRequirement.gatedPropLabels[key]?.let { stringResource(it) } ?: key
                            SwitchPreference(
                                title = label,
                                summary = stringResource(R.string.debug_simulate, key),
                                checked = TileCapabilityFlags.propOverrides[key]
                                    ?: profile.gatedProps[key]
                                    ?: true,
                                onCheckedChange = { enabled ->
                                    TileCapabilityFlags.propOverrides[key] = enabled
                                }
                            )
                        }
                    }
                }
            }

            // ===== 硬件特性 =====
            item {
                SmallTitle(
                    text = stringResource(R.string.debug_section_features),
                    insideMargin = PaddingValues(16.dp, 8.dp)
                )
            }

            item {
                // 浮层内卡片：玻璃风格 = GlassCard，经典风格 = secondaryVariant 实色分组
                AppCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    color = MiuixTheme.colorScheme.secondaryVariant,
                ) {
                    Column {
                        // 遍历注册表自动生成开关：新增 feature 后无需改 UI
                        TileRequirement.gatedFeatureKeys.forEach { feature ->
                            // 注册表持有资源 id,在 Composable 上下文解析为文案
                            val label = TileRequirement.gatedFeatureLabels[feature]?.let { stringResource(it) } ?: feature
                            SwitchPreference(
                                title = label,
                                summary = stringResource(R.string.debug_simulate, feature),
                                checked = TileCapabilityFlags.featureOverrides[feature]
                                    ?: profile.features[feature]
                                    ?: true,
                                onCheckedChange = { enabled ->
                                    TileCapabilityFlags.featureOverrides[feature] = enabled
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // 「新特性导览」Sheet：版式对齐 OOBE 欢迎页。
    // backdrop 与能力开关 Sheet 同理——本页是独立 Activity，必须显式提供自己录制的那份，
    // 否则玻璃风格下导览面板会退化成不透明纯色（正式入口 App.kt 里也是显式传页面采样层）
    WhatsNewSheet(
        state = whatsNewSheetState,
        backdrop = backdrop,
    )

    // 「需要权限」弹窗：调试页手动触发，用来检查图标/文案版式与「重试失败不关闭」的行为。
    // 本页是独立 Activity，没有根部下发的 LocalOverlayBackdrop；这里显式提供页面自己录制的
    // 那份 backdrop，玻璃风格的弹窗才有模糊可采样（否则会退化成不透明纯色，看起来像「没模糊」）
    CompositionLocalProvider(LocalOverlayBackdrop provides backdrop) {
        PermissionRequiredDialog(state = permissionRequiredState)
    }

    // 添加磁贴到末尾的 Sheet
    AppBottomSheet(
        state = addTileSheetState,
        title = stringResource(R.string.debug_add_tile),
        // 与磁贴编辑页的「添加磁贴」Sheet 一致：网格铺到面板顶端，图标滚动时从标题栏下方滑过
        contentExtendsUnderHeader = true,
        backdrop = backdrop,
    ) { innerPadding ->
        val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp
        // 头部让出的高度由内容自己消费：网格 contentPadding.top、空状态文案的 padding.top 都用它
        val headerHeight = innerPadding.calculateTopPadding()

        if (availableTiles.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = headerHeight + 24.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.debug_no_system_tiles),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // 按分类分组
            val tilesByCategory = remember(availableTiles) {
                availableTiles.groupBy { it.category }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollEndHaptic(HapticFeedbackType.TextHandleMove),
                // 顶部让位交给 contentPadding：视口铺满到面板顶端
                contentPadding = PaddingValues(top = headerHeight + 8.dp, bottom = navBarBottomPadding + 16.dp)
            ) {
                tilesByCategory.forEach { (category, tiles) ->
                    // 分类标题
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = category,
                            style = MiuixTheme.textStyles.subtitle,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }

                    // 磁贴网格
                    gridItems(tiles) { tile ->
                        TileGridCell(
                            icon = rememberTileIcon(tile.value),
                            // 标题来源：系统磁贴用静态清单里的显示名，副标题显示原始 value
                            title = tile.displayName,
                            subtitle = tile.value,
                            contentDescription = tile.displayName,
                            onClick = {
                                scope.launch {
                                    try {
                                        // 获取当前磁贴列表（内部优先直接 API，Shizuku 兜底）
                                        val currentTileList = SecureSettingsHelper.getCurrentTiles(context, allowRootProbe = true).toMutableList()
                                        if (currentTileList.isEmpty()) {
                                            Toast.makeText(context, cannotGetTilesToast, Toast.LENGTH_SHORT).show()
                                            return@launch
                                        }
                                        // 检查是否需要添加 ,edit
                                        val isXiaomi = profile.isXiaomi
                                        val hasEdit = currentTileList.contains("edit")
                                        // 添加磁贴到末尾（在 edit 之前）
                                        if (isXiaomi && hasEdit) {
                                            val editIndex = currentTileList.indexOf("edit")
                                            currentTileList.add(editIndex, tile.value)
                                        } else {
                                            currentTileList.add(tile.value)
                                        }
                                        // 立即设置到系统
                                        val success = SecureSettingsHelper.setCurrentTiles(context, currentTileList, allowRootProbe = true)
                                        if (success) {
                                            Toast.makeText(context, addedToastTemplate.format(tile.displayName), Toast.LENGTH_SHORT).show()
                                            addTileSheetState.dismiss()
                                            refreshDebugInfo()
                                        } else {
                                            Toast.makeText(context, addFailedToast, Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, operationFailedToastTemplate.format(e.message ?: ""), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    // 添加自定义磁贴到末尾的 Sheet：输入任意磁贴值（wifi/bt 或 custom(包名/类名) 等），不做校验
    AppBottomSheet(
        state = addCustomTileSheetState,
        title = stringResource(R.string.debug_add_custom),
        backdrop = backdrop,
        // 关闭动画完成后清空上次输入的磁贴值，避免下次打开残留
        onDismissed = { customTileInput = "" },
    ) {
        val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBarBottomPadding)
        ) {
            AppTextField(
                value = customTileInput,
                onValueChange = { customTileInput = it },
                label = stringResource(R.string.debug_input_hint),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val value = customTileInput.trim()
                    if (value.isEmpty()) {
                        Toast.makeText(context, inputRequiredToast, Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    scope.launch {
                        try {
                            // 获取当前磁贴列表（内部优先直接 API，Shizuku 兜底）
                            val currentTileList = SecureSettingsHelper.getCurrentTiles(context, allowRootProbe = true).toMutableList()
                            if (currentTileList.isEmpty()) {
                                Toast.makeText(context, cannotGetTilesToast, Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            // 检查是否需要添加 ,edit
                            val isXiaomi = profile.isXiaomi
                            val hasEdit = currentTileList.contains("edit")
                            // 添加磁贴到末尾（在 edit 之前）
                            if (isXiaomi && hasEdit) {
                                val editIndex = currentTileList.indexOf("edit")
                                currentTileList.add(editIndex, value)
                            } else {
                                currentTileList.add(value)
                            }
                            // 立即设置到系统
                            val success = SecureSettingsHelper.setCurrentTiles(context, currentTileList, allowRootProbe = true)
                            if (success) {
                                Toast.makeText(context, addedToastTemplate.format(value), Toast.LENGTH_SHORT).show()
                                addCustomTileSheetState.dismiss()
                                customTileInput = ""
                                refreshDebugInfo()
                            } else {
                                Toast.makeText(context, addFailedToast, Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, operationFailedToastTemplate.format(e.message ?: ""), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.debug_add))
            }
        }
    }
}

/**
 * 调试页的动作行。
 *
 * miuix 标准列表行：标题在左、右箭头在右，点击整行触发回调。
 *
 * @param color 不为 null 时，标题使用该颜色且**不显示右箭头**——
 *        纯文字行表示「这是一个动作」而不是「这里可以进去」，同时用颜色区分性质：
 *        - primary：主入口（「添加磁贴」这类常规功能）
 *        - error：「重置已读」这类会改掉用户既有状态的破坏性动作
 *        传 null（默认）则保持常规前景色 + 右箭头。
 */
@Composable
private fun DebugActionRow(
    title: String,
    color: Color? = null,
    onClick: () -> Unit,
) {
    if (color != null) {
        BasicComponent(
            title = title,
            titleColor = BasicComponentDefaults.titleColor(color = color),
            onClick = onClick
        )
    } else {
        BasicComponent(
            title = title,
            titleColor = BasicComponentDefaults.titleColor(),
            endActions = {
                // 右箭头：尺寸 / 颜色照搬 miuix ArrowPreference 的箭头实现，
                // 保证与设置页入口行的视觉完全一致
                // 行尾箭头统一走 ForwardArrowIcon（内部照抄官方 ArrowPreference 的尺寸写法）
                ForwardArrowIcon(modifier = Modifier.align(Alignment.CenterVertically))
            },
            onClick = onClick
        )
    }
}

@Composable
private fun DebugInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface
        )
    }
}
