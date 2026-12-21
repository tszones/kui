# Showcase

Compose Multiplatform Desktop 示例应用，用来预览 Kotlin UI v0.1 的 `KuiTheme` 与 `KuiButton`。

```bash
./gradlew :apps:showcase:run
```

展示内容：

- `KuiButton` 的 6 种 variant：Default / Secondary / Outline / Ghost / Destructive / Link
- 4 种 size：Small / Medium / Large / Icon
- Disabled 与 Loading 状态
- Light / Dark 切换（通过 `KuiTheme`）
- 点击按钮后的状态文字

依赖只有 Compose Runtime / Foundation / UI / Animation，不引入 Material 或 Material 3。

在无 GL 的 Xvfb 环境里，Skiko 会打印 GL context 回退警告并使用软件渲染，窗口仍可正常显示与点击。本模块只配置 Desktop JVM 宿主，没有 Android/iOS 宿主。
