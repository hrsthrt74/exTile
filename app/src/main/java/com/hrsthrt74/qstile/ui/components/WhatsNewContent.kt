package com.hrsthrt74.qstile.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.hrsthrt74.qstile.R
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.AiScan
import top.yukonga.miuix.kmp.icon.glass.AiWriting
import top.yukonga.miuix.kmp.icon.glass.SoundWave

/**
 * 「新特性导览」Sheet 的一条内容。
 *
 * 文案一律走 string 资源（而不是直接塞硬编码字符串），这样中英文两套 `strings.xml` 各自维护，
 * 将来改文案只需要动资源文件，不用碰代码。
 *
 * @param icon 条目左侧图标
 * @param titleRes 条目标题字符串资源
 * @param summaryRes 条目说明字符串资源
 */
data class WhatsNewItem(
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
)

/**
 * 新特性导览的内容清单。
 *
 * 改版本文案时只动这里：
 * 1. 在 `res/values/strings.xml` 与 `res/values-zh/strings.xml` 里新增成对的 key；
 * 2. 在这里增删 [WhatsNewItem] 条目。
 *
 * [WhatsNewSheet] 完全由本清单驱动，不需要跟着改。
 *
 * 说明：当前阶段（1.1 尚未定稿）先复用 OOBE 欢迎页的三条特性文案与图标作占位，
 * 版式先跑通、可反复调试；等正式文案写好后再逐条替换。
 */
object WhatsNewContent {

    /**
     * 本轮导览的内容标识（**不是**应用版本号）。
     *
     * 是否向老用户自动弹出导览，只看「已读标识」是否等于它：
     * - 用应用版本号的话，1.1 → 1.1.1 这种修 bug 的小版本也会再弹一次，打扰用户；
     * - 用这个独立常量，就没有 1.1.x 的导览就不弹，只有真正换了导览内容（改成 "1.2"）才弹一次。
     *
     * 每次要重新给老用户弹导览，就把它改成新的内容标识。
     */
    const val TOUR_ID = "1.1"

    /** 本期条目（顺序即展示顺序） */
    val items: List<WhatsNewItem> = listOf(
        // 创造模式：AI 写作图标（创意/内容类）
        WhatsNewItem(
            icon = MiuixIcons.Glass.Demibold.AiWriting,
            titleRes = R.string.whats_new_item1_title,
            summaryRes = R.string.whats_new_item1_summary,
        ),
        // 全新视觉：AI 扫描图标（取景/观感类）
        WhatsNewItem(
            icon = MiuixIcons.Glass.Demibold.AiScan,
            titleRes = R.string.whats_new_item2_title,
            summaryRes = R.string.whats_new_item2_summary,
        ),
        // 统计信息：声波图标（数据/趋势类）
        WhatsNewItem(
            icon = MiuixIcons.Glass.Demibold.SoundWave,
            titleRes = R.string.whats_new_item3_title,
            summaryRes = R.string.whats_new_item3_summary,
        ),
    )
}
