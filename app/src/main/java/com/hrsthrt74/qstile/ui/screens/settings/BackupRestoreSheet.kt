package com.hrsthrt74.qstile.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.BackupInfo
import com.hrsthrt74.qstile.data.BackupRepository
import com.hrsthrt74.qstile.ui.components.AppBottomSheet
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import com.hrsthrt74.qstile.ui.components.AppCard
import com.hrsthrt74.qstile.ui.components.DialogState
import com.hrsthrt74.qstile.ui.components.SheetState
import com.hrsthrt74.qstile.ui.hapticClick
import com.hrsthrt74.qstile.ui.rememberBlurBackdrop
import com.hrsthrt74.qstile.ui.sheetBottomPadding
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import com.hrsthrt74.qstile.viewmodel.SettingsViewModel
import com.kyant.shapes.Capsule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 页签：备份 */
private const val TAB_BACKUP = 0

/** 页签：恢复 */
private const val TAB_RESTORE = 1

/**
 * 「备份与恢复」Sheet —— 备份与恢复的**唯一入口**，用头部页签在两个视图之间切换。
 *
 * 合并前这里是三个独立 Sheet（`BackupSheet` 备份结果 / `ImportBackupSheet` 恢复三入口 /
 * `BackupListSheet` 本地备份列表），恢复时还要「关一个、开另一个」地跳转。合并后：
 *
 * | 页签 | 内容 |
 * |------|------|
 * | 备份 | JSON 预览 + 保存到本机 / 复制 / 另存为… |
 * | 恢复 | 本地备份列表（就地列出，不再是独立 Sheet）+ 从文件导入 + 粘贴 JSON |
 *
 * ### 头部页签
 *
 * 页签走 [AppBottomSheet] 的 `headerBottomContent` 槽位：玻璃风格它是 Sheet 的浮层头部
 * （浮在内容之上、不会被模糊带模糊、高度被统一测量），经典风格退化为内容上方普通一行。
 * 与「添加磁贴」Sheet 完全同一套结构与材质：玻璃态用 `GlassSegmentedTabRow`（胶囊轨道 +
 * 滑动指示器，backdrop 采样本 Sheet 内容层），经典态用 `TabRowWithContour`。
 *
 * ### 数据准备
 *
 * 两个页签的数据都在 [LaunchedEffect] 里按需拉取，卡片侧只负责「设定页签 + show()」：
 * - 备份：先 `refreshBackupSource` 再 `generateBackupJson`。设置页是 Pager 里的常驻页，
 *   用户去编辑页改完再切回来时内存里的 config 仍是旧值，备份必须是「此刻」的配置；
 * - 恢复：`loadBackupList` 读 `files/backups/` 下的备份文件列表。
 *
 * ### 保存后自动切到「恢复」
 *
 * 「保存到本机」成功后把页签切到「恢复」：既能让用户立刻在列表顶部看到这份备份（等于
 * 一次成功确认），也顺便避免连点保存产生重复备份。加载失败时停在原页签。
 *
 * @param state Sheet 显示状态（由页面 `rememberSheetState()` 创建）
 * @param viewModel 设置页 ViewModel（备份正文、备份列表、当前页签、粘贴内容都在它上面）
 * @param scope 页面级协程作用域。**不要**换成组件内的 `rememberCoroutineScope()`：
 *        `saveBackup` / `restoreFromBackup` / `restoreFromJson` 都是 suspend，恢复成功后本 Sheet
 *        会 dismiss、内容离开组合，组件内作用域会把协程当场取消（表现为「点了恢复但配置没变」）
 * @param deleteBackupDialogState 删除确认 Dialog 的状态：点条目右侧删除按钮时写 deleteTargetBackup 并 show()
 * @param importJsonDialogState 「从剪贴板导入」弹窗（粘贴框 + 恢复按钮）的状态
 * @param restoreBackupDialogState 本地备份条目的恢复确认框状态（点条目时写 restoreTargetBackup 并 show()）
 * @param onSaveAs 「另存为」回调：参数是默认文件名，真正的 `CreateDocument` launcher 必须留在页面级
 *        ——本 Sheet 在点击后会立刻 dismiss，结果回来时内容已离开组合
 * @param onImportFile 「从文件导入」回调（页面级 `OpenDocument` launcher + 读取文件）
 * @param onRestoreResult 统一的恢复结果提示（页面级 `showRestoreResult`，三条恢复入口共用一套文案映射）
 */
