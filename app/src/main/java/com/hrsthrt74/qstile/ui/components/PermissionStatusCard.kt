package com.hrsthrt74.qstile.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hrsthrt74.qstile.R
import com.hrsthrt74.qstile.shizuku.ShizukuHelper
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 权限状态卡片组件（主页与 OOBE 共用）。
 *
 * 结构：状态区（图标 + 标题 + 一句引导文案）+ 动作区（未授权时展开的若干 [ArrowPreference] 动作行）。
 * 设计原则：Shizuku 是可选权限，仅用于首次/失效时自动授权；不用 Shizuku 时可走 Root 或 adb 手动授权。
 *
 * 动作区固定三行，按「Shizuku → Root → adb」排列：
 * - **Shizuku 授权**（主色文字）：一行自适应——未运行就拉起 Shizuku、未授权就请求授权、
 *   已授权就执行 `pm grant`。未安装 Shizuku 时**不显示**这一行（市面已有多套 Shizuku 实现，
 *   官方包不再是唯一选择，不把用户引向官方下载页）；
 * - **Root 授权**（主色文字）：点击后才探测 su 并 `pm grant`，管理器的授权弹框属预期内操作；
 * - **使用 adb 手动授权**（默认文字色）：打开内置的命令复制指引弹窗，与 Shizuku 实现无关。
 *
 * 卡片底色取默认按钮的 `secondaryVariant`：这三行是「动作」，与按钮同一层材质，
 * 而不是普通信息卡。
 *
 * 复用说明：
 * - 主页（HomeScreen）与 OOBE（OobeScreen）均使用完整能力：传入 [isLoading]（防闪烁）与
 *   [showAdbGuide]（adb 手动授权入口）；两个参数均有默认值，不传即隐藏加载态与 adb 入口。
 * - 动作区只在「加载完成且未授权」时通过 AnimatedVisibility 展开；已授权时卡片保持紧凑。
 *
 * @param status WRITE_SECURE_SETTINGS 权限状态机当前状态
 * @param modifier 作用于卡片根节点的 Modifier
 * @param isLoading 是否正在检查权限（加载中：图标置灰、显示「正在检查权限…」；动作区不渲染，
 *   卡片保持紧凑矮高度；加载完成后若仍未授权，动作区通过 AnimatedVisibility 平滑展开出现）
 * @param onRootGrant 点击「Root 授权」的回调（以 Root 执行 pm grant；探测 su 与授权
 *   都只在点击后发生，Magisk 等管理器的授权弹框属用户预期内操作）
 * @param onLaunchShizuku [ShizukuHelper.PermissionStatus.SHIZUKU_NOT_RUNNING] 下「Shizuku 授权」的点击回调（拉起 Shizuku）
 * @param onRequestShizukuPermission [ShizukuHelper.PermissionStatus.SHIZUKU_NOT_GRANTED] 下「Shizuku 授权」的点击回调（请求权限）
 * @param onAutoGrant [ShizukuHelper.PermissionStatus.NEEDS_PM_GRANT] 或
 *   [ShizukuHelper.PermissionStatus.GRANT_FAILED] 下「Shizuku 授权」的点击回调（直接执行 pm grant）
 * @param showAdbGuide 是否显示「使用 adb 手动授权」行（含指引对话框）；默认 false（隐藏）
 * @param pressFeedback 是否启用「按压内凹（Sink）」反馈，默认 false（OOBE 等页面按下无变化）；
 *   仅主页传入 true——按压反馈只保留主页展示的卡片，其它页面统一不响应按压
 */
