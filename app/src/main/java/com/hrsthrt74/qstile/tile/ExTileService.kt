package com.hrsthrt74.qstile.tile

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.hrsthrt74.qstile.AppLog
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.data.StatsRepository
import com.hrsthrt74.qstile.shizuku.SecureSettingsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

class ExTileService : TileService() {
    companion object {
        private const val TAG = "ExTileService"

        /**
         * 首次确认延迟（毫秒）。
         *
         * 背景：`onStopListening()` **并不等于「面板已收起」**。
         * HyperOS 的磁贴列表是 RecyclerView（日志里表现为 MainPanelAdapter / QSItemViewHolder），
         * 磁贴一旦被滚出可视区域就会停止监听；此外「上滑准备关闭面板但松手回弹」
         * 这类被打断的手势也会先停监听、再重新监听。用户实际反馈的现象就是：
         * 在控制中心里滑动一下、面板还没收起，磁贴就被自动折叠了。
         *
         * 因此这里不能收到回调就立刻写 `sysui_qs_tiles`，必须先等一段时间，
         * 看这期间面板是否又恢复监听（说明面板一直开着），再决定要不要折叠。
         *
         * 缩短等待，降低面板关闭后进程在写入布局前被系统回收的风险。
         */
        private const val AUTO_COLLAPSE_CONFIRM_DELAY_MS = 400L

        /**
         * 二次确认最多等待 200 毫秒，短延时按总时长的三分之一分配。
         * 期间只要出现「重新监听 / 用户点击磁贴」就放弃本次自动收起。
         */
        private const val AUTO_COLLAPSE_SETTLE_DELAY_MS = 200L

        /**
         * 点击冷却（毫秒）：点击磁贴会写 `sysui_qs_tiles`，SystemUI 随即重建整个磁贴列表，
         * 重建过程本身也可能对我们的磁贴触发一次 `onStopListening`。
         * 这段时间内不执行自动收起，避免「刚点开就被自己写回的收起布局覆盖」这种自触发。
         */
        // 首次确认就会检查冷却时间，保持两者相等，避免点击后立即关闭面板时任务提前退出。
        private const val AUTO_COLLAPSE_CLICK_COOLDOWN_MS = AUTO_COLLAPSE_CONFIRM_DELAY_MS

        /**
         * 监听代次。`onStartListening` / `onStopListening` / `onClick` 都会让它自增，
         * 延时任务在真正执行前比对自己拿到的那一代，代次变了就说明期间有新的监听事件，
         * 本次判定已经过期，直接作废（等价于「取消」）。
         *
         * 放在伴生对象而不是实例字段：面板关闭后本服务可能被系统解绑销毁，
         * 下次打开面板会创建新实例，代次必须跨实例连续才有意义。
         */
        private val listeningEpoch = AtomicInteger(0)

        /** 最近一次点击磁贴的时刻（`SystemClock.elapsedRealtime()`），用于点击冷却判断 */
        @Volatile
        private var lastClickAt = 0L

        /** 待执行的自动收起任务；收到新监听事件时取消，避免重复写 `sysui_qs_tiles` */
        @Volatile
        private var pendingCollapseJob: Job? = null

        /**
         * 进程级协程作用域，专门跑「延时确认 + 自动收起」。
         *
         * 不能挂在服务实例的 scope 上：面板关闭后 SystemUI 会解绑本服务，
         * 实例随之销毁，绑在实例上的延时任务会在写入前被一起取消，
         * 导致「自动收起」时灵时不灵。
         */
        private val pendingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** 取消尚未执行的自动收起（有新监听事件 / 新点击时调用） */
        private fun cancelPendingCollapse() {
            pendingCollapseJob?.cancel()
            pendingCollapseJob = null
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onStartListening() {
        super.onStartListening()
        // 面板开始监听 = 面板打开了（或磁贴重新滚回可视区域）：
        // 这是新一代监听，任何还在排队的自动收起都必须作废，
        // 否则会把刚打开的（或用户正在看的）面板又收掉。
        listeningEpoch.incrementAndGet()
        cancelPendingCollapse()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()

        // 记录点击时刻并推进代次：点击说明用户此刻正在面板里操作，
        // 取消排队中的自动收起，并从本次点击开始计算冷却时间。
        lastClickAt = SystemClock.elapsedRealtime()
        listeningEpoch.incrementAndGet()
        cancelPendingCollapse()

        scope.launch {
            try {
                // OOBE 未完成时不执行任何操作：
                // 首次使用引导期间用户可能已把磁贴添加到面板但尚未完成配置导入，
                // 此时点击磁贴会以默认配置写 sysui_qs_tiles，覆盖用户当前的系统布局。
                // 「重新运行引导」期间（标志被重置为 false）同样拦截，保持行为一致。
                val oobeCompleted = ConfigRepository.getOobeCompletedFlow(this@ExTileService).first()
                if (!oobeCompleted) {
                    AppLog.d(TAG, "OOBE not completed, ignore tile click")
                    return@launch
                }

                // 创造模式：点击 = 在层 1 / 层 2 之间切换（不再有展开/收起的概念）。
                // 先读创造模式配置，未开启时才去读普通配置——磁贴点击路径上少一次 DataStore 读取。
                val creative = ConfigRepository.getCreativeConfig(this@ExTileService)
                if (creative.enabled) {
                    val target = if (creative.activeLayer == 1) 2 else 1
                    // 写层 + 同步该层的两个联动开关（与「恢复备份」共用同一实现）
                    if (ConfigRepository.applyCreativeLayer(this@ExTileService, creative.layer(target), allowRootProbe = true)) {
                        ConfigRepository.saveCreativeActiveLayer(this@ExTileService, target)
                        // 统计：切层同样是一次「使用磁贴」，写入成功后才计数（失败不算）
                        StatsRepository.recordUsage(this@ExTileService)
                    }
                } else {
                    // 普通模式：当前展开则收起，当前收起则展开
                    val config = ConfigRepository.getConfig(this@ExTileService)
                    val newIsExpanded = !config.isExpanded
                    // 用户主动点击 -> 计入使用次数
                    applyLayout(this@ExTileService, newIsExpanded, config, userInitiated = true)
                }
                updateTileState()
            } catch (e: Exception) {
                AppLog.e(TAG, "onClick failed", e)
            }
        }
    }

    /**
     * 面板停止监听本磁贴时回调。
     *
     * 注意：**这个回调不等于「面板已收起」**。HyperOS 上以下情况都会触发它：
     * 1. 面板真的关闭（本意要处理的情况）；
     * 2. 磁贴在控制中心里被滚出可视区域（用户滑动列表）；
     * 3. 上滑关闭面板的手势被松手回弹（面板仍然开着）；
     * 4. 面板内磁贴列表重建（例如其他应用改动了磁贴、列表刷新）。
     *
     * 所以这里只登记一次「疑似关闭」，交给延时任务去确认；确认条件是
     * 「这一代监听是否还是最新的」+「用户最近有没有点过磁贴」，
     * 两者都通过后才真正写入收起布局。整个确认过程只有计时和一次 DataStore 读取，
     * 不执行任何 shell / dumpsys 之类的耗时操作，不会拖慢磁贴交互。
     */
    override fun onStopListening() {
        super.onStopListening()

        // 取得本次停止监听对应的代次，并让上一轮待执行的收起作废
        val epoch = listeningEpoch.incrementAndGet()
        cancelPendingCollapse()

        // 按停止监听时的屏幕方向选择延时，等待中旋转不改变本轮计时。
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        pendingCollapseJob = pendingScope.launch {
            try {
                // 第一步：等一段时间。若期间面板重新监听（onStartListening）或用户点了磁贴，
                // 代次会变，说明面板一直开着，直接放弃。
                val total = ConfigRepository.getServiceCollapseDelay(applicationContext, landscape).toLong()
                val settle = minOf(total / 3, AUTO_COLLAPSE_SETTLE_DELAY_MS)
                // 短延时同步缩短点击冷却，避免快速关闭面板时提前退出。
                val cooldown = minOf(total - settle, AUTO_COLLAPSE_CLICK_COOLDOWN_MS)
                delay(total - settle)
                if (!isEpochStillValid(epoch, cooldown)) {
                    AppLog.d(TAG, "Auto-collapse canceled after confirm delay (panel still active)")
                    return@launch
                }

                // 第二步：再静默观察一小段时间，仍无任何监听活动才认为面板已收起，
                // 避免「滚动刚停下来」这种边界情况被误判。
                delay(settle)
                if (!isEpochStillValid(epoch, cooldown)) {
                    AppLog.d(TAG, "Auto-collapse canceled after settle delay (panel still active)")
                    return@launch
                }

                // 使用应用上下文：本服务实例可能已被销毁，
                // 而 ContentResolver / DataStore 都是应用级对象，拿 applicationContext 最稳。
                val context = applicationContext

                // 确认面板关闭后再读取目标层，创造模式与普通模式的自动收起设置互相独立。
                val creative = ConfigRepository.getCreativeConfig(context)
                if (creative.enabled) {
                    val target = creative.closeLayer
                    // 未选目标或已在目标层时跳过，避免 SystemUI 无谓重建磁贴列表。
                    if (target == 0 || creative.activeLayer == target) return@launch
                    // 后台自动切层不能发起首次 Root 授权。
                    if (ConfigRepository.applyCreativeLayer(context, creative.layer(target), allowRootProbe = false)) {
                        ConfigRepository.saveCreativeActiveLayer(context, target)
                    }
                    // 面板已关闭，不调 updateTileState()（理由同下面的普通分支）
                    return@launch
                }

                if (!ConfigRepository.getAutoCollapseOnClose(context)) return@launch
                val config = ConfigRepository.getConfig(context)
                // 仅在展开状态下触发收起；已是收起状态则跳过（幂等，避免重复写 sysui_qs_tiles）
                if (!config.isExpanded) return@launch

                AppLog.d(TAG, "Auto-collapsing after confirmed QS panel close")
                // 自动收起是系统行为、不是用户操作，不计入「使用次数」
                applyLayout(context, newIsExpanded = false, config = config, userInitiated = false)
                // 这里不再调用 updateTileState()：面板已经关闭，qsTile 通常也已失效，
                // 再刷一次只会让 SystemUI 多重绘一遍；磁贴文案会在下次 onStartListening 时刷新。
            } catch (e: Exception) {
                AppLog.e(TAG, "onStopListening auto-collapse failed", e)
            }
        }
    }

    /**
     * 判断延时任务拿到的代次是否仍然有效。
     *
     * 两个条件必须同时满足：
     * 1. 代次没变 —— 期间没有新的 `onStartListening` / `onStopListening` / `onClick`；
     * 2. 距离上次点击磁贴已超过冷却时间 —— 用户不是正在面板里点磁贴。
     *
     * @param epoch 任务启动时取得的监听代次
     * @return true 表示可以继续执行自动收起
     */
    private fun isEpochStillValid(epoch: Int, cooldown: Long): Boolean {
        if (listeningEpoch.get() != epoch) return false
        val sinceClick = SystemClock.elapsedRealtime() - lastClickAt
        return sinceClick >= cooldown
    }

    /**
     * 将磁贴布局切换到指定状态并同步所有关联设置。
     * onClick（手动切换）和 onStopListening（自动收起）共用此函数，
     * 避免重复代码。执行顺序：
     * 1. 写 sysui_qs_tiles（目标布局）
     * 2. 保存 isExpanded 标志
     * 3. 记录统计（仅用户点击，见 [userInitiated]）
     * 4. 按开关同步无字模式 / 融合设备中心
     *
     * @param context Context（自动收起路径传 applicationContext：服务实例可能已销毁）
     * @param newIsExpanded 目标展开状态：true = 展开，false = 收起
     * @param config 当前配置（用于获取展开/收起磁贴列表，避免重复读取）
     * @param userInitiated 主动点击允许探测 Root 并计入「使用次数」。
     *   统计口径已合并为「用户点了磁贴几次」，自动收起是系统行为而非用户操作，
     *   若也计数则「点一次 = 展开 + 自动收起两次」，数字会翻倍、趋势图也失真，故自动收起传 false。
     */
    private suspend fun applyLayout(
        context: Context,
        newIsExpanded: Boolean,
        config: com.hrsthrt74.qstile.data.TileConfig,
        userInitiated: Boolean
    ) {
        val tilesToSet = if (newIsExpanded) {
            config.expandedTiles
        } else {
            config.collapsedTiles
        }

        // 只有主动点击才允许发起首次探测，面板自动收起时只复用已验证的授权。
        val success = SecureSettingsHelper.setCurrentTiles(context, tilesToSet, allowRootProbe = userInitiated)

        if (success) {
            ConfigRepository.saveIsExpanded(context, newIsExpanded)
            AppLog.d(TAG, "Layout applied: ${if (newIsExpanded) "expanded" else "collapsed"}")

            // 记录统计：仅统计布局切换成功的情况（失败不算）
            if (userInitiated) {
                StatsRepository.recordUsage(context)
            }

            // 「展开收起同时控制无字模式」：开启后，磁贴切换布局时同步 wordless_mode
            // 展开 → wordless_mode=0（显示文字），收起 → wordless_mode=1（无字模式）
            if (ConfigRepository.getWordlessModeSync(context)) {
                SecureSettingsHelper.putSecureSetting(
                    context,
                    "wordless_mode",
                    if (newIsExpanded) "0" else "1",
                    allowRootProbe = userInitiated,
                )
            }

            // 「展开收起同时控制融合设备中心」：开启后，磁贴切换布局时同步 smart_device_control
            // 展开 → smart_device_control=1，收起 → smart_device_control=0（与无字模式相反）
            if (ConfigRepository.getSmartDeviceControlSync(context)) {
                SecureSettingsHelper.putSecureSetting(
                    context,
                    "smart_device_control",
                    if (newIsExpanded) "1" else "0",
                    allowRootProbe = userInitiated,
                )
            }
        } else {
            AppLog.e(TAG, "Failed to set sysui_qs_tiles")
        }
    }

    private fun updateTileState() {
        scope.launch {
            try {
                val config = ConfigRepository.getConfig(this@ExTileService)
                val creative = ConfigRepository.getCreativeConfig(this@ExTileService)
                val tile = qsTile ?: return@launch

                // 创造模式：层 2 视为「激活」（给用户一个「现在不在默认层」的视觉锚点）；
                // 普通模式保持原来的展开/收起语义
                tile.state = when {
                    creative.enabled -> if (creative.activeLayer == 2) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    config.isExpanded -> Tile.STATE_ACTIVE
                    else -> Tile.STATE_INACTIVE
                }
                // 磁贴名字：读取预设选项与自定义名字，结合当前状态计算显示文案
                val labelPreset = ConfigRepository.getTileLabelPreset(this@ExTileService)
                val customLabel = ConfigRepository.getTileLabelCustom(this@ExTileService)
                tile.label = if (creative.enabled) {
                    // 创造模式下「展开 / 收起」预设失效（点击不再展开），改为显示当前层号
                    ConfigRepository.TileLabelPreset.resolveCreativeLabel(
                        preset = labelPreset,
                        layer = creative.activeLayer,
                        customName = customLabel,
                        layerText = getString(R.string.tile_creative_layer_label, creative.activeLayer)
                    )
                } else {
                    ConfigRepository.TileLabelPreset.resolveLabel(
                        preset = labelPreset,
                        isExpanded = config.isExpanded,
                        customName = customLabel
                    )
                }

                // 磁贴图标：读取预设选项，映射为对应 drawable 资源；默认时用 ic_tile 显式设置。
                // TileService 在整个生命周期内复用同一个 Tile 对象：若默认分支不设置 icon，
                // 会残留上一次的非默认图标，导致切回默认后不刷新；而显式 setIcon(null) 在
                // 部分系统上 SystemUI 不回落默认图标，反而渲染灰色占位。故统一显式设置。
                val tileIconRes = ConfigRepository.TileIcon.iconRes(
                    creative.resolveTileIcon(
                        ConfigRepository.getTileIcons(this@ExTileService).forMode(creative.enabled),
                        isExpanded = config.isExpanded,
                    )
                ) ?: R.drawable.ic_tile
                tile.icon = Icon.createWithResource(this@ExTileService, tileIconRes)

                tile.updateTile()
            } catch (e: Exception) {
                AppLog.e(TAG, "updateTileState failed", e)
            }
        }
    }
}
