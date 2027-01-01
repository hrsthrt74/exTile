package com.hrsthrt74.qstile.viewmodel

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hrsthrt74.qstile.data.BackupInfo
import com.hrsthrt74.qstile.data.BackupRepository
import com.hrsthrt74.qstile.data.BackupSnapshot
import com.hrsthrt74.qstile.data.ConfigRepository
import com.hrsthrt74.qstile.data.CreativeConfig
import com.hrsthrt74.qstile.data.ThemeRepository
import com.hrsthrt74.qstile.data.TileConfig
import com.hrsthrt74.qstile.root.RootHelper
import com.hrsthrt74.qstile.shizuku.SecureSettingsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * SettingsScreen 的 ViewModel，负责管理设置页面的状态和业务逻辑。
 *
 * 主要职责：
 * - 管理所有设置项的状态
 * - 处理备份/恢复/导入操作
 * - 加载应用列表等耗时数据
 * - 提供工具函数（JSON解析等）
 */
class SettingsViewModel : ViewModel() {

    // ==================== 核心配置状态 ====================

    /** 当前磁贴配置 */
    var config by mutableStateOf(TileConfig())
        private set

    /** 系统磁贴配置（sysui_qs_tiles） */
    var currentSysuiTiles by mutableStateOf("")
        private set

    /** 备份 JSON 文本 */
    var backupText by mutableStateOf("")

    /** 设置是否已加载完成 */
    var settingsLoaded by mutableStateOf(false)
        private set

    // ==================== 通用设置状态 ====================

    /** 长按 exTile 磁贴行为 */
    var longPressBehavior by mutableIntStateOf(ConfigRepository.LongPressBehavior.OPEN_EXTILE)

    /** 自定义应用包名 */
    var customAppPackage by mutableStateOf("")

    /** 磁贴名预设选项 */
    var tileLabelPreset by mutableIntStateOf(ConfigRepository.TileLabelPreset.MORE_TILES)

    /** 自定义磁贴名 */
    var tileLabelCustom by mutableStateOf("")

    // 根据当前模式直接切换选择器的值，保留另一模式的选择。
    private var tileIcons by mutableStateOf(ConfigRepository.GlobalTileIcons())
    val tileIcon: Int get() = tileIcons.forMode(creativeModeEnabled)

    /** 自定义磁贴名输入（临时） */
    var customTileLabelInput by mutableStateOf("")

    /** 无字模式同步 */
    var wordlessModeSync by mutableStateOf(false)

    /** 融合设备中心同步 */
    var smartDeviceControlSync by mutableStateOf(false)

    /** 自动收起 */
    var autoCollapseOnClose by mutableStateOf(false)

    // 拖动时只更新预览，松手后再保存。
    var collapseDelays by mutableStateOf(ConfigRepository.CollapseDelays())
        private set

    fun setLandscapeDelayEnabled(context: Context, enabled: Boolean) {
        collapseDelays = collapseDelays.copy(landscapeEnabled = enabled)
        viewModelScope.launch { ConfigRepository.saveLandscapeDelayEnabled(context, enabled) }
    }

    fun previewCollapseDelay(ms: Int, landscape: Boolean) {
        collapseDelays = if (landscape) {
            collapseDelays.copy(landscapeMs = ms)
        } else {
            collapseDelays.copy(generalMs = ms)
        }
    }

    fun saveCollapseDelay(context: Context, landscape: Boolean) {
        val ms = if (landscape) collapseDelays.landscapeMs else collapseDelays.generalMs
        viewModelScope.launch { ConfigRepository.saveCollapseDelay(context, ms, landscape) }
    }

    /**
     * 平板固定磁贴预设（仅小米平板有意义，见 [ConfigRepository.TabletFixedTiles]）。
     * 变更时会顺带迁移已保存的磁贴列表，因此不直接用 `saveXxx` 那种一行写入的写法。
     */
    var tabletFixedTiles by mutableIntStateOf(ConfigRepository.TabletFixedTiles.WIFI_BT)
        private set

