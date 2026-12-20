package com.hrsthrt74.qstile.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.data.DeviceProfile
import com.hrsthrt74.qstile.data.TileCatalog
import com.hrsthrt74.qstile.shizuku.Privilege
import com.hrsthrt74.qstile.shizuku.ShizukuHelper
import com.hrsthrt74.qstile.tile.TileAddHelper
import com.hrsthrt74.qstile.ui.AppTopBar
import com.hrsthrt74.qstile.ui.MaxContentWidth
import com.hrsthrt74.qstile.ui.TopBarIconButton
import com.hrsthrt74.qstile.ui.components.AppDialog
import com.hrsthrt74.qstile.ui.components.FeatureCard
import com.hrsthrt74.qstile.ui.components.LocalOverlayBackdrop
import com.hrsthrt74.qstile.ui.components.PermissionStatusCard
import com.hrsthrt74.qstile.ui.components.PermissionRequiredDialog
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import com.hrsthrt74.qstile.ui.components.SymbolIconButtonSize
import com.hrsthrt74.qstile.ui.components.rememberDialogState
import com.hrsthrt74.qstile.ui.components.rememberPermissionRequiredState
import com.hrsthrt74.qstile.ui.components.rememberPermissionState
import com.hrsthrt74.qstile.ui.navigation.LocalAppNavigator
import com.hrsthrt74.qstile.ui.rememberBlurBackdrop
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * OOBE（首次使用引导）页面。
 *
 * 版式走标准 Scaffold 三段式（与其它页面一致）：[AppTopBar] 小顶栏（标题不在顶栏显示，
 * 只放返回/跳过图标，带毛玻璃）→ [HorizontalPager] 内容区（挂 backdrop 录制层）→
 * 底部主按钮栏（bottomBar 槽，textureBlur 毛玻璃）。
 *
 * 注意内容区**不**用 paddingValues 做容器内边距：内容要能从顶栏/底栏下方穿过去，
 * 栏体的毛玻璃才有东西可采样；「别被栏挡住」改由各 Step 滚动内容的上下 Spacer 占位。
 *
 * 五步用 [HorizontalPager] 右到左滑动翻页（0→1→2→3→4）；系统返回键在非首页时
 * 回到上一页，首页退出应用（页面级 BackHandler，非弹窗场景 miuix 不提供）。
 * P1/P2/P3 左上角 IconButton 仍保留，点击同样动画翻页。
 *
 * 右上角「跳过」入口在 P0-P3 全程可见（点击弹二次确认，确认按钮带 3 秒倒计时冷静期），
 * 仅 P4 完成页隐藏。
 *
 * - P0 欢迎页：跳过（二次确认）或「开始使用」
 * - P1 数据与隐私页：MS Clarity 匿名统计同意开关
 * - P2 权限页：WRITE_SECURE_SETTINGS 授权引导（Shizuku 可选），可跳过（二次提醒）
 * - P3 首次配置页：引导在控制中心摆放 exTile 磁贴，然后从系统导入生成展开/收起配置
 * - P4 配置完成页：onCompleted() 回调完成整个 OOBE
 *
 * @param onRequestShizukuPermission Shizuku 权限请求入口（由 MainActivity 下传，接收结果回调）
 * @param onCompleted OOBE 完成回调（由壳层标记 oobe_completed=true）
 */
