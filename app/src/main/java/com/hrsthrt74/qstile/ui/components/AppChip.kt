package com.hrsthrt74.qstile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
// kyant shapes：连续曲率胶囊轮廓（替代 RoundedCornerShape(percent = 50)）
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.drawEdgeStroke
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

/** 选中态配色过渡时长：150ms，切换时底色/文字色平滑补间，不硬切。 */
private const val ChipColorTransitionDurationMs = 150

/** 添加磁贴面板的标签轨道和未选中胶囊共用的底色。 */
@Composable
internal fun addTileTrackColor() = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f)

/** 玻璃胶囊的圆角兜底值（首帧尚未测量出高度时使用，一般与实测半高一致）。 */
private val ChipFallbackRadius = 20.dp

/**
 * Chip 的内边距：横向 16dp、纵向 9dp。
 *
 * 纵向比原来的 8dp 多 1dp（总高 +2dp）——静止态没有描边和阴影，胶囊视觉上会显得比之前「薄」，
 * 加一点纵向留白让它在标题栏里更立得住。两个形态共用这两个值，改一处即可。
 */
private val ChipHorizontalPadding = 16.dp
private val ChipVerticalPadding = 10.dp

/**
 * 通用可选中胶囊 Chip（参照 afdian 项目的同名组件裁剪而来）。
 *
 * 两种形态，按是否传 [backdrop] 切换（调用点一般直接传当前风格的 backdrop，经典风格传 null）：
 * - **实色形态**（无 backdrop）：选中 `primaryContainer` 底 / 未选中 `secondary` 底，文字取对应前景色；
 * - **玻璃形态**（有 backdrop）：胶囊底下垫一层真实背景模糊 + 辉光描边，材质与描边直接复用
 *   `GlassBottomSheetDefaults.buttonMaterial()` / `buttonStroke()`——与 Sheet 头部的
 *   `GlassIconButton` 是同一块玻璃，并排时不会一个偏白一个偏灰。
 *
 * ### 玻璃形态为什么还要垫一层底色
 *
 * 官方头部按钮（`GlassIconButton`）的玻璃层是**随滚动渐显**的：`GlassBottomSheet` 把头部的
 * `materialProgress`（0→1）塞进 `LocalGlassHeaderContext`，按钮内部用它做 `alpha`，所以标题栏静止时
 * 那个按钮其实只有一枚图标、没有胶囊。对「搜索」这种纯图标动作没问题，但对 Chip 不行：
 * 没有底色时它就是一段普通文字，用户认不出这是个可点的开关。
 *
 * 因此这里**永远**先画一层半透明底色，玻璃材质（模糊 / 辉光描边 / 浮动投影）只在头部「有内容滚到
 * 下面」时才浮现——由调用点通过 [headerActive] 告知。静止时就是一个干净的半透明胶囊：
 * 没有描边、没有阴影，只有底色，看起来仍然明确是个按钮。
 *
 * 底色压得半透明是为了让下面的模糊还能透出来（不然玻璃就被糊死了），但它的存在保证「静止也有底」，
 * 不依赖滚动状态、也不依赖 backdrop 是否可用——backdrop 为空时直接走实色形态，同样有底。
 *
 * ### 为什么底色画在玻璃层**之上**
 *
 * `Modifier.glass` 是把**采样到的背景**画在这个节点里，它会把底下的东西整个盖住。若把底色垫在玻璃下面，
 * 背景一采样上来，主色就被洗成一层淡粉灰（选中态「没有主色」就是这么来的）。所以层级反过来：
 * 玻璃在最下层，半透明底色压在上面，既保留模糊又保住色相。
 *
 * ### 为什么 backdrop 要由调用点传
 *
 * `LocalGlassHeaderContext` 在 `miuix-glass` 里是 internal，App 侧读不到，所以拿不到头部自己录制的
 * 采样源；调用点把「给同屏玻璃控件用的那份 backdrop」传进来即可（本 Sheet 里就是列表层的
 * `headerBackdrop`，与 `GlassSearchField` 用的同一个）。
 *
 * @param text Chip 文案
 * @param selected 是否选中
 * @param onClick 点击回调（组件内已补一次长按档触觉）
 * @param modifier 外部修饰符
 * @param backdrop 玻璃形态要采样的背景；为 null 时退化成实色胶囊
 * @param headerActive 头部下方是否已有内容滚过（= miuix 头部按钮 `materialProgress > 0` 的状态）。
 *   为 false 时不画描边 / 阴影 / 模糊，只留底色；为 true 时玻璃材质整体淡入
 */
@Composable
fun AppChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    headerActive: Boolean = false,
) {
    if (backdrop == null) {
        SolidChip(text = text, selected = selected, onClick = onClick, modifier = modifier)
    } else {
        GlassChip(
            text = text,
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            backdrop = backdrop,
            headerActive = headerActive,
        )
    }
}

/**
 * 实色形态的 Chip：选中 `primaryContainer` / 未选中 `secondary`，纯底色 + 文字色表达状态。
 *
 * @param text Chip 文案
 * @param selected 是否选中
 * @param onClick 点击回调（组件内已补一次长按档触觉）
 * @param modifier 外部修饰符
 */