    // ==================== 创造模式状态 ====================

    /** 创造模式开关（开启后会写系统布局，因此状态由写入结果驱动，不做乐观翻转） */
    var creativeModeEnabled by mutableStateOf(false)
        private set

    /** 是否正在开启 / 关闭创造模式（期间禁用开关，避免连续点击产生并发写入） */
    var creativeModeBusy by mutableStateOf(false)
        private set

    /**
     * 创造模式配置（两层布局 + 每层开关 + 生效层）。
     *
     * 设置页自己只用得着 [CreativeConfig.enabled]，但**备份必须带上完整的两层数据**，
     * 否则用户备份再恢复后精心调好的两层就没了。因此这里保存整份配置，
     * 打开备份 Sheet 前会再刷新一次（编辑页可能刚改过）。
     */
    var creativeConfig by mutableStateOf(CreativeConfig())
        private set

    // ==================== 应用选择器状态 ====================

    /** 可启动应用列表（null 表示未加载） */
    var launchableApps by mutableStateOf<List<LaunchableApp>?>(null)
        private set

    /** 应用搜索关键字 */
    var appSearchQuery by mutableStateOf("")

    // ==================== 备份相关状态 ====================

    /** 导入备份 JSON */
    var importBackupJson by mutableStateOf("")

    /** 本地备份列表 */
    var backupList by mutableStateOf<List<BackupInfo>>(emptyList())
        private set

    /** 待删除的备份 */
    var deleteTargetBackup by mutableStateOf<BackupInfo?>(null)

    /**
     * 待恢复的备份（点本地备份条目时先写它，再弹「会覆盖当前配置、无法撤销」的确认框）。
     *
     * 与 [deleteTargetBackup] 同一套用法：确认框的标题/正文要用它的日期，
     * 而确认动作在另一个组件里执行，所以目标必须放在共享的 ViewModel 上。
     */
    var restoreTargetBackup by mutableStateOf<BackupInfo?>(null)

    /**
     * 「备份与恢复」Sheet 当前选中的页签：0 = 备份，1 = 恢复。
     *
     * 设置页的「备份与恢复」只有一个入口（同一个 Sheet + 页签切换），所以这里不需要在
     * 打开前被卡片改写——它记录的是用户**上次停留**的页签，下次打开就停在原处；
     * 首次打开是 0（备份），这也是最常用的起点。放在 ViewModel（而非 Sheet 内部）
     * 是为了让它活过 Sheet 的关闭：Sheet 内容关闭后会离开组合，`remember` 会丢。
     */
    var backupRestoreTab by mutableIntStateOf(0)

    /**
     * 恢复备份失败时留下的「待应用布局」（见 [retryRestoreLayout]）。
     *
     * 不用 Compose 状态：它只服务于「需要权限」弹窗的一次重试，界面不需要跟着重组。
     * 为 null 表示当前没有可重试的恢复操作。
     */
    private var pendingRestoreLayout: PendingRestoreLayout? = null

    // ==================== UI 状态 ====================

    /** 当前展开的设置分类 */
    var expandedCategory by mutableStateOf<SettingsCategory?>(null)

    // ==================== 数据模型 ====================

    /** 应用选择器数据模型 */
    data class LaunchableApp(
        val packageName: String,
        val label: String,
        val icon: Drawable
    )

    /** 设置页可展开分类的标识 */
    enum class SettingsCategory {
        GENERAL,    // 通用
        APPEARANCE, // 外观
        DATA,       // 数据
        ABOUT,      // 关于
        ADVANCED    // 高级（创造模式 / 从系统导入 / 隐私统计 / 重跑引导）
    }

    // ==================== 初始化方法 ====================

