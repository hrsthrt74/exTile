package com.hrsthrt74.qstile.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

/**
 * Sheet 内容左右留白：玻璃 16dp / 经典 24dp。
 *
 * 经典 [WindowBottomSheet] 用库默认的 `BottomSheetDefaults.insideMargin` = `DpSize(24.dp, 0.dp)`；
 * 玻璃 [GlassBottomSheet] 的库默认值是 `GlassBottomSheetDefaults.InsideMargin` = `DpSize(12.dp, 0.dp)`
 * （0.9.5-beta04 从 24dp 收窄到 12dp），但官方 demo 的 12dp 在小米 17 这类窄边框屏上显得太贴边，
 * 所以本项目玻璃风格**显式传 16dp**（见 [AppBottomSheet] 里的 `sheetInsideMargin`）。
 * 16 是「官方 12」与「经典 24」之间的折中：比 classic 紧凑，又不像 demo 那样贴到边上。
 *
 * 关键：miuix 的 `insideMargin.width` 由库自己施加在**头部**（拖动条 / 标题行 / 标题行动作区 /
 * `headerBottomContent`）与**正文**两处（`BottomSheetContentLayout` 的 `headerContent` 和 `bodyContent`
 * 都 `.padding(horizontal = insideMargin.width)`）。所以普通 Sheet 的内容**不需要**我们再补任何左右
 * padding——数值只能通过 `insideMargin` 给，补在内容上就是叠一层。
 *
 * 只有两类地方需要显式拿到这个数值（都用 [sheetSideInset]）：
 * - `fullBleedContent = true` 的 Sheet：`insideMargin` 被置 0，头部与正文都不再有内边距；
 * - [AppBottomSheet] 内部给「铺满型」的标题行动作区 / 头部槽位补边。
 *
 * 历史：本项目曾为了让两种风格切换时内容不跳，在玻璃态给内容额外补 12dp（凑成 24dp，即两种风格都
 * 24dp）。之后先改成跟官方 demo 完全一致（12dp），观感太贴边，最终定为 16dp。
 */
internal val GlassSheetSideInset = 16.dp
internal val ClassicSheetSideInset = 24.dp

/**
 * 当前应用风格下 Sheet 内容的左右留白：玻璃 [GlassSheetSideInset]（16dp）/ 经典 [ClassicSheetSideInset]（24dp）。
 *
 * 只给「自己做留白」的地方用（铺满型 Sheet 的列表 `contentPadding` / 头部 padding，以及
 * [AppBottomSheet] 里铺满型的标题行动作区）。普通 Sheet 的留白由 miuix 按 `insideMargin` 施加，
 * **不要**再用它加一遍。
 */
@Composable
internal fun sheetSideInset(): Dp =
    if (LocalThemeSettings.current.progressiveBlur) GlassSheetSideInset else ClassicSheetSideInset

/**
 * Sheet 内容底部在「各 Sheet 自己给的避让」之上再补的一点留白。
 *
 * 各 Sheet 自己给的是 `sheetBottomPadding()` = 导航条 + 8dp，而左右留白现在是 16dp（玻璃）——
 * 底部比左右还紧，会明显「贴底」。这里在**容器**底部统一再补 8dp，使实际底部留白 ≈
 * 导航条 + 16dp，与左右基本齐平，也与官方 demo 的
 * `.navigationBarsPadding().padding(bottom = 16.dp)` 一致。
 *
 * 只作用于**非**铺满型 Sheet：添加磁贴那类铺满型列表底部本来就有 64dp 的手势区留白，
 * 再补只会白缩短一截视口。
 */
internal val SheetContentBottomInset = 8.dp

