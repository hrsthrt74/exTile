package com.hrsthrt74.qstile.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.ExTileApplication
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.data.DeviceProfile
import com.hrsthrt74.qstile.data.TileCapabilityFlags
import com.hrsthrt74.qstile.shizuku.Privilege
import com.hrsthrt74.qstile.ui.components.AppStyleSpinnerPreference
import com.hrsthrt74.qstile.ui.components.DialogState
import com.hrsthrt74.qstile.ui.components.ExpandableSettingsCard
import com.hrsthrt74.qstile.ui.components.PreferenceLeadingIcon
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import com.hrsthrt74.qstile.ui.navigation.LocalAppNavigator
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiWriting
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Maintenance
import top.yukonga.miuix.kmp.icon.symbol.MoreSettings
import top.yukonga.miuix.kmp.icon.symbol.PasteEditPoint
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Start
import top.yukonga.miuix.kmp.icon.symbol.Wlan
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 高级分类卡片：创造模式 / 从系统导入磁贴 / 允许匿名统计 / 重新运行引导 / 调试工具。
 *
 * 前四项原先分散在「通用」「数据」「关于」三个分类里，统一收拢到独立的「高级」分类，
 * 使常用设置保持简洁。各项的行为与迁移前完全一致：
 * - 创造模式的开关状态仍由「写系统成功」驱动，写入期间禁用避免连续点击并发写 sysui_qs_tiles；
 * - 创造模式下「从系统导入」仍禁用，并引导去磁贴编辑页按层导入；
 * - 匿名统计开关仍同步 Clarity SDK（开启初始化、关闭标记停止，需重启才完全生效）；
 * - 重新运行引导仍只重置 OOBE 标志，不触碰配置数据。
 *
 * 调试工具入口是从设置页顶栏挪过来的「第二入口」：顶栏按钮只在 debug 变体显示，
 * 这里作为更靠里的常驻入口，release 包也能由此进入 DebugToolsActivity。
 *
 * @param viewModel 设置页 ViewModel（创造模式状态、分类展开状态等）
 * @param scope 页面级协程作用域（Clarity 同意状态与「重新运行引导」都要写 DataStore / SDK，
 *        且卡片会随分类收起离开组合，用组件内作用域会取消正在进行的写入）
 * @param importDialogState 从系统导入确认 Dialog 状态（浮层本体挂在页面级）
 * @param creativeIntroSheetState 创造模式说明 Sheet 的状态（浮层本体挂在页面级；
 *        首次成功开启创造模式时自动 `show()`，平时由开关右侧的 Info 按钮手动打开）
 * @param backdrop 页面 backdrop（下拉选项的玻璃弹窗采样背景；null 时弹窗回退纯色）
 * @param onPermissionRequired 请求弹出「需要权限」弹窗（浮层本体挂在页面级），
 *        参数是「用户点重试时要重新执行的操作」，返回 true 表示成功、弹窗会关闭。
 *        只在确认「当前一条特权通道都没有」时才会调用，有通道时的失败仍走原来的 Toast
 */