    /**
     * 加载所有设置项（首次进入页面时调用）
     */
    suspend fun loadSettings(context: Context) {
        config = ConfigRepository.getConfig(context)
        longPressBehavior = ConfigRepository.getLongPressBehavior(context)
        customAppPackage = ConfigRepository.getLongPressCustomApp(context)
        tileLabelPreset = ConfigRepository.getTileLabelPreset(context)
        tileLabelCustom = ConfigRepository.getTileLabelCustom(context)
        tileIcons = ConfigRepository.getTileIcons(context)
        wordlessModeSync = ConfigRepository.getWordlessModeSync(context)
        smartDeviceControlSync = ConfigRepository.getSmartDeviceControlSync(context)
        autoCollapseOnClose = ConfigRepository.getAutoCollapseOnClose(context)
        collapseDelays = ConfigRepository.getCollapseDelays(context)
        // 平板固定磁贴预设（仅小米平板会在设置页显示该选项，其余设备读取到的只是无害的默认值）
        tabletFixedTiles = ConfigRepository.getTabletFixedTiles(context)
        // 创造模式：开关与两层数据一起读，供设置页开关与「备份」两处使用
        creativeConfig = ConfigRepository.getCreativeConfig(context)
        creativeModeEnabled = creativeConfig.enabled
        settingsLoaded = true
    }

    /**
     * 开启 / 关闭创造模式。
     *
     * 开关**不做乐观翻转**：状态只在系统写入成功后才变，因为这两个动作都有系统副作用
     * （开启 = 把层 1 写进 sysui_qs_tiles；关闭 = 把普通布局写回去）。写入失败时开关保持原位，
     * 由调用方弹提示说明原因，避免出现「界面说开了、系统没变」的错位。
     *
     * 真正的实现在 [applyCreativeMode]（挂起版本）：失败后「需要权限」弹窗的重试要
     * 直接拿到结果才知道能不能关闭弹窗，回调式 API 做不到这一点。
     *
     * @param enabled 目标状态
     * @param onResult 结果回调（调用方据此弹对应文案的提示）；忙碌中会被跳过
     */
    fun setCreativeMode(
        context: Context,
        enabled: Boolean,
        onResult: (ConfigRepository.CreativeModeResult) -> Unit,
    ) {
        viewModelScope.launch {
            applyCreativeMode(context, enabled)?.let(onResult)
        }
    }

    /**
     * 开启 / 关闭创造模式的挂起版本（供普通开关与「需要权限」弹窗的重试共用）。
     *
     * 与 [setCreativeMode] 的区别只有「怎么把结果交出去」：这里直接 return，
     * 调用方（重试协程）能同步判断成功与否，从而决定是否关闭弹窗。
     *
     * @param enabled 目标状态
     * @return 操作结果；**null 表示上一次操作还没结束**（[creativeModeBusy] 为 true），
     *   此时不做任何事，调用方按失败处理即可（实际几乎不可能触发：
     *   弹窗只在开关操作结束后才会出现）
     */
    suspend fun applyCreativeMode(
        context: Context,
        enabled: Boolean,
    ): ConfigRepository.CreativeModeResult? {
        // 并发保护：连续点击开关 / 重试连点时只放行第一个，避免并发写 sysui_qs_tiles
        if (creativeModeBusy) return null
        creativeModeBusy = true
        val result = try {
            if (enabled) {
                ConfigRepository.enterCreativeMode(context).also { r ->
                    if (r == ConfigRepository.CreativeModeResult.Success) {
                        creativeModeEnabled = true
                        // 备份读的是 creativeConfig，开关变化后同步一次
                        creativeConfig = ConfigRepository.getCreativeConfig(context)
                    }
                }
            } else {
                if (ConfigRepository.exitCreativeMode(context)) {
                    creativeModeEnabled = false
                    creativeConfig = creativeConfig.copy(enabled = false)
                    ConfigRepository.CreativeModeResult.Success
                } else {
                    ConfigRepository.CreativeModeResult.WriteFailed
                }
            }
        } finally {
            creativeModeBusy = false
        }
        return result
    }

    /** 跟随查看面板的生命周期，手动刷新时允许重新检测此前被拒绝的授权。 */
    suspend fun loadSystemTiles(context: Context, retry: Boolean) {
        if (retry) RootHelper.invalidateDenial()
        currentSysuiTiles = SecureSettingsHelper.getSysuiQsTiles(context, allowRootProbe = true) ?: ""
    }