/**
 * 底部 Sheet 的显示状态。
 *
 * 统一管理一个底部 Sheet 的显示/隐藏，并封装「请求关闭」逻辑（点击遮罩 / 按下返回键 / 下拉拖拽）。
 * 页面中不再需要为每个 Sheet 单独声明 `var showXxx by remember { mutableStateOf(false) }` 并重复编写
 * `onDismissRequest = { showXxx = false }`，改用本状态后只需：
 *
 * ```
 * val addSheetState = rememberSheetState()
 * // 打开
 * addSheetState.show()
 * // 关闭（由 AppBottomSheet 内部自动调用，页面无需手动处理）
 * addSheetState.dismiss()
 * ```
 *
 * @param initialShow 初始是否显示
 */
@Stable
class SheetState(initialShow: Boolean = false) {

    /** 当前是否显示（只读，外部通过 [show]/[dismiss] 控制） */
    var show by mutableStateOf(initialShow)
        private set

    /** 打开 Sheet */
    fun show() {
        show = true
    }

    /** 关闭 Sheet（等价于点击遮罩/返回键时的行为，供 Sheet 内容里的按钮调用） */
    fun dismiss() {
        show = false
    }
}

/**
 * 创建并记住一个 [SheetState]。
 *
 * @param initialShow 初始是否显示
 */
@Composable
fun rememberSheetState(initialShow: Boolean = false): SheetState =
    remember { SheetState(initialShow) }

