package com.hrsthrt74.qstile.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.drawEdgeStroke
import top.yukonga.miuix.kmp.material.drawGlassMask
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 页面 → 底部导航栏 的动作桥。
 *
 * 窄屏（底部导航）玻璃风格下，底栏右侧可以额外挂一个「跟随按钮」
 * （官方 demo 的 `GlassNavigationBar(trailingAction = ...)` 写法）。
 *
 * 为什么需要这个桥：
 * - 底栏由 App 层（[com.hrsthrt74.qstile.MainApp] 的 Scaffold bottomBar）渲染，它在页面之上；
 * - 而按钮要触发的状态（「添加磁贴」Sheet 的显示状态、删除模式）住在磁贴编辑页内部；
 * - 于是：页面通过 [LocalNavPageAction] 注册「点击要做什么」，App 层决定「什么时候显示、显示哪一个」
 *   （按当前选中页判断，而不是按注册与否——Pager 会保留所有页面的组合状态）。
 *
 * 同一个槽位有两种形态，由 [isDeleteMode] 决定：
 * - 普通态：[NavTrailingAddTileButton]（主色实心圆 + 加号）；
 * - 删除模式：[NavTrailingDoneButton]（只有对勾图标、不画底色）。两枚按钮尺寸一致，
 *   切换时不会让底栏胶囊跳动。
 */
@Stable
class NavPageActionState {

    /**
     * 磁贴编辑页注册的「添加磁贴」点击动作；其他页面保持 null（= 底栏不显示该按钮）。
     * 仅允许框架内部（页面自己）写入。
     */
    var onAddTile by mutableStateOf<(() -> Unit)?>(null)
        internal set

    /**
     * 磁贴编辑页是否处于「删除模式」。
     *
     * 底栏跟随按钮据此从「添加」换成「完成」；页面在删除模式开关变化时同步写入
     * （见 `TileConfigScreen` 的 `SideEffect`），所以这个值始终跟随 ViewModel 的真相。
     */
    var isDeleteMode by mutableStateOf(false)
        internal set

    /**
     * 磁贴编辑页注册的「退出删除模式」动作（底栏「完成」按钮点击时调用）。
     *
     * 为什么不让 App 层直接改 [isDeleteMode]：模式状态的唯一真相在 ViewModel，
     * 从 App 层反向写这个标记会让「按钮显示完成、网格还在晃」这种半退出状态成为可能。
     */
    var onExitDeleteMode by mutableStateOf<(() -> Unit)?>(null)
        internal set
}

/**
 * 由 App 根节点提供的动作桥；为 null 表示当前宿主（如 OOBE / 独立 Activity）不支持底栏跟随按钮。
 */
val LocalNavPageAction = staticCompositionLocalOf<NavPageActionState?> { null }

/**
 * 底栏跟随按钮的宿主：在「添加磁贴」与「完成」之间用 [AnimatedContent] 切换。
 *
 * 为什么不是 `if (deleteMode) 完成 else 添加` 直接换：
 * 两颗按钮虽然同尺寸，但一个是「主色实心 + 反白加号」，一个是「玻璃填充 + 对勾」，
 * 硬切会有一帧「实心圆消失、玻璃盘同时出现」的跳变，看起来像闪了一下。
 * 用 AnimatedContent 的动画（新内容淡入 + 轻微放大、旧内容快速淡出）把两个状态叠进一段过渡，
 * 观感是「圆盘材质化开、对勾浮出来」。
 *
 * **过渡不能按容器裁剪**（见 [clipContent]）：玻璃按钮的投影画在轮廓之外，
 * AnimatedContent 默认的 `SizeTransform(clip = true)` 会在尺寸过渡期间把它切掉，
 * 表现为切换瞬间按钮边缘出现一圈「被咬掉」的直边。
 *
 * 两颗按钮尺寸一致（都取胶囊高度），所以切换过程中底栏胶囊宽度不会抖。
 *
 * @param isDeleteMode 是否处于删除模式
 * @param onAddTile 点击「添加磁贴」
 * @param onExitDeleteMode 点击「完成」
 * @param backdrop 底栏玻璃胶囊用的同一个 backdrop（见 [NavTrailingDoneButton] 的说明，
 *   跟随按钮复用它采样，材质才能和胶囊一致）
 * @param clipContent 过渡期间是否把内容裁剪到动画尺寸内。默认 `false`：
 *   关闭后投影 / 描边可以溢出动画盒绘制，切换时不会有直边裁切。
 *   （进入 / 退出的缩放与淡入淡出时长完全沿用 AnimatedContent 的默认值，只改了裁剪这一个开关）
 */
@Composable
fun NavTrailingAction(
    isDeleteMode: Boolean,
    onAddTile: () -> Unit,
    onExitDeleteMode: () -> Unit,
    backdrop: Backdrop? = null,
    clipContent: Boolean = false,
) {
    AnimatedContent(
        targetState = isDeleteMode,
        // 抄一份 AnimatedContent 的默认过渡（淡入 220ms 延迟 90ms + 从 0.92 放大、旧内容 90ms 淡出），
        // 只为把 SizeTransform 的 clip 换掉——默认值写死在组件内部，不显式给 transitionSpec 就改不了
        transitionSpec = {
            val enter = fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 90)) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(durationMillis = 220, delayMillis = 90),
                )
            val exit = fadeOut(animationSpec = tween(durationMillis = 90))
            enter togetherWith exit using SizeTransform(clip = clipContent)
        },
        label = "navTrailingAction",
    ) { deleteMode ->
        if (deleteMode) {
            NavTrailingDoneButton(onClick = onExitDeleteMode, backdrop = backdrop)
        } else {
            NavTrailingAddTileButton(onClick = onAddTile)
        }
    }
}

