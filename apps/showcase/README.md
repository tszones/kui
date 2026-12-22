# Showcase

Compose Multiplatform Desktop 示例应用，用来预览 Kotlin UI v0.1 的主题、Typography 与基础组件。

```bash
./gradlew :apps:showcase:run
```

展示内容：

- `KuiTypography` 的 6 种 role 与 `KuiText` 的对应 variant
- `KuiButton` 的 6 种 variant 与 4 种 size、Disabled 与 Loading 状态
- `KuiIconButton` 的 5 种 variant、3 种 size、Disabled、Loading 与无障碍描述
- `KuiBadge` 的 4 种 variant
- Form controls 区块：`KuiLabel`、`KuiInput`（默认 / leading icon / error / disabled / readOnly）、`KuiTextarea`、`KuiCheckbox`、`KuiSwitch`、`KuiRadioGroup` 的各状态
- Example forms 区块（源码在 `Forms.kt`）：Sign in（Email、遮蔽的 Password、Remember me、Sign in 按钮）与 Preferences（Plan 单选、通知开关、备注、保存按钮），行内标签均可点击
- `KuiSurface` 与 `KuiCard`（Header / Title / Description / Content / Footer）
- `KuiSeparator` 的水平与垂直方向
- Light / Dark 切换（通过 `KuiTheme`）
- 点击控件后的状态文字

依赖只有 Compose Runtime / Foundation / UI / Animation，不引入 Material 或 Material 3。

在无 GL 的 Xvfb 环境里，Skiko 会打印 GL context 回退警告并使用软件渲染，窗口仍可正常显示与点击。本模块只配置 Desktop JVM 宿主，没有 Android/iOS 宿主。