/**
 * 统一的底部 Sheet 组件。
 *
 * 封装 [WindowBottomSheet]，将项目内所有 Sheet 的重复逻辑集中到一处：
 * - **请求关闭统一处理**：点击遮罩 / 按下返回键 / 下拉拖拽时自动调用 [SheetState.dismiss]，
 *   页面不再需要重复编写 `onDismissRequest = { showXxx = false }`
 * - **返回键行为统一控制**：通过 [allowDismiss] 参数统一控制是否允许返回/拖拽关闭（miuix 0.9.3
 *   内置 NavigationBackHandler 已自动生效，无需页面手动注册 BackHandler）
 * - **关闭后清理统一入口**：通过 [onDismissed] 在关闭动画完成后集中执行状态清理（如清空输入框内容）
 *
 * 玻璃风格下改用官方 [GlassBottomSheet]（0.9.5 miuix-glass 方案），经典风格保留 [WindowBottomSheet]，
 * 两者随「应用风格」开关（LocalThemeSettings.progressiveBlur）统一切换，调用方无需感知。
 *
 * **头部浮层（miuix 0.9.5-rc01 起）**：玻璃 [GlassBottomSheet] 的标题栏不再独占一段高度，而是**浮在内容之上**，
 * 内容区顶部让出的高度由组件通过 `content` 的 [PaddingValues] 下发（`progressiveBlur` 默认开：滚动时
 * 头部绘制渐进模糊带 + 底色遮罩，内容可以从头部下方滑过）。
 * - 普通 Sheet：本封装默认把这段内边距施加在内容容器上，**调用点无需改动**——内容仍然从标题栏下方开始，
 *   只是滚动时会在标题栏下缘被模糊带盖一下（内容本身不会滑到头部下方）；
 * - 可滚动内容想真正「延伸到顶部」（条目滑到头部下方、被模糊带盖住）时传 [contentExtendsUnderHeader] = true：
 *   顶部内边距**原样交给内容**，由滚动容器自己消费（`LazyColumn(contentPadding = innerPadding)`,
 *   或 `verticalScroll(...).padding(innerPadding)`）——`fullBleedContent = true` 隐含此行为。
 *
 * 头部下方追加内容（如分段 TabRow / 搜索框）用 [headerBottomContent]：玻璃风格它会被放进 Sheet 的
 * 头部槽位（属于头部、随头部一起浮在内容之上、不会被模糊带模糊），经典风格则退化为内容顶部的普通一行
 * （经典头部是堆叠式，没有浮层可放），两种风格调用点都不用再自己测量头部高度。
 *
 * @param state Sheet 的显示状态（由 [rememberSheetState] 创建）
 * @param modifier 应用到 Sheet 内容上的修饰符
 * @param title 标题（显示在 Sheet 顶部居中）
 * @param startAction 标题行左侧的动作区；为 null 时不显示
 * @param endAction 标题行右侧的动作区（如搜索按钮）；为 null 时不显示
 * @param headerBottomContent 标题下方、属于头部的内容（如分段 TabRow / 搜索框）；为 null 时不显示。
 *   玻璃风格走官方头部槽位（`GlassBottomSheet(headerBottomContent = ...)`），
 *   经典风格退化为内容顶部的一行——两种风格的横向补边由本组件统一处理，调用点不要再自己加左右 padding
 * @param allowDismiss 是否允许通过拖拽 / 返回手势 / 点击遮罩关闭；为 false 时这些操作不生效
 * @param showCloseAction 是否在标题栏**左槽位**放一个默认的「关闭 Sheet」按钮；默认跟随 [allowDismiss]
 *   （能关就给按钮关）。调用点自己传了 [startAction] 时这个参数不起作用——左槽位只有一个位置，
 *   以调用点的为准（例如「添加磁贴」Sheet 左槽位是搜索按钮，那里没地方再放关闭）。
 *   玻璃风格走 [GlassIconButton]（继承 Sheet 头部的 44dp 玻璃胶囊），经典风格是普通 [IconButton]。
 * @param enableNestedScroll 是否启用内容的嵌套滚动（用于下拉关闭联动）
 * @param onDismissed 关闭动画完成后的回调（用于清理临时状态）；注意 show 为 false 但从未显示时不会触发
 * @param maxHeightFraction 内容区最大高度占窗口高度的比例。
 *   超高的内容（如可滚动列表）会在受限高度内滚动，避免 sheet 几乎占满整屏；
 *   注意约束作用于内容区，面板顶部的拖动条/标题会在此基础上叠加数十 dp
 * @param fullBleedContent 内容是否「铺满」面板左右边缘（Sheet 的 `insideMargin` 置 0、不加容器级内边距）。
 *   默认 false：左右留白交给 Sheet 的 `insideMargin`——玻璃 16dp / 经典 24dp（见 [GlassSheetSideInset]），
 *   即与官方 demo 完全一致，本组件不再额外补边。
 *   设为 true 时由内容自己按 [sheetSideInset] 留白——用于「列表要铺满、头部浮在上层」
 *   的 Sheet（添加磁贴），那里顶部淡出遮罩、玻璃头部采样的 backdrop、Tab 切换的横向滑动都需要
 *   整幅宽度；只要 Sheet 还有内边距，列表视口就被缩在里面，滑动时内容会在面板内侧被硬切出一条边。
 *   同时这类 Sheet 的顶部内边距不会被容器消费，而是交给内容自己（见 [contentExtendsUnderHeader]）。
 * @param contentExtendsUnderHeader 内容是否「延伸到头部下方」——可滚动内容专用。
 *   为 true 时容器**不**加顶部内边距，把 [PaddingValues] 交给内容，让滚动容器自己让位：
 *   `LazyColumn(contentPadding = innerPadding)`（或 `verticalScroll(...).padding(innerPadding)`）。
 *   这样滚动视口从面板顶端开始，条目能滑到头部（标题栏 / [headerBottomContent]）下方并被模糊带盖住；
 *   若由容器让位（默认），视口就已经在头部下方，条目永远滑不进头部区域。
 *   注意：非滚动内容不要开——它会把内容顶到头部下面去。`fullBleedContent = true` 隐含开启。
 * @param content Sheet 内容。拿到的是「Sheet 头部占用的顶部高度」：
 *   普通 Sheet（未开 [contentExtendsUnderHeader]）恒为 0（已由容器消费）；
 *   开启后（含铺满型）为头部实测高度（含 [headerBottomContent]），应作为滚动容器的 `contentPadding.top`
 * @param backdrop 玻璃风格下 Sheet 采样页面背景用的 backdrop；默认取 [LocalOverlayBackdrop]。
 *   主界面由 App.kt 统一下发，独立 Activity（调试页等）没有这层 provider，
 *   不显式传入时为 null —— 玻璃面板会退化成**不透明纯色**（很显眼的「样式不对」），
 *   此时把页面自己录制的 backdrop 传进来即可
 */
