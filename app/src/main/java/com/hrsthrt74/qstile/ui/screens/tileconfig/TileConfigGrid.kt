package com.hrsthrt74.qstile.ui.screens.tileconfig

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.withoutEventHandling
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.CreativeLayer
import com.hrsthrt74.qstile.data.CustomTileUtils
import com.hrsthrt74.qstile.data.TileCatalog
import com.hrsthrt74.qstile.shizuku.Privilege
import com.hrsthrt74.qstile.ui.LocalIsWideScreen
import com.hrsthrt74.qstile.ui.LocalNavPageAction
import com.hrsthrt74.qstile.ui.components.SymbolIcon
import com.hrsthrt74.qstile.ui.components.TileGridCell
import com.hrsthrt74.qstile.ui.components.rememberTileIcon
import com.hrsthrt74.qstile.ui.components.TileIconPreference
import com.hrsthrt74.qstile.ui.contentBottomPadding
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import com.hrsthrt74.qstile.viewmodel.TileConfigViewModel
import com.hrsthrt74.qstile.viewmodel.VariantSwitchResult
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PlainTooltip
import top.yukonga.miuix.kmp.basic.RichTooltip
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipAnchorPosition
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.TooltipDefaults
import top.yukonga.miuix.kmp.basic.rememberTooltipState
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.AiWriting
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.SubtractSetCircleBottom
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.foundation.lazy.grid.items as gridItems

/**
 * 磁贴上报给玻璃菜单的锚点圆角。
 *
 * 取圆形底的半径（页面内 68dp / 2）。当前只用 `GlassDropdownPopup` 定位与展开方向，
 * 这个值不会被消费；将来若换成 `GlassTransformPopup`，它就是形变起点的圆角。
 */
private val TileMenuAnchorCornerRadius = 34.dp

/** 删除模式：磁贴右上角删除按钮的直径 */
private val TileDeleteBadgeSize = 22.dp

/**
 * 删除按钮相对圆形底右上角点的**内缩量**。
 *
 * 角标中心默认落在圆底的右上角点上（偏移量 = 半径，此时有一半悬在圆外，最贴近 iOS）；
 * 内缩 9dp 后中心正好落到圆底 45° 的边缘点上——半径 34dp 的 45° 点是 (24.04, 24.04)，
 * 距包围盒右 / 上边缘各 9.96dp。观感是「角标压在图标拐角」，比悬在圆外更收敛，
 * 且整个按钮都留在格子的排版范围内，不会顶到隔壁磁贴。
 */
private val TileDeleteBadgeInset = 9.dp

/**
 * 删除模式：删除按钮里「减号」的字号。
 *
 * 比按钮本身还大，是因为 `SubtractSetCircleBottom` 只画了一根减号（不是带圆底的完整图标）：
 * 它的字形只占 em-box 宽度的 39%（实测 x 404..926 / 1330），按 22dp 画出来减号只有 8.6dp，
 * 在 22dp 的圆里显得又小又空；给到 26dp 后减号约 10dp（≈ 圆直径的 46%），比例接近 iOS 角标。
 * 图标本身居中对齐，超出按钮的部分只有空白，不会被看出来。
 */
private val TileDeleteBadgeIconSize = 26.dp

/** 删除模式晃动：最大摆角（度）。够看出来在动，又不至于被当成「布局错位」 */
private const val DeleteWobbleMaxAngleDeg = 1.0f

/** 删除模式晃动：一个完整来回的时长（毫秒）。iOS 主屏约 3Hz，这里略慢一点更稳 */
private const val DeleteWobbleCycleMs = 320

/** 2π：晃动相位的循环长度 */
private val TwoPi: Float = (2.0 * PI).toFloat()

/**
 * 本组件是**壳**：普通模式直接渲染一份 [CreativeGridLayer]；创造模式用 `AnimatedContent`
 * 按层包成「每层一份网格」，切层时交叉淡入淡出（旧层以镜像模式渲染自己的快照）。
 * 真正的网格内容都在 [CreativeGridLayer] 里。
 *
 * 网格行为：按住任意磁贴直接拖动，4 列布局；exTile 磁贴是「分界锚点」——它及其之前的磁贴
 * = 收起时可见（框外），之后的磁贴 = 仅展开时可见（框内，画在虚线框内）。
 * 拖动磁贴跨过 exTile 即自动进出框。
 *
 * [CreativeGridLayer] 内部还包含三个只在本网格内使用的子块：
 * - `FixedTilesRow`：小米设备特化，固定在顶部、不参与拖拽的两张卡片；
 * - `AddTilesSection`：网格末尾的「添加磁贴」按钮（窄屏玻璃风格时会隐藏，避免与底栏跟随按钮重复）；
 * - 磁贴格子与标题行，以及锚定在格子上的 [TileActionMenu]。
 *
 * 之所以保留为「页内局部函数 + 闭包捕获」的写法：磁贴格子、标题行都必须是
 * `LazyGridItemScope` 的扩展，且要共享同一份 reorderable / lazyGrid 状态与索引映射；
 * 若全部改成顶层函数并显式传参，参数表会膨胀到十几个且更容易传错。
 *
 * @param viewModel 磁贴配置 ViewModel（提供派生列表、索引映射与拖拽 / 增删动作）
 * @param contentPadding Scaffold 下发的内容内边距（顶栏高度 + 挖孔 / 导航条 insets）
 * @param isDynamicColor 是否启用动态取色（关闭时「移动网络」图标保留品牌绿）
 * @param onAddTileClick 点击「添加磁贴」按钮（打开添加磁贴 Sheet）
 * @param scrollBehavior 与顶栏共享的滚动行为（网格滚动驱动大标题折叠）
 * @param tileMenuAnchors 磁贴操作菜单的锚点表，由本组件的磁贴格子写入、页面级的菜单层读取
 * @param onPermissionRequired 请求页面弹出「需要权限」弹窗（经典风格的「切换变体」失败时用）：
 *        参数是「重试」要执行的操作，返回 true 表示成功、弹窗会关闭
 * @param onContentScrolledChange 当前层网格是否已滚动离开顶部（内容滑到层 Tab 下方）。
 *        页面用它驱动创造模式层 Tab 的玻璃材质与阴影显隐，判定写法对齐 miuix demo 的 contentUnderTopBar
 */
