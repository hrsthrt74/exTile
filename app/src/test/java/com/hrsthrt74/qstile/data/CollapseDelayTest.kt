package com.hrsthrt74.qstile.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CollapseDelayTest {
    // 直接构造历史版本和新版本的偏好，验证服务实际选择的毫秒数。
    private val general = intPreferencesKey("auto_collapse_delay_ms")
    private val enabled = booleanPreferencesKey("auto_collapse_landscape_enabled")
    private val landscape = intPreferencesKey("auto_collapse_landscape_delay_ms")
    private val creative = booleanPreferencesKey("creative_mode_enabled")

    @Test
    fun existingDelayAppliesToBothOrientationsByDefault() {
        val prefs = mutablePreferencesOf()
        assertFalse(ConfigRepository.readCollapseDelays(prefs).landscapeEnabled)
        assertEquals(600, ConfigRepository.resolveCollapseDelay(prefs, landscape = true))
        prefs[general] = 837
        for (wide in listOf(false, true)) {
            assertEquals(837, ConfigRepository.resolveCollapseDelay(prefs, landscape = wide))
        }
    }

    @Test
    fun disablingLandscapeOverrideKeepsBothValues() {
        val prefs = mutablePreferencesOf(general to 731, enabled to true)
        assertEquals(3000, ConfigRepository.resolveCollapseDelay(prefs, landscape = true))
        prefs[landscape] = 2864
        assertEquals(731, ConfigRepository.resolveCollapseDelay(prefs, landscape = false))
        assertEquals(2864, ConfigRepository.resolveCollapseDelay(prefs, landscape = true))
        prefs[enabled] = false
        assertEquals(731, ConfigRepository.resolveCollapseDelay(prefs, landscape = true))
        assertEquals(2864, ConfigRepository.readCollapseDelays(prefs).landscapeMs)
    }

    @Test
    fun creativeModeIgnoresBothDelays() {
        val prefs = mutablePreferencesOf(general to 900, enabled to true, landscape to 4500, creative to true)
        for (wide in listOf(false, true)) {
            assertEquals(600, ConfigRepository.resolveCollapseDelay(prefs, landscape = wide))
        }
    }

    @Test
    fun invalidValuesAreClampedIndependently() {
        val prefs = mutablePreferencesOf(general to 1, enabled to true, landscape to 6000)
        assertEquals(100, ConfigRepository.resolveCollapseDelay(prefs, landscape = false))
        assertEquals(5000, ConfigRepository.resolveCollapseDelay(prefs, landscape = true))
    }
}
