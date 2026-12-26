package com.hrsthrt74.qstile.data

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.hrsthrt74.qstile.data.ConfigRepository.TileIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CreativeIconTest {
    // 用两个相反的箭头区分层，另选一个全局图标验证回退。
    private val config = CreativeConfig(
        enabled = true,
        customLayerIcons = true,
        layers = listOf(
            CreativeLayer(tileIcon = TileIcon.COLLAPSE_UP),
            CreativeLayer(tileIcon = TileIcon.COLLAPSE_DOWN),
        ),
    )

    @Test
    fun previewAndActiveLayerAreIndependent() {
        assertEquals(TileIcon.COLLAPSE_UP, config.resolveTileIcon(TileIcon.ADD))
        assertEquals(TileIcon.COLLAPSE_DOWN, config.resolveTileIcon(TileIcon.ADD, 2))
        assertEquals(TileIcon.COLLAPSE_DOWN, config.copy(activeLayer = 2).resolveTileIcon(TileIcon.ADD))
        assertNotEquals(TileIcon.iconRes(TileIcon.COLLAPSE_UP), TileIcon.iconRes(TileIcon.COLLAPSE_DOWN))
    }

    @Test
    fun disablingEitherSwitchRestoresGlobalIcon() {
        val off = config.copy(customLayerIcons = false)
        assertEquals(TileIcon.ADD, off.resolveTileIcon(TileIcon.ADD))
        assertEquals(TileIcon.ADD, config.copy(enabled = false).resolveTileIcon(TileIcon.ADD))
        assertEquals(TileIcon.COLLAPSE_UP, off.copy(customLayerIcons = true).resolveTileIcon(TileIcon.ADD))
    }

    @Test
    fun linkedArrowsFollowNormalStateAndFixedIconsStayPut() {
        val normal = CreativeConfig()
        // 展开后提示收起，自动收起后重新提示展开。
        for ((linked, up, down) in listOf(
            Triple(TileIcon.LINKED_EXPAND, TileIcon.EXPAND_LESS, TileIcon.EXPAND_MORE),
            Triple(TileIcon.LINKED_COLLAPSE, TileIcon.COLLAPSE_UP, TileIcon.COLLAPSE_DOWN),
            Triple(TileIcon.LINKED_JUMP, TileIcon.JUMP_UP, TileIcon.JUMP_DOWN),
        )) {
            assertEquals(down, normal.resolveTileIcon(linked, isExpanded = false))
            assertEquals(up, normal.resolveTileIcon(linked, isExpanded = true))
            assertNotEquals(TileIcon.iconRes(up), TileIcon.iconRes(down))
            assertEquals(TileIcon.DEFAULT, TileIcon.validatedLayer(linked))
        }
        for (preset in 0..TileIcon.GRID_VIEW) {
            assertEquals(preset, normal.resolveTileIcon(preset, isExpanded = true))
            assertEquals(preset, normal.resolveTileIcon(preset, isExpanded = false))
        }
    }

    @Test
    fun normalOptionsShowOnlyLinkedPairs() {
        // 旧方向编号只在普通模式映射，切回创造模式仍能选固定方向。
        assertEquals((0..4).toList() + listOf(13, 10, 11), TileIcon.normalOptions)
        for (fixed in TileIcon.COLLAPSE_UP..TileIcon.JUMP_DOWN) {
            val linked = TileIcon.normalPreset(fixed)
            assertEquals(if (fixed <= TileIcon.COLLAPSE_DOWN) 10 else 11, linked)
            assertEquals(fixed, TileIcon.validatedLayer(fixed))
            assertEquals(fixed, TileIcon.creativePreset(fixed))
            for (expanded in listOf(false, true)) {
                val normal = CreativeConfig()
                assertEquals(normal.resolveTileIcon(linked, isExpanded = expanded),
                    normal.resolveTileIcon(fixed, isExpanded = expanded))
            }
        }
    }

    @Test
    fun legacyExpandMoreKeepsItsIdAndUpgradesOnlyInNormalMode() {
        // 直接模拟数据库和旧备份里的数字，防止日后改编号导致升级错位。
        val legacy = TileIcon.validated(5)
        assertEquals(TileIcon.EXPAND_MORE, legacy)
        assertEquals(TileIcon.LINKED_EXPAND, TileIcon.normalPreset(legacy))
        assertEquals(TileIcon.LINKED_EXPAND, TileIcon.normalOptions[5])
        val normal = CreativeConfig()
        assertEquals(5, normal.resolveTileIcon(legacy, isExpanded = false))
        assertEquals(TileIcon.EXPAND_LESS, normal.resolveTileIcon(legacy, isExpanded = true))
        assertEquals(5, TileIcon.validatedLayer(legacy))
        assertEquals(5, config.copy(customLayerIcons = false).resolveTileIcon(legacy, 2))
        assertEquals(TileIcon.EXPAND_LESS, TileIcon.validatedLayer(TileIcon.EXPAND_LESS))
    }

    @Test
    fun creativeSharedIconNeverFollowsLayerOrExpansion() {
        // 旧联动编号和固定编号都必须落在列表中，切层或普通模式展开状态不能影响结果。
        val shared = config.copy(customLayerIcons = false)
        assertEquals(false, TileIcon.layerOptions.any(TileIcon::isLinked))
        for (preset in 0..TileIcon.MAX) {
            val expected = when (preset) {
                TileIcon.LINKED_JUMP -> TileIcon.JUMP_DOWN
                TileIcon.LINKED_COLLAPSE -> TileIcon.COLLAPSE_DOWN
                TileIcon.LINKED_EXPAND -> TileIcon.EXPAND_MORE
                else -> preset
            }
            assertEquals(true, expected in TileIcon.layerOptions)
            assertEquals(expected, TileIcon.creativePreset(preset))
            for (layer in 1..2) for (expanded in listOf(false, true)) {
                assertEquals(expected, shared.resolveTileIcon(preset, layer, expanded))
            }
        }
        assertEquals(TileIcon.COLLAPSE_UP, config.resolveTileIcon(TileIcon.LINKED_JUMP, 1))
        assertEquals(TileIcon.COLLAPSE_DOWN, config.resolveTileIcon(TileIcon.LINKED_JUMP, 2))
    }

    @Test
    fun firstSaveNeverChangesOtherModesLegacySelection() {
        // 覆盖先改任一模式、重新读取、再改另一模式的升级路径。
        val legacy = intPreferencesKey("tile_icon")
        for (creativeFirst in listOf(false, true)) {
            val prefs = mutablePreferencesOf(legacy to 5)
            val original = ConfigRepository.readTileIcons(prefs)
            assertEquals(TileIcon.LINKED_EXPAND, original.normal)
            assertEquals(TileIcon.EXPAND_MORE, original.creative)
            ConfigRepository.writeTileIcon(prefs, creativeFirst, TileIcon.ADD)
            val first = ConfigRepository.readTileIcons(prefs)
            assertEquals(TileIcon.ADD, first.forMode(creativeFirst))
            assertEquals(original.forMode(!creativeFirst), first.forMode(!creativeFirst))
            ConfigRepository.writeTileIcon(prefs, !creativeFirst, TileIcon.GRID_VIEW)
            val second = ConfigRepository.readTileIcons(prefs)
            assertEquals(TileIcon.ADD, second.forMode(creativeFirst))
            assertEquals(TileIcon.GRID_VIEW, second.forMode(!creativeFirst))
            assertEquals(5, prefs[legacy])
        }
    }

    @Test
    fun linkedAndFixedSelectionsAreIndependent() {
        // 新用户只改普通模式时，创造模式仍为默认；反向修改后联动仍保留。
        val prefs = mutablePreferencesOf()
        ConfigRepository.writeTileIcon(prefs, false, TileIcon.LINKED_JUMP)
        assertEquals(TileIcon.DEFAULT, ConfigRepository.readTileIcons(prefs).creative)
        ConfigRepository.writeTileIcon(prefs, true, TileIcon.COLLAPSE_UP)
        val icons = ConfigRepository.readTileIcons(prefs)
        assertEquals(TileIcon.LINKED_JUMP, icons.normal)
        assertEquals(TileIcon.COLLAPSE_UP, icons.creative)
        assertEquals(TileIcon.JUMP_UP, CreativeConfig().resolveTileIcon(icons.normal, isExpanded = true))
        assertEquals(TileIcon.COLLAPSE_UP, config.copy(customLayerIcons = false).resolveTileIcon(icons.creative, 2))
    }

    @Test
    fun invalidPresetsFallBackToDefault() {
        assertEquals(TileIcon.DEFAULT, TileIcon.validated(-1))
        assertEquals(TileIcon.DEFAULT, TileIcon.validated(TileIcon.MAX + 1))
        assertEquals(TileIcon.MAX + 1, TileIcon.labels.size)
        for (index in TileIcon.labels.indices) assertEquals(index, TileIcon.validated(index))
    }
}
