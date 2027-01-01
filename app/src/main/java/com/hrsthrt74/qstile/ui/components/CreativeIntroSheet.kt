package com.hrsthrt74.qstile.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.hapticClick
import com.hrsthrt74.qstile.ui.sheetBottomPadding
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AiWriting
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Surround
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

// 两种说明页共用图标、标题和说明卡片，文案跟随当前语言。
internal data class IntroItem(
    val icon: VariableSymbol,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
)

/**
 * 创造模式说明的内容清单（顺序即展示顺序）。
 *
 * 三条分别对应创造模式最容易困惑的三处语义：磁贴点击变成「切层」、每层磁贴可自由摆放、
 * 两层配置与普通模式完全隔离。改文案只动 `strings.xml` 里成对的 `creative_intro_*`。
 */
private val creativeIntroItems: List<IntroItem> = listOf(
    // 双层切换设计：Copy（复制/镜像语义，对应「第 2 层是第 1 层的副本」）
    IntroItem(
        icon = MiuixIcons.Symbol.Copy,
        titleRes = R.string.creative_intro_item1_title,
        summaryRes = R.string.creative_intro_item1_summary,
    ),
    // 自由摆放磁贴：Sort1（排序语义）
    IntroItem(
        icon = MiuixIcons.Symbol.Sort1,
        titleRes = R.string.creative_intro_item2_title,
        summaryRes = R.string.creative_intro_item2_summary,
    ),
    // 独立配置存储：Surround（环绕/独立空间语义）
    IntroItem(
        icon = MiuixIcons.Symbol.Surround,
        titleRes = R.string.creative_intro_item3_title,
        summaryRes = R.string.creative_intro_item3_summary,
    ),
)

/**
 * 「创造模式」功能说明 Sheet。
 *
 * 版式对齐 [WhatsNewSheet]（新版本导览）：整屏面板 + 顶部大图标 + 标题 + 一列特性卡片 +
 * 底部固定主色按钮，只是少了导览那一行版本号，头图换成创造模式的图标（与设置页开关行首一致，
 * 都是 [MiuixIcons.Symbol.AiWriting]）。
 *
 * ### 触发方式（两条，共用本组件）
 * 1. **首次成功开启创造模式**：设置页开关回调拿到 `CreativeModeResult.Success` 且是「开启」时，
 *    若 `ConfigRepository.isCreativeIntroSeen()` 仍为 false，就自动 `show()`；
 * 2. **手动查看**：设置 → 高级 → 创造模式开关右侧的 Info 图标按钮，任何时候都能打开。
 *
 * 关闭后由调用方写入「已读过」标记（见 `onDismissed`），因此第一条只会发生一次；
 * 调试页提供「重置创造模式说明已读」用于重新验证。
 *
 * ### 全屏 + 只能靠按钮关闭
 * 与导览 Sheet 完全一致：`maxHeightFraction = 1f` + 内容 `fillMaxHeight()` 才能真正撑满
 * （库按内容高度 wrap）；`allowDismiss = false` 禁掉拖拽 / 返回 / 遮罩关闭，同时必须显式
 * `showCloseAction = true`（该参数默认值是 `allowDismiss`，不显式打开会连关闭按钮都没有）。
 *
 * ### 关于滚动
 * 中间区保留 [verticalScroll] 兜底：横屏、超大字体或后续文案变长时不至于把卡片挤出屏幕。
 *
 * @param state Sheet 显示状态（由调用方 `rememberSheetState()` 创建）
 * @param backdrop 玻璃风格采样用的 backdrop，默认取上层下发的 [LocalOverlayBackdrop]；
 *        独立 Activity（调试页）需显式传自己录制的那份，否则玻璃面板退化成不透明纯色
 * @param onDismissed Sheet 完全关闭后的回调（调用方在此写「已读过」标记）
 */
@Composable
fun CreativeIntroSheet(
    state: SheetState,
    backdrop: Backdrop? = LocalOverlayBackdrop.current,
    onDismissed: (() -> Unit)? = null,
) {
    FeatureIntroSheet(
        state = state,
        icon = MiuixIcons.Symbol.AiWriting,
        title = stringResource(R.string.creative_intro_title),
        items = creativeIntroItems,
        hint = stringResource(R.string.creative_intro_experimental_hint),
        dismissLabel = stringResource(R.string.common_got_it),
        backdrop = backdrop,
        onDismissed = onDismissed,
    )
}

// 复用创造模式的全屏说明布局，横屏时中间卡片可滚动。
@Composable
internal fun FeatureIntroSheet(
    state: SheetState,
    icon: VariableSymbol,
    title: String,
    items: List<IntroItem>,
    hint: String,
    dismissLabel: String,
    secondaryAction: @Composable RowScope.() -> Unit = {},
    backdrop: Backdrop? = LocalOverlayBackdrop.current,
    onDismissed: (() -> Unit)? = null,
) {
    AppBottomSheet(
        state = state,
        // 不设标题栏标题：头部信息由内容区的图标 + 大标题承担（与导览 Sheet 同款）
        title = null,
        maxHeightFraction = 1f,
        allowDismiss = false,
        // allowDismiss=false 会让该参数默认一起变 false，必须显式打开，否则没有任何关闭入口
        showCloseAction = true,
        contentExtendsUnderHeader = false,
        backdrop = backdrop,
        onDismissed = onDismissed,
    ) {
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
                // 顶部不放额外留白：Sheet 头部（拖动条 + 关闭按钮那一行）本身已经提供了空白
                // 画布给到 80dp 而不是导览页的 72dp——符号是字体轮廓、字形只占 em-box 的 60%~80%，
                // 同样 72dp 时可见笔画会比导览页那张填满整块的位图图标明显小一圈。
                SymbolIcon(
                    symbol = icon,
                    contentDescription = null,
                    // 大图标用 Demibold：Regular 在整屏尺度下会显得发飘
                    weight = SymbolWeights.Demibold,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(80.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 主标题
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title1,
                )

                Spacer(modifier = Modifier.height(28.dp))

                // 特性卡片列表：一条一张卡，浮层内 FeatureCard 自动切到 AppCard（玻璃风格为 GlassCard）
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items.forEach { item ->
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

            // 提示和操作按钮固定在滚动区域外。
            Text(
                text = hint,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    // 只留底部间距：按钮自带 top padding，两段合成 12dp 的视觉间隔
                    .padding(bottom = 4.dp)
            )

            // 关闭按钮始终保留在右侧，没有其他操作时占满整行。
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                secondaryAction()
                Button(
                    onClick = hapticClick { state.dismiss() },
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(dismissLabel)
                }
            }
        }
    }
}
