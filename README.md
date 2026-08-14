# 番茄专注（PomodoroGlass）

一款模仿苹果系统磨砂渐变玻璃风格的安卓番茄钟，帮助你学习时保持专注。

## 功能

- 经典番茄工作法：专注 25 分钟 → 短休息 5 分钟；每完成 4 个番茄进入一次长休息 15 分钟
- 渐变圆环倒计时，随剩余时间动态收缩，并带有呼吸光晕
- 专注 / 短休息 / 长休息三段式玻璃胶囊切换，颜色随模式变化
- 开始 / 暂停 / 跳过 / 重置，支持自动开始下一阶段（可选）
- 完成提醒：提示音 + 振动 + 系统通知（可分别关闭）
- 后台常驻（可开关）：计时时启动前台服务 + 系统闹钟兜底，即使应用进程被回收，到点仍会提醒（与系统闹钟同机制）
- 负一屏学习贴士：主界面左上角按钮或右滑呼出，内置带插图的番茄工作法小贴士，文字可长按复制
- 今日统计：完成番茄数、专注时长、本轮进度
- 时长可自定义：iOS 风格滚轮选择（1–90 分钟），滚动即改、即时生效，设置本地持久化
- 设置面板默认完全展开（占屏幕约 92%），位置固定不可继续上滑，点遮罩或返回键关闭
- 外观：跟随系统 / 浅色 / 深色，三种极光渐变背景

## 技术栈

- Kotlin + Jetpack Compose（Material 3）
- Gradle 8.4 / AGP 8.2.2 / Kotlin 1.9.22 / Compose BOM 2023.10.01
- minSdk 26，targetSdk 34

## 构建与安装

### 方式一：命令行

```bash
./gradlew.bat :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 方式二：Android Studio

用 Android Studio 打开本目录（`PomodoroApp`），等待 Gradle 同步完成后，直接运行到设备或模拟器即可。

> 提示：`local.properties` 里已配置本机的 `sdk.dir`，如换电脑请重新配置。

## 磨砂玻璃设计说明

- 背景为多层径向渐变的“极光”色块（深色：蓝紫粉青；浅色：低饱和马卡龙），另有一层极缓慢移动的光带扫过，模拟苹果动态壁纸的呼吸感
- 玻璃面板内部放一张与屏幕背景精确对齐的副本，用 `Modifier.blur` 做高斯模糊，再叠加半透明白、顶部高光和 1dp 细描边
- Android 12（API 31）及以上由系统 `RenderEffect` 提供真实背景模糊；低版本自动降级为半透明玻璃，视觉依然成立
- 按钮、圆环、统计卡、设置面板全部使用同一套玻璃材质，保证界面统一

## 说明与限制

- 应用使用 `FLAG_KEEP_SCREEN_ON`，计时期间保持屏幕常亮，适合学习场景
- 计时基于 `elapsedRealtime` 计算，短时切后台/锁屏后回来时间依然准确；但进程被杀后计时会停止（未使用前台服务）
- 首次启动会请求通知权限，用于专注/休息结束提醒

## 目录结构

```text
PomodoroApp/
├─ app/src/main/java/com/pomodoroglass/app/
│  ├─ MainActivity.kt          # 入口，edge-to-edge + 通知权限
│  ├─ timer/TimerEngine.kt     # 计时状态机、设置与统计存储
│  ├─ ui/Aurora.kt             # 极光背景与背景位图渲染
│  ├─ ui/Glass.kt              # 磨砂玻璃面（模糊 + 高光 + 描边）
│  ├─ ui/Ring.kt               # 渐变倒计时圆环
│  ├─ ui/TimerScreen.kt        # 主界面
│  ├─ ui/SettingsSheet.kt      # 玻璃设置面板
│  └─ util/Feedback.kt         # 提示音、振动、通知
└─ app/src/main/res/           # 图标、主题、资源
```
