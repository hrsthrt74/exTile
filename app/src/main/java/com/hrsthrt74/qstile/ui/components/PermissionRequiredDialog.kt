package com.hrsthrt74.qstile.ui.components

import com.hrsthrt74.qstile.AppLog
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.root.RootHelper
import com.hrsthrt74.qstile.shizuku.Privilege
import com.hrsthrt74.qstile.ui.theme.LocalThemeSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Security1
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 日志 TAG：重试动作抛异常时留一条可排查的记录（正常失败只弹 Toast，不打断用户） */
private const val TAG = "PermissionRequired"

/**
 * 「需要权限」弹窗的显示状态 + 待重试操作。
 *
 * 设计动机：本应用里凡是**主动写系统设置**的功能（创造模式开关、从系统导入、变体切换、
 * 恢复备份……）失败时，绝大多数情况都是同一个原因——没有任何可用的特权通道
 * （`WRITE_SECURE_SETTINGS` / Shizuku / Root）。这些调用点分散在设置页、编辑页、OOBE，
 * 若每处各写一遍「弹窗 UI + 重试协程 + 成功才关闭」的逻辑，必然走岔。
 *
 * 因此把「重试要做的事」抽象成一个 `suspend () -> Boolean`：
 * - 业务方只负责在失败时调用 [show] 登记重试动作；
 * - 弹窗只负责执行它、判断结果、决定是否关闭。
 *
 * 重试语义（与普通确认弹窗最大的区别）：
 * - **成功**：返回 true → 弹窗关闭（[PermissionRequiredDialog] 内处理）；
 * - **失败**：返回 false → 弹窗**保持打开**，并弹一条 Toast 说明仍未获得权限。
 *
 * 关闭途径：点「重试」成功 / 点遮罩 / 返回键。后者会丢弃待重试动作（见 [onClosed]），
 * 避免 lambda 长时间持有页面 ViewModel。
 */
@Stable
class PermissionRequiredState {

    /**
     * 底层 [AppDialog] 的显示状态。
     * 遮罩点击、返回键都由 [AppDialog] 统一转成 `dismiss()`，这里不重复处理。
     */
    val dialog = DialogState(onDismiss = ::onClosed)
    private var retryJob: Job? = null

    /** 是否正在执行重试（期间两个按钮都禁用，避免重复触发同一次系统写入） */
    var isRetrying by mutableStateOf(false)
        private set

    /** 重试时要执行的业务操作；返回 true 表示这次操作真正成功了 */
    private var retryAction: (suspend () -> Boolean)? = null

    /**
     * 弹出弹窗，并登记「重试」要执行的操作。
     *
     * @param retry 重试动作：内部应重新执行一次原本失败的业务（含成功后的提示、状态更新），
     *   并返回是否成功。**必须**真实返回结果，弹窗据此决定关不关。
     */
    fun show(retry: suspend () -> Boolean) {
        // 替换请求时先使旧任务失效，即使两次登记的是同一个回调。
        onClosed()
        retryAction = retry
        dialog.show()
    }

    /** 立即关闭弹窗并丢弃待重试动作 */
    fun dismiss() {
        dialog.dismiss()
    }

    /**
     * 执行一次重试。
     *
     * @return true 表示业务成功（调用方应关闭弹窗）；false 表示仍失败（弹窗保持打开）
     */
    suspend fun retry(): Boolean = coroutineScope {
        val action = retryAction ?: return@coroutineScope false
        if (isRetrying) return@coroutineScope false
        val job = coroutineContext.job
        retryJob = job
        isRetrying = true
        try {
            // 不提前执行 su，Shizuku 已授权但命令失败时也能重新探测 Root。
            RootHelper.invalidateDenial()
            ensureActive()
            val success = action()
            ensureActive()
            if (success) retryAction = null
            success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 业务内部异常同样按失败处理：弹窗保持打开，用户还能再试
            AppLog.e(TAG, "retry action threw", e)
            false
        } finally {
            // 旧请求可能在新弹窗打开之后才结束，不能清除新请求的状态。
            if (retryJob === job) {
                retryJob = null
                isRetrying = false
            }
        }
    }

    /** 遮罩、返回键和主动替换均立即取消本次重试。 */
    private fun onClosed() {
        retryJob?.cancel()
        retryJob = null
        retryAction = null
        isRetrying = false
    }
}

/** 创建并记住一个 [PermissionRequiredState]（与 [rememberDialogState] 同款用法） */
@Composable
fun rememberPermissionRequiredState(): PermissionRequiredState =
    remember { PermissionRequiredState() }

/**
 * 统一的「需要权限」弹窗。
 *
 * 布局：图标 → 标题 → 说明 → 按钮。图标在文字上方，miuix 原生 Dialog 不支持这种顺序，
 * 由 [AppDialog] 的 `icon` 槽自行渲染（详见 AppDialog 的注释）。
 *
 * 行为要点：
 * - **固定居中**：`largeScreen = true`，即使手机竖屏也以居中缩放形态出现（不用底部抽屉式）；
 * - **不提供「安装 Shizuku」**：市面上已有多个 Shizuku 实现（分叉），官方包不再是唯一选择，
 *   未安装官方包时干脆不显示「打开 Shizuku」，只留下重试 + 现有的权限引导（主页权限卡 / adb）；
 * - **重试失败不关闭**：失败只弹 Toast，弹窗留着让用户去授权后再点一次。
 *
 * @param state 弹窗状态（由 [rememberPermissionRequiredState] 创建）
 */