@Composable
fun AppBottomSheet(
    state: SheetState,
    modifier: Modifier = Modifier,
    title: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    headerBottomContent: (@Composable () -> Unit)? = null,
    allowDismiss: Boolean = true,
    showCloseAction: Boolean = allowDismiss,
    enableNestedScroll: Boolean = true,
    onDismissed: (() -> Unit)? = null,
    maxHeightFraction: Float = 0.85f,
    fullBleedContent: Boolean = false,
    contentExtendsUnderHeader: Boolean = false,
    backdrop: Backdrop? = LocalOverlayBackdrop.current,
    content: @Composable (PaddingValues) -> Unit,
) {
    // 读取当前窗口高度（与 miuix 内部一致），按比例计算内容区的最大高度
    val windowInfo = LocalWindowInfo.current
    val maxContentHeight = windowInfo.containerDpSize.height * maxHeightFraction

    // 随应用风格开关切换：true=玻璃风格 GlassBottomSheet，false=经典 WindowBottomSheet
    val glassStyle = LocalThemeSettings.current.progressiveBlur

    // 左右留白：两种风格的**普通** Sheet 全部由 Sheet 自己的 `insideMargin` 施加
    // （玻璃 16dp / 经典 24dp，见 [sheetInsideMargin]；`BottomSheetContentLayout` 里
    // headerContent 与 bodyContent 各有一层 `padding(horizontal = insideMargin.width)`），
    // 内容侧**不能**再补：早先「玻璃态补 12dp」的补偿已删除，再补一次就是 16+12=28 / 24+12=36。
    //
    // 只有铺满型 Sheet 需要我们自己补——它的 insideMargin 被置 0，头部和正文都贴边了。
    val fullBleedSideInset = if (fullBleedContent) sheetSideInset() else 0.dp

    // 标题行左右动作区 / 头部槽位的补边：普通 Sheet 的头部已被 insideMargin.width 缩进，
    // 恒为 0；铺满型 Sheet 补当前风格的留白（玻璃 16dp / 经典 24dp），
    // 这样动作区、头部槽位、内容三者的左右边缘依然对齐。
    val headerActionInset = fullBleedSideInset
    // 左槽位最终内容：调用点给了 startAction 就用它，否则放默认的关闭按钮。
    // 注意要在补边（headerActionInset）之前决定，补边对两者一视同仁。
    val autoCloseAction: (@Composable () -> Unit)? = if (showCloseAction) {
        { SheetCloseAction(state = state) }
    } else {
        null
    }
    val resolvedStartAction: (@Composable () -> Unit)? = startAction ?: autoCloseAction

    val sheetStartAction: (@Composable () -> Unit)? = resolvedStartAction?.let { action ->
        if (headerActionInset > 0.dp) {
            {
                Box(modifier = Modifier.padding(start = headerActionInset)) {
                    action()
                }
            }
        } else {
            action
        }
    }
    val sheetEndAction: (@Composable () -> Unit)? = endAction?.let { action ->
        if (headerActionInset > 0.dp) {
            {
                Box(modifier = Modifier.padding(end = headerActionInset)) {
                    action()
                }
            }
        } else {
            action
        }
    }

    // Sheet 自身的内边距：铺满型置 0（留白交给内容），否则给当前风格的左右留白。
    // - 玻璃：**显式**传 [GlassSheetSideInset]（16dp）。库默认是 12dp，直接用默认值会太贴边；
    //   这个值只影响头部/正文的横向缩进，不改面板几何（宽度、圆角、拖动条位置都不变）。
    // - 经典：用库默认的 `BottomSheetDefaults.insideMargin`（24dp）。
    // 高度分量恒为 0：底部留白统一由内容容器的 [SheetContentBottomInset] 给，
    // 两种风格才不会各自算一套。
    val sheetInsideMargin = if (fullBleedContent) {
        DpSize(0.dp, 0.dp)
    } else if (glassStyle) {
        DpSize(GlassSheetSideInset, 0.dp)
    } else {
        BottomSheetDefaults.insideMargin
    }

    // 标题下方的头部内容（如分段 TabRow / 搜索框）：
    // - 玻璃风格交给 Sheet 的头部槽位，属于头部、浮在内容之上，且**不会被头部模糊带模糊**；
    // - 经典风格没有浮层头部槽位，只能退化成内容顶部的一行（在 sheetContent 的经典分支里渲染）。
    // 横向补边统一走 headerActionInset（与标题行动作区同一套规则），调用点不要再自己加左右 padding。
    val sheetHeaderBottomContent: (@Composable () -> Unit)? = headerBottomContent?.let { body ->
        {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = headerActionInset)
            ) {
                body()
            }
        }
    }

    // 内容区共用：限制最大高度为窗口高度的 maxHeightFraction（内容少时按实际高度，
    // 内容超高时可滚动列表在受限高度内滚动）。
    // 同时标记「内容位于浮层内」：磁贴格子会自动改用紧凑尺寸（64dp），调用方无需传参。
    // 左右内边距**不加**在这里：普通 Sheet 由 Sheet 的 insideMargin 处理（玻璃 16dp / 经典 24dp），
    // 铺满型 Sheet 的 insideMargin 为 0、留白由内容自己按 [sheetSideInset] 给。
    // 这里只补底部一点留白（[SheetContentBottomInset]），见下。
    //
    // 顶部内边距（innerPadding）来自玻璃 Sheet 的浮层头部：rc01 起标题栏不再单独占一行，
    // 而是覆盖在内容之上，头部实测高度用 PaddingValues 回传给内容，由内容决定谁来让出来：
    // - 默认由容器让位（内容整体下移），调用点不用改；
    // - 开了 contentExtendsUnderHeader 则原样交给内容（滚动容器自己消费），
    //   这样列表视口铺满到面板顶端、条目能滑到头部下方（「延伸到顶部」）。
    val contentOwnsHeaderPadding = fullBleedContent || contentExtendsUnderHeader
    // 底部额外留白：铺满型不补（它的列表底部自带 64dp 手势区留白），其余统一补 8dp
    val contentBottomInset = if (fullBleedContent) 0.dp else SheetContentBottomInset
    val sheetContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        CompositionLocalProvider(LocalTileCellInOverlay provides true) {
            // 高度上限要按「让位方式」换算，否则两种模式会差一整个头部：
            // - 容器让位：padding 在 heightIn **外侧**，它先占掉头部高度、再把剩余空间交给 heightIn，
            //   所以 heightIn(maxContentHeight) 约束的是纯内容，总高 = maxContentHeight + 头部；
            // - 内容自己让位：heightIn 直接约束整块内容（里面已经含了头部让位段），
            //   若仍写 maxContentHeight，Sheet 就比原来矮了一个头部（首屏可见内容少一截）。
            //   因此这里必须把头部高度补回上限，两种模式的总高才一致。
            //
            // 底部留白放在 heightIn **内侧**（链上更靠后 = 更靠近内容）：这样它算在高度上限之内，
            // 面板总高不会被它顶出 maxHeightFraction 之外。
            val headerHeight = if (contentOwnsHeaderPadding) innerPadding.calculateTopPadding() else 0.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (contentOwnsHeaderPadding) Modifier else Modifier.padding(innerPadding))
                    .heightIn(max = maxContentHeight + headerHeight)
                    .padding(bottom = contentBottomInset)
            ) {
                content(if (contentOwnsHeaderPadding) innerPadding else PaddingValues(0.dp))
            }
        }
    }

    if (glassStyle) {
        GlassBottomSheet(
            show = state.show,
            backdrop = backdrop,
            title = title,
            startAction = sheetStartAction,
            endAction = sheetEndAction,
            // 官方头部槽位：钉在标题下方、参与头部高度测量，列表的 innerPadding 会自动包含它
            headerBottomContent = sheetHeaderBottomContent ?: {},
            // 渐进模糊头部（标题栏浮在内容之上、滚动时出现模糊带）。
            // 关键：rc03 把该参数的默认值从 true 改成了 false（commit「default GlassBottomSheet
            // progressiveBlur to false」），而本项目的整套 Sheet 观感（头部浮层 + 内容顶部让位 +
            // 标题下方 TabRow/搜索框伸到头顶）都按「开启」设计，故这里**必须显式传 true**，
            // 否则会退回堆叠式头部（内容起始位置和模糊带都没了）。
            progressiveBlur = true,
            modifier = modifier,
            allowDismiss = allowDismiss,
            enableNestedScroll = enableNestedScroll,
            insideMargin = sheetInsideMargin,
            onDismissRequest = { state.dismiss() },
            // 官方组件退场动画完成后回调，避免遮罩常驻吞触摸
            onDismissFinished = { onDismissed?.invoke() },
            content = sheetContent,
        )
    } else {
        WindowBottomSheet(
            show = state.show,
            title = title,
            startAction = sheetStartAction,
            endAction = sheetEndAction,
            modifier = modifier,
            allowDismiss = allowDismiss,
            enableNestedScroll = enableNestedScroll,
            insideMargin = sheetInsideMargin,
            // 请求关闭（遮罩/返回/拖拽）统一交给状态管理，页面无需重复编写
            onDismissRequest = { state.dismiss() },
            onDismissFinished = { onDismissed?.invoke() },
            // 经典风格的头部是堆叠式（独占一行，不覆盖内容），没有浮层槽位：
            // 把头部内容渲染成内容顶部的一行，内容从它下方开始
            // （此时 innerPadding 恒为 0，内容不需要让位）
            content = {
                if (sheetHeaderBottomContent != null) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        sheetHeaderBottomContent()
                        sheetContent(PaddingValues(0.dp))
                    }
                } else {
                    sheetContent(PaddingValues(0.dp))
                }
            },
        )
    }
}