@Composable
fun OobeScreen(
    onRequestShizukuPermission: ((Boolean) -> Unit) -> Unit,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 触觉反馈：底部按钮按下时提供震动反馈，与主页交互手感一致
    val haptic = LocalHapticFeedback.current

    // 主题设置：由 ExTileTheme 通过 LocalThemeSettings 同步提供。
    // enableBlur 控制模糊总开关，progressiveBlur 决定顶栏形态（玻璃渐进模糊 / 原版普通模糊）
    val themeSettings = LocalThemeSettings.current

    // 顶底栏模糊：与主页 / 设置页同一套机制 —— 内容区挂 layerBackdrop 录制画面，
    // 栏体用 textureBlur（或 GlassTopAppBar）采样该图层做毛玻璃。
    // 模糊关闭或 RuntimeShader 不支持时返回 null，栏体退回不透明纯色（见下方各栏的降级分支）
    val backdrop = rememberBlurBackdrop(enabled = themeSettings.enableBlur)

    // 顶栏滚动行为：OOBE 用小标题形态（不折叠），但**必须**与被滚动内容联动——
    // 顶栏玻璃带的浮现值取自 TopAppBarState.contentOffset（即滚动量），不联动就永远是 0。
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(state = topAppBarState)

    // 五步 Pager 状态：0=欢迎 1=数据与隐私 2=权限 3=首次配置 4=完成
    val pagerState = rememberPagerState(initialPage = 0) { 5 }

    // 每页各一份独立的滚动状态。不放在各 Step 内部用 rememberScrollState()：
    // HorizontalPager（beyondViewportPageCount=5）会把 5 页全部保留在组合里，
    // 页面内部的状态不会随翻页销毁，翻回来还会停在之前滚到的位置。
    val pageScrollStates = remember { List(5) { ScrollState(0) } }

    // 翻页即重置滚动进度：
    // 1) 各页内容回到顶部（顺带保证再次进入某页时是"从头看"的体验）；
    // 2) 顶栏玻璃带的浮现值来自 scrollBehavior.state.contentOffset，不同步归零的话，
    //    翻到下一页时顶栏会残留上一页滚出来的磨砂带。
    LaunchedEffect(pagerState.currentPage) {
        pageScrollStates.forEach { it.scrollTo(0) }
        topAppBarState.contentOffset = 0f
        topAppBarState.overscrollOffset = 0f
    }

    // 翻页动画：统一使用较缓的 tween，避免默认动画过快，让引导页切换更从容。
    // 各翻页入口（按钮 / 返回键 / 对话框确认）共用此 spec，保持手感一致。
    val pageChangeSpec = tween<Float>(
        durationMillis = 400,
        easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)
    )

    // P1 数据与隐私页：MS Clarity 匿名统计同意状态
    // 默认 false，用户选择后立即保存到 DataStore
    val clarityConsent = ConfigRepository.getClarityConsentFlow(context)
        .collectAsState(initial = false)

    // P1 数据与隐私页：自动检查更新开关状态
    // 默认 false（可选项，用户不主动开启就不联网），与设置页「检查更新」Sheet 共享同一状态
    val autoCheckUpdate = ConfigRepository.getAutoCheckUpdateFlow(context)
        .collectAsState(initial = false)

    // 用户协议确认只属于本次引导页面状态，使用 rememberSaveable 保证旋转屏幕时不丢失。
    val legalDocumentsRead = rememberSaveable { mutableStateOf(false) }

    // 页面级返回：非弹窗场景，miuix 不提供，故手动注册。
    // 不在第 0 页时按系统返回键动画翻回上一页；第 0 页时不拦截（退出应用）。
    //
    // 额外条件「没有子页面覆盖层」：本页 BackHandler 注册得比 MainApp 里
    // 负责关闭覆盖层的那个**更晚**，BackHandler 是先注册后响应，
    // 所以这里一旦 enabled，P1 点开《隐私政策》后按返回会先翻回 P0、文档页还压在上面。
    // 覆盖层打开期间必须让出返回键。
    val hasAppOverlay = LocalAppNavigator.current?.hasOverlay == true
    BackHandler(enabled = pagerState.currentPage > 0 && !hasAppOverlay) {
        scope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1, animationSpec = pageChangeSpec)
        }
    }

    // P0 跳过引导确认对话框
    val skipDialogState = rememberDialogState()
    // P1 未授权时跳过确认对话框
    val skipNoPermissionDialogState = rememberDialogState()
    // P2 系统中未找到 exTile 磁贴提示对话框
    val noExtileDialogState = rememberDialogState()
    // P2 无收纳磁贴提示对话框（收纳数 <=0 时阻止进入下一步）
    val noHiddenTileDialogState = rememberDialogState()
    // 不支持设备：长按「不支持」提示卡片后弹出的跳过确认对话框（确定需等倒计时结束）
    val unsupportedSkipDialogState = rememberDialogState()
    // 「需要权限」弹窗：P2 从系统导入失败、且当前没有任何可用通道（Shizuku / Root / 权限）时弹出
    val permissionRequiredState = rememberPermissionRequiredState()

    // 三个跳过确认弹窗各自独立的 3 秒倒计时：
    // 弹窗弹出后需等待倒计时结束才能点击「跳过」，防止误触直接跳过引导；
    // 倒计时数字实时显示在确认按钮文案后缀「(n)」
    val skipCountdown = rememberSkipCountdown(skipDialogState.show)
    val skipNoPermissionCountdown = rememberSkipCountdown(skipNoPermissionDialogState.show)
    val unsupportedSkipCountdown = rememberSkipCountdown(unsupportedSkipDialogState.show)

    // P1 权限状态机（Shizuku 完全可选，授权后不再依赖），含初始加载与前台自动衔接。
    // Root 授权不在这里自动探测：由权限卡片的「Root 授权」按钮在用户点击时触发
    val permState = rememberPermissionState(onRequestShizukuPermission)

    // P2 系统导入结果与加载状态（异步操作必须加 isLoading 防闪烁）
    var importResult by remember { mutableStateOf<ConfigRepository.SystemImportResult?>(null) }
    var isImporting by remember { mutableStateOf(false) }

    // 是否已确认添加过 exTile 磁贴（系统弹窗回调返回 TILE_ADDED/ALREADY_ADDED 后置 true，用于置灰「添加磁贴」按钮）
    var tileAddRequested by remember { mutableStateOf(false) }

    // 设备能力快照（P2 磁贴摘要的显示名映射用）
    val profile = remember { DeviceProfile.from(context) }

    // Toast 文案在 Composable 上下文预解析,避免协程/回调内 context.getString 触发「非配置感知」lint 错误
    val readFailedToast = stringResource(R.string.oobe_read_failed_toast)

    // 不支持设备的判断：类原生 AOSP 系统（非厂商定制 ROM）且 Android 15（SDK 35）及以上。
    // 该场景下本应用依赖的 WRITE_SECURE_SETTINGS 磁贴切换方案不可用，因此在欢迎页（P0）拦截：
    // 展示错误提示并禁用「开始使用」按钮，阻止用户进入引导后续步骤；
    // 「跳过」入口保留（二次确认弹窗带 3 秒倒计时），为误判设备提供逃生通道。
    val isUnsupportedDevice = profile.isAosp && profile.sdkInt >= 35

    // 第三方定制系统（既非小米系也非类原生 AOSP，如 ColorOS / OneUI / OriginOS 等）：
    // 该类系统对 QS 磁贴机制有不同程度的魔改，磁贴切换可能无法正常工作。
    // 与上面的 isUnsupportedDevice 不同，这里只做软提示——欢迎页展示「可能不兼容」卡片，
    // 不禁用「开始使用」，用户仍可正常完成引导自行验证；
    // 两个判定以 isAosp 互补，天然互斥，不会同时命中。
    val isThirdPartyRom = profile.isThirdPartyRom

    // 各 Step 内容区底部间距：统一变量控制，便于后续全局调整。
    // 注意：底部按钮已移入 Scaffold 的 bottomBar 槽，内容区高度由 Scaffold 下发的
    // paddingValues.bottom 自动扣掉按钮栏高度，因此这里只需保留纯粹的视觉留白。
    val stepContentBottomSpacing = 48.dp

    /**
     * 处理一次导入结果，返回「导入是否真正成功」。
     *
     * 抽出来的原因：首次导入与「需要权限」弹窗里的重试都要做同一套后处理
     * （NoExtile / 无收纳磁贴各自的引导弹窗），否则重试成功后引导会消失。
     */
    fun handleImportResult(result: ConfigRepository.SystemImportResult): Boolean {
        importResult = result
        return when (result) {
            // 未找到 exTile 锚点：弹窗引导先添加磁贴
            is ConfigRepository.SystemImportResult.NoExtile -> {
                noExtileDialogState.show()
                false
            }
            // 读取失败：交给调用方区分「权限问题」还是「别的故障」
            is ConfigRepository.SystemImportResult.ReadFailed -> false
            // 导入成功：若没有收纳磁贴（hideCount<=0）则配置无效，弹窗提醒并阻止进入「确认保存」
            is ConfigRepository.SystemImportResult.Success -> {
                if (result.hideCount <= 0) noHiddenTileDialogState.show()
                true
            }
        }
    }

    /** 执行系统导入（P2 主按钮） */
    fun runImport() {
        scope.launch {
            isImporting = true
            val result = ConfigRepository.importSystemTiles(context)
            isImporting = false
            if (handleImportResult(result)) return@launch

            // 读取失败：有别的特权通道 → 保留原来的「无法读取系统配置」；
            // 一条通道都没有 → 弹「需要权限」，重试就是再导入一次并走同一套后处理
            if (result is ConfigRepository.SystemImportResult.ReadFailed) {
                if (Privilege.hasAnyChannel(context)) {
                    Toast.makeText(context, readFailedToast, Toast.LENGTH_SHORT).show()
                } else {
                    permissionRequiredState.show {
                        isImporting = true
                        try {
                            handleImportResult(ConfigRepository.importSystemTiles(context))
                        } finally {
                            // 等待授权时关闭弹窗也要恢复导入按钮。
                            isImporting = false
                        }
                    }
                }
            }
        }
    }

    /**
     * 请求系统把 exTile 磁贴加入当前 QS 磁贴集合（SDK 33+）。
     * 系统会弹出确认框，用户同意后磁贴即加入集合；回调仅作兜底，无需强提示。
     *
     * 具体实现（含回调判定、添加后延迟展开控制中心）统一收敛在 [TileAddHelper]，
     * 磁贴编辑页「更多」菜单里的同名操作复用同一份逻辑，保证两处行为一致。
     *
     * @param tileLabel 磁贴显示名（由调用方用 [stringResource] 获取，避免在普通函数里
     *   用 context.getString 触发「Querying resource values」lint 警告）
     */
    fun requestAddTile(tileLabel: String) {
        TileAddHelper.requestAdd(
            context = context,
            tileLabel = tileLabel,
            scope = scope,
            // 磁贴已在集合中：把按钮置灰（引导用户直接去排布磁贴）
            onAdded = { tileAddRequested = true },
        )
    }

    // ==================== 局部 UI 函数（闭包捕获，不显式传参） ====================

    /**
     * P0 欢迎页：app 图标 + 特性列表，「跳过」图标由外层统一顶栏的 actions 提供。
     *
     * @param contentPadding Scaffold 下发的边距（top=顶栏高度、bottom=底部按钮栏高度）：
     *   只在滚动内容里当上下占位用，让首屏内容不被栏挡住，同时内容仍能从栏下穿过
     */
    @Composable
    fun WelcomeStep(contentPadding: PaddingValues, scrollState: ScrollState) {
        // 用 BoxWithConstraints 拿到内容区的实际高度，再用 heightIn(min = maxHeight) 把内容撑满：
        // 给带 verticalScroll 的 Column 直接加 fillMaxSize 是无效的 —— 滚动容器传给子级的
        // 最大高度是「无限」，fillMaxSize 会被忽略，Arrangement.SpaceBetween 随之退化成简单堆叠，
        // 于是图标不靠上、特性卡不靠下（都挤在顶部）。撑满之后余量才有地方可分配。
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(scrollState)
                    // 内容不足一屏时撑满可用高度；超出一屏时按内容高度自然滚动
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                // 刻意只有两个子级（图标组 / 特性卡组）：全部余量落在两者之间，
                // 表现为「图标贴顶、卡片贴底、中间留白随屏幕高度自动伸缩」
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // APP 图标 + 标题：顶部避开顶栏后再留 36dp 视觉呼吸
                Column(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = contentPadding.calculateTopPadding() + 36.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_extile),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(88.dp)
                    )
                    Text(
                        text = stringResource(R.string.oobe_welcome_title),
                        style = MiuixTheme.textStyles.title1,
                    )
                    Spacer(Modifier.height(16.dp))
                }
                // 特性列表卡片：底部避开按钮栏后再留 8dp，保证最后一张卡不贴边
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = contentPadding.calculateBottomPadding() + 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureCard(
                        icon = MiuixIcons.Symbol.GridView,
                        title = stringResource(R.string.oobe_feature_qs_title),
                        summary = stringResource(R.string.oobe_feature_qs_desc)
                    )
                    FeatureCard(
                        icon = MiuixIcons.Symbol.Backup,
                        title = stringResource(R.string.oobe_feature_efficient_title),
                        summary = stringResource(R.string.oobe_feature_efficient_desc)
                    )
                    FeatureCard(
                        icon = MiuixIcons.Symbol.Lock,
                        title = stringResource(R.string.oobe_feature_offline_title),
                        summary = stringResource(R.string.oobe_feature_offline_desc)
                    )
                    // 不支持的设备（类原生 AOSP + Android 15 及以上）：追加醒目错误提示卡片，
                    // 告知用户本应用在该环境下无法使用（此时「开始使用」已禁用）。
                    // 长按该卡片可弹出跳过确认对话框，等待 3 秒倒计时结束后即可强制完成引导
                    if (isUnsupportedDevice) {
                        UnsupportedDeviceCard(
                            onLongPress = {
                                // 长按触发触觉反馈（与全局长按交互手感一致）
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                unsupportedSkipDialogState.show()
                            }
                        )
                    }
                    // 第三方定制系统（非小米非类原生 AOSP）：追加「可能不兼容」软提示卡片。
                    // 仅提醒用户磁贴功能可能异常，不拦截引导流程
                    if (isThirdPartyRom) {
                        ThirdPartyRomCard()
                    }
                }
            }
        }
    }

    /** P1 数据与隐私页：MS Clarity 匿名统计同意开关（[contentPadding] 同 [WelcomeStep]） */
    @Composable
    fun PrivacyStep(contentPadding: PaddingValues, scrollState: ScrollState) {
        // 内容区
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部栏占位
            Spacer(modifier = Modifier.height(contentPadding.calculateTopPadding()))
             Card(
                 modifier = Modifier.fillMaxWidth(),
             ) {
                 Image(
                     painter = painterResource(R.drawable.illus_privacy),
                     contentDescription = null,
                     modifier = Modifier.height(152.dp).align(Alignment.CenterHorizontally)
                 )
             }
            Spacer(modifier = Modifier.height(24.dp))
            // 标题
            Text(
                text = stringResource(R.string.oobe_privacy_title),
                style = MiuixTheme.textStyles.title1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.oobe_privacy_subtitle),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))

            // 法律文档使用 App 内置的离线副本，用户无需联网即可阅读。
            //
            // 整行可点：点复选框、点文案、或点这一行两侧的空白，都算一次勾选/取消。
            // （24dp 的复选框本体太小，整行命中更符合手指操作习惯）
            // 三个细节：
            // 1) 用 toggleable 而不是 clickable —— 读屏会把整行播报成「复选框」，
            //    点击也带标准的选中/取消语义；
            // 2) Checkbox 自身 onClick 传 null，否则内外两层各自处理点击，语义重复
            //    （无障碍会念两遍），还有双触发的风险；
            // 3) 行内的「隐私政策 / 用户协议」仍是 Text 内部的 LinkAnnotation 处理，
            //    它们比父级更靠内，命中时先被链接消费，不会误触发整行勾选。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = legalDocumentsRead.value,
                        interactionSource = remember { MutableInteractionSource() },
                        // 去掉水波纹：整行宽度的涟漪太吵，勾选状态本身已经是最好的反馈
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = { legalDocumentsRead.value = it }
                    )
                    // 上下各扩 8dp：命中区从「一行文字」撑到约 40dp，
                    // 手指更容易按到；这里只是留白变宽，不加任何背景
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    state = if (legalDocumentsRead.value) ToggleableState.On else ToggleableState.Off,
                    onClick = null,
                    modifier = Modifier.size(24.dp)
                )

                // 应用内导航器：CompositionLocal 的 .current 只能在 @Composable 上下文读取，
                // 而链接点击是普通 lambda，故先取出供闭包捕获
                val appNavigator = LocalAppNavigator.current
                // 统一的链接点击处理：根据 LinkAnnotation 的 tag 解析文档类型并打开 Docs 对应 Tab。
                // 这里不再使用被弃用的 StringAnnotation + ClickableText，而是把点击行为与样式内嵌在
                // LinkAnnotation.Clickable 中，由 Text 组件内部的 BasicText 自动渲染可点击区域并回调。
                val openLegalDocument: (LinkAnnotation) -> Unit = { link ->
                    if (link is LinkAnnotation.Clickable) {
                        runCatching { DocsTab.valueOf(link.tag) }
                            .getOrNull()
                            // 单 Activity：文档页是应用内覆盖层，把 Tab 直接交给导航器。
                            // 原来那套 Intent + EXTRA_TAB 字符串传递（以及「枚举序列化后
                            // getStringExtra 取不到」的坑）随 DocsActivity 一并删除
                            ?.let { tab -> appNavigator?.openDocs(tab) }
                    }
                }

                val legalText = AnnotatedString.Builder().apply {
                    // 各段文案均来自资源;分段拼接保证英文语序下链接定位依然正确
                    append(stringResource(R.string.oobe_legal_prefix))
                    pushLink(
                        LinkAnnotation.Clickable(
                            tag = DocsTab.PRIVACY_POLICY.name,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = MiuixTheme.colorScheme.primary,
                                    textDecoration = TextDecoration.Underline
                                )
                            ),
                            linkInteractionListener = openLegalDocument
                        )
                    )
                    append(stringResource(R.string.oobe_link_privacy))
                    pop()
                    append(stringResource(R.string.oobe_legal_connector))
                    pushLink(
                        LinkAnnotation.Clickable(
                            tag = DocsTab.TERMS_OF_SERVICE.name,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = MiuixTheme.colorScheme.primary,
                                    textDecoration = TextDecoration.Underline
                                )
                            ),
                            linkInteractionListener = openLegalDocument
                        )
                    )
                    append(stringResource(R.string.oobe_link_terms))
                    pop()
                }.toAnnotatedString()

                // 使用 Text（内部为 BasicText）渲染带链接的文本，点击由 LinkAnnotation 的监听器处理
                Text(
                    text = legalText,
                    style = TextStyle(
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = MiuixTheme.textStyles.body2.fontSize
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 自动检查更新开关：可选项，默认关闭；开启后应用冷启动时会联网访问
            // GitHub 检查新版本，发现新版本时弹窗提示（无更新 / 失败均静默）
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                SwitchPreference(
                    title = stringResource(R.string.oobe_update_switch_title),
                    summary = stringResource(R.string.oobe_update_switch_summary),
                    checked = autoCheckUpdate.value,
                    onCheckedChange = { newValue ->
                        scope.launch {
                            ConfigRepository.saveAutoCheckUpdate(context, newValue)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 同意开关
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                SwitchPreference(
                    title = stringResource(R.string.oobe_clarity_switch_title),
                    summary = stringResource(R.string.oobe_clarity_switch_summary),
                    checked = clarityConsent.value,
                    onCheckedChange = { newValue ->
                        scope.launch {
                            ConfigRepository.saveClarityConsent(context, newValue)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 说明卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    // 收集的数据说明
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.oobe_data_collected_title),
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.oobe_data_collected_list),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }

                    HorizontalDivider()

                    // 不收集的数据说明
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.oobe_data_not_collected_title),
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.oobe_data_not_collected_list),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            // 内容区底部间距（与 PermissionStep / SetupStep 保持一致）
            Spacer(modifier = Modifier.height(stepContentBottomSpacing))
            // 底部按钮栏占位
            Spacer(modifier = Modifier.height(contentPadding.calculateBottomPadding()))
        }
    }

    /** P1 权限页：授权引导（底部按钮由外层统一提供，已授权显示「下一步」，未授权显示「跳过」） */
    @Composable
    fun PermissionStep(contentPadding: PaddingValues, scrollState: ScrollState) {
        // Toast 文案在 Composable 上下文预解析,避免回调内 context.getString 触发「非配置感知」lint 错误
        val noShizukuToast = stringResource(R.string.home_no_shizuku_toast)
        Column(modifier = Modifier.fillMaxSize()) {
            // 内容区
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 顶部栏占位
                Spacer(modifier = Modifier.height(contentPadding.calculateTopPadding()))
                // 插图
                Card(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(R.drawable.illus_permission),
                        contentDescription = null,
                        modifier = Modifier.height(152.dp).align(Alignment.CenterHorizontally)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                // 标题
                Text(
                    text = stringResource(R.string.oobe_permission_title),
                    style = MiuixTheme.textStyles.title1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.oobe_permission_subtitle),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                // 醒目提醒
                Text(
                    text = stringResource(R.string.oobe_permission_warning),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                // 权限引导卡片（通用组件）：OOBE 复用主页卡片，仅传 4 个回调；
                // 不传 isLoading（默认 false）与 onShowAdbGuide（默认 null，隐藏 adb 入口）
                PermissionStatusCard(
                    status = permState.status,
                    onRootGrant = { permState.rootGrant() },
                    onLaunchShizuku = {
                        // 已安装未运行：引导打开 Shizuku 应用
                        val launchIntent = context.packageManager
                            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
                        if (launchIntent != null) {
                            // 标记：用户从 Shizuku 返回后自动衔接请求授权
                            permState.markAutoRequestAfterResume()
                            context.startActivity(launchIntent)
                        } else {
                            Toast.makeText(context, noShizukuToast, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRequestShizukuPermission = { permState.request() },
                    onAutoGrant = { permState.autoGrant() },
                    // OOBE 同样开启 adb 手动授权入口（指引对话框内置于 PermissionStatusCard）
                    showAdbGuide = true
                )

                // 内容区底部间距（与 PrivacyStep / SetupStep 保持一致）
                Spacer(modifier = Modifier.height(stepContentBottomSpacing))
                // 底部按钮栏占位
                Spacer(modifier = Modifier.height(contentPadding.calculateBottomPadding()))
            }
        }
    }

    /** P2 首次配置页：引导摆放磁贴 + 从系统导入并预览（底部按钮由外层统一提供） */
    @Composable
    fun SetupStep(contentPadding: PaddingValues, scrollState: ScrollState) {
        val successResult = importResult as? ConfigRepository.SystemImportResult.Success
        // 磁贴显示名在 Composable 作用域用 stringResource 获取，
        // 避免在 onClick（普通 lambda）里查资源触发 lint 警告
        val tileLabel = stringResource(R.string.tile_label)
        Column(modifier = Modifier.fillMaxSize()) {
            // 内容区
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 顶部栏占位
                Spacer(modifier = Modifier.height(contentPadding.calculateTopPadding()))
                // 插图
                Card(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(R.drawable.illus_sort),
                        contentDescription = null,
                        modifier = Modifier.height(152.dp).align(Alignment.CenterHorizontally)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                // 标题
                Text(
                    text = stringResource(R.string.oobe_setup_title),
                    style = MiuixTheme.textStyles.title1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.oobe_setup_subtitle),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 锚点规则说明（两条要点）
                Card(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp),
                        ) {
                        RuleRow(
                            icon = MiuixIcons.Symbol.ChevronForward,
                            title = stringResource(R.string.oobe_rule_before_title),
                            summary = stringResource(R.string.oobe_rule_before_desc)
                        )
                        HorizontalDivider()
                        RuleRow(
                            icon = MiuixIcons.Symbol.ChevronBackward,
                            title = stringResource(R.string.oobe_rule_after_title),
                            summary = stringResource(R.string.oobe_rule_after_desc)
                        )
                    }
                }


                // 导入进度：异步操作加载中
                AnimatedVisibility(visible = isImporting) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfiniteProgressIndicator()
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.oobe_importing),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }

                // 导入成功且配置合法（有收纳磁贴）时展示预览卡片；
                // 无收纳磁贴时配置无效，不展示卡片（避免「我已配置完成」时出现卡片造成误导）
                val showPreview = successResult != null && !isImporting && successResult.hideCount > 0
                AnimatedVisibility(visible = showPreview) {
                    ImportPreviewCard(
                        result = successResult!!,
                        profile = profile
                    )
                }

                // 一键引导在系统里添加 exTile 磁贴（SDK 33+ 系统弹窗）。
                // 已确认添加过（回调返回 TILE_ADDED/ALREADY_ADDED）则按钮置灰禁用。
                //
                // 导入成功、进入「预览 + 确认保存」状态后这个按钮就没意义了（磁贴已经在系统里，
                // 底部主按钮也已切成「确认保存」），所以让它整体退场。
                // 用 AnimatedContent 而不是给预览卡留超大下边距把它挤出屏幕：
                // - 不传 transitionSpec / sizeTransform，直接吃默认的淡入淡出 + 尺寸过渡；
                // - 退场时整段（12dp 间距 + 按钮）一起收起，不会留下一条空洞。
                AnimatedContent(
                    targetState = showPreview,
                    label = "oobeAddTileButton",
                ) { previewVisible ->
                    if (!previewVisible) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    requestAddTile(tileLabel)
                                },
                                enabled = !tileAddRequested,
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.oobe_add_tile_button))
                            }
                        }
                    }
                }

                // 内容区底部间距（与 PrivacyStep / PermissionStep 保持一致）
                Spacer(modifier = Modifier.height(stepContentBottomSpacing))
                // 底部按钮栏占位
                Spacer(modifier = Modifier.height(contentPadding.calculateBottomPadding()))
            }
        }
    }

    /** P3 配置完成页：对勾 + 文案（点击「开始使用」完成 OOBE） */
    @Composable
    fun DoneStep(contentPadding: PaddingValues, scrollState: ScrollState) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 内容区：垂直水平居中
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 顶部栏占位
                Spacer(modifier = Modifier.height(contentPadding.calculateTopPadding()))
                SymbolIcon(
                    symbol = MiuixIcons.Symbol.Ok,
                    contentDescription = null,
                    weight = SymbolWeights.Demibold,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(96.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.oobe_done_title),
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.oobe_done_desc),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(128.dp))
                // 底部按钮栏占位
                Spacer(modifier = Modifier.height(contentPadding.calculateBottomPadding()))
            }
        }
    }

    // 底栏渐变遮罩：上透下不透（都用 surface 色，只改 alpha）。
    // 用 colorStops 让 65% 处就接近不透明，而不是一路线性到 100% ——
    // 否则按钮上沿正好落在半透明段，背后滚动的卡片会从按钮边缘「透出来」显得脏。
    val barScrimBrush = Brush.verticalGradient(
        0.0f to MiuixTheme.colorScheme.surface.copy(alpha = 0f),
        0.65f to MiuixTheme.colorScheme.surface.copy(alpha = 0.92f),
        1.0f to MiuixTheme.colorScheme.surface,
    )

    // ==================== 最外层结构：Scaffold（小顶栏 + 内容 Pager + 底部按钮栏） ====================
    // 与 HomeScreen / SettingsScreen / DebugToolsScreen 统一走标准 Scaffold 写法：
    // 顶栏放 topBar 槽、底部主按钮放 bottomBar 槽、内容区拿 paddingValues 自行避让。
    // 好处：内容区高度由 Scaffold 自动扣掉顶栏/底栏高度，滚动内容不会被底部按钮压住，
    // 且 start/end 边距自带横屏挖孔避让（旧的手写 Column + weight 方案做不到）。
    Scaffold(
        topBar = {
            // 统一自适应顶栏（与主页/设置页同款）：渐进模糊开→GlassTopAppBar，关→原版顶栏普通模糊。
            // 用 useLargeTitle=false 收成「小顶栏」形态——标题本来就在各页内容区，顶栏只放图标。
            AppTopBar(
                title = "",
                largeTitle = "",
                useLargeTitle = false,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                progressive = themeSettings.progressiveBlur,
                navigationIcon = {
                    // 只有 P1-P3 需要返回；P0（首页）与 P4（完成页）不显示。
                    // 用 TopBarIconButton 跟随顶栏形态：玻璃态→GlassIconButton，原版→IconButton
                    if (pagerState.currentPage in 1..3) {
                        TopBarIconButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        pagerState.currentPage - 1,
                                        animationSpec = pageChangeSpec
                                    )
                                }
                            }
                        ) {
                            SymbolIcon(
                                MiuixIcons.Symbol.Back,
                                contentDescription = stringResource(R.string.common_back),
                                modifier = Modifier.size(SymbolIconButtonSize),
                            )
                        }
                    }
                },
                actions = {
                    // 除最后一页（P4 完成页）外，右上角始终显示「跳过」入口（点击弹二次确认）。
                    // 不支持的设备同样可见：确认弹窗自带 3 秒倒计时冷静期，防止误触强制跳过
                    if (pagerState.currentPage != 4) {
                        TopBarIconButton(
                            onClick = {
                                skipDialogState.show()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        ) {
                            SymbolIcon(
                                MiuixIcons.Symbol.Close1,
                                contentDescription = stringResource(R.string.oobe_skip),
                                modifier = Modifier.size(SymbolIconButtonSize),
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            // 底部主按钮栏（下一步 / 跳过 / 确认保存 / 开始使用）。
            // 放进 bottomBar 槽后，Scaffold 会把本栏实测高度计入内容区的 paddingValues.bottom，
            // 内容区拿这个值做「滚动内容的内边距」（见各 Step 的 contentPadding）。
            //
            // 背景：一层「上透下不透」的竖向渐变（surface 从 alpha 0 渐到不透明）——
            // 滚到按钮下方的内容会自然淡出，越靠近按钮底边越接近纯 surface，
            // 既保证按钮下方干净、可读，又不会像纯色栏那样切出一条生硬的边界。
            // 刻意不用毛玻璃：OOBE 是引导流，纯渐变更轻、也不会和顶栏的玻璃带来回抢视觉。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 渐变铺满整条栏（含 inset 与内边距区域），否则底边会露出未被覆盖的缝隙
                    .background(barScrimBrush)
                    // 底部导航栏安全区（垂直）+ 横屏挖孔的左右安全区：
                    // bottomBar 由 Scaffold 贴底摆放、不经过 contentWindowInsets，故需自己 padding
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    // 小屏设备的左右边距
                    .padding(horizontal = 16.dp)
                    // 上间距（与内容区分隔）+ 下留白（导航栏安全区已由上面的 inset padding 提供）
                    .padding(top = 16.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 宽屏最大宽度：与内容区一致，避免大屏上按钮被拉得过宽
                Column(modifier = Modifier.widthIn(max = MaxContentWidth - 32.dp)) {
                    when (pagerState.currentPage) {
                        // P0 欢迎页：开始使用。
                        // 不支持的设备（类原生 AOSP + Android 15 及以上）时禁用按钮（保留展示，置灰不可点），
                        // 阻止用户进入引导后续步骤
                        0 -> Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch { pagerState.animateScrollToPage(1, animationSpec = pageChangeSpec) }
                            },
                            enabled = !isUnsupportedDevice,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.oobe_get_started)) }

                        // P1 数据与隐私页：阅读并勾选法律文档后才能进入下一步。
                        1 -> Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch { pagerState.animateScrollToPage(2, animationSpec = pageChangeSpec) }
                            },
                            enabled = legalDocumentsRead.value,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.common_next)) }

                        // P2 权限页：已授权→下一步；未授权→跳过（需二次确认）
                        2 -> if (permState.status == ShizukuHelper.PermissionStatus.GRANTED) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch { pagerState.animateScrollToPage(3, animationSpec = pageChangeSpec) }
                                },
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.common_next)) }
                        } else {
                            TextButton(
                                text = stringResource(R.string.oobe_skip),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = { skipNoPermissionDialogState.show() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // P3 配置页：导入成功且有收纳磁贴→确认保存；否则→我已配置完成（触发导入）。
                        // 只有 hideCount > 0（配置有效）才显示「确认保存」，无收纳时停留在「我已配置完成」。
                        3 -> {
                            val successResult = importResult as? ConfigRepository.SystemImportResult.Success
                            if (successResult != null
                                && !isImporting
                                && successResult.hideCount > 0
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch { pagerState.animateScrollToPage(4, animationSpec = pageChangeSpec) }
                                    },
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.oobe_confirm_save)) }
                            } else {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        runImport()
                                    },
                                    enabled = !isImporting,
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.oobe_setup_done)) }
                            }
                        }

                        // P4 完成页：开始使用（完成整个 OOBE）
                        4 -> Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCompleted()
                            },
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.oobe_get_started)) }
                    }
                }
            }
        },
    ) { paddingValues ->
        // 页面切换区：HorizontalPager 右到左翻页动画（0→1→2→3→4），
        // userScrollEnabled=false 禁止用户手势滑动，翻页只由按钮/返回键触发；
        // beyondViewportPageCount=5 预加载全部页面，翻页时内容不会白屏。
        //
        // 关键：这里**不**给容器加 paddingValues 的上下边距。内容必须能从顶栏/底栏下方穿过去，
        // 栏体的毛玻璃才有东西可采样（与主页 AppPager 的做法一致）；
        // 「内容别被栏挡住」改成各页滚动内容自己的上下内边距（见各 Step 的 contentPadding）。
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = 5,
            modifier = Modifier
                .fillMaxSize()
                // 内容挂 backdrop 录制层：顶栏/底栏的毛玻璃都从这里采样。
                // 模糊关闭时为 null，跳过挂载，栏体同时退回不透明纯色
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                // 只避让横屏挖孔的左右系统 inset（竖屏为 0），上下交给内容内边距处理
                .padding(
                    start = paddingValues.calculateStartPadding(LocalLayoutDirection.current),
                    end = paddingValues.calculateEndPadding(LocalLayoutDirection.current),
                )
        ) { page ->
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = MaxContentWidth)
                        .align(Alignment.Center)
                ) {
                    when (page) {
                        0 -> WelcomeStep(paddingValues, pageScrollStates[0])
                        1 -> PrivacyStep(paddingValues, pageScrollStates[1])
                        2 -> PermissionStep(paddingValues, pageScrollStates[2])
                        3 -> SetupStep(paddingValues, pageScrollStates[3])
                        4 -> DoneStep(paddingValues, pageScrollStates[4])
                    }
                }
            }
        }
    }

    // ==================== 对话框 ====================

    // P0 跳过引导确认：确认按钮在 3 秒倒计时结束前禁用（文案带剩余秒数），防止误触直接跳过
    AppDialog(
        state = skipDialogState,
        title = stringResource(R.string.oobe_skip_dialog_title),
        summary = stringResource(R.string.oobe_skip_dialog_summary),
        // 倒计时期间按钮文案带剩余秒数后缀，倒计时结束恢复纯文案
        confirmText = if (skipCountdown > 0) stringResource(R.string.oobe_skip_with_countdown, skipCountdown)
                      else stringResource(R.string.oobe_skip),
        confirmEnabled = skipCountdown <= 0,
        onConfirm = { onCompleted() }
    )

    // P2 未授权跳过确认（再次提醒后放行）：确认按钮同样带 3 秒倒计时冷静期
    AppDialog(
        state = skipNoPermissionDialogState,
        title = stringResource(R.string.oobe_skip_no_perm_dialog_title),
        summary = stringResource(R.string.oobe_skip_no_perm_dialog_summary),
        // 倒计时期间按钮文案带剩余秒数后缀，倒计时结束恢复纯文案
        confirmText = if (skipNoPermissionCountdown > 0) stringResource(R.string.oobe_skip_with_countdown, skipNoPermissionCountdown)
                      else stringResource(R.string.oobe_skip),
        confirmEnabled = skipNoPermissionCountdown <= 0,
        onConfirm = { scope.launch { pagerState.animateScrollToPage(3, animationSpec = pageChangeSpec) } }
    )

    // P2 未找到 exTile 磁贴提示
    AppDialog(
        state = noExtileDialogState,
        title = stringResource(R.string.oobe_no_extile_dialog_title),
        summary = stringResource(R.string.oobe_no_extile_dialog_summary),
        cancelText = stringResource(R.string.common_close),
        confirmText = stringResource(R.string.common_got_it),
        onConfirm = {}
    )

    // P2 无收纳磁贴提示：收纳数 <=0 时配置无效，阻止进入下一步
    AppDialog(
        state = noHiddenTileDialogState,
        title = stringResource(R.string.oobe_no_hidden_dialog_title),
        summary = stringResource(R.string.oobe_no_hidden_dialog_summary),
        confirmText = stringResource(R.string.common_got_it),
        onConfirm = {}
    )

    // 不支持设备：长按「不支持」卡片后的强制跳过确认对话框。
    // 确定按钮在倒计时（3 秒）结束前禁用，防止误触强制跳过 OOBE；
    // 倒计时数字实时显示在按钮文案后缀「(n)」，倒计时结束后按钮自动可点
    AppDialog(
        state = unsupportedSkipDialogState,
        title = stringResource(R.string.oobe_unsupported_skip_dialog_title),
        summary = stringResource(R.string.oobe_unsupported_skip_dialog_summary),
        // 倒计时期间按钮文案带上剩余秒数后缀，倒计时结束恢复纯文案
        confirmText = if (unsupportedSkipCountdown > 0) stringResource(R.string.oobe_skip_with_countdown, unsupportedSkipCountdown)
                      else stringResource(R.string.oobe_skip_guide),
        confirmEnabled = unsupportedSkipCountdown <= 0,
        onConfirm = { onCompleted() }
    )

    // 「需要权限」弹窗：P2 从系统导入失败且没有任何可用通道时弹出。
    // OOBE 是独立 Activity 作用域，没有 App.kt 下发的 LocalOverlayBackdrop；
    // 这里显式提供本页自己录制的那份，玻璃风格下才有模糊可采样
    CompositionLocalProvider(LocalOverlayBackdrop provides backdrop) {
        PermissionRequiredDialog(state = permissionRequiredState)
    }
}

