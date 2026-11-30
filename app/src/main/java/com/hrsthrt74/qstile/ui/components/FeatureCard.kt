package com.hrsthrt74.qstile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 特性说明卡片：左侧主题色大图标 + 右侧「标题 / 说明」两行文字。
 *
 * 最初是 OOBE 欢迎页（P0）里的私有组件，新特性导览 Sheet 也要用同一套版式，
 * 于是抽成公共组件，避免两份代码各自演化走样。
 *
 * ### 卡片实现随所在容器自动切换（关键）
 *
 * - **页面内**（OOBE 欢迎页）→ Miuix [Card]，底色 `surfaceContainer` 实色，垫在不透明页面背景上。
 * - **浮层内**（Sheet / Dialog）→ [AppCard]，玻璃风格时自动变成半透明 [top.yukonga.miuix.kmp.glass.GlassCard]，
 *   让 Sheet 的玻璃材质透出来。若在浮层里仍用实色 [Card]：经典风格下与 Sheet 底色同色、分组边界消失，
 *   玻璃风格下则是一块不透明色块把材质盖住。
 *
 * 判断依据是项目已有的 [LocalTileCellInOverlay]：它由 [AppBottomSheet] / [AppDialog] 在内容区
 * `CompositionLocalProvider` 下发的标记，本来就是「当前是否身处浮层」的权威来源，
 * 所以调用点**不需要**额外传参。
 *
 * 两种分支的内边距完全一致（卡内 0dp + 内容行 16dp），因此页面内观感与抽取前逐像素相同。
 *
 * @param icon 左侧图标（miuix 可变字重符号）
 * @param title 标题（默认文字样式）
 * @param summary 说明文字（footnote1 + onSurfaceVariantSummary）
 * @param modifier 应用到卡片上的修饰符；调用点一般用 `Modifier.fillMaxWidth()`
 */
@Composable
fun FeatureCard(
    icon: VariableSymbol,
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
) {
    // 是否位于 Sheet / Dialog 内部：决定卡片用实色 Card 还是浮层专用的 AppCard
    val inOverlay = LocalTileCellInOverlay.current

    // 卡片正文：图标与两行文字（两种卡片实现共用同一份内容）
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 字重固定 Demibold：原图标集（Glass.Demibold.Xxx / Demibold.Xxx）都是加粗档，
            // 36dp 大图标用默认 Regular 会显得太细
            SymbolIcon(
                symbol = icon,
                contentDescription = null,
                weight = SymbolWeights.Demibold,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title)
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }

    if (inOverlay) {
        // 浮层内：AppCard 会按应用风格在 GlassCard / Card 之间自动切换
        AppCard(modifier = modifier) { content() }
    } else {
        // 页面内：维持抽取前的实色卡片（surfaceContainer）
        Card(
            modifier = modifier,
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.surfaceContainer
            )
        ) {
            content()
        }
    }
}
