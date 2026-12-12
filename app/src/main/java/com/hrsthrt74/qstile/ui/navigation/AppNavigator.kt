package com.hrsthrt74.qstile.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import com.hrsthrt74.qstile.ui.screens.DocsTab
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf

/**
 * 应用内路由（miuix-nav 的 [NavKey]）。
 *
 * 单 Activity 架构下，原本各占一个 Activity 的子页面（文档页 / 调试工具页）
 * 改成叠在主界面之上的导航目的地，由 `NavDisplay` 渲染与转场。
 *
 * 说明：底部导航的三个主 Tab 不在这里——它们由 HorizontalPager 承载，
 * 属于「主界面内部」的换页，不参与这里的返回栈。
 *
 * 注意：`TileLongClickActivity` **不能**迁移成这里的路由。
 * 它在 AndroidManifest 里声明了 `ACTION_QS_TILE_PREFERENCES` 用于接收系统的长按回调，
 * 系统只能通过 Intent 启动一个真实 Activity，应用内路由做不到。
 *
 * 全部用 `data object` / `data class`：`NavDisplay` 默认拿路由实例本身当 contentKey，
 * 并用它的 `toString()` 做 saveable 状态的命名空间，值派生的 toString 才能在进程重建后还原。
 */
sealed interface AppRoute : NavKey {

    /** 主界面（三 Tab 的 Pager，外加 OOBE 门控）。恒为栈底，不能出栈。 */
    data object Main : AppRoute

    /**
     * 文档页（隐私政策 / 用户协议 / 开源许可）。
     *
     * @param tab 打开时默认选中的 Tab（对应原 `DocsActivity` 的 `EXTRA_TAB`）
     */
    data class Docs(val tab: DocsTab) : AppRoute

    /** 调试工具页。 */
    data object DebugTools : AppRoute

    /**
     * 日志页（本地日志的开关 / 占用 / 导出 / 清空）。
     *
     * 挂在调试工具页的入口上：它服务的对象是「出问题了要交日志」的排查场景，
     * 与调试工具同属一个心智（普通用户完全不必进来）。
     */
    data object Logs : AppRoute

    companion object {
        /** 文档页路由前缀，完整形式形如 `docs:PRIVACY_POLICY`。 */
        private const val KEY_DOCS = "docs"

        /** 调试工具页路由，无参数。 */
        private const val KEY_DEBUG = "debug"

        /** 日志页路由，无参数。 */
        private const val KEY_LOGS = "logs"

        /** 主界面路由。 */
        private const val KEY_MAIN = "main"

        /** 路由内部的分隔符（枚举名字母 + 下划线，不含冒号，可安全分割）。 */
        private const val SEPARATOR = ":"

        /**
         * 把路由序列化成 [rememberSaveable] 能保存的字符串。
         *
         * 为什么要自己编码而不用 `rememberNavBackStack`：后者要求路由标注 `@Serializable`
         * （需要 kotlinx-serialization 编译插件，本项目未启用）。这里直接存字符串列表，
         * 同样能做到旋转屏幕 / 进程被回收后恢复返回栈，且不引入新的构建依赖。
         */
        fun encode(route: AppRoute): String = when (route) {
            is Docs -> "$KEY_DOCS$SEPARATOR${route.tab.name}"
            DebugTools -> KEY_DEBUG
            Logs -> KEY_LOGS
            Main -> KEY_MAIN
        }

        /**
         * 解析 [encode] 产出的字符串。
         *
         * 无法识别时返回 null 而不是抛异常：保存的数据来自旧版本或已损坏时，
         * 宁可丢掉这一层（用户回到主界面），也不能让应用在恢复状态时崩溃。
         */
        fun decode(value: String): AppRoute? {
            if (value == KEY_MAIN) return Main
            if (value == KEY_DEBUG) return DebugTools
            if (value == KEY_LOGS) return Logs
            if (!value.startsWith("$KEY_DOCS$SEPARATOR")) return null
            val tabName = value.substringAfter(SEPARATOR)
            val tab = DocsTab.entries.firstOrNull { it.name == tabName } ?: return null
            return Docs(tab)
        }
    }
}