    /**
     * 加载可启动应用列表
     */
    fun loadLaunchableApps(context: Context) {
        if (launchableApps != null) return // 已加载

        viewModelScope.launch {
            launchableApps = withContext(Dispatchers.IO) {
                getLaunchableApps(context)
            }
        }
    }

    /**
     * 加载本地备份列表
     */
    fun loadBackupList(context: Context) {
        viewModelScope.launch {
            backupList = BackupRepository.getBackupList(context)
        }
    }

    // ==================== 业务逻辑方法 ====================

    /**
     * 打开备份 Sheet 前刷新一次配置快照。
     *
     * 设置页的 `loadSettings` 只在页面首次组合时执行，而 Pager 会保留页面：
     * 用户去编辑页改完磁贴再切回来，内存里的 config / creativeConfig 仍是旧值。
     * 备份必须是「此刻的配置」，所以生成 JSON 前重新读一遍 DataStore。
     */
    suspend fun refreshBackupSource(context: Context) {
        config = ConfigRepository.getConfig(context)
        creativeConfig = ConfigRepository.getCreativeConfig(context)
        currentSysuiTiles = SecureSettingsHelper.getSysuiQsTiles(context) ?: ""
    }

    /**
     * 生成备份 JSON（供「复制到剪贴板」「另存为文件」使用）。
     *
     * 格式与本地备份文件完全一致：普通配置 + 创造模式（有数据时才带 `creative` 字段）。
     */
    fun generateBackupJson(): String {
        return BackupRepository.buildBackupJson(
            expandedTiles = config.expandedTiles,
            collapsedTiles = config.collapsedTiles,
            // 空配置（从没用过创造模式）不写 creative 字段：
            // 否则恢复这份备份会把用户后来调好的两层清空
            creative = creativeConfig.takeIf { it.hasData },
            // 当前系统列表只作排查参考；解析时忽略
            currentSysuiTiles = currentSysuiTiles
        )
    }

    /**
     * 保存备份到本地（含创造模式的两层数据）
     * @return 文件名，失败返回 null
     */
    suspend fun saveBackup(context: Context): String? {
        return BackupRepository.saveBackup(
            context = context,
            expandedTiles = config.expandedTiles,
            collapsedTiles = config.collapsedTiles,
            creative = creativeConfig.takeIf { it.hasData }
        )
    }

    /**
     * 恢复结果。
     *
     * 之所以不沿用 Boolean：创造模式的恢复比「写得进去 / 写不进去」多一种**部分成功**——
     * 配置数据（含两层布局）已经落库，只是当前系统布局没能切换过去（缺 WRITE_SECURE_SETTINGS）。
     * 这时 UI 必须给出与「格式错误」不同的提示，否则用户会以为整个恢复失败了。
     */
    sealed class RestoreResult {
        /** 全部恢复成功 */
        data object Success : RestoreResult()

        /** JSON 内容非法（不是 JSON / 缺 expandedTiles 或 collapsedTiles） */
        data object InvalidFormat : RestoreResult()

        /** 备份文件读不出来（不存在 / IO 失败），仅本地备份列表会出现 */
        data object LoadFailed : RestoreResult()

        /**
         * 普通配置已恢复，但当前正开着创造模式，普通布局要退出创造模式后才生效。
         *
         * 典型场景：升级到带创造模式的版本后导入旧版本备份。此时界面（磁贴面板）不会有
         * 任何变化，必须明确告诉用户「已经恢复成功了」，否则会以为导入失败反复重试。
         */
        data object RestoredCreativeActive : RestoreResult()

        /** 配置已恢复，但创造模式布局未能写入系统（层数据已在，检查权限后开关一次创造模式即可） */
        data object CreativeApplyFailed : RestoreResult()
    }