@Composable
fun TileConfigGridPane(
    viewModel: TileConfigViewModel,
    contentPadding: PaddingValues,
    isDynamicColor: Boolean,
    onAddTileClick: () -> Unit,
    scrollBehavior: ScrollBehavior,
    tileMenuAnchors: MutableMap<String, GlassPopupAnchor>,
    iconBackdrop: Backdrop?,
    onPermissionRequired: (suspend () -> Boolean) -> Unit,
    onContentScrolledChange: (Boolean) -> Unit = {},
) {
    // 普通模式没有「层」，只有一份网格，也不需要任何过渡
    if (!viewModel.isCreativeMode) {
        CreativeGridLayer(
            viewModel = viewModel,
            contentPadding = contentPadding,
            isDynamicColor = isDynamicColor,
            onAddTileClick = onAddTileClick,
            scrollBehavior = scrollBehavior,
            tileMenuAnchors = tileMenuAnchors,
            iconBackdrop = iconBackdrop,
            onPermissionRequired = onPermissionRequired,
            onContentScrolledChange = onContentScrolledChange,
        )
        return
    }

    // 创造模式：**每层一份独立网格实例**，切层时真·交叉淡入淡出。
    //
    // 参数与「添加磁贴」Sheet 的 Tab 切换逐项对齐：入场 220ms 淡入 + 从一侧滑入 1/8 页宽，
    // 出场 150ms 淡出 + 向反侧滑出（旧内容先让位，新内容随后就位）。
    //
    // 之所以能「画两份」：每份网格的 rememberLazyGridState / rememberReorderableLazyGridState
    // 都在分支内部，天然各一套；正在淡出的那份以 [CreativeGridLayer] 的 mirror 模式渲染
    // **旧层的数据快照**（只读：不挂拖拽句柄、不注册菜单锚点、不响应点击），
    // 因此淡出的是真正的旧层，而不是新内容的重复淡入。
    AnimatedContent(
        targetState = viewModel.editingLayer,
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
                )
        },
        label = "creativeLayerGrid",
        modifier = Modifier.fillMaxSize(),
    ) { layer ->
        CreativeGridLayer(
            viewModel = viewModel,
            contentPadding = contentPadding,
            isDynamicColor = isDynamicColor,
            onAddTileClick = onAddTileClick,
            scrollBehavior = scrollBehavior,
            tileMenuAnchors = tileMenuAnchors,
            iconBackdrop = iconBackdrop,
            onPermissionRequired = onPermissionRequired,
            // 正在退场的那一层（层号 != 当前编辑层）走镜像；当前层拿实时数据
            layerNumber = layer,
            mirror = if (layer == viewModel.editingLayer) null else viewModel.creativeConfig.layer(layer),
            onContentScrolledChange = onContentScrolledChange,
        )
    }
}

/**
 * 单层网格（一份 LazyVerticalGrid 实例）。
 *
 * 除了创造模式切层时的「旧层镜像」，其余情况都用 [mirror] = null 正常渲染。
 *
 * @param mirror 非 null 表示本实例是切层动画中**正在淡出的旧层**：只按这份快照把格子画出来，
 *        一切会写状态或写外部表的副作用全部关闭（拖拽句柄、菜单锚点、点击打开菜单、
 *        拖拽起止回调、添加按钮）。150ms 后随分支一起销毁。
 */