/**
 * 底栏跟随按钮（普通态）：「添加磁贴」。
 *
 * 主色实心圆 + 反白加号，尺寸沿用官方 example 的「NavigationBar search button」
 * （直径 = 胶囊高度，图标 28dp）。按钮是实色，不需要玻璃材质，故直接用 Box 绘制，
 * 并挂 miuix 自带的 `Modifier.glassPress` 做「按压下沉」。
 *
 * @param onClick 点击回调（打开添加磁贴 Sheet）；触觉反馈在内部统一处理
 */
@Composable
fun NavTrailingAddTileButton(onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val pressSource = remember { MutableInteractionSource() }
    // 按钮轮廓（圆形 squircle）与官方按钮同款描边（TopAppBar 小号 bloom stroke）
    val buttonShape = GlassShape(GlassNavigationBarDefaults.Height / 2)
    val buttonStroke = GlassTopAppBarDefaults.buttonStroke()
    Box(
        modifier = Modifier
            .size(GlassNavigationBarDefaults.Height)
            // 阴影要画在按钮轮廓之外，且不能被 graphicsLayer 缩放影响，
            // 故挂在 glassPress 之前：阴影参数照搬玻璃底栏胶囊的默认值
            // （GlassShadows.Float：黑色 5%、radius 24、dispersion 0.5），
            // 让跟随按钮和底栏胶囊的投影保持一致。
            .glassShadow(buttonShape, GlassShadows.Float)
            // 下沉动画作用在背景 + 内容上（graphicsLayer 缩放整层）
            .glassPress(pressSource)
            .clickable(
                interactionSource = pressSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        // 底色层：主色填充 + 玻璃描边高光 + 玻璃遮罩
        // （照搬 GlassIconButton 在「无 backdrop」时的绘制：drawEdgeStroke + drawGlassMask，
        //   DstIn 遮罩需要独立离屏层，否则会把整个窗口内容一起裁掉）
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .background(MiuixTheme.colorScheme.primary, buttonShape)
                .drawWithContent {
                    drawContent()
                    drawEdgeStroke(buttonShape, buttonStroke, 1f)
                    drawGlassMask(buttonShape)
                }
        )
        SymbolIcon(
            symbol = MiuixIcons.Symbol.Add,
            contentDescription = stringResource(R.string.config_add_desc),
            modifier = Modifier.size(28.dp),
            // 实心主色按钮上的加号用字重上限（700），比 Demibold(500) 更压得住底
            weight = SymbolWeights.Max,
            tint = MiuixTheme.colorScheme.onPrimary,
        )
    }
}

/**
 * 底栏跟随按钮（删除模式）：「完成」。
 *
 * 直接复用官方 [GlassIconButton]，并**沿用底栏胶囊那套 backdrop**——材质、描边、投影与胶囊
 * 完全同源，切换时不会出现「一颗实心圆变成一块白盘子」的割裂感。
 *
 * 为什么复用 backdrop 是安全的（两个录制层级都得对）：
 * 1. `trailingAction` 是胶囊的**同级**节点：`GlassNavigationBar` 把 `Modifier.glassPanel(backdrop)`
 *    挂在胶囊那个 Box 上，跟随按钮由 `GlassNavigationBarLayout` 并列摆放，不在玻璃节点的子树里，
 *    所以按钮采样 backdrop 不会「采样到包含自己的图层」（那会 RenderNode 成环、绘制期 native 栈溢出）；
 * 2. 底栏位于 `MiuixScaffold` 的 bottomBar 槽，而 backdrop 录在 AppPager 上——底栏本来就在
 *    录制子树之外，采样的是「页面内容 + 底栏下方那条渐变」，与胶囊看到的画面一致。
 *
 * 另外**不绑定滚动进度**：`GlassIconButton` 只在 `LocalGlassHeaderContext`（顶栏 / 玻璃 Sheet）
 * 作用域内才继承 header 的材质进度与浮动值；底栏不提供这个 Context，所以它走自己的
 * `floating = true`，材质恒为完全强度，不会跟着页面滚动变淡。
 *
 * 直径取 [GlassNavigationBarDefaults.Height]：与 [NavTrailingAddTileButton] 一致，
 * 两枚按钮用 AnimatedContent 交叉淡入淡出时，底栏胶囊宽度不会因为槽位尺寸变化而抖动。
 *
 * @param onClick 点击回调（退出删除模式）；触觉反馈在内部统一处理
 * @param backdrop 底栏玻璃胶囊用的同一个采样层；为 null（模糊关闭 / 不支持 RuntimeShader）时
 *   组件自动回退成不透明填充，外观仍然成立
 */
@Composable
fun NavTrailingDoneButton(
    onClick: () -> Unit,
    backdrop: Backdrop? = null,
) {
    val haptic = LocalHapticFeedback.current
    GlassIconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        backdrop = backdrop,
        size = GlassNavigationBarDefaults.Height,
    ) {
        SymbolIcon(
            symbol = MiuixIcons.Symbol.Ok,
            contentDescription = stringResource(R.string.config_delete_mode_done),
            modifier = Modifier.size(28.dp),
            // Demibold：对勾只有两笔、笔画方向又都是斜线，Normal(305) 在 28dp 上偏细，
            // 放在白色 / 深灰的玻璃盘上显得发虚；与顶栏图标按钮观感对齐
            weight = SymbolWeights.Demibold,
            // 与顶栏图标按钮同一档前景色（玻璃填充上的内容色）
            tint = MiuixTheme.colorScheme.onBackground,
        )
    }
}
