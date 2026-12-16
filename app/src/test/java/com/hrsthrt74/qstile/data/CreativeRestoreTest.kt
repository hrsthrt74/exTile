package com.hrsthrt74.qstile.data

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Test

class CreativeRestoreTest {
    // 直接检查写入的键值，避免读取时的默认值掩盖漏写或写错字段。
    private val active = intPreferencesKey("creative_mode_active_layer")
    private val close = intPreferencesKey("creative_close_layer")

    @Test
    fun defaultTargetClearsPreviousSelection() {
        // 模拟旧备份没有目标，而本机原先已开启收起切层。
        val prefs = mutablePreferencesOf(close to 2)
        ConfigRepository.writeCreativeLayerSelection(prefs, CreativeConfig(activeLayer = 2))
        assertEquals(2, prefs[active])
        assertEquals(0, prefs[close])
    }

    @Test
    fun validTargetsAreIndependentOfActiveLayer() {
        // 覆盖两种切层方向、保持当前层以及目标与生效层相同的情况。
        val prefs = mutablePreferencesOf()
        for (current in 1..2) for (target in 0..2) {
            val config = CreativeConfig(activeLayer = current, closeLayer = target)
            ConfigRepository.writeCreativeLayerSelection(prefs, config)
            assertEquals(current, prefs[active])
            assertEquals(target, prefs[close])
        }
    }

    @Test
    fun invalidTargetsDisableSwitching() {
        // 生效层越界时取最近的合法层，非法收起目标不能开启自动切层。
        val prefs = mutablePreferencesOf()
        for ((input, expected) in listOf(-1 to 1, 3 to 2)) {
            val config = CreativeConfig(activeLayer = input, closeLayer = input)
            ConfigRepository.writeCreativeLayerSelection(prefs, config)
            assertEquals(expected, prefs[active])
            assertEquals(0, prefs[close])
        }
    }
}
