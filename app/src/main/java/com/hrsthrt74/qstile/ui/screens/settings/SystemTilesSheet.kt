package com.hrsthrt74.qstile.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.ui.components.AppBottomSheet
import com.hrsthrt74.qstile.ui.components.AppCard
import com.hrsthrt74.qstile.ui.components.SheetRefreshAction
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.ui.hapticClick
import com.hrsthrt74.qstile.ui.sheetBottomPadding
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 系统磁贴查看 Sheet：只读展示系统 `sysui_qs_tiles` 的当前内容。
 *
 * 由原 `SettingsScreen` 的页内局部函数 `SystemTilesSheet` 拆分而来。
 *
 * ### 版式
 *
 * 正文包在一张 [AppCard] 里（玻璃风格自动换成 `GlassCard`，露出 Sheet 的玻璃材质；
 * 经典风格仍是实色卡片），底部是一条 Primary 的 `TextButton`「复制」，把整串配置写进剪贴板。
 * 加卡片的理由：这串 key 又长又窄，直接铺在 Sheet 上会和标题、底部按钮糊成一片，
 * 装进卡片后「内容」与「动作」在材质上分开，和备份 Sheet 的 JSON 预览是同一套观感。
 *
 * 内容超长时在卡片内部纵向滚动、复制按钮始终贴在底部可点——配置项可能有十几条，
 * 把按钮一起滚走会很难用。卡片用 `weight(1f, fill = false)`：内容短时按实际高度，
 * 长时吃掉剩余空间（Sheet 自身有 `maxHeightFraction` 的高度上限），不需要额外写死高度。
 *
 * 复制按钮**不关闭** Sheet：这是查看页，复制完用户往往还想照着看一遍，
 * 与备份 Sheet「复制即关闭」的取舍不同。
 *
 * ### 刷新（顶栏右槽位）
 *
 * 这串配置是「读系统快照」，用户在控制中心拖过磁贴之后，Sheet 里的内容就过期了；
 * 首页预加载时不读系统配置，避免触发授权请求。
 * - **每次打开** Sheet 自动重读一遍（[LaunchedEffect] 跟着 `state.show` 走，见下）；
 * - 顶栏右槽位再放一个手动 [SheetRefreshAction]，方便「改了 → 回头看」这种不关 Sheet 的场景。
 *
 * @param state Sheet 显示状态（由页面 `rememberSheetState()` 创建）
 * @param viewModel 设置页 ViewModel（与页面共享同一实例；内容读取仍留在 content lambda 内，
 *        不提前到函数体顶层，避免改变失效范围）
 */
@Composable
fun SystemTilesSheet(
    state: SheetState,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    // 文案在 Composable 上下文预解析，避免在 onClick lambda 里读资源（lint: 非配置感知）
    val copiedToast = stringResource(R.string.settings_copied_toast)

    // 只在面板可见时读取，关闭或再次刷新会取消上次还在等待授权的读取。
    val refresh = remember(state.show) { mutableIntStateOf(0) }
    LaunchedEffect(state.show, refresh.intValue) {
        if (state.show) viewModel.loadSystemTiles(context, retry = refresh.intValue > 0)
    }

    AppBottomSheet(
        state = state,
        title = stringResource(R.string.settings_sheet_sysui_title),
        // 顶栏右槽位：手动刷新（玻璃态是头部玻璃胶囊、经典态是普通图标按钮，都自带触觉）
        endAction = {
            SheetRefreshAction(onClick = { refresh.intValue++ })
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 配置正文卡片：右侧不留多余留白，卡片自身已有 12dp 内边距
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    // fill = false：内容短时卡片不撑满（否则下面会留一大块空白），
                    // 超长时最多长到剩余空间并在内部滚动
                    .weight(1f, fill = false),
                insideMargin = PaddingValues(12.dp),
                color = MiuixTheme.colorScheme.secondaryContainer,
            ) {
                // 正文：半角逗号单独着成 onSurfaceVariantSummary（见 [formatSysuiTiles]）
                Text(
                    text = formatSysuiTiles(
                        tiles = viewModel.currentSysuiTiles,
                        emptyText = stringResource(R.string.common_no_data),
                        separatorColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    ),
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier
                        .fillMaxWidth()
                        // 内容可能有多条磁贴 id（一行排不下）：在卡片内部滚动，
                        // 保证底部复制按钮始终可见
                        .verticalScroll(rememberScrollState())
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 底部「复制」：Primary 文字按钮，把当前系统配置整串写入剪贴板。
            // 空数据时禁用（复制一个空串没有意义，也让「无数据」状态更明确）
            TextButton(
                text = stringResource(R.string.common_copy),
                onClick = hapticClick {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("exTile sysui_qs_tiles", viewModel.currentSysuiTiles)
                    )
                    Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                },
                enabled = viewModel.currentSysuiTiles.isNotEmpty(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
            )

            // 底部避让导航栏（与拆分前一致）
            Spacer(modifier = Modifier.height(sheetBottomPadding()))
        }
    }
}

/** 半角逗号（`sysui_qs_tiles` 的分隔符） */
private const val SYSUI_TILES_SEPARATOR = ','

/**
 * 把 `sysui_qs_tiles` 原文转成 [AnnotatedString]：**半角逗号着成弱化色**，其余字符保持正文色。
 *
 * ### 为什么只给逗号改色
 *
 * 这串配置形如 `wifi,cell,bt,battery,rotation,...`，一条条磁贴 id 全靠逗号分隔。原样铺一整段时，
 * 逗号与 id 同色同粗细，眼睛只能靠「猜」断词；把逗号压成
 * [top.yukonga.miuix.kmp.theme.MiuixColorScheme.onSurfaceVariantSummary]（正文的次级弱化色）后，
 * 分隔符退到背景、id 一块一块浮出来，扫读时一眼能数清有几条——但**不改字号、不加空格、不动文案**，
 * 复制出去的内容仍是系统原文（剪贴板走 `viewModel.currentSysuiTiles`，与这里无关）。
 *
 * ### 为什么不用 `withStyle` 分组
 *
 * `withStyle(start, end, ...)` 需要连续区间。逗号是散落的单字符，逐个
 * [androidx.compose.ui.text.AnnotatedString.Builder.addStyle] 更直接，也省掉区间合并。
 *
 * @param tiles `sysui_qs_tiles` 原文
 * @param emptyText 空数据时显示的占位文案（此时没有逗号可着色）
 * @param separatorColor 逗号颜色
 * @return 可用于 miuix [Text] 的富文本
 */
@Composable
private fun formatSysuiTiles(
    tiles: String,
    emptyText: String,
    separatorColor: Color,
): AnnotatedString = remember(tiles, emptyText, separatorColor) {
    if (tiles.isEmpty()) {
        AnnotatedString(emptyText)
    } else {
        buildAnnotatedString {
            append(tiles)
            // 逐个逗号加 SpanStyle：区间是 [index, index + 1)，只覆盖分隔符本身
            tiles.forEachIndexed { index, ch ->
                if (ch == SYSUI_TILES_SEPARATOR) {
                    addStyle(SpanStyle(color = separatorColor), index, index + 1)
                }
            }
        }
    }
}
