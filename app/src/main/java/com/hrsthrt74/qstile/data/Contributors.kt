package com.hrsthrt74.qstile.data

import android.content.Context
import com.hrsthrt74.qstile.AppLog
import org.json.JSONArray

/**
 * 项目贡献者信息。
 *
 * @param name 展示名称（同时作为贡献者卡片的标题）
 * @param githubLogin GitHub 用户名，用于拼接个人主页链接
 * @param avatarAsset 头像在 assets 中的路径（构建期已下载并打包进应用，运行时离线读取）
 */
data class Contributor(
    val name: String,
    val githubLogin: String,
    val avatarAsset: String,
)

/**
 * 贡献者数据读取器。
 *
 * 数据在**构建期**由 Gradle 任务 `fetchContributors` 从 GitHub 贡献者 API 动态拉取，
 * 连同头像一起生成到 `assets/contributors/` 并打包进 APK；运行时只读本地 assets，
 * 不发任何网络请求。构建时若网络失败，会退回 `app/contributors-fallback` 的静态快照。
 */
object Contributors {

    private const val TAG = "Contributors"
    private const val ASSET_JSON = "contributors/contributors.json"

    /**
     * 从 assets 读取贡献者清单（顺序与 GitHub 返回顺序一致）。
     * 资源缺失或格式异常时返回空列表并记录日志。
     *
     * @param context 用于访问 assets 的 Context
     */
    fun load(context: Context): List<Contributor> {
        return try {
            val json = context.assets.open(ASSET_JSON).bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            val result = ArrayList<Contributor>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val login = obj.optString("login").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: login
                val avatar = obj.optString("avatar").takeIf { it.isNotBlank() } ?: continue
                result += Contributor(
                    name = name,
                    githubLogin = login,
                    avatarAsset = avatar,
                )
            }
            result
        } catch (e: Exception) {
            AppLog.w(TAG, "读取贡献者清单失败", e)
            emptyList()
        }
    }
}