    /**
     * 从 JSON 文本恢复（粘贴 JSON / 从文件导入共用）。
     *
     * 兼容旧备份：没有 `creative` 字段时只恢复普通配置，创造模式配置原样保留。
     */
    suspend fun restoreFromJson(context: Context, json: String): RestoreResult {
        val snapshot = BackupRepository.parseBackupJson(json)
            ?: return RestoreResult.InvalidFormat
        return applyBackup(context, snapshot)
    }

    /**
     * 从本地备份列表恢复
     */
    suspend fun restoreFromBackup(context: Context, backup: BackupInfo): RestoreResult {
        val snapshot = BackupRepository.loadBackup(context, backup.fileName)
            ?: return RestoreResult.LoadFailed
        return applyBackup(context, snapshot)
    }

    /**
     * 把一份备份快照写入 DataStore，并处理创造模式的系统副作用。
     *
     * 普通配置与旧版一致：**只写 DataStore，不动系统布局**（下次点磁贴才应用）。
     * 创造模式必须额外考虑系统，因为它有一个「当前生效层」：
     * - 备份里 enabled=true：把备份的生效层写进系统（否则开关说开着、面板还是普通布局）；
     * - 备份里 enabled=false 但当前开着：把普通布局写回系统（相当于恢复时退出创造模式）；
     * - 两边都是关闭：没有任何系统副作用，纯配置恢复。
     *
     * enabled 采用「系统写成功才翻转」的写法，与 [setCreativeMode] 保持一致，
     * 避免出现「界面说开了、系统没变」的错位。
     */
    private suspend fun applyBackup(context: Context, snapshot: BackupSnapshot): RestoreResult {
        // 每次恢复都先清掉上一次残留的「待应用布局」：只有这一次失败才会重新登记
        pendingRestoreLayout = null
        // 1. 普通配置先落库
        ConfigRepository.saveExpandedTiles(context, snapshot.config.expandedTiles)
        ConfigRepository.saveCollapsedTiles(context, snapshot.config.collapsedTiles)
        config = snapshot.config

        // 当前设备是否开着创造模式（后面判断系统副作用时还要用，只读一次）
        val wasEnabled = ConfigRepository.getCreativeConfig(context).enabled

        // 2. 没有创造模式数据（旧版本备份，或「从未用过创造模式」的空配置）：
        //    到此为止，不要碰当前的创造模式配置——当成「清空两层」是最坏的结果。
        val creative = snapshot.creative?.takeIf { it.hasData } ?: run {
            refreshSystemTiles(context)
            // 当前开着创造模式时，刚写入的普通配置在面板上还看不到（系统显示的是某一层）。
            // 这不是失败，但必须单独提示，否则用户会以为导入没生效。
            return if (wasEnabled) {
                RestoreResult.RestoredCreativeActive
            } else {
                RestoreResult.Success
            }
        }

        // 3. 两层数据先落库；enabled 暂存当前值，等系统写入成功后再翻
        val staged = creative.copy(enabled = wasEnabled)
        ConfigRepository.saveCreativeConfig(context, staged)
        creativeConfig = staged

        // 4. 没有系统副作用的情形：备份关闭、当前也关闭
        if (!creative.enabled && !wasEnabled) {
            refreshSystemTiles(context)
            return RestoreResult.Success
        }

        // 5. 系统布局同步
        val applied = if (creative.enabled) {
            ConfigRepository.applyCreativeLayer(context, creative.layer(creative.activeLayer), allowRootProbe = true)
        } else {
            ConfigRepository.applyNormalLayout(context)
        }
        if (!applied) {
            // 层数据已在 DataStore 里，只是没能切系统；enabled 保持原值不翻转。
            // 记下「本来要应用的配置 + 恢复前的开关值」，供「需要权限」弹窗的重试使用：
            // 此时 creativeConfig 里存的还是「落库用的 staged（enabled=wasEnabled）」，
            // 拿它重试会把开关算错，必须用备份里那份完整配置。
            pendingRestoreLayout = PendingRestoreLayout(target = creative, wasEnabled = wasEnabled)
            return RestoreResult.CreativeApplyFailed
        }

        if (creative.enabled != wasEnabled) {
            ConfigRepository.saveCreativeEnabled(context, creative.enabled)
        }
        creativeConfig = creative
        refreshSystemTiles(context)
        return RestoreResult.Success
    }

