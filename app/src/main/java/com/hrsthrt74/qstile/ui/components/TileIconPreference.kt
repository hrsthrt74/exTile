package com.hrsthrt74.qstile.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import top.yukonga.miuix.kmp.blur.Backdrop

// 全局和分层选择器共用预设顺序，预览直接读取系统磁贴使用的矢量资源。
@Composable
internal fun TileIconPreference(
    title: String,
    selectedIndex: Int,
    backdrop: Backdrop?,
    onSelectedIndexChange: (Int) -> Unit,
    startAction: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    options: List<Int> = ConfigRepository.TileIcon.layerOptions,
) {
    // 筛选后的下拉位置不再等于存储编号，展示与回写均通过同一份编号列表映射。
    val presets = ConfigRepository.TileIcon
    val labels = options.map { index ->
        when {
            index == presets.DEFAULT -> stringResource(R.string.settings_tile_icon_default)
            presets.isLinked(index) -> stringResource(R.string.settings_tile_icon_linked, presets.labels[index])
            else -> presets.labels[index]
        }
    }
    AppStyleSpinnerPreference(
        enabled = enabled,
        title = title,
        items = labels,
        icons = options.map {
            ImageVector.vectorResource(presets.iconRes(it) ?: R.drawable.ic_tile)
        },
        selectedIndex = options.indexOf(selectedIndex).coerceAtLeast(0),
        glassStyle = LocalThemeSettings.current.progressiveBlur,
        backdrop = backdrop,
        onSelectedIndexChange = { onSelectedIndexChange(options[it]) },
        startAction = startAction,
    )
}
