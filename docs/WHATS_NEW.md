# 新特性导览（What's New）维护指南

面向以后的**大版本**：每一次想把「本版新特性」展示给老用户时，照着这份文档走一遍即可。

相关代码（全部与导览有关，改文案一般只碰前两个）：

| 文件 | 职责 |
|---|---|
| `ui/components/WhatsNewContent.kt` | 本轮导览的标识 `TOUR_ID` + 条目清单（图标 / 文案资源） |
| `res/values/strings.xml`、`res/values-zh/strings.xml` | 中英文文案 |
| `ui/components/WhatsNewSheet.kt` | Sheet 本体（版式对齐 OOBE 欢迎页） |
| `App.kt` 的 `WhatsNewPromptHost` | 升级后自动弹出逻辑 |
| `data/ConfigRepository.kt` | `whats_new_seen_tour` 的读写 |
| `ui/screens/DebugToolsScreen.kt` | 调试入口：预览 Sheet / 重置已读 |

---

## 一、什么时候会弹

判断只看一个值：DataStore 里的 `whats_new_seen_tour` 是否等于 `WhatsNewContent.TOUR_ID`。

| `whats_new_seen_tour` | 含义 | 行为 |
|---|---|---|
| 没有这个 key | 从旧版本升级上来的老用户；或用户清过数据 | **弹** |
| 等于当前 `TOUR_ID` | 已看过本轮导览 | 不弹 |
| 不等于当前 `TOUR_ID` | 看过旧版本的导览 | **弹** |

几条关键约定：

- **判断发生在冷启动**。热启动、从后台切回、点通知回来都不弹，避免打扰。
- **只在 OOBE 完成后判断**。引导流程期间不会弹。
- **新用户不弹**：OOBE 完成时就把 `TOUR_ID` 写成已读（`MainApp` 的 `onCompleted` 里，且必须**先写已读、再写 `oobe_completed`**，否则主界面可能先读到“没有记录”而把导览弹给新用户）。
- **看过才算看过**：已读标记在 Sheet **退场动画结束后**写入（`onDismissed`）。所以弹窗期间杀进程、强行停止，下次冷启动仍会再弹，保证至少被完整看到一次。
- **与版本号无关**：`TOUR_ID` 是独立常量，不是 `BuildConfig.VERSION_NAME`。这样 1.1.0 → 1.1.1 这类小版本（内容没变）不会重复弹；只要老用户没见过这轮导览，就算他从 1.0.2 直接跳到 1.2.3，也照样弹。

---

## 二、新增一轮导览（四步）

以 1.2 为例：

### 1. 改标识

```kotlin
// ui/components/WhatsNewContent.kt
const val TOUR_ID = "1.2"
```

改完这一行，所有「已看过 1.1 导览」的用户下次冷启动都会再看到一次。

### 2. 加文案（中英各一份）

```xml
<!-- res/values-zh/strings.xml -->
<string name="whats_new_item1_title">标题</string>
<string name="whats_new_item1_summary">一句话说明</string>
```

```xml
<!-- res/values/strings.xml -->
<string name="whats_new_item1_title">Title</string>
<string name="whats_new_item1_summary">One-line summary</string>
```

命名约定：`whats_new_item{序号}_title` / `whats_new_item{序号}_summary`，序号从 1 开始、与 `items` 列表顺序一致。旧的条目文案如果不再复用，顺手删掉，避免 strings 越堆越多。

### 3. 改条目清单

```kotlin
// ui/components/WhatsNewContent.kt
val items: List<WhatsNewItem> = listOf(
    WhatsNewItem(
        icon = MiuixIcons.Glass.Demibold.Xxx,   // 图标见下方注意事项
        titleRes = R.string.whats_new_item1_title,
        summaryRes = R.string.whats_new_item1_summary,
    ),
    // ...
)
```