    /**
     * 恢复备份时「配置已落库、但系统布局没写进去」留下的待应用布局。
     *
     * @property target 备份里那份完整的创造模式配置（含目标 enabled）
     * @property wasEnabled 恢复前系统里创造模式的开关值，用于判断成功后是否需要翻转开关
     */
    private data class PendingRestoreLayout(
        val target: CreativeConfig,
        val wasEnabled: Boolean,
    )

    /**
     * 重试「恢复备份」的系统布局写入（供「需要权限」弹窗调用）。
     *
     * 为什么不重新走一遍恢复：备份 JSON 可能来自文件、本地备份或剪贴板，重试时不一定还拿着原文；
     * 而层数据在失败时**已经**写进 DataStore 了，缺的只是把布局应用到系统这一步。
     * 所以这里只补做「应用 + 收尾」，数据不会再被写第二遍。
     *
     * @return 是否写入成功；true 时开关状态、内存配置与系统快照都已同步完毕
     */
    suspend fun retryRestoreLayout(context: Context): Boolean {
        val pending = pendingRestoreLayout ?: return false
        val target = pending.target
        val applied = if (target.enabled) {
            ConfigRepository.applyCreativeLayer(context, target.layer(target.activeLayer), allowRootProbe = true)
        } else {
            ConfigRepository.applyNormalLayout(context)
        }
        if (!applied) return false

        // 与 [applyBackup] 成功分支完全一致：写成功后才翻转开关，再同步内存与系统快照
        if (target.enabled != pending.wasEnabled) {
            ConfigRepository.saveCreativeEnabled(context, target.enabled)
        }
        creativeConfig = target
        refreshSystemTiles(context)
        pendingRestoreLayout = null
        return true
    }

    /** 刷新系统磁贴列表快照（恢复 / 切层后系统内容已变） */
    private suspend fun refreshSystemTiles(context: Context) {
        currentSysuiTiles = SecureSettingsHelper.getSysuiQsTiles(context) ?: ""
    }

    /**
     * 删除备份
     */
    suspend fun deleteBackup(context: Context, backup: BackupInfo): Boolean {
        val success = BackupRepository.deleteBackup(context, backup.fileName)
        if (success) {
            backupList = BackupRepository.getBackupList(context)
        }
        return success
    }

    /**
     * 从系统导入磁贴
     */
    suspend fun importFromSystem(context: Context): Boolean {
        val tiles = SecureSettingsHelper.getCurrentTiles(context, allowRootProbe = true)
        if (tiles.isNotEmpty()) {
            ConfigRepository.saveExpandedTiles(context, tiles)
            config = config.copy(expandedTiles = tiles)
            return true
        }
        return false
    }

    // ==================== 设置保存方法 ====================

    fun saveLongPressBehavior(context: Context, index: Int) {
        longPressBehavior = index
        viewModelScope.launch {
            ConfigRepository.saveLongPressBehavior(context, index)
        }
    }

    fun saveCustomAppPackage(context: Context, packageName: String) {
        customAppPackage = packageName
        viewModelScope.launch {
            ConfigRepository.saveLongPressCustomApp(context, packageName)
        }
    }

    fun saveTileLabelPreset(context: Context, index: Int) {
        tileLabelPreset = index
        viewModelScope.launch {
            ConfigRepository.saveTileLabelPreset(context, index)
        }
    }

    fun saveTileLabelCustom(context: Context, name: String) {
        tileLabelCustom = name
        viewModelScope.launch {
            ConfigRepository.saveTileLabelCustom(context, name)
        }
    }

    // 设置页会被 Pager 保留，同步编辑页的修改，避免返回后开关仍显示旧值。
    suspend fun observeCreativeConfig(context: Context) {
        ConfigRepository.getCreativeConfigFlow(context).collect { creativeConfig = it }
    }

