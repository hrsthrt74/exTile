package com.hrsthrt74.qstile.ui.screens.settings

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.Contributor
import com.hrsthrt74.qstile.data.Contributors
import com.hrsthrt74.qstile.ui.components.AppBottomSheet
import com.hrsthrt74.qstile.ui.components.AppCard
import com.hrsthrt74.qstile.ui.components.PreferenceIconEndPadding
import com.hrsthrt74.qstile.ui.components.PreferenceIconSize
import com.hrsthrt74.qstile.ui.components.PreferenceIconStartPadding
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.ui.sheetBottomPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「所有贡献者」Sheet：一句感谢文案 + 一列贡献者卡片。
 *
 * 每张贡献者卡片 = 浮层内玻璃卡片（[AppCard]，玻璃风格自动为 GlassCard）+ 行内
 * [ArrowPreference]（左圆形头像、标题为贡献者名），点击打开该贡献者的 GitHub 主页。
 *
 * 数据来自构建期打包进 assets 的贡献者清单与头像，打开不联网。
 *
 * @param state Sheet 显示状态（由页面 `rememberSheetState()` 创建）
 */
@Composable
fun ContributorsSheet(state: SheetState) {
    val context = LocalContext.current
    // 贡献者清单来自构建期生成的 assets，读取一次即可（不随重组变化）
    val contributors = remember(context) { Contributors.load(context) }

    AppBottomSheet(
        state = state,
        title = stringResource(R.string.settings_contributors_title),
        // 整页滚动内容：让正文在标题栏下方滑过（与检查更新 Sheet 同一写法）
        contentExtendsUnderHeader = true,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // 顶部让位必须放在 verticalScroll 内部，视口才会从面板顶端开始
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            // 感谢文案：水平居中，弱化配色，与卡片列表拉开层级
            Text(
                text = stringResource(R.string.settings_contributors_intro),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 一人一卡：贡献者卡片纵向排列，卡片间留 12dp 间距
            contributors.forEach { contributor ->
                ContributorCard(contributor = contributor)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 底部避让导航栏（与其他 Sheet 保持一致）
            Spacer(modifier = Modifier.padding(bottom = sheetBottomPadding()))
        }
    }
}

/**
 * 单张贡献者卡片：浮层内 [AppCard] 作背景，内部放一个行式 [ArrowPreference]。
 *
 * @param contributor 贡献者信息（名称 / GitHub 用户名 / 打包进 assets 的头像路径）
 */
@Composable
private fun ContributorCard(contributor: Contributor) {
    val context = LocalContext.current

    AppCard(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = contributor.name,
            onClick = {
                // 点击卡片打开该贡献者的 GitHub 主页；runCatching 兜底设备无浏览器的情况
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${contributor.githubLogin}"))
                    )
                }
            },
            // 行首圆形头像：从 assets 解码本地打包的头像图片
            startAction = { ContributorAvatar(contributor = contributor) }
        )
    }
}

/**
 * 贡献者圆形头像：从 assets 读取并解码，固定尺寸为设置项行首图标的放大版，裁成圆形。
 *
 * @param contributor 贡献者信息
 */
@Composable
private fun ContributorAvatar(contributor: Contributor) {
    val context = LocalContext.current
    val avatarModifier = Modifier
        .padding(start = PreferenceIconStartPadding - 4.dp, end = PreferenceIconEndPadding - 4.dp)
        .size(PreferenceIconSize + 8.dp)
        .clip(CircleShape)

    // 头像图片很小且随应用打包，在 IO 线程解码一次即可；解码失败显示主题色圆形占位
    val bitmap by produceState<ImageBitmap?>(initialValue = null, contributor.avatarAsset) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open(contributor.avatarAsset).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = stringResource(R.string.settings_contributor_avatar, contributor.name),
            contentScale = ContentScale.Crop,
            modifier = avatarModifier
        )
    } else {
        Box(
            modifier = avatarModifier.background(MiuixTheme.colorScheme.secondaryContainerVariant)
        )
    }
}