@Composable
fun BackupRestoreSheet(
    state: SheetState,
    viewModel: SettingsViewModel,
    scope: CoroutineScope,
    deleteBackupDialogState: DialogState,
    importJsonDialogState: DialogState,
    restoreBackupDialogState: DialogState,
    onSaveAs: (fileName: String) -> Unit,
    onImportFile: () -> Unit,
    onRestoreResult: (SettingsViewModel.RestoreResult) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val themeSettings = LocalThemeSettings.current
    // 应用风格：开 = 玻璃（GlassSegmentedTabRow），关 = 经典（TabRowWithContour）
    val isGlassStyle = themeSettings.progressiveBlur

    // 当前页签（存在 ViewModel：设置卡片只有一个入口、不预设页签，页签跨次打开保留）
    val tab = viewModel.backupRestoreTab

    // 头部玻璃页签的采样源：只录本 Sheet 的内容层，避免采到后面的设置页（看起来像「穿透了 Sheet」）。
    // 模糊关闭 / 经典风格时返回 null，玻璃控件自动回退纯色。
    val headerBackdrop = rememberBlurBackdrop(enabled = isGlassStyle && themeSettings.enableBlur)

    // 打开 Sheet / 切换页签时准备该页签的数据。
    // 放在 Sheet 里而不是卡片里：无论从「备份」还是「恢复」进入、以及两个页签之间来回切，
    // 拿到的都是当前时刻的数据，卡片侧只需要 show()。
    LaunchedEffect(state.show, tab) {
        if (!state.show) return@LaunchedEffect
        if (tab == TAB_BACKUP) {
            // 先刷新配置快照再生成 JSON：备份必须反映「此刻」的配置（含创造模式的两层）
            viewModel.refreshBackupSource(context)
            viewModel.backupText = viewModel.generateBackupJson()
        } else {
            viewModel.loadBackupList(context)
        }
    }

    // 两个页签的文案（两种风格共用）
    val tabLabels = listOf(
        stringResource(R.string.settings_backup_title),
        stringResource(R.string.settings_restore_title),
    )

    // 页签切换：只在真正切换时给触感反馈
    fun selectTab(index: Int) {
        if (index != tab) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.backupRestoreTab = index
        }
    }

    // 头部内容：页签。左右留白由 AppBottomSheet 统一补（这里不要再加），
    // 只补底部 8dp：内容区的顶部让位从头部下缘算起，留一点呼吸感。
    val headerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            if (isGlassStyle && headerBackdrop != null) {
                // 玻璃风格：官方 GlassSegmentedTabRow（胶囊轨道 + 滑动指示器）。
                // 轮廓：组件内部写死正圆胶囊，外层再裁一次保证四个角落不响应点击；
                // 阴影必须画在 clip **之前**（glassShadow 是 drawBehind、会溢出节点边界，
                // 塞进 clip 里只会被裁成一圈硬边）。颜色用库自带的 GlassShadows.Float。
                val tabTrackShape = remember {
                    GlassShape(GlassSegmentedTabRowDefaults.Height / 2, smoothing = 0f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassShadow(tabTrackShape, GlassShadows.Float)
                        .clip(Capsule())
                ) {
                    GlassSegmentedTabRow(
                        tabs = tabLabels,
                        selectedIndex = tab,
                        onSelect = { index -> selectTab(index) },
                        backdrop = headerBackdrop,
                        // 阴影已在外层画好；组件内部再画会被外层 clip 裁成硬边
                        shadow = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                // 经典风格：Miuix 描边分段控件
                TabRowWithContour(
                    tabs = tabLabels,
                    selectedTabIndex = tab,
                    onTabSelected = { index -> selectTab(index) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    AppBottomSheet(
        state = state,
        title = stringResource(R.string.settings_backup_restore_title),
        headerBottomContent = headerContent,
        // 两个页签的内容都可能超过一屏（长 JSON / 多个备份）：让内容延伸到头部下方，
        // 顶部让位交给各自的滚动容器消费（见两个页签实现里的 innerPadding 用法）
        contentExtendsUnderHeader = true,
        // 关闭动画完成后清空粘贴的 JSON，避免下次打开残留。
        // 页签故意**不**在这里复位：关闭动画结束时用户可能已经重新打开到另一个页签，
        // 复位会把它改回「备份」，下次打开就不是用户上次停留的页签了。
        onDismissed = { viewModel.clearImportBackupJson() },
    ) { innerPadding ->
        // 头部（拖动条 + 标题行 + 页签）让出的高度，交给当前页签自己消费
        val headerHeight = innerPadding.calculateTopPadding()

        // 两个页签之间切换：淡入淡出 + 小幅平移（1/8 页宽），
        // 与「添加磁贴」Sheet 的 Tab 切换用的是同一套参数——
        // 位移只走 1/8 而不是整屏，观感是「这一页换了」而不是真的翻页，
        // 不会让两页的内容在 Sheet 里整块横移（那样很跳）。
        // 方向：切到更靠后的页签从右侧进来，切回去则从左。
        // 出场比入场快（150ms vs 220ms），旧页先让位、新页随后就位。
        //
        // 注意：两个页签的**数据加载**不在这里，仍在上面那个 LaunchedEffect 里按页签触发，
        // 所以动画期间两份内容同时组合也不会重复拉数据。
        //
        // 高度差（备份页签的 JSON 会吃满剩余高度 / 恢复页签随备份条数变化）交给
        // AnimatedContent 内置的 SizeTransform 一起动画，Sheet 平滑伸缩而不是「啪」地跳。
        //
        // `clip = false` 是必须的：SizeTransform 默认 clip = true，会把内容裁到**动画中的容器尺寸**，
        // 于是横滑的那一页在越过容器边界时被硬切掉一刀、高度变化时也被竖着切一刀。
        // 添加磁贴 Sheet 里两个页签高度几乎一样，所以它那里看不出问题；这两个页签高度差很大，
        // 不关掉就会明显「滑一半没了」。剪影只该由 Sheet 面板自己（圆角）裁，不该由中间这层裁。
        // 注意它是挂在 ContentTransform 上的（`togetherWith ... using SizeTransform(...)`），
        // 不是 AnimatedContent 的参数。
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val forward = targetState > initialState
                (
                    fadeIn(animationSpec = tween(220)) +
                        slideInHorizontally(animationSpec = tween(220)) {
                            if (forward) it / 8 else -it / 8
                        }
                    ) togetherWith (
                    fadeOut(animationSpec = tween(150)) +
                        slideOutHorizontally(animationSpec = tween(150)) {
                            if (forward) -it / 8 else it / 8
                        }
                    ) using SizeTransform(clip = false)
            },
            label = "backupRestoreTabContent",
        ) { currentTab ->
            when (currentTab) {
                TAB_RESTORE -> RestoreTabContent(
                    headerHeight = headerHeight,
                    viewModel = viewModel,
                    state = state,
                    deleteBackupDialogState = deleteBackupDialogState,
                    importJsonDialogState = importJsonDialogState,
                    restoreBackupDialogState = restoreBackupDialogState,
                    onImportFile = onImportFile,
                )

                else -> BackupTabContent(
                    headerHeight = headerHeight,
                    viewModel = viewModel,
                    scope = scope,
                    state = state,
                    onSaveAs = onSaveAs,
                )
            }
        }
    }

    // ---- 「从剪贴板导入」弹窗 ----
    // 叠在本 Sheet 之上（与删除确认框同一套做法）：成功后由 onRestored 关掉整个 Sheet
    ImportJsonDialog(
        state = importJsonDialogState,
        viewModel = viewModel,
        scope = scope,
        onRestoreResult = onRestoreResult,
        onRestored = { state.dismiss() },
    )

    // ---- 本地备份的恢复确认框 ----
    // 同样叠在 Sheet 之上：确认后真正恢复，成功由 onRestored 关掉整个 Sheet
    RestoreBackupDialog(
        state = restoreBackupDialogState,
        viewModel = viewModel,
        scope = scope,
        onRestoreResult = onRestoreResult,
        onRestored = { state.dismiss() },
    )
}

/**
 * 「备份」页签：JSON 预览 + 三种保存方式。
 *
 * 布局固定高度（不整体滚动）：JSON 预览自己在本区域内滚动、并占满剩余空间，
 * 三个按钮始终贴在 Sheet 底部可点——备份内容可能很长，把按钮也一起滚走会很难用。
 *
 * @param headerHeight 头部（标题 + 页签）占用的高度
 * @param viewModel 设置页 ViewModel（JSON 正文与保存动作）
 * @param scope 页面级协程作用域（`saveBackup` 是 suspend）
 * @param state Sheet 状态：复制 / 另存为后关闭；保存成功后切到「恢复」页签
 * @param onSaveAs 「另存为」回调（页面级 CreateDocument launcher）
 */
@Composable
private fun BackupTabContent(
    headerHeight: Dp,
    viewModel: SettingsViewModel,
    scope: CoroutineScope,
    state: SheetState,
    onSaveAs: (fileName: String) -> Unit,
) {
    val context = LocalContext.current
    // 文案在 Composable 上下文预解析，避免在 onClick lambda 里读资源（lint: 非配置感知）
    val savedLocalToast = stringResource(R.string.settings_saved_local_toast)
    val saveFailedToast = stringResource(R.string.settings_save_failed_toast)
    val copiedToast = stringResource(R.string.settings_copied_toast)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 非滚动内容：顶部让位直接加在容器上（内容从页签下方开始）
            .padding(top = headerHeight)
            .padding(bottom = sheetBottomPadding())
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // JSON 预览：浮层内用 AppCard（玻璃风格自动换成 GlassCard）。
        // weight(1f, fill = false)：内容短时按实际高度，长时吃掉剩余空间并在卡片内滚动
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            insideMargin = PaddingValues(12.dp),
            color = MiuixTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = viewModel.backupText,
                // 别问为什么是脚注2
                style = MiuixTheme.textStyles.footnote2,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 「保存」按钮：写 app 内部存储的备份列表（恢复页签里的那份列表）
        Button(
            onClick = hapticClick {
                scope.launch {
                    val fileName = viewModel.saveBackup(context)
                    if (fileName != null) {
                        Toast.makeText(context, savedLocalToast, Toast.LENGTH_SHORT).show()
                        // 切到「恢复」页签：新备份立刻出现在列表顶部（等于一次成功确认），
                        // 也避免用户以为没保存成功再点一次、产生重复备份
                        viewModel.backupRestoreTab = TAB_RESTORE
                    } else {
                        Toast.makeText(context, saveFailedToast, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_backup_save_local))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 「复制」「另存为」并排：两个都是一次性外发操作，并排可省一行高度
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 「复制」按钮：将 JSON 复制到剪贴板
            Button(
                onClick = hapticClick {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("exTile backup", viewModel.backupText))
                    Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                    state.dismiss()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.common_copy))
            }

            // 「另存为」按钮：拉起系统文件选择器，用户选择保存位置
            Button(
                onClick = hapticClick {
                    // 生成默认文件名：exTile_backup_yyyyMMdd_HHmmss.json
                    val sdf = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault())
                    val defaultName = "exTile_backup_${sdf.format(java.util.Date())}"
                    onSaveAs(defaultName)
                    state.dismiss()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.settings_save_as))
            }
        }
    }
}