@Composable
private fun CreativeGridLayer(
    viewModel: TileConfigViewModel,
    contentPadding: PaddingValues,
    isDynamicColor: Boolean,
    onAddTileClick: () -> Unit,
    scrollBehavior: ScrollBehavior,
    tileMenuAnchors: MutableMap<String, GlassPopupAnchor>,
    iconBackdrop: Backdrop?,
    onPermissionRequired: (suspend () -> Boolean) -> Unit,
    layerNumber: Int = viewModel.editingLayer,
    mirror: CreativeLayer? = null,
    onContentScrolledChange: (Boolean) -> Unit = {},
) {
    // 镜像层：只读渲染，所有交互与副作用关闭
    val isMirror = mirror != null
    // 淡出层和当前层分别按自己的层号预览。
    val exTilePreset = viewModel.previewTileIcon(layerNumber)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // 应用风格：开 = Glass，关 = 经典（虚线框颜色等与风格无关，仅菜单与按钮形态相关）
    val isGlassStyle = LocalThemeSettings.current.progressiveBlur

    // 删除模式：只在当前编辑层生效。镜像层是切层动画里正在淡出的旧画面，
    // 不参与任何交互（不晃、不挂角标、点了也不删），否则会对着一个 150ms 后就消失的副本误删。
    val deleteMode = !isMirror && viewModel.isDeleteMode
    // 晃动时钟：全网格共用一条无限动画（未进删除模式时恒 0，完全不创建动画）
    val wobbleClock = rememberDeleteWobbleClock(enabled = deleteMode)

    // 网格内容顶部避让：Scaffold 内容区从 (0,0) 开始、topBar 叠在上方，
    // 用 contentPadding 让内容从顶栏下方开始（同时内容顶部会进入顶栏采样区供模糊捕获）。
    // 注意：LazyGrid 的 item offset 不包含 contentPadding——contentPadding 是在
    // place 阶段作为 visualOffset 叠加的（见 Compose LazyGridMeasuredItem.place），
    // 虚线框基于 item offset 绘制时必须补回该偏移才能与磁贴/标题行对齐。
    val gridContentTopPadding = contentPadding.calculateTopPadding() + 4.dp

    // 获取 custom 磁贴的显示名与应用名（缓存避免重复查询）
    @Composable
    fun rememberCustomTileNames(tile: String): Pair<String, String>? {
        if (!tile.startsWith("custom(")) return null
        return remember(tile) { CustomTileUtils.getCustomTileNames(context, tile) }
    }

    /**
     * 小米设备特化：固定卡片行（网格中占 1 个不可拖拽 item，不参与排序）。
     * 展示的是由系统固定、无法移动的磁贴（手机 WLAN+移动数据 / 平板 WLAN+蓝牙，
     * 平板可在「设置 → 高级 → 固定磁贴」改成 WLAN+移动数据）。
     */
    @Composable
    fun FixedTilesRow() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 俩卡片的外边距
                .padding(horizontal = 6.dp, vertical = 4.dp),
            // 俩卡片中间的间距
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 卡片点击弹出「固定磁贴」说明气泡，需要独立的协程作用域
            val tooltipScope = rememberCoroutineScope()
            viewModel.fixedTileValues.forEach { tile ->
                val tooltipState = rememberTooltipState(isPersistent = true)

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
                    tooltip = {
                        PlainTooltip {
                            Text(
                                text = stringResource(R.string.config_fixed_tooltip),
                                style = MiuixTheme.textStyles.footnote1
                            )
                        }
                    },
                    state = tooltipState,
                    modifier = Modifier.weight(1f)
                ) {
                    Card {
                        Row(
                            // 卡片内边距
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    tooltipScope.launch { tooltipState.show() }
                                }
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = rememberTileIcon(tile)
                            Icon(
                                painter = icon,
                                contentDescription = TileCatalog.getDisplayName(tile, viewModel.profile),
                                // 「移动网络」图标用绿色（仅关闭动态取色时覆盖，保留品牌色）
                                tint = if (tile == "cell" && !isDynamicColor) Color(0xFF1FCD39)
                                       else MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )

                            // 磁贴名 和「固定磁贴」说明
                            Column(
                                // 图标 <=> 文字 间距
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = TileCatalog.getDisplayName(tile, viewModel.profile),
                                    style = MiuixTheme.textStyles.body1
                                )
                                Text(
                                    text = stringResource(R.string.config_fixed_label),
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 网格末尾的动作区，占满整行。两种含义、同一个位置：
    // - 普通模式 =「添加磁贴」实心主色按钮（系统磁贴与第三方磁贴已合并到同一个 Sheet，
    //   用 TabRow 切换来源，故只需一个入口）；
    // - 删除模式 =「完成」无底色按钮。删除模式下再加磁贴没有意义，而这块在宽屏 / 经典风格下
    //   是唯一常驻的动作入口（底栏跟随按钮只在窄屏玻璃风格存在），正好用来退出删除模式，
    //   保证任何布局都不会陷在删除模式里没有可见出口。
    @Composable
    fun TilesFooterSection() {
        if (deleteMode) {
            Button(
                onClick = {
                    // 镜像层只是淡出的旧画面，不该响应
                    if (isMirror) return@Button
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.exitDeleteMode()
                },
                // 「不加底色」：背景透明、文字取 onBackground（与底栏「完成」同一档颜色），
                // 破坏性操作已经由晃动 + 红色角标表达，这里再压一块实色反而抢戏
                colors = ButtonDefaults.buttonColors(
                    color = Color.Transparent,
                    disabledColor = Color.Transparent,
                    contentColor = MiuixTheme.colorScheme.onBackground,
                    disabledContentColor = MiuixTheme.colorScheme.onBackground,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .pressable(
                        interactionSource = null,
                        indication = SinkFeedback(),
                        delay = null
                    )
            ) {
                SymbolIcon(
                    MiuixIcons.Symbol.Ok,
                    stringResource(R.string.config_delete_mode_done),
                    weight = SymbolWeights.Normal,
                )
                Text(
                    stringResource(R.string.config_delete_mode_done),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            return
        }

        Button(
            onClick = {
                // 镜像层只是淡出的旧画面，点它不该打开「添加磁贴」
                if (isMirror) return@Button
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onAddTileClick()
            },
            colors = ButtonDefaults.buttonColorsPrimary(),
            // 与网格内的磁贴保持同样的左右 8dp 边距，上下留出与列表的间距
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .pressable(
                    interactionSource = null,
                    indication = SinkFeedback(),
                    delay = null
                )
        ) {
            SymbolIcon(MiuixIcons.Symbol.AddCircle, stringResource(R.string.config_add_desc), weight = SymbolWeights.Normal)
            Text(stringResource(R.string.config_add_tiles), modifier = Modifier.padding(start = 8.dp))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 从 ViewModel 获取派生状态。
        // 镜像层（切层动画中正在淡出的旧层）改用该层自己的快照重算，逻辑与 ViewModel 的
        // gridTiles 完全一致（过滤固定磁贴、edit 与当前设备屏蔽展示的磁贴）；创造模式恒无「框内」区域，
        // 所以 inner 系列直接为空，不需要再走一遍 ViewModel 的派生。
        val gridTiles = if (mirror != null) {
            val masked = TileCatalog.maskedTileValues(viewModel.profile)
            mirror.tiles.filter { it !in viewModel.fixedTileValues && it != "edit" && it !in masked }
        } else {
            viewModel.gridTiles
        }
        val innerTiles = if (isMirror) emptyList() else viewModel.innerTiles
        val hasInner = !isMirror && viewModel.hasInner
        val innerKeys = if (isMirror) emptySet() else viewModel.innerKeys
        val renderList: List<Any> = if (isMirror) gridTiles else viewModel.renderList
        val headerKey = viewModel.headerKey
        // 底栏「添加磁贴」跟随按钮是否可见：必须与 App.kt 里的判断保持一致
        // （只能挂在本页面提供的动作桥存在时，且窄屏 + 玻璃风格）
        val addTileOnNavBar = LocalNavPageAction.current != null &&
            isGlassStyle && !LocalIsWideScreen.current

        // gridItems 的 key 生成：磁贴用 spec 值，标题行用固定 key
        fun itemKeyOf(item: Any): Any = if (item is String) item else headerKey

        val lazyGridState = rememberLazyGridState()
        // 把「内容是否滑到层 Tab 下方」上报给页面（驱动层 Tab 的材质与阴影显隐）。
        // 判定照抄 miuix demo 的 contentUnderTopBar：列表已能向上回滚，或正被过顶下拉回弹。
        // 只有当前层上报，镜像层（切层淡出的旧层）不写，避免旧层的滚动状态覆盖新层。
        if (!isMirror) {
            LaunchedEffect(lazyGridState, scrollBehavior) {
                snapshotFlow {
                    lazyGridState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f
                }.collect(onContentScrolledChange)
            }
        }
        val reorderableState = rememberReorderableLazyGridState(lazyGridState) { from, to ->
            // 镜像层不参与排序（没有拖拽句柄，理论上也到不了这里），兜底直接忽略
            if (isMirror) return@rememberReorderableLazyGridState
            // 使用 ViewModel 的 gridToData 方法进行索引映射
            val fromData = viewModel.gridToData(from.index)
            val toData = viewModel.gridToData(to.index)
            // 目标落在标题/固定卡片/添加按钮等非数据 item 上时忽略本次移动。
            if (fromData < 0 || toData < 0) return@rememberReorderableLazyGridState
            viewModel.onDragMove(fromData, toData, context)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        // 监听拖拽状态变化，把一次完整拖拽（长按→移动跨多格→松手）合并为「一步」可撤销操作。
        // 同时把状态同步给 ViewModel，供顶栏的层 Tab 在拖拽期间禁用点击。
        // 镜像层必须跳过：它一组合就会以 false 触发一次 else 分支，凭空调用 onDragEnd()。
        if (!isMirror) {
            LaunchedEffect(reorderableState.isAnyItemDragging) {
                viewModel.isDragging = reorderableState.isAnyItemDragging
                if (reorderableState.isAnyItemDragging) {
                    // 拖拽开始：记录起点
                    viewModel.onDragStart()
                } else {
                    // 拖拽结束：合并为一步
                    viewModel.onDragEnd()
                }
            }
        }

        // 切层后不需要再手工 scrollToItem(0)：每层的网格实例是新建的
        // （rememberLazyGridState 在 AnimatedContent 分支内），滚动位置天然从顶部开始。

        // 虚线框颜色（@Composable 属性，需在 Composable 上下文取值后供 drawBehind 捕获）
        val frameColor = MiuixTheme.colorScheme.primary

        /**
         * 单个磁贴格子的渲染（含拖拽、点击菜单）。虚线框不再画在磁贴上（会随拖拽移动），
         * 改由网格 overlay 统一绘制。
         * 使用 LazyGridItemScope receiver：ReorderableItem 是其扩展函数，只能在网格 item 作用域内调用。
         */
        @Composable
        fun LazyGridItemScope.TileGridItem(tile: String) {
            ReorderableItem(reorderableState, key = tile) { isDragging ->
                // 玻璃菜单锚点（每个磁贴一个）：上报 containerBounds 供形变起点使用，
                // 并在菜单展开期间隐藏磁贴（GlassTransformPopup 会设置 contentHidden）。
                // 经典风格的 WindowListPopup 不消费 anchor，contentHidden 永远是 false，磁贴保持可见。
                val menuAnchor = rememberGlassPopupAnchor()
                // 注册给页面级菜单层取用（见函数末尾）。map 非快照状态，写入不触发重组。
                // 镜像层**绝不能**注册：它与当前层的网格里是同一批 spec，写进去会覆盖当前层的锚点，
                // 而它 150ms 后销毁时 onDispose 又会把当前层的锚点一起删掉（菜单定位随即失效）。
                if (!isMirror) {
                    SideEffect { tileMenuAnchors[tile] = menuAnchor }
                    // 磁贴被删除（或滚出屏幕被回收）时把锚点一并撤掉：
                    // 锚点一旦失去宿主节点，containerBounds 会**冻结**在最后一帧的坐标上，
                    // 菜单退场动画就会缩回那个已经不存在的位置。清掉它，
                    // 页面级菜单层会按 `anchors[selectedTile] ?: return` 直接停止渲染。
                    //
                    // 只删「自己写进去的那一个」：切层瞬间这一份会从当前层变成退场镜像，
                    // 若直接 remove(tile)，会把刚接管同名 spec 的新层锚点一起删掉
                    // （新层不再重组就不会写回，玻璃菜单从此定位失败）。
                    DisposableEffect(tile) {
                        onDispose {
                            if (tileMenuAnchors[tile] === menuAnchor) tileMenuAnchors.remove(tile)
                        }
                    }
                }
                // 标题的淡出 / 淡入只服务于玻璃形态：
                // 形变副本里没有文字，标题留在原地会与副本重影，所以打开时先淡出、收起后后淡入。
                // 经典风格不做形变、磁贴整体保持可见，标题不能跟着消失。
                val menuOpen = isGlassStyle &&
                    viewModel.showTileMenu && viewModel.selectedTileForMenu == tile
                val titleAlpha by animateFloatAsState(
                    targetValue = if (menuOpen) 0f else 1f,
                    animationSpec = if (menuOpen) {
                        tween(durationMillis = 100)
                    } else {
                        tween(durationMillis = 160, delayMillis = 240)
                    },
                    label = "tileTitleAlpha",
                )
                // 拖起时轻微放大并抬高阴影，松手回弹
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.1f else 1f,
                    label = "tileScale"
                )
                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 12.dp else 0.dp,
                    label = "tileElevation"
                )
                // 标题来源由调用方决定：第三方磁贴用 Service 自己的 label + 应用名，
                // 系统磁贴用静态清单名 + 原始 value
                val customNames = rememberCustomTileNames(tile)
                val displayName = customNames?.first
                    ?: TileCatalog.getDisplayName(tile, viewModel.profile)
                // 删除模式的晃动：相位与幅度按 spec 派生（见 deleteWobbleSeedOf），
                // 所以每颗磁贴的节奏都不一样，不会整齐得像在排队
                val wobbleSeed = remember(tile) { deleteWobbleSeedOf(tile) }
                // 创造模式下当前变体的 exTile 不允许删除（它是唯一的切层入口），
                // 所以删除模式里它既不晃也不挂角标——免得用户点了半天没反应
                val canDeleteThisTile = viewModel.canDeleteTile(tile)
                Box {
                    TileGridCell(
                        // 注意：这里与菜单标题行的图标是**两次独立调用**，不要提取成变量共用。
                        // 第三方磁贴的图标来自 Resources 缓存，共用会让两处拿到同一份位图/纹理，
                        // 在玻璃菜单的离屏模糊层里就会出现纹理残影（磁贴位置残留一个小图标）。
                        icon = rememberTileIcon(tile, exTilePreset),
                        title = displayName,
                        subtitle = customNames?.second ?: tile,
                        onClick = {
                            // 镜像层不响应点击：它和当前层往往有同名 spec 的磁贴，
                            // 点中会写 selectedTileForMenu，让页面级菜单对着正在淡出的副本展开。
                            // 删除模式下也不响应：此时磁贴本身没有明确语义，
                            // 弹菜单还会把角标一起隐藏（玻璃菜单的 contentHidden），
                            // 用户会以为「角标怎么没了」。
                            if (!isMirror && !deleteMode) {
                                viewModel.selectedTileForMenu = tile
                                viewModel.showTileMenu = true
                            }
                        },
                        // 「移动网络」图标用绿色（关闭动态取色时才覆盖，保留品牌色）
                        iconTint = if (tile == "cell" && !isDynamicColor) Color(0xFF1FCD39)
                                   else MiuixTheme.colorScheme.primary,
                        contentDescription = displayName,
                        elevation = elevation,
                        // 标题自己走淡出/淡入（见上面 titleAlpha 的说明）
                        titleAlpha = titleAlpha,
                        // 长按拖拽把手 + 拖起缩放挂在最外层；间距与尺寸由组件统一。
                        // 镜像层不挂拖拽句柄：它是即将销毁的旧层画面，拖动毫无意义，
                        // 而且真拖起来会往那个只剩 150ms 寿命的 reorderable 状态里灌回调。
                        // 删除模式同样不挂：手指按向角标时容易长按误触、把磁贴拖走，
                        // 而拖拽本来也不是删除模式要做的事（要排序先退出）。
                        modifier = Modifier
                            .then(
                                if (isMirror || deleteMode) Modifier
                                else Modifier.longPressDraggableHandle(
                                    onDragStarted = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                            )
                            // 删除模式的微幅晃动（iOS 主屏观感）。
                            // 相位在绘制阶段读取（wobbleClock 是 State）：每帧只让这一层重绘，
                            // 不触发重组——磁贴里有位图图标，重组代价比重绘高得多。
                            .graphicsLayer {
                                rotationZ = if (deleteMode && canDeleteThisTile) {
                                    sin(wobbleClock.value + wobbleSeed.first) *
                                        DeleteWobbleMaxAngleDeg * wobbleSeed.second
                                } else {
                                    // 必须显式归零：退出删除模式时这个 lambda 会被重新执行，
                                    // 不清零的话最后一帧的旋转角会一直留在图层上。
                                    // 不可删除的磁贴（创造模式里的 exTile）也不晃：不晃 = 一眼看出「这颗动不了」
                                    0f
                                }
                            }
                            .scale(scale),
                        // 锚点只挂在**圆形底**上，而不是整格：
                        // 它会在菜单展开期间把宿主节点瞬时置为 alpha 0，挂在整格上会连标题一起
                        // 「啪」地消失（标题没有过渡，看起来就是闪现）；挂在圆底上则只隐藏圆底与图标，
                        // 同一帧里形变副本在圆底位置接管，标题走自己的 alpha。
                        // 经典风格不消费 anchor，contentHidden 恒 false，磁贴不会消失。
                        circleModifier = Modifier.glassPopupAnchor(
                            anchor = menuAnchor,
                            cornerRadius = TileMenuAnchorCornerRadius,
                        ),
                    ) {
                        // 上报圆形底的窗口边界：GlassTransformPopup 用它作为形变副本的落点。
                        // 空 Box 不画任何内容，只做坐标上报。
                        Box(modifier = Modifier.matchParentSize().glassPopupAnchorContent(menuAnchor))

                        // 删除按钮（右上角红色角标）。
                        // 挂在 circleContent（圆形底的 BoxScope）里而不是整格上：
                        // 格子宽度随屏幕变化（宽屏内容还有 840dp 限宽，格子会很宽），
                        // 只有以**圆形底**为锚点，角标才能在任何屏宽下都贴着图标右上角。
                        // 偏移量让角标中心落在圆底的 45° 边缘点上（见 [TileDeleteBadgeInset]）
                        if (deleteMode && canDeleteThisTile) {
                            TileDeleteBadge(
                                onClick = { viewModel.deleteTile(tile, context) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(
                                        x = TileDeleteBadgeSize / 2 - TileDeleteBadgeInset,
                                        y = TileDeleteBadgeInset - TileDeleteBadgeSize / 2,
                                    ),
                            )
                        }

                        // 经典风格：菜单展开时读一次系统配置，决定「切到哪个版本」与是否禁用。
                        // 玻璃形态的对应逻辑在 TileConfigTileActionMenu 里。
                        val showVariantSwitch = CustomTileUtils.isAnyExTileSpec(tile) &&
                            CustomTileUtils.isPackageInstalled(context, CustomTileUtils.oppositePackage)
                        LaunchedEffect(tile, viewModel.showTileMenu, showVariantSwitch, viewModel.selectedTileForMenu) {
                            if (!isMirror && viewModel.showTileMenu && !isGlassStyle && showVariantSwitch &&
                                viewModel.selectedTileForMenu == tile
                            ) {
                                viewModel.refreshVariantSwitch(context)
                            }
                        }
                        val switchTarget = viewModel.variantSwitchTarget ?: CustomTileUtils.oppositePackage
                        val switchLabel = stringResource(
                            if (switchTarget == CustomTileUtils.DEBUG_PACKAGE) {
                                R.string.tile_switch_to_debug
                            } else {
                                R.string.tile_switch_to_release
                            }
                        )

                        // 经典风格的操作菜单**必须**在圆形底内部渲染。
                        // miuix 的 WindowListPopup 内部用一个 Spacer 取「父布局节点」的窗口矩形当锚点
                        // （ListPopupLayout 里的 parentBounds），在圆形底里调用，锚点就是这颗磁贴；
                        // 放到页面级（TileConfigTileActionMenu）父节点是整屏，锚点变成全屏，
                        // 菜单会按整屏去算位置——表现就是贴到屏幕角上。
                        // 玻璃形态反过来，必须有页面级全屏宿主（全屏 dismiss 层 + 窗口坐标定位），
                        // 所以两者分别在这两处渲染。
                        // 镜像层不渲染菜单：它与当前层常有同名 spec 的磁贴，
                        // 条件一旦成立会同时冒出两个 WindowListPopup
                        if (!isMirror && !isGlassStyle && viewModel.selectedTileForMenu == tile) {
                            TileActionMenu(
                                show = viewModel.showTileMenu,
                                anchor = menuAnchor,
                                backdrop = null,
                                tileName = displayName,
                                // 经典分支不消费图标与 anchor，这两个只为满足签名；
                                // 组合条件已限定「当前选中的那个磁贴」，所以只会算一次
                                tileIcon = rememberTileIcon(tile, exTilePreset),
                                iconTint = MiuixTheme.colorScheme.primary,
                                isGlassStyle = false,
                                canMoveTop = gridTiles.indexOf(tile) > 0,
                                canMoveBottom = gridTiles.indexOf(tile) < gridTiles.size - 1,
                                onMoveTop = {
                                    viewModel.moveTileToTop(tile, context)
                                    viewModel.showTileMenu = false
                                },
                                onMoveBottom = {
                                    viewModel.moveTileToBottom(tile, context)
                                    viewModel.showTileMenu = false
                                },
                                // 只对 exTile 磁贴显示，且相对版本已安装；读取失败时置灰但仍显示
                                switchLabel = if (showVariantSwitch) switchLabel else null,
                                switchEnabled = viewModel.variantSwitchEnabled,
                                // 创造模式下 exTile 不允许删除（它是唯一的切层入口）
                                canDelete = viewModel.canDeleteTile(tile),
                                onSwitchVariant = {
                                    // 只替换系统配置，应用内列表不动
                                    scope.launch {
                                        val result = viewModel.switchExTileVariant(context)
                                        when {
                                            // 成功：照旧提示
                                            result == VariantSwitchResult.SUCCESS ->
                                                Toast.makeText(
                                                    context,
                                                    R.string.tile_switch_success,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            // 还有可用的特权通道：说明是别的故障（写失败 / 系统里真的没有 exTile），
                                            // 保留原来的精确提示，不要谎报成权限问题
                                            Privilege.hasAnyChannel(context) ->
                                                Toast.makeText(
                                                    context,
                                                    if (result == VariantSwitchResult.FAILED) {
                                                        R.string.tile_switch_failed
                                                    } else {
                                                        R.string.tile_switch_no_tile
                                                    },
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            // 一条通道都没有：弹「需要权限」，重试就是再切一次
                                            else -> onPermissionRequired {
                                                val retried = viewModel.switchExTileVariant(context)
                                                if (retried == VariantSwitchResult.SUCCESS) {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.tile_switch_success,
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                        }
                                        viewModel.showTileMenu = false
                                        viewModel.selectedTileForMenu = null
                                    }
                                },
                                onDelete = {
                                    // 经典风格是系统弹窗，关闭本身瞬时，直接删
                                    viewModel.deleteTile(tile, context)
                                    viewModel.showTileMenu = false
                                    viewModel.selectedTileForMenu = null
                                },
                                onDismissRequest = { viewModel.showTileMenu = false },
                            )
                        }
                    }
                }
            }
        }

        /**
         * 标题行「展开后显示的磁贴」（span 全行）。
         * 用 ReorderableItem 包裹并仅在空框时 enabled：
         * 空框时标题行作为拖拽落点（拖磁贴到这里 = 追加到框内末尾，库的落点只能是
         * ReorderableItem，见 findTargetItem 的 reorderableKeys 过滤）；
         * 非空框时不注册 reorderableKeys、不作为落点，不影响正常排序拖拽。
         * 不挂拖拽句柄，标题行自身不可拖动。框顶线由网格 overlay 绘制。
         */
        @Composable
        fun LazyGridItemScope.SectionHeaderItem() {
            ReorderableItem(
                reorderableState,
                key = headerKey,
                enabled = innerTiles.isEmpty(),
            ) {
                // 标题行：文字 + 说明图标。图标点击弹出 RichTooltip。
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 文本距离虚线框的边距
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.config_section_expanded),
                        style = MiuixTheme.textStyles.subtitle,
                        color = frameColor,
                    )
                    // Info 图标，点击显示说明
                    val infoTooltipState = rememberTooltipState(isPersistent = true)
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = TooltipAnchorPosition.Below
                        ),
                        tooltip = {
                            RichTooltip(
                                title = {
                                    Text(
                                        text = stringResource(R.string.config_tip_title),
                                        style = MiuixTheme.textStyles.subtitle
                                    )
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.config_tip_content),
                                    style = MiuixTheme.textStyles.body2,
                                )
                            }
                        },
                        state = infoTooltipState,
                        modifier = Modifier.padding(start = 6.dp)
                    ) {
                        SymbolIcon(
                            MiuixIcons.Symbol.Info,
                            contentDescription = stringResource(R.string.config_tip_desc),
                            weight = SymbolWeights.Normal,
                            tint = frameColor,
                            modifier = Modifier
                                .size(18.dp)
                                // indication = null：去掉点击压暗/涟漪特效
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch { infoTooltipState.show() }
                                }
                        )
                    }
                }
            }
        }

        // 系统 overscroll effect（与 LazyVerticalGrid 默认一致，Miuix 定制同样生效）。
        // 通过拆分「渲染/事件」让虚线框进入系统拉伸变换内部：
        // - LazyVerticalGrid 接收 withoutVisualEffect（事件照旧进系统 effect，手感不变，不渲染）
        // - modifier 最外层挂 withoutEventHandling（系统拉伸渲染节点），包住下面的 drawBehind 虚线框，
        //   回弹时框与磁贴被同一个变换拉伸，实现跟随
        val systemOverscrollEffect = rememberOverscrollEffect()

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = lazyGridState,
            overscrollEffect = systemOverscrollEffect?.withoutVisualEffect(),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                // 系统 overscroll 渲染节点（null 时不渲染），置于虚线框外层使其同被拉伸
                .overscroll(systemOverscrollEffect?.withoutEventHandling())
                // 虚线框覆盖层：画在网格内容上层，不随磁贴拖动/缩放移动（修复拖拽带线）；
                // 底线按末行实际行底绘制（修复磁贴文本行数不同导致底线不齐）。
                // 框位于 overscroll 渲染变换内部，回弹时与磁贴一起被系统拉伸跟随。
                .drawBehind {
                    // 「展开后」区域（虚线框）
                    if (hasInner) {
                        val layoutInfo = lazyGridState.layoutInfo
                        val visible = layoutInfo.visibleItemsInfo
                        val strokeWidth = 1.5.dp.toPx()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                        // 圆角半径 16dp
                        val cornerRadius = CornerRadius(16.dp.toPx())
                        // 框左右边界：撑满宽度（不随磁贴数量收窄），
                        // 距屏幕左右边缘各留 10dp 水平边距，磁贴(contentPadding 10dp)完整在框内
                        val left = 10.dp.toPx()
                        val right = size.width - 10.dp.toPx()
                        // 标题行 item（画顶线的锚点）
                        val headerItem = visible.find { it.key == headerKey }
                        // 可见的框内磁贴 item
                        val innerVisible = visible.filter { it.key in innerKeys }
                        // LazyGrid 的 item offset 不含 contentPadding（contentPadding 在
                        // place 阶段作为 visualOffset 叠加），这里补回 contentPadding.top，
                        // 否则虚线框会比磁贴/标题行整体高出顶栏高度
                        val contentTopOffset = gridContentTopPadding.toPx()
                        val top: Float
                        val bottom: Float
                        if (innerVisible.isEmpty()) {
                            // 框内无磁贴：空框只包住标题行
                            if (headerItem == null) return@drawBehind
                            top = headerItem.offset.y.toFloat() + contentTopOffset
                            bottom = (headerItem.offset.y + headerItem.size.height).toFloat() + contentTopOffset
                        } else {
                            // 有框内磁贴：框顶用标题行，框底用末行实际行底
                            val lastRowStart = ((innerTiles.size - 1) / 4) * 4
                            val lastRowKeys = innerTiles.subList(lastRowStart, innerTiles.size).toSet()
                            val lastRowVisible = innerVisible.filter { it.key in lastRowKeys }
                            val lastRowComplete = lastRowVisible.size == lastRowKeys.size
                            top = if (headerItem != null) headerItem.offset.y.toFloat() + contentTopOffset
                                  else innerVisible.minOf { it.offset.y }.toFloat() + contentTopOffset
                            bottom = if (lastRowComplete) lastRowVisible.maxOf { it.offset.y + it.size.height }.toFloat() + contentTopOffset
                                     else innerVisible.maxOf { it.offset.y + it.size.height }.toFloat() + contentTopOffset
                        }
                        // 绘制裁剪到网格视口内，滚出屏幕的部分被裁掉
                        clipRect {
                            // 圆角虚线框
                            drawRoundRect(
                                color = frameColor,
                                topLeft = Offset(left, top),
                                size = Size(right - left, (bottom - top).coerceAtLeast(0f)),
                                cornerRadius = cornerRadius,
                                style = Stroke(width = strokeWidth, pathEffect = dash),
                            )
                        }
                    }
                }
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .scrollEndHaptic(HapticFeedbackType.TextHandleMove),
            contentPadding = PaddingValues(
                // 磁贴与屏幕边缘 10dp：与虚线框的 10dp 水平边距对应，
                // 使框贴边撑满时磁贴距框线正好 10dp。
                // 加上 Scaffold 已算好的挖孔/导航条 insets：竖屏水平为 0 保持原间距，
                // 横屏/反向横屏自动避让左右摄像头挖孔；宽屏起始侧已消费，自动为 0
                top = gridContentTopPadding,
                start = contentPadding.calculateStartPadding(LocalLayoutDirection.current) + 10.dp,
                end = contentPadding.calculateEndPadding(LocalLayoutDirection.current) + 10.dp,
                bottom = contentBottomPadding() + 96.dp
            )
        ) {
            // 固定卡片（小米特化，不参与拖拽）
            if (viewModel.profile.isXiaomi && viewModel.fixedTileValues.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FixedTilesRow()
                }
            }

            // 统一渲染列表：框外磁贴 / 标题行 / 框内磁贴。所有磁贴在同一 items 块内渲染，
            // 跨框拖拽时 item 不跨组合块、key 不变，避免 ReorderableItem 拖拽句柄丢失。
            gridItems(
                renderList,
                key = { itemKeyOf(it) },
                // 磁贴占 1 格；标题行「展开后显示的磁贴」占满整行
                span = { item -> if (item is String) GridItemSpan(1) else GridItemSpan(maxLineSpan) }
            ) { item ->
                if (item is String) {
                    TileGridItem(tile = item)
                } else {
                    SectionHeaderItem()
                }
            }

            // 窄屏 + 玻璃风格时，底栏已有「添加磁贴」跟随按钮，
            // 这里就不再重复给网格末尾的按钮（避免两个入口同时出现）
            if (!addTileOnNavBar) {
                // 磁贴区域 / 按钮区域之间的间隔
                item { Spacer(modifier = Modifier.height(24.dp)) }

                // 添加按钮区域，占满整行
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TilesFooterSection()
                }
            }

            // 创造模式：每层底部的「当切换到此层时……」卡片。
            // 是普通 item（不是 ReorderableItem），不会被当成拖拽落点；
            // gridToData 里已加越界保护，拖到这里不会被误判成「追加到末尾」。
            if (viewModel.isCreativeMode) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CreativeLayerOptionsCard(
                        // 镜像层画的是旧层，开关状态也必须取旧层的快照，
                        // 否则淡出过程中会看到开关先跳到新层的状态
                        switchOnClose = viewModel.creativeConfig.closeLayer == layerNumber,
                        onSwitchOnCloseChange = { checked ->
                            if (!isMirror) viewModel.saveCreativeCloseLayer(context, checked) { previous ->
                                // 仅在另一个层的开关确实被自动关闭时提示。
                                val message = context.getString(R.string.config_creative_close_replaced, previous)
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        },
                        layer = mirror ?: viewModel.editingLayerConfig,
                        isXiaomi = viewModel.profile.isXiaomi,
                        onShowLabelsChange = {
                            if (!isMirror) viewModel.saveCreativeShowLabels(context, it)
                        },
                        onShowDeviceCenterChange = {
                            if (!isMirror) viewModel.saveCreativeShowDeviceCenter(context, it)
                        },
                    )
                }

                // 开关对两层同时生效，下面的选择器只修改当前层。
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                        Column {
                            val custom = viewModel.creativeConfig.customLayerIcons
                            SwitchPreference(
                                title = stringResource(R.string.creative_custom_layer_icons),
                                checked = custom,
                                onCheckedChange = {
                                    if (!isMirror) viewModel.saveCustomLayerIcons(context, it)
                                },
                            )
                            AnimatedVisibility(visible = custom) {
                                TileIconPreference(
                                    title = stringResource(R.string.creative_layer_icon),
                                    selectedIndex = (mirror ?: viewModel.editingLayerConfig).tileIcon,
                                    backdrop = iconBackdrop,
                                    onSelectedIndexChange = {
                                        if (!isMirror) viewModel.saveLayerIcon(context, layerNumber, it)
                                    },
                                )
                            }
                        }
                    }
                }

                // 列表最底部的一行小字：再次强调当前是「切层」而不是普通展开 / 收起。
                // 图标与设置页「创造模式」开关同款（Glass.AiWriting），两处能对上号。
                // 镜像层同样渲染（它也是创造模式），淡出时画面才不会缺一块。
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SymbolIcon(
                            symbol = MiuixIcons.Symbol.AiWriting,
                            contentDescription = null,
                            weight = SymbolWeights.Demibold,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            // 与小字同高，避免图标比文字大一圈显得突兀
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.config_creative_mode_footer),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 删除模式的「晃动时钟」：0..2π 的循环相位，整个网格共用一份。
 *
 * 为什么共用一份而不是每颗磁贴各起一条 infinite transition：
 * 30 颗磁贴各跑一条无限动画就是 30 条帧回调；共用一份后只有一条，
 * 每颗磁贴用自己的相位偏移（见 [deleteWobbleSeedOf]）错开节奏，观感完全一样。
 *
 * 未进入删除模式时返回恒为 0 的静态值，**不创建任何无限动画**：
 * 本函数在普通模式下也会被组合，若无条件创建 infinite transition，
 * 它会一直占着帧时钟（每次帧回调都白白唤醒一次，息屏前都不停）。
 *
 * 返回 `State<Float>` 而不是 `Float`：调用方在 `graphicsLayer {}` 里读它，
 * 让相位变化只触发**重绘**，不触发每帧重组。
 *
 * @param enabled 是否处于删除模式
 */
@Composable
private fun rememberDeleteWobbleClock(enabled: Boolean): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "deleteWobble")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = TwoPi,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DeleteWobbleCycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "deleteWobbleClock",
    )
}