/**
 * 返回栈的保存方式：编码成字符串列表交给 [rememberSaveable]。
 *
 * 恢复时若整栈解析失败（或被清空），兜底塞回 [AppRoute.Main]——
 * `NavDisplay` 要求栈非空且每个 key 都有对应的 `entry` 注册，空栈会直接崩。
 */
private val AppBackStackSaver: Saver<NavBackStack, Any> = listSaver(
    save = { stack -> stack.mapNotNull { route -> (route as? AppRoute)?.let(AppRoute::encode) } },
    restore = { saved ->
        val routes: List<NavKey> = saved.mapNotNull { AppRoute.decode(it) }
            .ifEmpty { listOf(AppRoute.Main) }
        navBackStackOf(*routes.toTypedArray())
    },
)

/**
 * 应用内导航器：持有 miuix-nav 的 [NavController] 与返回栈，
 * 并向各页面暴露「打开子页面 / 返回」的语义化入口。
 *
 * 为什么做成 CompositionLocal（[LocalAppNavigator]）而不是层层传参：
 * 调用点分散在设置页、设置分类卡、OOBE、打赏 Sheet 等多处，
 * 逐个加参数会污染一长串与本功能无关的函数签名；
 * 项目内已有 `LocalTopLayer` / `LocalNavPageAction` / `LocalOverlayBackdrop`
 * 等同类写法，这里保持一致。
 *
 * 用 @Stable 标注：`hasOverlay` 读的是 Compose 可观察的 [NavBackStack]，读取方会正确重组。
 */
@Stable
class AppNavigator internal constructor(internal val controller: NavController) {

    /** 当前返回栈，栈底恒为 [AppRoute.Main]。`NavDisplay` 直接渲染它。 */
    val backStack: NavBackStack
        get() = controller.backStack

    /** 是否有子页面覆盖在主界面之上（决定 OOBE 的翻页返回键是否让出）。 */
    val hasOverlay: Boolean
        get() = backStack.size > 1

    /**
     * 压入一个路由。
     *
     * 与栈顶相同时直接忽略：入口按钮没有防抖，连点两下会压入两个相等的路由，
     * 而 `NavDisplay` 要求 contentKey（默认取路由实例）全栈唯一，重复会抛
     * `IllegalArgumentException`；且用户按一次返回只退一层，会看起来「没反应」。
     */
    private fun push(route: AppRoute) {
        if (backStack.lastOrNull() == route) return
        controller.push(route)
    }

    /** 关闭栈顶子页面；已回到主界面时返回 false。 */
    fun pop(): Boolean = controller.pop()

    // ===== 面向页面的语义化入口（调用点不需要知道路由类型） =====

    /** 打开文档页，默认定位到隐私政策。 */
    fun openDocs(tab: DocsTab = DocsTab.PRIVACY_POLICY) = push(AppRoute.Docs(tab))

    /** 打开调试工具页。 */
    fun openDebugTools() = push(AppRoute.DebugTools)

    /** 打开日志页。 */
    fun openLogs() = push(AppRoute.Logs)
}

/**
 * 向下提供 [AppNavigator]。
 *
 * 默认值 null 是刻意的：不在单 Activity 壳层里组合的页面（独立预览、测试宿主）
 * 拿不到导航器时，入口点击应当是「什么都不做」，而不是崩溃。
 */
val LocalAppNavigator = staticCompositionLocalOf<AppNavigator?> { null }

/**
 * 创建（或从保存状态恢复）导航器。
 *
 * 必须用 [rememberSaveable]：`remember` 在旋转屏幕后会重新创建，
 * 用户停在文档页转屏就会弹回主界面。
 */
@Composable
fun rememberAppNavigator(): AppNavigator {
    val backStack = rememberSaveable(saver = AppBackStackSaver) {
        navBackStackOf(AppRoute.Main)
    }
    return remember(backStack) { AppNavigator(NavController(backStack)) }
}