/**
 * 跳过确认弹窗的 3 秒倒计时。
 *
 * 弹窗显示（[show] 为 true）时从 5 开始每秒递减；关闭时协程随 key 变化自动取消，
 * 下次弹出重新从 5 开始计数，保证每次都有完整的冷静期。
 * 倒计时期间确认按钮禁用（文案带剩余秒数后缀「(n)」），防止误触强制跳过引导。
 *
 * @param show 对应弹窗的显示状态
 * @return 剩余秒数（0 表示倒计时结束，确认按钮可点击）
 */
@Composable
private fun rememberSkipCountdown(show: Boolean): Int {
    var countdown by remember { mutableStateOf(3) }
    LaunchedEffect(show) {
        if (show) {
            // 弹窗每次重新弹出都重置为 3 秒倒计时
            countdown = 3
            while (countdown > 0) {
                delay(1000)
                countdown--
            }
        }
    }
    return countdown
}

/**
 * 不支持设备提示卡片（P0 欢迎页）。
 *
 * 当设备为「类原生 AOSP 系统 + Android 15（SDK 35）及以上」时展示，版式与 [FeatureCard] 保持一致
 * （图标 + 标题 + 说明两行），但改用 errorContainer 背景 + error 色图标做醒目错误提醒。
 * 配合外层逻辑：此时「开始使用」按钮已禁用，用户无法正常继续引导。
 *
 * 长按本卡片（[onLongPress]）可绕过拦截弹出跳过确认，等待倒计时结束后强制完成引导——
 * 这是为「误判为不支持」的设备准备的逃生通道（右上角「跳过」入口同样可用），
 * 确认按钮带 3 秒冷静期防止误触。
 *
 * @param onLongPress 长按回调（由外层弹出跳过确认对话框）
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnsupportedDeviceCard(onLongPress: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            // combinedClickable 同时接管普通点击与长按：普通点击不做事（保持原「不可点」外观，
            // 仅长按有效），长按触发 onLongPress；涟漪提示本卡片可交互
            .combinedClickable(
                onClick = { },
                onLongClick = onLongPress
            ),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SymbolIcon(
                symbol = MiuixIcons.Symbol.Close1,
                contentDescription = null,
                weight = SymbolWeights.Demibold,
                // 图标用 error 色强调错误语义
                tint = MiuixTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.oobe_unsupported_title),
                    // 文字用 onErrorContainer，保证在 errorContainer 底上清晰可读
                    color = MiuixTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.oobe_unsupported_contact),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

/**
 * 第三方定制系统「可能不兼容」提示卡片（P0 欢迎页）。
 *
 * 当设备为「既非小米系（MIUI/HyperOS）也非类原生 AOSP」的第三方定制 ROM（如 ColorOS / OneUI 等）
 * 时展示，版式与 [FeatureCard] 保持一致（图标 + 标题 + 说明两行）。
 * 仅做软提示：卡片不可交互、无拦截逻辑，「开始使用」与「跳过」均正常可用；
 * 视觉上与 [UnsupportedDeviceCard] 的硬拦截区分——中性 surfaceContainer 底色，
 * 仅用 error 色 Info 图标承载「警示但非错误」语义（miuix 无 warning 色系）。
 */
