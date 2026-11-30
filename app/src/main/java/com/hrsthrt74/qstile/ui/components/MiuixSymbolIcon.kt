package com.hrsthrt74.qstile.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * miuix 0.9.5-rc03 图标系统的桥接层。
 *
 * rc03 删除了旧的 `miuix-icons`（`MiuixIcons.Xxx` / `MiuixIcons.Basic.Xxx`）与
 * `miuix-glass-icons`（`MiuixIcons.Glass.Xxx`）两个模块，改用统一的
 * `miuix-icons-symbol`：每个图标是一个 [VariableSymbol]（TrueType 轮廓 + 字重轴），
 * 通过 `MiuixIcons.Symbol.Xxx` 访问，支持 150f..700f 的连续字重。
 *
 * 区别在于：
 * - 旧图标是 `ImageVector`，可直接塞进任何要求 `ImageVector` 的 API；
 * - 新图标是 `VariableSymbol`，默认渲染走 `rememberSymbolPainter(...)` + `Icon(painter = ...)`，
 *   需要 `ImageVector` 的旧式接口则用 [SymbolIconVector] 转一次（内部 remember 缓存）。
 *
 * 颜色行为与 miuix `Icon` 一致：默认跟随 `LocalContentColor` 染色，不做 tint 的图标显式传
 * [Color.Unspecified]。
 */

/**
 * 图标按钮（顶栏 / Sheet 头部 / Oobe 顶栏 / 搜索按钮）里的符号图标尺寸。
 *
 * **为什么不是 24dp**：rc03 的符号图标是字体轮廓，字形只占 em-box 的 60%~80%
 * （实测 `More` 65%、`Close1`/`Back` 60%、`Search` 75%、`Maintenance` 80%），
 * 而旧的 `ImageVector` 图标字形基本填满 24dp 视口。同样传 24dp 时符号会「小一号」，
 * 所以图标按钮统一放大到 28dp（也是官方 demos 里 `GlassIconButton` 内图标的常用尺寸）。
 */
val SymbolIconButtonSize = 28.dp

/**
 * 用可变符号渲染一个图标（项目内的统一入口）。
 *
 * 尺寸由 [modifier] 决定（不传时按 painter 的 intrinsicSize，即 24dp 高、宽度按符号自身比例）；
 * 颜色默认跟随 [LocalContentColor]。
 *
 * @param symbol 目标符号图标，如 `MiuixIcons.Symbol.Search`
 * @param contentDescription 无障碍描述；装饰性图标传 null
 * @param modifier 外部修饰符（尺寸/间距）
 * @param weight 字重（150f..700f），默认取符号自带默认值（Regular 330）
 * @param tint 染色；`Color.Unspecified` 表示不染色
 */
@Composable
fun SymbolIcon(
    symbol: VariableSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    weight: Float = symbol.defaultWeight,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        painter = rememberSymbolPainter(symbol = symbol, weight = weight),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}

/**
 * 把可变符号转成静态 [ImageVector]（供只接受 `ImageVector` 的接口使用）。
 *
 * 典型场景：miuix 的 `NavigationBarItem(icon: ImageVector)`、本项目的
 * [ContainedIcon]、`TileGridCell` 的图标参数等。
 *
 * 转换本身是纯路径运算，用 [remember] 缓存——同一个符号在同一字重下只算一次，
 * 不会因为重组反复构建 ImageVector。
 *
 * @param symbol 目标符号图标
 * @param weight 字重（150f..700f）
 */
@Composable
fun SymbolIconVector(
    symbol: VariableSymbol,
    weight: Float = symbol.defaultWeight,
): ImageVector = remember(symbol, weight) { symbol.toImageVector(weight) }

/**
 * 行尾「可进入 / 可展开」箭头（`>`）。
 *
 * 完全照抄 miuix rc03 `ArrowPreference` 的箭头实现：符号图标是 em-box 的可变字重轮廓，
 * 直接塞进 10x16 的框里会被 `ContentScale.Fit` 等比缩成一小点，所以官方做法是
 * **外层占位 10x16 → `wrapContentSize(unbounded = true)` 放开约束 → 内层再给 12x32 的真实画布**，
 * 箭头就能按原尺寸绘制并溢出占位框（不会被父布局裁剪）。
 *
 * 项目里所有「设置项右箭头 / 可展开卡片箭头 / 卡片可点击提示箭头」都应走这里，
 * 不要再各自抄一遍尺寸（曾经 4 处各写一份，改版后必然走样）。
 *
 * @param modifier 外部修饰符（通常是 `RowScope.align` 之类）
 * @param tint 箭头颜色，默认 `onSurfaceVariantActions`（与 miuix Preference 一致）
 * @param rotationZ 旋转角度（可展开卡片展开时转 90°，即 0° → 90°）
 */
@Composable
fun ForwardArrowIcon(
    modifier: Modifier = Modifier,
    tint: Color = MiuixTheme.colorScheme.onSurfaceVariantActions,
    rotationZ: Float = 0f,
) {
    Image(
        modifier = Modifier
            .size(width = 10.dp, height = 16.dp)
            .wrapContentSize(unbounded = true)
            .size(width = 12.dp, height = 32.dp)
            .rotate(rotationZ)
            .then(modifier),
        // 官方 ArrowPreference 用 Light 字重：箭头在 10dp 宽的位置上要足够细，否则像粗描边
        painter = rememberSymbolPainter(MiuixIcons.Symbol.Next, weight = SymbolWeights.Light),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
    )
}