@Composable
private fun SolidChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 底色与内容色都用短过渡补间，切换选中态时不「啪」地硬切；主题切换时同样平滑
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.primaryContainer
        else MiuixTheme.colorScheme.secondary,
        animationSpec = tween(ChipColorTransitionDurationMs),
        label = "appChipBackgroundColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.onPrimaryContainer
        else MiuixTheme.colorScheme.onSecondaryVariant,
        animationSpec = tween(ChipColorTransitionDurationMs),
        label = "appChipContentColor",
    )
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            // 按下时的吸收反馈（miuix 自带），与水波纹二选一，这里不用 indication
            .pressable(interactionSource = null, indication = SinkFeedback(), delay = null)
            // 胶囊轮廓：kyant 的 Capsule()（连续曲率 / squircle，比正圆胶囊的转场更顺）
            // 半径本就等于最小边长的一半，与 RoundedCornerShape(percent = 50) 尺寸一致，
            // 只是四个端头由「圆弧」变成「连续曲率」，与底栏、分段控件保持同一套轮廓语言。
            .clip(Capsule())
            .background(backgroundColor)
            .clickable(interactionSource = null, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = ChipHorizontalPadding, vertical = ChipVerticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MiuixTheme.textStyles.body2,
            // 单行不换行，过窄时省略
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 玻璃形态的 Chip：常驻半透明底色 + 只在滚动后浮现的玻璃材质（模糊 / 辉光描边 / 浮动投影）。
 *
 * 三层结构（`matchParentSize` 的两层不参与测量，尺寸由最内层的 [Text] 决定）：
 * 1. 玻璃层（最底）：`glassShadow` 必须挂在 `clip` **之前**（阴影会溢出节点边界，塞进裁剪会被切成硬边），
 *    随后 `glass(...)` 采样 [backdrop] 做真实模糊，`shading = false`——薄玻璃不做折射，避免小尺寸
 *    胶囊里的文字被扭曲。这一层只在 [headerActive] 为 true 时才画，`alpha` 跟着浮动进度淡入；
 * 2. 底色层（压在玻璃之上）：见类注释，主色必须画在玻璃之上才不会被采样到的背景洗掉；
 * 3. 文字层：正常排版，`padding` 在这里给（不放在外层，否则底色/玻璃会被 padding 一起缩进）。
 *
 * 胶囊半径按实测高度取一半（系统字体放大时高度会变），首帧用 [ChipFallbackRadius] 兜底。
 *
 * @param text Chip 文案
 * @param selected 是否选中
 * @param onClick 点击回调（组件内已补一次长按档触觉）
 * @param modifier 外部修饰符
 * @param backdrop 玻璃采样的背景（非 null，由调用点保证）
 * @param headerActive 头部下方是否已有内容滚过；false 时不画玻璃层（无描边 / 无阴影）
 */
@Composable
private fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop,
    headerActive: Boolean,
) {
    // 常驻底色：选中 = 主色（90%），未选中 = 标签轨道底色。
    // 都保留一点透明度，让下面的模糊能透出来，不至于把玻璃糊成一块实色。
    val fillColor by animateColorAsState(
        targetValue = if (selected) {
            MiuixTheme.colorScheme.primary.copy(alpha = 0.90f)
        } else {
            addTileTrackColor()
        },
        animationSpec = tween(ChipColorTransitionDurationMs),
        label = "appChipGlassFill",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
        animationSpec = tween(ChipColorTransitionDurationMs),
        label = "appChipGlassContent",
    )
    // 玻璃材质的浮现进度：静止 0（只有底色，干净），滚动后 1（模糊 + 描边 + 阴影）。
    // 时长与官方头部按钮的 `GlassMotion.topBarButtonFloat()` 同量级，切换时不跳。
    val glassProgress by animateFloatAsState(
        targetValue = if (headerActive) 1f else 0f,
        animationSpec = tween(180),
        label = "appChipGlassProgress",
    )

    // 与 Sheet 头部按钮同一套材质 / 描边（玻璃薄材质 + 小辉光边）
    val material = GlassBottomSheetDefaults.buttonMaterial()
    val stroke = GlassBottomSheetDefaults.buttonStroke()

    // 胶囊半径 = 实测半高；首帧还没测量时用兜底值
    val density = LocalDensity.current
    var heightPx by remember { mutableIntStateOf(0) }
    val radius = if (heightPx > 0) with(density) { (heightPx / 2f).toDp() } else ChipFallbackRadius
    // smoothing = 0：严格的正圆端头，与上面的 Capsule() 裁剪轮廓完全重合
    val shape = remember(radius) { GlassShape(radius, smoothing = 0f) }

    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .onSizeChanged { heightPx = it.height }
            // 按下反馈与点击都挂在最外层：命中区域就是这个胶囊（含内边距）
            .pressable(interactionSource = null, indication = SinkFeedback(), delay = null)
            .clickable(interactionSource = null, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        // 1) 玻璃层：只在头部有内容滚过时才出现（静止时连这一层都不组合，省掉一次离屏模糊）
        if (glassProgress > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .glassShadow(shape, GlassShadows.Float, alpha = glassProgress)
                    .clip(Capsule())
                    .glass(
                        backdrop = backdrop,
                        shape = shape,
                        // 模糊与上层高光共用渐显进度，避免重复描边。
                        alpha = glassProgress,
                        material = material,
                        stroke = null,
                        // 薄玻璃不做折射：小胶囊里折射会让文字边缘发毛
                        shading = false,
                    ),
            )
        }
        // 2) 常驻底色层（画在玻璃之上，否则主色会被采样到的背景洗淡）
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(Capsule())
                .background(fillColor)
                .drawWithContent {
                    drawContent()
                    // 高光最后画，避免被选中态的主色底遮住。
                    drawEdgeStroke(shape, stroke, glassProgress)
                },
        )
        // 3) 文字层（内边距在这里给，底色与玻璃才能铺满整个胶囊）
        Text(
            text = text,
            color = contentColor,
            style = MiuixTheme.textStyles.body2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = ChipHorizontalPadding, vertical = ChipVerticalPadding),
        )
    }
}