@Composable
private fun ThirdPartyRomCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SymbolIcon(
                symbol = MiuixIcons.Symbol.Info,
                contentDescription = null,
                weight = SymbolWeights.Demibold,
                // 图标用 error 色强调警示语义，中性卡片底避免与硬拦截的 errorContainer 卡混淆
                tint = MiuixTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.oobe_compat_warning_title)
                )
                Text(
                    text = stringResource(R.string.oobe_compat_warning_desc),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}

/**
 * 锚点规则要点行（P2 首次配置页）。
 * 图标 + 加粗标题 + 说明文案。
 */
@Composable
private fun RuleRow(
    icon: VariableSymbol,
    title: String,
    summary: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SymbolIcon(
            symbol = icon,
            contentDescription = null,
            weight = SymbolWeights.Demibold,
            tint = MiuixTheme.colorScheme.primary,
            modifier = Modifier.graphicsLayer(rotationZ = -90f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1
            )
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}

/**
 * 系统导入结果预览卡片（P2 首次配置页）。
 * 两行布局：每行左侧为计数（标签 + 大数字），右侧为该组磁贴的显示名摘要。
 *
 * @param result 系统导入成功结果
 * @param profile 设备能力快照（磁贴显示名映射用）
 */
@Composable
private fun ImportPreviewCard(
    result: ConfigRepository.SystemImportResult.Success,
    profile: DeviceProfile
) {
    // UI 层过滤：小米设备的系统磁贴列表末尾自带「edit」磁贴，导入时收起配置末尾也会补回 edit
    // （数据配置保持原样，保证收起时仍有编辑入口，此处不改动 result 中的任何数据），
    // 但预览卡片不需要展示它，也与保留/收纳计数无关——仅在展示层排除，与 TileConfigViewModel 的派生逻辑一致。
    // 同理，大陆版小米上「屏蔽展示」的磁贴（vowifi1 / vowifi2，见 TileCatalog.CHINA_MASKED_TILES）
    // 也只在展示层排除：它们仍留在导入结果与写入系统的那份参数列表里，不会因为一次 OOBE 被删掉。
    // 保留组 = 收起配置去掉 edit 与屏蔽项；收纳组 = 展开配置去掉保留部分后同样去掉 edit 与屏蔽项，
    // 两组计数均基于过滤后的列表，保证数字与展示的磁贴一致
    val keepTiles = result.collapsedTiles.filter {
        it != "edit" && !TileCatalog.isMaskedForDisplay(it, profile)
    }
    val hiddenTiles = result.expandedTiles
        .filter { it !in result.collapsedTiles }
        .filter { it != "edit" && !TileCatalog.isMaskedForDisplay(it, profile) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 分隔符随语言解析:中文顿号、英文逗号
            val separator = stringResource(R.string.common_list_separator)
            // 第一行：保留组（左侧计数 + 右侧磁贴名，edit 不展示不计数）
            ImportPreviewRow(
                label = stringResource(R.string.oobe_preview_keep),
                count = keepTiles.size,
                tileNames = keepTiles.joinToString(separator) { TileCatalog.getDisplayName(it, profile) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // 第二行：收纳组（左侧计数 + 右侧磁贴名，edit 不展示不计数）
            ImportPreviewRow(
                label = stringResource(R.string.oobe_preview_hide),
                count = hiddenTiles.size,
                tileNames = if (hiddenTiles.isEmpty()) stringResource(R.string.common_none)
                            else hiddenTiles.joinToString(separator) { TileCatalog.getDisplayName(it, profile) }
            )
        }
    }
}

/**
 * 导入预览单行（保留 / 收纳各一行）。
 * 左侧为计数 Column（标签 + 主题色大数字），右侧为磁贴显示名摘要，顶部对齐。
 *
 * @param label 行标签（保留 / 收纳）
 * @param count 该组磁贴数量
 * @param tileNames 该组磁贴的显示名摘要文本
 */
@Composable
private fun ImportPreviewRow(
    label: String,
    count: Int,
    tileNames: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 计数列：标签在上、大数字在下，与右侧磁贴名区分主次
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote2
            )
            Text(
                text = "$count",
                style = MiuixTheme.textStyles.title2,
                color = MiuixTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        // 磁贴名摘要：占据剩余宽度，可折行
        Text(
            text = tileNames,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f)
        )
    }
}