@Composable
fun AdvancedCategoryCard(
    viewModel: SettingsViewModel,
    scope: CoroutineScope,
    importDialogState: DialogState,
    creativeIntroSheetState: SheetState,
    backdrop: LayerBackdrop?,
    onPermissionRequired: (suspend () -> Boolean) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // 应用内导航器：.current 只能在 @Composable 上下文读取，
    // 入口在 onClick 普通 lambda 里，故先取出供闭包捕获
    val appNavigator = LocalAppNavigator.current

    // 创造模式开关的结果提示（开启 / 关闭都有系统写入，失败必须让用户知道）
    val creativeReadFailedToast = stringResource(R.string.settings_creative_read_failed)
    val creativeWriteFailedToast = stringResource(R.string.settings_creative_write_failed)
    val creativeExitFailedToast = stringResource(R.string.settings_creative_exit_failed)
    // 平板固定磁贴下拉的写入失败提示（复用「保存失败」文案，不额外新增 key）
    val saveFailedToast = stringResource(R.string.settings_save_failed_toast)

    // 应用风格开关（true=Glass 全套组件 / false=经典组件），与页面共用同一开关
    val glassStyle = LocalThemeSettings.current.progressiveBlur
    // 设备能力快照：只有「小米平板」才需要选固定磁贴（手机固定位恒为 WLAN + 移动数据）
    val profile = remember { DeviceProfile.from(context) }

    /**
     * 首次成功开启创造模式后自动弹一次功能说明。
     *
     * 抽成局部挂起函数的原因：正常开启（[SettingsViewModel.setCreativeMode] 的回调）与
     * 「需要权限」弹窗里的重试是两条路径，必须走同一份判断，
     * 否则会出现「重试成功开了创造模式但没弹说明」的不一致。
     */
    suspend fun showCreativeIntroIfNeeded() {
        // 读过就不再自动弹（之后只能点右侧 Info 查看）
        if (!ConfigRepository.isCreativeIntroSeen(context)) {
            creativeIntroSheetState.show()
        }
    }

    // MS Clarity 匿名统计同意状态（仍和 OOBE 的开关共用同一个 DataStore key）
    val clarityConsent by ConfigRepository.getClarityConsentFlow(context)
        .collectAsState(initial = false)

    ExpandableSettingsCard(
        title = stringResource(R.string.settings_cat_advanced),
        icon = MiuixIcons.Symbol.MoreSettings,
        containerColor = Color(0xFF8C9DAF),
        expanded = viewModel.expandedCategory == SettingsViewModel.SettingsCategory.ADVANCED,
        onToggle = { viewModel.toggleCategory(SettingsViewModel.SettingsCategory.ADVANCED) }
    ) {
        // 第一组：与磁贴布局直接相关的两个入口
        SmallTitle(
            text = stringResource(R.string.settings_section_tiles),
            insideMargin = PaddingValues(start = 20.dp, top = 12.dp)
        )

        // ===== 平板固定磁贴：与系统实际固定的两项保持一致 =====
        // 小米平板默认固定 WLAN + 蓝牙；但开启「通讯共享」后，系统会把它换成与手机一致的
        // WLAN + 移动数据（蓝牙降级为普通磁贴）。若不给用户切换入口，应用会把蓝牙当成固定项、
        // 把移动数据当成可拖拽项，与系统真实布局对不上，保存后还会把布局写歪。
        // 仅小米平板显示：小米手机的固定位没有第二种可能，非小米设备根本没有固定位。
        // 调试工具里的「强制显示平板固定磁贴选项」完全绕过这两个判断（任何设备都显示），
        // 方便在没有平板的机器上检查排版与下拉交互。该标志是 Compose 状态，
        // 这里直接读取，切换后本卡片会立即重组。
        val showTabletFixedTiles = TileCapabilityFlags.forceShowTabletFixedTiles ||
            (profile.isXiaomi && profile.isTablet)
        if (showTabletFixedTiles) {
            AppStyleSpinnerPreference(
                title = stringResource(R.string.settings_tablet_fixed_title),
                summary = stringResource(R.string.settings_tablet_fixed_summary),
                items = listOf(
                    stringResource(R.string.settings_tablet_fixed_option_wifi_bt),
                    stringResource(R.string.settings_tablet_fixed_option_wifi_cell),
                ),
                // 存储值就是选项下标，越界脏数据收敛到第一项（与 ConfigRepository 的校验一致）
                selectedIndex = viewModel.tabletFixedTiles
                    .coerceIn(0, ConfigRepository.TabletFixedTiles.MAX),
                glassStyle = glassStyle,
                backdrop = backdrop,
                onSelectedIndexChange = { index ->
                    // 切换会一并迁移已保存的磁贴列表，写入失败时选中项保持不变并提示
                    viewModel.saveTabletFixedTiles(context, index) { success ->
                        if (!success) {
                            Toast.makeText(context, saveFailedToast, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.Wlan) }
            )
        }

        // ===== 创造模式：两套互相独立的层布局 =====
        SwitchPreference(
            title = stringResource(R.string.settings_creative_title),
            summary = stringResource(R.string.settings_creative_summary),
            checked = viewModel.creativeModeEnabled,
            // 开关状态由「写系统成功」驱动，写入期间禁用避免连续点击并发写 sysui_qs_tiles
            enabled = !viewModel.creativeModeBusy,
            onCheckedChange = { enabled ->
                /**
                 * 失败处理（读取失败 / 写入失败共用）。
                 *
                 * 先判断「现在还有没有可用的特权通道」：
                 * - 有 → 说明不是权限问题（例如 Shizuku 绑定超时、系统拒绝），保留原来的失败 Toast；
                 * - 没有 → 弹「需要权限」弹窗，重试就是再执行一次同样的开关动作。
                 *   弹窗只在重试成功时关闭，失败会留在原地（由弹窗自己弹 Toast）。
                 */
                fun handleFailure(fallbackToast: String) {
                    if (Privilege.hasAnyChannel(context)) {
                        Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
                    } else {
                        onPermissionRequired {
                            val retried = viewModel.applyCreativeMode(context, enabled)
                            if (retried == ConfigRepository.CreativeModeResult.Success) {
                                // 与正常开启路径一致：首次成功开启后弹一次说明
                                if (enabled) showCreativeIntroIfNeeded()
                                true
                            } else {
                                false
                            }
                        }
                    }
                }

                viewModel.setCreativeMode(context, enabled) { result ->
                    when (result) {
                        ConfigRepository.CreativeModeResult.Success -> {
                            // 只在成功 + 开启时触发：写入失败时开关没真的打开，弹说明会让人以为已经生效；
                            // 关闭时当然也不需要说明。
                            if (enabled) scope.launch { showCreativeIntroIfNeeded() }
                        }
                        ConfigRepository.CreativeModeResult.ReadFailed ->
                            handleFailure(creativeReadFailedToast)
                        ConfigRepository.CreativeModeResult.WriteFailed ->
                            handleFailure(if (enabled) creativeWriteFailedToast else creativeExitFailedToast)
                    }
                }
            },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.AiWriting) },
            // 开关右侧的 Info：随时查看「创造模式」说明（首次开启时是自动弹，之后只剩这个入口）
            endActions = {
                // 独立的小圆形点击区：外层 Preference 整行可点（切换开关），
                // 这层 clickable 会先消费掉按下/抬起，不会连带把开关切掉。
                // 30dp 热区：紧挨开关也不显挤（试过 36dp，行尾视觉过重，又改回来了）；
                // 圆形 clip 只是为了点击热区规整（indication 已关，看不到圆形反馈）
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            // indication = null：与编辑页标题行的 Info 一致，不做涟漪/压暗
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            creativeIntroSheetState.show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SymbolIcon(
                        symbol = MiuixIcons.Symbol.Info,
                        contentDescription = stringResource(R.string.creative_intro_info_desc),
                        // Demibold：符号图标是字体轮廓，Regular 在这个尺寸下笔画偏细、
                        // 放在开关旁边容易被当成装饰而不是可点按钮
                        weight = SymbolWeights.Demibold,
                        // 行尾动作的常规弱化色（与 ForwardArrowIcon 同色档）
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        // 图标尺寸保持 20dp（与热区一起回到改动前的大小，只留字重变化）
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        // ===== 从系统导入磁贴：创造模式下系统里显示的是某一层，导进来只会污染普通配置 =====
        ArrowPreference(
            title = stringResource(R.string.settings_import_system_title),
            summary = if (viewModel.creativeModeEnabled) {
                stringResource(R.string.settings_import_system_summary_creative)
            } else {
                stringResource(R.string.settings_import_system_summary)
            },
            enabled = !viewModel.creativeModeEnabled,
            onClick = { importDialogState.show() },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.PasteEditPoint) }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        // 第二组：应用级开关与入口（隐私统计 / 重跑引导 / 调试工具）
        SmallTitle(
            text = stringResource(R.string.settings_section_app),
            insideMargin = PaddingValues(start = 20.dp, top = 12.dp)
        )

        // ===== 允许匿名统计 =====
        // SDK 不支持运行时停止，关闭后需重启应用才能完全停止数据收集
        SwitchPreference(
            title = stringResource(R.string.settings_clarity_title),
            summary = stringResource(R.string.settings_clarity_summary),
            checked = clarityConsent,
            onCheckedChange = { newValue ->
                scope.launch {
                    ConfigRepository.saveClarityConsent(context, newValue)
                    val application = context.applicationContext as? ExTileApplication
                    if (newValue) {
                        // 同意：初始化 Clarity
                        application?.initClarity()
                    } else {
                        // 撤销同意：标记停止状态
                        application?.shutdownClarity()
                    }
                }
            },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.SoundWave) }
        )

        // ===== 调试工具：从顶栏下沉到这里的常驻入口 =====
        // 顶栏那个入口由 SettingsScreen 用 BuildConfig.DEBUG 限定仅 debug 包显示，
        // 这里不设限，release 包也能进调试页排查问题。
        // 单 Activity 后调试页是应用内覆盖层，走导航器而不是 startActivity
        ArrowPreference(
            title = stringResource(R.string.debug_title),
            onClick = { appNavigator?.openDebugTools() },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.Maintenance) }
        )

        // ===== 重新运行首次配置引导 =====
        // 仅重置 OOBE 标志（配置数据保留，可再次导入覆盖），壳层监听到标志变 false 后自动切回 OOBE 页面
        ArrowPreference(
            title = stringResource(R.string.settings_rerun_oobe_title),
            onClick = {
                scope.launch {
                    ConfigRepository.saveOobeCompleted(context, false)
                }
            },
            startAction = { PreferenceLeadingIcon(MiuixIcons.Symbol.Start) }
        )
    }
}