**图标怎么选**：`miuix-icons` 的 `extended` 包只有 156 个图标，缺很多；`miuix-glass-icons` 有 512 个。找不到时先去 `miuix-glass-icons` 里翻（源码在 `miuix/miuix-glass-icons/.../icon/glass/`，类名即图标名）。玻璃图标是单色 path，`Icon` 的 `tint` 能正常染色；用 `MiuixIcons.Glass.Demibold.Xxx` 显式指定字重，和 OOBE 页的 `MiuixIcons.Demibold.*` 观感一致（不写字重等于 `Regular`，会细一档）。

### 4. 写 CHANGELOG

`docs/CHANGELOG.md` 与 `docs/CHANGELOG.en.md` 补上新版本条目——「检查更新」弹窗里展示的是这两份文件的内容，和导览对不上会很怪。

---

## 三、三个必须知道的坑

### 1. Sheet 宿主必须在 root Scaffold 内部

miuix 的 `AppBottomSheet` 不是系统 Window，而是挂在 Scaffold 下发的 `LocalDialogStates` 上渲染的浮层。该 CompositionLocal 的默认值是一份**没人消费的空列表**，所以把 Sheet 放在 `MiuixScaffold { ... }` 外面时：`show()` 执行了、重组也发生了，但屏幕上什么都没有。

`App.kt` 里的 `WhatsNewPromptHost()` 因此必须写在 root Scaffold 的 `Box` 内（紧挨 `TopLayerHost`），不能和 `UpdatePromptHost()`（Window 级 Dialog，没这个限制）并排放到 Scaffold 外面。

### 2. `allowDismiss = false` 会连带关掉关闭按钮

`AppBottomSheet` 里 `showCloseAction` 的默认值是 `= allowDismiss`。想做「只能按钮关闭」的 Sheet 时：

```kotlin
allowDismiss = false,       // 禁掉拖拽 / 返回 / 遮罩点击
showCloseAction = true,     // 必须显式打开，否则连标题栏关闭按钮都没了
```

### 3. backdrop 要显式传 `MainApp` 的 `pageBackdrop`

导览 Sheet 是全屏的，玻璃风格下仍然需要采样背后页面才有材质。但它的宿主在 root Scaffold 一层，**不在** `CompactScreenContent` / `WideScreenContent` 内部 `CompositionLocalProvider(LocalOverlayBackdrop provides ...)` 的作用域里。

所以采样层提升到了 `MainApp`：

```kotlin
val pageBackdrop: LayerBackdrop? = rememberBlurBackdrop(enabled = blurEnabled)
```

再往下传给窄屏/宽屏内容和 `WhatsNewPromptHost(backdrop = pageBackdrop)`。不传的后果就是面板退化成不透明纯色（看起来“backdrop 没了”）。

注意类型是 `LayerBackdrop?` 而不是 `Backdrop?`——`GlassNavigationRail` 等组件要求 `LayerBackdrop`，虽然 `LayerBackdrop` 是 `Backdrop` 的子类型，但反过来不行。

---

## 四、调试与验收

调试工具页「操作」卡片（`设置 → 高级 → 调试工具`，release 包也能进）提供两个按钮：

- **新特性导览**：直接打开 Sheet 看版式
- **重置导览已读**：清掉 `whats_new_seen_tour`，Toast 提示「重启应用后会再次弹出导览」

验证「升级弹窗」链路的步骤：点重置 → 从最近任务划掉应用（确保进程结束）→ 重新打开 → 应自动弹出。

> 注意：debug 变体有 `applicationIdSuffix`，数据与正式版完全独立，调试状态不影响正式安装包。

发版前的回归清单：

- [ ] 全新安装 → 走完 OOBE → **不弹**
- [ ] 覆盖安装到新版本 → 冷启动 → **弹**
- [ ] 点「开始使用」→ 再冷启动 → **不弹**
- [ ] 弹窗期间杀进程 → 再冷启动 → **仍然弹**
- [ ] 经典风格（关闭渐进模糊）、深色模式、大字体、横屏 → 版式正常
- [ ] 平板 / 宽屏 → 确认限宽居中效果可接受（`GlassBottomSheet` 的 `sheetMaxWidth` 目前由库默认值决定，`AppBottomSheet` 未透传）