    fun saveCustomLayerIcons(context: Context, enabled: Boolean) {
        creativeConfig = creativeConfig.copy(customLayerIcons = enabled)
        viewModelScope.launch { ConfigRepository.saveCustomLayerIcons(context, enabled) }
    }

    fun saveTileIcon(context: Context, index: Int) {
        // 写入前固定点击时的模式，避免快速切换后写错目标。
        val creative = creativeModeEnabled
        tileIcons = tileIcons.withPreset(creative, index)
        viewModelScope.launch {
            ConfigRepository.saveTileIcon(context, creative, index)
        }
    }

    fun saveWordlessModeSync(context: Context, enabled: Boolean) {
        wordlessModeSync = enabled
        viewModelScope.launch {
            ConfigRepository.saveWordlessModeSync(context, enabled)
        }
    }

    fun saveSmartDeviceControlSync(context: Context, enabled: Boolean) {
        smartDeviceControlSync = enabled
        viewModelScope.launch {
            ConfigRepository.saveSmartDeviceControlSync(context, enabled)
        }
    }

    fun saveAutoCollapseOnClose(context: Context, enabled: Boolean) {
        autoCollapseOnClose = enabled
        viewModelScope.launch {
            ConfigRepository.saveAutoCollapseOnClose(context, enabled)
        }
    }

    /**
     * 保存「调试日志」开关（设置 → 数据 里的那一个）。
     *
     * 刻意**不**在本 VM 里缓存状态字段：同一个开关在「数据」分类卡与日志页各有一个入口，
     * 用 DataStore 的 Flow 读取（见 `DataCategoryCard`）才能两处即时同步——
     * 若像其它设置那样「首次组合读一次、切换时写 VM 字段」，从日志页切回来就会看到旧值。
     * 写入仍统一走 VM，与项目里其它设置的调用方式保持一致。
     */
    fun saveDebugLogging(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            ConfigRepository.saveDebugLogging(context, enabled)
        }
    }

    /**
     * 切换平板固定磁贴预设。
     *
     * 与普通开关不同，这个动作会顺带迁移「已保存的磁贴列表」（把旧固定磁贴换成新的），
     * 因此**不做乐观翻转**：等 DataStore 写入成功后再更新内存状态，失败时保持原位并由
     * 调用方弹 Toast，避免出现「界面说切了、列表还是旧的」的错位。
     *
     * @param preset 目标预设，见 [ConfigRepository.TabletFixedTiles]
     * @param onResult 写入结果回调（true=成功）
     */
    fun saveTabletFixedTiles(context: Context, preset: Int, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val success = ConfigRepository.setTabletFixedTiles(context, preset)
            if (success) {
                tabletFixedTiles = preset
            }
            onResult(success)
        }
    }

    // ==================== 分类展开逻辑 ====================

    /**
     * 切换分类展开状态（手风琴模式）
     */
    fun toggleCategory(category: SettingsCategory) {
        expandedCategory = if (expandedCategory == category) null else category
    }

    // ==================== 清理方法 ====================

    fun clearAppSearchQuery() {
        appSearchQuery = ""
    }

    fun clearImportBackupJson() {
        importBackupJson = ""
    }

    fun clearCustomTileLabelInput() {
        customTileLabelInput = ""
    }

    fun clearDeleteTargetBackup() {
        deleteTargetBackup = null
    }

    fun clearRestoreTargetBackup() {
        restoreTargetBackup = null
    }

    // ==================== 私有工具方法 ====================

    /**
     * 获取所有可启动的应用
     */
    private fun getLaunchableApps(context: Context): List<LaunchableApp> {
        val pm = context.packageManager
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).mapNotNull { resolveInfo ->
            val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
            val packageName = activityInfo.packageName
            val label = try {
                activityInfo.loadLabel(pm).toString()
            } catch (e: Exception) {
                packageName
            }
            val icon = try {
                activityInfo.loadIcon(pm)
            } catch (e: Exception) {
                null
            }
            if (icon != null) LaunchableApp(packageName, label, icon) else null
        }.distinctBy { it.packageName }.sortedBy { it.label }
    }
}