/**
 * 「恢复」页签：三条恢复入口在同一个页签里纵向排列。
 *
 * 1. 本地备份列表（就地列出，点条目恢复、右侧删除）；
 * 2. 「其他恢复方式」两个并排按钮：从文件导入（系统文件选择器）/ 从剪贴板导入（弹窗粘贴）。
 *
 * 输入框放在弹窗里而不是页签里：恢复的主体是「选一份备份」，粘贴 JSON 属于低频兜底手段，
 * 常驻一个 100dp 高的输入框会把本地备份列表挤到需要滚动才能看全。
 *
 * 整页用一个纵向滚动容器：备份条目数量不定，用 `Column + forEach` 而不是 `LazyColumn`
 * ——Sheet 内部再嵌一层嵌套滚动（外层 verticalScroll + 内层 LazyColumn）会互相抢手势，
 * 而备份文件数量很小（用户手动保存的几份），一次性组合没有性能问题。
 *
 * @param headerHeight 头部（标题 + 页签）占用的高度
 * @param viewModel 设置页 ViewModel（备份列表、待恢复/待删除目标）
 * @param state Sheet 状态：从文件导入前关闭
 * @param deleteBackupDialogState 删除确认 Dialog 状态
 * @param importJsonDialogState 「从剪贴板导入」弹窗（粘贴框 + 恢复按钮）的显示状态
 * @param restoreBackupDialogState 本地备份条目的恢复确认框状态
 * @param onImportFile 「从文件导入」回调（页面级 OpenDocument launcher）
 */
