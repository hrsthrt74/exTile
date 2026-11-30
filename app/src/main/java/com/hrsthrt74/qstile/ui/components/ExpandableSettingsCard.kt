package com.hrsthrt74.qstile.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 可展开的设置分类卡片。
 * 点击标题行在展开/收起之间切换，内容使用 AnimatedVisibility 平滑展开/收起。
 * 标题行左侧为分类图标（通用组件 [ContainedIcon]「有底图标」），右侧箭头图标随展开状态旋转
 * （收起时指向右，展开时指向下）。
 *
 * 由原 `SettingsScreen.kt` 的文件级私有组件搬迁到通用组件目录，行为保持不变：
 * 箭头 90°/0° 旋转与卡片 0.45/1 两处透明度动画同为 200ms tween，
 * 标题点击仍触发 LongPress 触觉反馈。
 *
 * @param title 分类标题
 * @param icon 分类图标
 * @param iconSize 分类图标绘制尺寸（默认 26dp，可按图标观感单独微调）
 * @param containerColor 分类图标底色；null 表示跟随主题 primary（Monet 下始终为 primary）
 * @param expanded 是否处于展开状态
 * @param onToggle 点击标题行时的回调（切换展开状态）
 * @param content 展开后展示的设置项内容
 */
@Composable
fun ExpandableSettingsCard(
    title: String,
    icon: VariableSymbol,
    iconSize: Dp = 26.dp,
    containerColor: Color? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ExpandableSettingsCardImpl(
        title = title,
        expanded = expanded,
        onToggle = onToggle,
        content = content,
        iconContent = {
            ContainedIcon(symbol = icon, containerColor = containerColor, iconSize = iconSize)
        },
    )
}

/**
 * 可展开的设置分类卡片（`ImageVector` 版本）。
 *
 * 给「图标不是 miuix 符号」的场景用——目前只有「关于」分类：
 * 那里画的是应用自己的 `R.drawable.ic_settings_extile`（vector drawable → ImageVector）。
 *
 * @param title 分类标题
 * @param icon 分类图标（ImageVector）
 * @param iconSize 分类图标绘制尺寸
 * @param containerColor 分类图标底色；null 表示跟随主题 primary
 * @param expanded 是否处于展开状态
 * @param onToggle 点击标题行时的回调
 * @param content 展开后展示的设置项内容
 */
@Composable
fun ExpandableSettingsCard(
    title: String,
    icon: ImageVector,
    iconSize: Dp = 26.dp,
    containerColor: Color? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ExpandableSettingsCardImpl(
        title = title,
        expanded = expanded,
        onToggle = onToggle,
        content = content,
        iconContent = {
            ContainedIcon(icon = icon, containerColor = containerColor, iconSize = iconSize)
        },
    )
}

/**
 * 两种图标来源共用的卡片实现：标题行（图标 + 标题 + 展开箭头）+ 展开内容。
 *
 * @param title 分类标题
 * @param expanded 是否处于展开状态
 * @param onToggle 点击标题行时的回调
 * @param content 展开后展示的设置项内容
 * @param iconContent 标题行左侧的分类图标槽位
 */
@Composable
private fun ExpandableSettingsCardImpl(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
    iconContent: @Composable () -> Unit,
) {
    // 箭头旋转动画：展开时旋转 90°（指向下），收起时回到 0°（指向右）
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "expandArrowRotation"
    )
    // 卡片背景不透明度动画：收起时 0.45，展开时 1（颜色 token 不变，仅不透明度变化）
    val cardAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0.45f,
        animationSpec = tween(durationMillis = 200),
        label = "expandCardAlpha"
    )
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = cardAlpha)
        )
    ) {
        // 标题行：布局样式对齐 Miuix Preference（headline1 字号 + Medium 字重 + 16dp 内边距）
        // 点击时触发触觉反馈（LongPress 震动）并切换展开状态
        val haptic = LocalHapticFeedback.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggle()
                }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 分类图标（通用组件「有底图标」，由调用方决定用符号还是 ImageVector）
            iconContent()
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            // 展开/收起箭头：统一走 ForwardArrowIcon（内部照抄官方 ArrowPreference 的
            // 「占位 10x16 + 放开约束 + 12x32 画布」写法，符号图标才不会缩成一小点）
            ForwardArrowIcon(rotationZ = arrowRotation)
        }
        // 展开内容：与标题行之间用分隔线隔开，动画复用 AnimatedVisibility 默认展开/收起动画
        AnimatedVisibility(visible = expanded) {
            Column {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                content()
            }
        }
    }
}