@Composable
fun PermissionRequiredDialog(state: PermissionRequiredState) {
    val context = LocalContext.current
    val scope: CoroutineScope = rememberCoroutineScope()
    // 应用风格开关：与 AppDialog 内部同一判断，保证自定义按钮与弹窗材质一致
    val glassStyle = LocalThemeSettings.current.progressiveBlur

    // 每次「弹出」都重新判定是否安装了官方 Shizuku：
    // 用户可能在弹窗期间装好并返回，这里跟着弹窗显示状态重算
    val shizukuInstalled = remember(state.dialog.show) {
        Privilege.isShizukuInstalled(context)
    }

    // 文案在 Composable 上下文预解析，避免在 onClick 协程里读资源（lint: 非配置感知）
    val openShizukuText = stringResource(R.string.perm_required_open_shizuku)
    val retryText = stringResource(R.string.perm_required_retry)
    val retryingText = stringResource(R.string.perm_required_retrying)
    val retryFailedToast = stringResource(R.string.perm_required_retry_failed_toast)
    val noShizukuToast = stringResource(R.string.home_no_shizuku_toast)

    /** 重试入口：成功才关闭，失败只提示（弹窗保持打开） */
    fun runRetry() {
        if (state.isRetrying) return
        scope.launch {
            if (state.retry()) {
                state.dismiss()
            } else {
                Toast.makeText(context, retryFailedToast, Toast.LENGTH_SHORT).show()
            }
        }
    }

    AppDialog(
        state = state.dialog,
        // 强制居中：这类「阻断操作」的提示在手机上也不该从底部滑出
        largeScreen = true,
        icon = {
            // 跟随主题主色（不传 containerColor：ContainedIcon 会用 primary / onPrimary，
            // Monet 动态取色下也自动跟随壁纸配色）；符号 40dp、底块 48dp —— 底块只做
            // 轻量衬底，视觉主体是符号本身，底块再大就会显得「一片色块」压过文字
            ContainedIcon(
                symbol = MiuixIcons.Symbol.Security1,
                weight = SymbolWeights.Demibold,
                containerSize = 48.dp,
                iconSize = 40.dp,
                cornerRadius = 12.dp,
            )
        },
        title = stringResource(R.string.perm_required_title),
        summary = stringResource(R.string.perm_required_summary),
        // 按钮完全自定义：默认「取消 + 确认」会自动关闭，满足不了「重试成功才关闭」。
        // 竖排而不是并排：两个按钮都是「要用户去做一件事」，横向并排时中文长度接近、
        // 主次不分明，竖排能让「打开 Shizuku → 重试」的先后关系一眼可见
        actions = {
            Column(
                // AppDialog 在按钮区上方已留 8dp，这里再加 8dp（共 16dp）：
                // 说明文字占两行、又有图标压在上方，8dp 会让按钮贴得太紧
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 「打开 Shizuku」：未安装官方包时整颗按钮不显示（见上方注释）
                if (shizukuInstalled) {
                    val openShizuku: () -> Unit = {
                        // 失败（极少数：有包名但取不到启动入口）时提示，弹窗保持打开
                        if (!Privilege.openShizuku(context)) {
                            Toast.makeText(context, noShizukuToast, Toast.LENGTH_SHORT).show()
                        }
                    }
                    if (glassStyle) {
                        GlassDialogButton(
                            onClick = openShizuku,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isRetrying,
                            role = GlassDialogButtonRole.Primary,
                        ) {
                            Text(openShizukuText, style = MiuixTheme.textStyles.button)
                        }
                    } else {
                        // 经典态与 AppDialog 的默认确认按钮保持同一套配色：
                        // miuix 的 Button 默认是 secondaryVariant（灰底），
                        // 主操作必须显式用 textButtonColorsPrimary()，否则主次会反过来
                        TextButton(
                            text = openShizukuText,
                            onClick = openShizuku,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isRetrying,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }

                // 「重试」：只有它一颗时升级为主按钮（强调色），否则作为次要按钮
                val retryAsPrimary = !shizukuInstalled
                val label = if (state.isRetrying) retryingText else retryText
                if (glassStyle) {
                    GlassDialogButton(
                        onClick = { runRetry() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isRetrying,
                        role = if (retryAsPrimary) {
                            GlassDialogButtonRole.Primary
                        } else {
                            GlassDialogButtonRole.Normal
                        },
                    ) {
                        Text(label, style = MiuixTheme.textStyles.button)
                    }
                } else {
                    // 主操作（只有重试一颗时）用主色；否则重试是次要操作，保持默认灰色
                    TextButton(
                        text = label,
                        onClick = { runRetry() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isRetrying,
                        colors = if (retryAsPrimary) {
                            ButtonDefaults.textButtonColorsPrimary()
                        } else {
                            ButtonDefaults.textButtonColors()
                        },
                    )
                }
            }
        },
    )
}
