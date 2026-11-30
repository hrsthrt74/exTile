package com.hrsthrt74.qstile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.BuildConfig
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.sheetBottomPadding
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「exTile 中的新特性」导览 Sheet。
 *
 * 版式对齐 OOBE 欢迎页（P0）：顶部应用图标 + 标题 + 版本号，下面是一列特性说明卡片，
 * 最底部固定一个「开始使用」按钮。内容由 [WhatsNewContent.items] 驱动，
 * 文案全部来自 string 资源，改文案不需要动本文件。
 *
 * ### 全屏 + 只能靠按钮关闭
 * - `maxHeightFraction = 1f` + 内容 `fillMaxHeight()`：面板撑满整个窗口。库是按内容高度 wrap 的，
 *   所以必须让内容自己要满高，否则 3 张卡片只会得到一块矮面板；
 * - `allowDismiss = false`：禁掉拖拽关闭与返回手势关闭（库内部对拖拽做阻尼、返回键直接忽略），
 *   遮罩点击同样走这个开关，也不会关闭；
 * - 注意 `showCloseAction` 的默认值是 `= allowDismiss`，`allowDismiss = false` 会让它一起变成 false，
 *   所以这里必须显式传 `showCloseAction = true`，否则标题栏连关闭按钮都没有。
 *   退出只有两条路：标题栏关闭按钮、底部「开始使用」按钮。
 *
 * ### 关于滚动
 * 中间区域仍保留 [verticalScroll] 作兜底：横屏、超大字体或将来条目变多时不至于把卡片挤出屏幕。
 * 当前 3 条内容在常规字号下不出滚动条。
 *
 * ### backdrop
 * 玻璃风格下 Sheet 要采样页面背景才能出模糊材质。主界面由 `App.kt` 下发
 * [LocalOverlayBackdrop]，但调试工具页是独立 Activity，没有这份 CompositionLocal，
 * 它在页内自己 `rememberBlurBackdrop` 一份并显式传进来——不传的话玻璃面板会退化成不透明纯色。
 *
 * @param state Sheet 显示状态（由调用方 `rememberSheetState()` 创建）
 * @param backdrop 玻璃风格采样用的 backdrop，默认取上层下发的 [LocalOverlayBackdrop]
 * @param onDismissed Sheet 完全关闭后的回调（可为 null）
 */
@Composable
fun WhatsNewSheet(
    state: SheetState,
    backdrop: Backdrop? = LocalOverlayBackdrop.current,
    onDismissed: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current

    AppBottomSheet(
        state = state,
        // 不设标题栏标题，头部信息由内容区头图承担
        title = null,
        // 撑满全屏：高度上限放到整个窗口，配合内容侧的 fillMaxHeight 才会真的占满
        maxHeightFraction = 1f,
        // 禁止拖拽 / 返回手势关闭，只留按钮退出
        allowDismiss = false,
        // allowDismiss=false 时该参数默认也会跟着变 false，必须显式打开，否则没有任何关闭入口
        showCloseAction = true,
        // 头部不覆盖内容：本页头图是居中的大图标，不需要钻到模糊带下面
        contentExtendsUnderHeader = false,
        backdrop = backdrop,
        onDismissed = onDismissed,
    ) {
        // 整块内容铺满面板：中间可滚动区（weight 占满剩余）+ 底部固定按钮
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                // 底部安全区（导航条 + 8dp）：按钮不贴到手势条上
                .padding(bottom = sheetBottomPadding())
        ) {
            // ===== 中间可滚动区 =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 顶部不再额外留白：Sheet 顶栏（拖动条 + 关闭按钮所在的那一行）本身
                // 已经在视觉上提供了足够的空白，再补一段会让图标显得被往下压

                // 应用图标（OOBE 用 88dp，浮层内空间更紧，降到 72dp）
                Icon(
                    painter = painterResource(R.drawable.ic_settings_extile),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(72.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 主标题
                Text(
                    text = stringResource(R.string.whats_new_title),
                    style = MiuixTheme.textStyles.title1,
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 版本号：直接取构建产物里的 versionName，改版本时无需改代码
                Text(
                    text = stringResource(R.string.whats_new_version, BuildConfig.VERSION_NAME),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                Spacer(modifier = Modifier.height(28.dp))

                // 特性卡片列表：一条 [WhatsNewItem] 一张卡，浮层内 FeatureCard 自动切到 AppCard
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WhatsNewContent.items.forEach { item ->
                        FeatureCard(
                            icon = item.icon,
                            title = stringResource(item.titleRes),
                            summary = stringResource(item.summaryRes),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 内容底部留白：滚到底时最后一张卡不贴按钮
                Spacer(modifier = Modifier.height(16.dp))
            }

            // ===== 底部固定按钮 =====
            // 复用 OOBE 的「开始使用」文案与主色按钮样式，点击关闭本 Sheet
            Button(
                onClick = {
                    // 与 OOBE 下一步按钮一致：点击给一次长按级触觉反馈
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    state.dismiss()
                },
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Text(stringResource(R.string.oobe_get_started))
            }
        }
    }
}