/**
 * 标题栏左槽位的默认关闭按钮（[AppBottomSheet] 在调用点没给 `startAction` 时自动放进去）。
 *
 * - 玻璃风格：[GlassIconButton]——它在 Sheet 头部会从 `LocalGlassHeaderContext` 继承 44dp 玻璃胶囊
 *   （材质 / 描边 / 按压动效 / 滚动渐显），与官方 demo 里的头部按钮完全同一套实现。
 *   没有 backdrop 时（调试工具页、Oobe 这类独立 Activity 没有 `LocalOverlayBackdrop`）它会退化成
 *   实色胶囊，仍然看得见，不会出现「摸不到按钮」。
 * - 经典风格：普通 [IconButton] + 实心 X 图标，与改造前的标题栏动作区观感一致。
 *
 * 点击先补一次长按档触觉（与 AppChip、搜索按钮同一约定），再走 [SheetState.dismiss]——
 * 与点遮罩 / 返回手势是同一条路径，退场动画与 `onDismissed` 清理都照常触发。
 */
@Composable
private fun SheetCloseAction(state: SheetState) {
    SheetHeaderIconAction(
        onClick = { state.dismiss() },
        symbol = MiuixIcons.Symbol.Close1,
        contentDescription = stringResource(R.string.common_close),
    )
}