@Composable
private fun RestoreTabContent(
    headerHeight: Dp,
    viewModel: SettingsViewModel,
    state: SheetState,
    deleteBackupDialogState: DialogState,
    importJsonDialogState: DialogState,
    restoreBackupDialogState: DialogState,
    onImportFile: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 顶部让位放在 verticalScroll **内部**：滚动视口从面板顶端开始，
            // 条目滑上来时会从页签下方滑过（被渐进模糊带盖住）；
            // 放在外面等于把视口整体下移，永远滑不进头部区域
            .verticalScroll(rememberScrollState())
            .padding(top = headerHeight)
            .padding(bottom = sheetBottomPadding())
    ) {
        // ---- 本地备份 ----
        SmallTitle(
            text = stringResource(R.string.settings_sheet_backup_list_title),
            // 上下 8dp 取 miuix SmallTitleDefaults.InsideMargin 的竖直值；左右收成 16dp
            // （默认是 28dp，在 Sheet 里会明显缩进过头）
            insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp)
        )
        if (viewModel.backupList.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_no_backups),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
            )
        } else {
            viewModel.backupList.forEach { backup ->
                BackupListItem(
                    backup = backup,
                    viewModel = viewModel,
                    restoreBackupDialogState = restoreBackupDialogState,
                    deleteBackupDialogState = deleteBackupDialogState,
                )
            }
        }

        // ---- 其他恢复方式 ----
        HorizontalDivider(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        SmallTitle(
            text = stringResource(R.string.settings_restore_other_ways),
            // 与上面「本地备份」同一个内边距（上下 8dp = miuix 默认，左右 16dp）
            insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp)
        )

        // 两个入口并排：「从文件导入」拉起系统文件选择器；「从剪贴板导入」弹出粘贴框
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 「从文件导入」：拉起系统文件选择器读取外部 JSON
            Button(
                onClick = hapticClick {
                    state.dismiss()
                    onImportFile()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.settings_restore_file))
            }

            // 「从剪贴板导入」：弹出粘贴框（输入框在弹窗里，不再占地）
            Button(
                onClick = hapticClick { importJsonDialogState.show() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.settings_restore_clipboard))
            }
        }
    }
}

