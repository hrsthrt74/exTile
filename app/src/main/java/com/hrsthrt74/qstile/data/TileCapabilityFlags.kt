package com.hrsthrt74.qstile.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap

/**
 * 设备能力 flag 调试开关。
 *
 * 用于「调试工具」页手动模拟设备能力，测试依赖该能力的磁贴的可见性。
 * 仅本次运行生效（内存态），重启应用恢复默认。
 *
 * 语义：null = 不覆盖（跟随设备真实能力 / 占位默认），true / false = 强制模拟开启 / 关闭。
 * 求值发生在 [DeviceProfile.satisfies]，调试覆盖优先于设备检测的真实能力；
 * 使用 Compose State，使依赖方（如磁贴配置页）能感知切换并刷新可用磁贴列表。
 */
object TileCapabilityFlags {

    /** 卫星通讯能力覆盖开关（null = 不覆盖，跟随 [DeviceProfile.hasSatellite]） */
    var satelliteOverride by mutableStateOf<Boolean?>(null)

    /** 散热风扇能力覆盖开关（null = 不覆盖，跟随 [DeviceProfile.hasCoolingFan]） */
    var coolingFanOverride by mutableStateOf<Boolean?>(null)

    /**
     * 「小米系统是否中国大陆版」覆盖开关（null = 不覆盖，跟随 [DeviceProfile.isXiaomiChina]）。
     *
     * 调试工具页的「模拟外版小米」开关把它置为 **false**：大陆版机器上可借此验证
     * 外版专属磁贴（vowifi1 / vowifi2）的可见性与添加流程，不必真备一台海外版设备。
     * 值为 true 时表示强制按大陆版处理（会走屏蔽逻辑），一般用不到，保留语义完整性。
     */
    var xiaomiChinaOverride by mutableStateOf<Boolean?>(null)

    /**
     * prop 门控能力覆盖表：key 为系统属性名（见 [TileRequirement.PROP_*]），value 为强制模拟值。
     * 仅存「已覆盖」的 key；未覆盖时回退到设备真实 prop 读取值（[DeviceProfile.gatedProps]）。
     * 使用 SnapshotStateMap，遍历/读取时会被 Compose 订阅，改动触发依赖方重组。
     */
    val propOverrides: SnapshotStateMap<String, Boolean> = mutableStateMapOf()

    /**
     * 硬件特性门控覆盖表：key 为系统特性字符串（见 [TileRequirement.FEATURE_*]），value 为强制模拟值。
     * 仅存「已覆盖」的 key；未覆盖时回退到设备真实 `hasSystemFeature` 检测值（[DeviceProfile.features]）。
     * 使用 SnapshotStateMap，遍历/读取时会被 Compose 订阅，改动触发依赖方重组。
     */
    val featureOverrides: SnapshotStateMap<String, Boolean> = mutableStateMapOf()

    /**
     * 「显示预设内但不可用的磁贴」调试开关（默认关闭）。
     *
     * 开启后磁贴编辑页「添加磁贴」Sheet 会显示静态清单内因设备能力不满足而不可见的磁贴
     * （图标与文字降透明度区分，仍可点击添加），便于调试验证能力门控。
     * 仅本次运行生效（内存态），重启应用恢复默认。
     */
    var showUnavailableTiles by mutableStateOf(false)

    /**
     * 「显示无图标磁贴」调试开关（默认关闭）。
     *
     * 开启后磁贴编辑页「添加磁贴」Sheet 会显示因拿不到图标而被隐藏的磁贴
     * （无图标通常意味着系统不支持该磁贴或对应应用已卸载；降透明度展示，仍可点击添加）。
     * 仅本次运行生效（内存态），重启应用恢复默认。
     */
    var showNoIconTiles by mutableStateOf(false)

    /**
     * 「强制显示平板固定磁贴选项」调试开关（默认关闭）。
     *
     * 「设置 → 高级 → 固定磁贴」正常情况下只在小米平板上出现（手机会固定 WLAN+移动数据，
     * 非小米设备没有固定位）。开启后该选项在**任何设备**上都显示，用于在没有平板的机器上
     * 检查这一项的排版与下拉交互。
     *
     * 注意：这里只改变「是否显示」，不改变切换后的迁移逻辑——真在手机上切换仍会按平板规则
     * 迁移列表，调试完请务必切回「WLAN + 蓝牙」对应项或重置配置。
     * 仅本次运行生效（内存态），重启应用恢复默认。
     */
    var forceShowTabletFixedTiles by mutableStateOf(false)
}