/**
 * 标题栏右槽位的「刷新」图标按钮（`MiuixIcons.Symbol.Refresh`）。
 *
 * 给「内容是从系统里读出来的、可能已经变了」的 Sheet 用（系统磁贴配置就这样：
 * 打开后用户在控制中心改过磁贴，Sheet 里的旧快照就过期了）。
 * 与 [SheetOkAction] 同一套实现（玻璃继承头部胶囊 / 经典普通图标按钮 / 都会补触觉反馈），
 * 点击后**不关闭** Sheet，重新读取由调用点在 `onClick` 里做。
 *
 * @param onClick 点击回调；调用点负责重新拉取数据
 * @param contentDescription 无障碍描述；默认「刷新」
 */
@Composable
internal fun SheetRefreshAction(
    onClick: () -> Unit,
    contentDescription: String = stringResource(R.string.common_refresh),
) {
    SheetHeaderIconAction(
        onClick = onClick,
        symbol = MiuixIcons.Symbol.Refresh,
        contentDescription = contentDescription,
    )
}

/**
 * 标题栏右槽位的「确定 / 保存」图标按钮（`MiuixIcons.Symbol.Ok`）。
 *
 * 给「在 Sheet 里填一个值然后确认」的场景用：把确认动作从内容区的大按钮搬到标题栏右槽位，
 * 输入框独占内容，Sheet 更矮、也不用滚到底才能保存。
 * 与 [SheetCloseAction] 同一套实现（玻璃继承头部胶囊 / 经典普通图标按钮 / 都会补触觉反馈），
 * 点击后**不自动关闭** Sheet——是否关闭由调用点在 `onClick` 里决定（保存失败想留在原地时就不用关）。
 *
 * @param onClick 点击回调；调用点自行决定保存逻辑与是否 `dismiss()`
 * @param contentDescription 无障碍描述；默认「保存」
 */
