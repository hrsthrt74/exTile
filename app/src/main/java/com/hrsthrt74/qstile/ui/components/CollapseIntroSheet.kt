package com.hrsthrt74.qstile.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.data.DeviceProfile
import com.hrsthrt74.qstile.ui.hapticClick
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.TimeLapse
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.Unpin

// 分开说明滚动导致的提前收起和后台冻结导致的延迟。
private val collapseIntroItems = listOf(
    IntroItem(MiuixIcons.Symbol.Hide, R.string.collapse_intro_trigger, R.string.collapse_intro_trigger_summary),
    IntroItem(MiuixIcons.Symbol.Timer, R.string.collapse_intro_delay, R.string.collapse_intro_delay_summary),
    IntroItem(MiuixIcons.Symbol.TimeLapse, R.string.collapse_intro_power, R.string.collapse_intro_power_summary),
)

@Composable
fun CollapseIntroSheet(state: SheetState, onDismissed: () -> Unit) {
    val context = LocalContext.current
    val xiaomi = remember(context) { DeviceProfile.from(context).isXiaomi }
    var unrestricted by remember(context) { mutableStateOf(false) }
    // 仅显示时查询。首次打开和从设置页返回时都检查当前安装包。
    if (state.show) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            unrestricted = context.getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        }
    }

    FeatureIntroSheet(
        state = state,
        icon = MiuixIcons.Symbol.Unpin,
        title = stringResource(R.string.settings_auto_collapse_title),
        items = collapseIntroItems,
        hint = stringResource(
            when {
                unrestricted -> R.string.collapse_intro_unrestricted
                xiaomi -> R.string.collapse_intro_xiaomi_hint
                else -> R.string.collapse_intro_power_hint
            }
        ),
        dismissLabel = stringResource(R.string.common_done),
        secondaryAction = {
            // 已关闭电池优化时，无需再跳转系统设置。
            if (!unrestricted) {
                Button(
                    onClick = hapticClick { openPowerSettings(context, xiaomi) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.collapse_intro_settings))
                }
            }
        },
        onDismissed = onDismissed,
    )
}

// 小米从应用详情进入省电策略，其它设备优先使用系统电池优化列表。不直接申请豁免。
private fun openPowerSettings(context: Context, xiaomi: Boolean) {
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    val battery = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    val intents = if (xiaomi) listOf(details, battery) else listOf(battery, details)
    for (intent in intents) {
        try {
            context.startActivity(intent)
            return
        } catch (_: android.content.ActivityNotFoundException) {
            // 部分系统未提供这个入口，尝试另一个。
        } catch (_: SecurityException) {
            // 厂商设置页可能不允许第三方应用直接打开。
        }
    }
    Toast.makeText(context, R.string.collapse_intro_settings_failed, Toast.LENGTH_SHORT).show()
}