/**
 * 本地备份列表的单条：左侧日期 + 磁贴数量（点击恢复），右侧删除。
 *
 * 点击左侧不直接恢复，而是把这条写进 `restoreTargetBackup` 再弹确认框（[RestoreBackupDialog]）：
 * 列表条目只有日期不同，容易点错，而恢复是覆盖式的、没有撤销路径。
 *
 * @param backup 该条备份的元信息
 * @param viewModel 设置页 ViewModel（待恢复 / 待删除目标）
 * @param restoreBackupDialogState 恢复确认框状态
 * @param deleteBackupDialogState 删除确认 Dialog 状态
 */
@Composable
private fun BackupListItem(
    backup: BackupInfo,
    viewModel: SettingsViewModel,
    restoreBackupDialogState: DialogState,
    deleteBackupDialogState: DialogState,
) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        insideMargin = PaddingValues(16.dp),
        color = MiuixTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧：点击弹恢复确认框（真正恢复在 RestoreBackupDialog 里做）
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = hapticClick {
                        viewModel.restoreTargetBackup = backup
                        restoreBackupDialogState.show()
                    })
            ) {
                Text(
                    text = BackupRepository.formatDate(backup.createdAt),
                    style = MiuixTheme.textStyles.body1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    // 含创造模式数据时多标一层：用户能一眼分辨
                    // 「老备份只恢复普通布局」和「新备份连两层一起恢复」
                    text = if (backup.creativeLayerCount > 0) {
                        stringResource(
                            R.string.settings_backup_counts_creative,
                            backup.expandedCount,
                            backup.collapsedCount,
                            backup.creativeLayerCount
                        )
                    } else {
                        stringResource(
                            R.string.settings_backup_counts,
                            backup.expandedCount,
                            backup.collapsedCount
                        )
                    },
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }

            // 右侧：删除按钮（弹确认框，见 DeleteBackupDialog）
            IconButton(onClick = hapticClick {
                viewModel.deleteTargetBackup = backup
                deleteBackupDialogState.show()
            }) {
                SymbolIcon(
                    symbol = MiuixIcons.Symbol.Delete,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = MiuixTheme.colorScheme.error
                )
            }
        }
    }
}