@Composable
internal fun SheetOkAction(
    onClick: () -> Unit,
    contentDescription: String = stringResource(R.string.common_save),
) {
    SheetHeaderIconAction(
        onClick = onClick,
        symbol = MiuixIcons.Symbol.Ok,
        contentDescription = contentDescription,
    )
}

/**
 * Sheet 标题栏图标按钮的两种形态（内部共用）：玻璃风格 [GlassIconButton] / 经典风格 [IconButton]。
 *
 * 玻璃形态不传 `size` / `material` / `shape`：它在 Sheet 头部会从 `LocalGlassHeaderContext`
 * 继承 44dp 玻璃胶囊（材质 / 描边 / 按压动效 / 滚动渐显），传了反而会脱离头部上下文。
 * 图标都按 `onSurface` 着色——玻璃头部里默认的 `LocalContentColor` 偏淡，看着发虚。
 * 两种形态都先补一次长按档触觉（与 AppChip 一致）。
 *
 * **字重分档（miuix 0.9.5-rc03 起）**：rc03 把图标统一成了可变字重符号（[VariableSymbol]），
 * 不再有「extended 实心图标 / glass 细线图标」两套。这里用字重表达同一差异——玻璃态用
 * [SymbolWeights.Normal]（更细，与玻璃胶囊材质配套），经典态用 [SymbolWeights.Demibold]
 * （更粗，接近原先实心图标的观感）。
 *
 * @param onClick 点击回调
 * @param symbol 符号图标（两种风格共用同一份轮廓，只换字重）
 * @param contentDescription 无障碍描述
 */
@Composable
private fun SheetHeaderIconAction(
    onClick: () -> Unit,
    symbol: VariableSymbol,
    contentDescription: String,
) {
    val haptic = LocalHapticFeedback.current
    val onClickWithHaptic: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
    }
    if (LocalThemeSettings.current.progressiveBlur) {
        GlassIconButton(onClick = onClickWithHaptic) {
            SymbolIcon(
                symbol = symbol,
                contentDescription = contentDescription,
                weight = SymbolWeights.Normal,
                tint = MiuixTheme.colorScheme.onSurface,
                // 图标按钮统一 28dp（符号字形只占 em-box 的 60%~80%，24dp 会显小一号）
                modifier = Modifier.size(SymbolIconButtonSize),
            )
        }
    } else {
        IconButton(onClick = onClickWithHaptic) {
            SymbolIcon(
                symbol = symbol,
                contentDescription = contentDescription,
                weight = SymbolWeights.Demibold,
                modifier = Modifier.size(SymbolIconButtonSize),
            )
        }
    }
}