@Composable
fun PermissionStatusCard(
    status: ShizukuHelper.PermissionStatus,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onRootGrant: () -> Unit,
    onLaunchShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onAutoGrant: () -> Unit,
    showAdbGuide: Boolean = false,
    pressFeedback: Boolean = false,
) {
    val context = LocalContext.current
    // adb 手动授权指引对话框的显示状态（统一由 AppDialog 管理）
    val adbGuideDialogState = rememberDialogState()
    // Toast 文案在 Composable 上下文预解析,避免 onConfirm 回调内 context.getString 触发「非配置感知」lint 错误
    val commandCopiedToast = stringResource(R.string.perm_command_copied)

    Card(
        // 外层卡片保持默认卡片色，承载「状态区 + 动作区」整块内容；
        // 按钮色的那一层是动作区里的**内层卡片**（见下方），两层不能混
        // 按压反馈（Sink = 按下内凹 + 回弹）只在主页开启，OOBE 复用本组件时保持 miuix 默认的「无反馈」
        pressFeedbackType = if (pressFeedback) PressFeedbackType.Sink else PressFeedbackType.None,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            // ===== 状态区：左「有底图标」+ 右内容（标题 + 引导文案）=====
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 权限状态图标：已授权/加载中=对勾，其他状态=叉号。
                // 底色随状态：已授权=品牌绿，加载中=中性灰，未授权=品牌红；
                // Monet 动态取色开启时由组件统一压平为主题 primary。
                ContainedIcon(
                    symbol = if (isLoading || status == ShizukuHelper.PermissionStatus.GRANTED) {
                        MiuixIcons.Symbol.Ok
                    } else {
                        MiuixIcons.Symbol.Close1
                    },
                    weight = SymbolWeights.Demibold,
                    containerColor = when {
                        isLoading -> Color(0xFF8C9DAF)
                        status == ShizukuHelper.PermissionStatus.GRANTED -> Color(0xFF1DCD3C)
                        else -> Color(0xFFFA382E)
                    },
                    // 不传 iconSize：用 ContainedIcon 的默认值（26dp），与首页其它卡片一致
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // 标题：随加载态 / 授权结果变化
                    Text(
                        text = when {
                            isLoading -> stringResource(R.string.perm_checking_title)
                            status == ShizukuHelper.PermissionStatus.GRANTED -> stringResource(R.string.perm_granted_title)
                            else -> stringResource(R.string.perm_denied_title)
                        },
                        // 卡片标题统一 headline1（与设置页 Preference 标题同级）
                        style = MiuixTheme.textStyles.headline1,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    // 引导文案：已授权 → 正常工作；加载中 → 稍候；其余状态统一请用户去授权。
                    // 动作区已经是固定的三行（Shizuku / Root / adb），不再按状态分别写提示文案：
                    // 同一件事在标题、说明、按钮上说三遍只会让人更迷惑。
                    Text(
                        text = when {
                            isLoading -> stringResource(R.string.perm_checking_hint)
                            status == ShizukuHelper.PermissionStatus.GRANTED ->
                                stringResource(R.string.perm_granted_desc)
                            else -> stringResource(R.string.perm_use_shizuku_or_root)
                        },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }

            // ===== 动作区：未授权（status != GRANTED）且加载完成时展开三行 ArrowPreference =====
            // 三行整体装在一张「按钮色」的内层卡片里：它们都是可点的动作，用按钮的材质作底，
            // 与外层信息卡区分开；加载中不渲染（卡片保持紧凑），已授权则收起。
            AnimatedVisibility(
                visible = status != ShizukuHelper.PermissionStatus.GRANTED && !isLoading
            ) {
                Card(
                    // 内层动作卡：底色取默认按钮的 secondaryVariant。
                    // 圆角比外层卡片小（8dp vs 16dp）：同色嵌套时靠圆角差异区分层级，
                    // 两个 16dp 圆角叠在一起会看起来像一张卡被描了一圈边
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.secondaryVariant,
                        contentColor = MiuixTheme.colorScheme.onSecondaryVariant,
                    ),
                    cornerRadius = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        // 与外层卡片边缘留 16dp，和上方状态区同一套内边距
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    // 「Shizuku 授权」：一行自适应——未运行就拉起 Shizuku、未授权就请求权限、
                    // 已授权就执行 pm grant。
                    // 未安装官方包时**不显示**这一行：市面已有多套 Shizuku 实现（分叉），
                    // 官方包不再是唯一选择，把用户引向官方下载页是错的；
                    // 此时只剩 Root 与 adb 两条与具体实现无关的路径。
                    val shizukuGrant: (() -> Unit)? = when (status) {
                        ShizukuHelper.PermissionStatus.SHIZUKU_NOT_INSTALLED -> null
                        ShizukuHelper.PermissionStatus.SHIZUKU_NOT_RUNNING -> onLaunchShizuku
                        ShizukuHelper.PermissionStatus.SHIZUKU_NOT_GRANTED -> onRequestShizukuPermission
                        ShizukuHelper.PermissionStatus.NEEDS_PM_GRANT -> onAutoGrant
                        ShizukuHelper.PermissionStatus.GRANT_FAILED -> onAutoGrant
                        else -> null
                    }
                    if (shizukuGrant != null) {
                        ArrowPreference(
                            title = stringResource(R.string.perm_auto_grant),
                            // 「Shizuku 授权」与「Root 授权」都是主操作 → 文字用主色；
                            // adb 是兜底通道，保持默认文字色，避免三条主色把重点冲淡
                            titleColor = BasicComponentDefaults.titleColor(
                                color = MiuixTheme.colorScheme.primary
                            ),
                            onClick = shizukuGrant,
                        )
                    }

                    // Root 授权：点击后才探测 su 并执行 pm grant（不自动探测，
                    // 避免打开应用/进入授权页时突然弹出 Magisk 等管理器的授权框）
                    ArrowPreference(
                        title = stringResource(R.string.perm_root_grant),
                        titleColor = BasicComponentDefaults.titleColor(
                            color = MiuixTheme.colorScheme.primary
                        ),
                        onClick = onRootGrant,
                    )

                    // adb 兜底：仅当调用方开启入口（showAdbGuide=true）时展示，指引对话框内置于本组件
                    if (showAdbGuide) {
                        ArrowPreference(
                            title = stringResource(R.string.perm_adb_button),
                            onClick = { adbGuideDialogState.show() },
                        )
                    }
                }
            }
        }
    }

    // ---- adb 手动授权指引对话框（内置于卡片组件）----
    // Shizuku 完全可选的兜底方案：用户不装 Shizuku 时，可通过 adb 手动授权后使用核心功能
    val adbGrantCommand = "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
    AppDialog(
        state = adbGuideDialogState,
        title = stringResource(R.string.perm_adb_title),
        summary = stringResource(R.string.perm_adb_summary),
        cancelText = stringResource(R.string.common_close),
        confirmText = stringResource(R.string.perm_copy_command),
        onConfirm = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("exTile adb grant", adbGrantCommand))
            Toast.makeText(context, commandCopiedToast, Toast.LENGTH_SHORT).show()
        }
    ) {
        Text(
            text = adbGrantCommand,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}