/**
 * 由磁贴 spec 派生晃动参数：`first` = 相位偏移（0..2π），`second` = 幅度系数（0.85..1.0）。
 *
 * 用 spec 的 hash 而不是随机数：同一颗磁贴每次进删除模式的节奏都一致
 * （不会「这次往左摆、下次往右摆」地跳相），而不同 spec 的 hash 天然不同，
 * 观感上就是「各晃各的」。取低 8 位做相位、高 8 位做幅度，两段互不干扰。
 */
private fun deleteWobbleSeedOf(tile: String): Pair<Float, Float> {
    val hash = tile.hashCode()
    val phase = ((hash and 0xFF) / 256f) * TwoPi
    val amplitude = 0.85f + (((hash shr 8) and 0xFF) / 256f) * 0.15f
    return phase to amplitude
}

/**
 * 删除模式里磁贴右上角的删除按钮：error 色圆底 + 减号图标。
 *
 * 图标用 `SubtractSetCircleBottom`——它只画了一根减号（不含圆底），
 * 所以「error 色圆底」由本组件自己画，字号要比按钮大一圈（原因见 [TileDeleteBadgeIconSize]）。
 *
 * @param onClick 点击删除；点一次删一颗，**不退出**删除模式（由调用方决定）
 * @param modifier 定位修饰符（调用方负责贴到圆形底右上角）
 */
@Composable
private fun TileDeleteBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .size(TileDeleteBadgeSize)
            .background(MiuixTheme.colorScheme.error, CircleShape)
            // 不加水波纹：角标只有 22dp，涟漪会糊成一团；触觉反馈足以确认「点到了」
            .clickable(
                interactionSource = null,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        SymbolIcon(
            symbol = MiuixIcons.Symbol.SubtractSetCircleBottom,
            contentDescription = stringResource(R.string.config_delete_tile_desc),
            weight = SymbolWeights.Demibold,
            tint = MiuixTheme.colorScheme.onError,
            modifier = Modifier.size(TileDeleteBadgeIconSize),
        )
    }
}
