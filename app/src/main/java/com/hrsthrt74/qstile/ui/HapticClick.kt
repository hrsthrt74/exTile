package com.hrsthrt74.qstile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * 把一个点击回调包成「先震一下，再执行」。
 *
 * ### 为什么需要它
 *
 * miuix 的 `Button` / `TextButton` / `GlassDialogButton` / `IconButton` 都**不带**触觉反馈
 * （源码里只有按压涟漪，没有 `performHapticFeedback`）。本项目从 `AppChip`、Sheet 头部图标按钮
 * 起就约定「可点就有回弹感」，于是在 `onClick` 里手动补一次；这类补丁原本在每个调用点各写一遍
 * （`val haptic = LocalHapticFeedback.current` + 一行 `performHapticFeedback`），
 * 弹窗与备份 Sheet 加起来要重复七八处，因此收敛成这一个函数。
 *
 * ### 用法
 *
 * ```
 * TextButton(
 *     text = "复制",
 *     onClick = hapticClick { copyToClipboard() },
 * )
 * ```
 *
 * ### 注意事项
 *
 * - 用 [HapticFeedbackType.LongPress]（项目统一的「点击档」，不是真的长按）：`Confirm` 更重、
 *   更适合「破坏性操作的确认」，`TextHandleMove` 只用于滚动到头。
 * - 按钮 `enabled = false` 时 `onClick` 根本不会被调用，因此禁用态天然不会震动，调用点不用额外判断。
 * - 每次重组都会新建这个 lambda（不做 `remember`）：`onClick` 参数本身通常就是每次重组新建的，
 *   缓存反而会多一层失效判断；包一层的开销可以忽略。
 *
 * @param type 触觉档位，默认 [HapticFeedbackType.LongPress]
 * @param onClick 真正的点击逻辑
 * @return 可直接作为 `onClick` 传入的回调
 */
@Composable
fun hapticClick(
    type: HapticFeedbackType = HapticFeedbackType.LongPress,
    onClick: () -> Unit,
): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return {
        haptic.performHapticFeedback(type)
        onClick()
    }
}
