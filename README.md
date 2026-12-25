<p align="center">
  <img src="docs/images/icon.png" width="112" alt="新悬浮图标">
</p>

<h1 align="center">新悬浮（NewFloat）</h1>

<p align="center">一个无 Root、开源的 Android 悬浮球工具，支持 Android 9 ~ Android 17</p>

<p align="center">
  <a href="https://github.com/cyd/NewFloat/actions/workflows/android.yml"><img src="https://github.com/cyd/NewFloat/actions/workflows/android.yml/badge.svg" alt="Android CI"></a>
  <a href="https://github.com/cyd/NewFloat/releases/latest"><img src="https://img.shields.io/github/v/release/cyd/NewFloat?color=1197f0" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-9%20~%2017-3DDC84?logo=android&logoColor=white" alt="Android 9 ~ 17">
  <img src="https://img.shields.io/badge/Root-不需要-success" alt="No Root">
  <img src="https://img.shields.io/badge/广告%2F统计-无-1197f0" alt="No Ads">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-1197f0" alt="License: GPL-3.0"></a>
</p>

<p align="center">
  <a href="#界面预览">界面预览</a> ·
  <a href="#为什么选择新悬浮">为什么选择新悬浮</a> ·
  <a href="#快速开始">快速开始</a> ·
  <a href="#与简悬浮-pro-的对比">与简悬浮 Pro 对比</a> ·
  <a href="#兼容性">兼容性</a> ·
  <a href="#构建">构建</a>
</p>

---

新悬浮是一款轻量的 Android 悬浮球工具：参考「简悬浮 Pro v2.7.6」的功能与交互重新实现，**完全不需要 Root**，移除了截屏与授权付费相关内容，并把源码完整开源。

- 包名：`com.cyd.smarttouchpro`
- minSdk 28（Android 9），targetSdk / compileSdk 37（Android 17）
- 纯 Java，仅依赖 AndroidX AppCompat / RecyclerView / ViewPager
- 无广告、无统计 SDK、无付费或授权验证

## 界面预览

<p align="center">
  <img src="docs/images/main.jpg" width="320" alt="新悬浮主界面">
</p>

## 为什么选择新悬浮

- **零 Root**：锁屏改用系统无障碍锁屏（支持指纹），媒体键改用 `AudioManager.dispatchMediaKeyEvent`，不再执行任何 Root 命令。
- **干净开源**：无广告、无统计、不读取窗口内容，代码公开可审计。
- **轻量省电**：纯事件驱动，无常驻轮询、后台线程或唤醒锁，空闲时 CPU 占用接近 0。
- **功能完整**：完整手势（单击、双击、长按、四向滑动、悬停）、快捷操作面板、应用启动面板、隐藏到状态栏、防烧屏、闲时透明、应用中隐藏、自定义图标等。
- **持续适配新系统**：适配 Android 15+ 强制边到边、Android 16 通知文案与 120Hz 高刷新率屏幕，支持 Android 9 ~ 17。

## 快速开始

1. 到 [Releases](https://github.com/cyd/NewFloat/releases) 下载最新 APK 并安装。
   - Android 13+ 侧载安装后，如提示「受限的设置」，请先到 系统设置 → 应用 → 新悬浮 → 右上角菜单 → **允许受限设置**。
2. 打开新悬浮，开启「悬浮功能」（无障碍服务）。
3. 按需授权：
   - 通知权限（Android 13+）：用于「隐藏到状态栏」后的恢复通知；
   - 其它设置 → 去除「正在应用上层显示」通知：开启通知使用权后自动隐藏系统提示。
4. 在「外观位置」「其它设置」里配置手势、面板、图标等。

> 默认开启「悬浮按钮最高层级显示」，使用无障碍窗口层级，可以显示在系统设置等界面上方，且不依赖悬浮窗权限；锁屏时自动隐藏，解锁后恢复。

## 与简悬浮 Pro 的对比

新悬浮参考「简悬浮 Pro v2.7.6」的功能与交互重新实现，核心区别是**完全不需要 Root**，并移除了截屏和授权付费相关内容。

### 保留的功能

- 悬浮球手势：单击、双击、长按、上下左右滑动、悬停（长按后滑动）
- 手势动作：返回、主屏、最近任务、上一个应用、通知栏、系统快捷设置、锁屏（系统无障碍锁屏，支持指纹）、移动位置、快捷操作面板、应用启动面板、打开应用/快捷方式（含微信扫一扫、支付宝扫一扫/付款码）、临时隐藏、隐藏到状态栏
- 快捷操作面板 8 槽位：WLAN、蓝牙、静音/响铃、音量、自动旋转、屏幕常亮、电源菜单、手电筒、微信/支付宝快捷入口、分屏、播放/暂停、上一曲/下一曲
- 应用启动面板 8 槽位（长按进入设置）
- 外观设置：4 套默认图标 + 自定义图片（可圆形裁剪）、大小、透明度、闲时透明、震动、长按震动、横屏自动隐藏、手动隐藏、防烧屏、临时移动、输入法上显示、隐藏应用列表
- 其它设置：长按/临时移动/临时隐藏/闲时透明时间、面板手势复用动作、去除「正在应用上层显示」通知、悬浮按钮最高层级显示（默认开）
- 后台保活设置页、常见问题、使用技巧、桌面快捷方式

### 移除 / 替换的内容

| 简悬浮 Pro | 新悬浮 |
| --- | --- |
| 锁屏(Root) `input keyevent 26` | 改为无障碍全局动作 `GLOBAL_ACTION_LOCK_SCREEN`（Android 9+，支持指纹） |
| 菜单键(Root) `input keyevent 82` | 移除 |
| 关闭当前应用(Root) `am force-stop` | 移除 |
| 截屏 / 区域截屏 | 移除（含相关权限与代码） |
| 媒体键（`input keyevent`） | 改为 `AudioManager.dispatchMediaKeyEvent` |
| 设备管理器锁屏 | 移除（minSdk 28，不再需要） |
| WLAN / 蓝牙静默开关 | 原版借助旧 targetSdk 直接调用 `WifiManager.setWifiEnabled` / `BluetoothAdapter.enable`；新悬浮 targetSdk 37 受系统限制：Android 10+ 的 WLAN 改为调起系统 WLAN 面板（点一下即可开关），蓝牙改为打开蓝牙设置页；Android 9 仍可直接切换 WLAN |
| 最高层级显示 | 保留为「悬浮按钮最高层级显示」（默认开）：使用 `TYPE_ACCESSIBILITY_OVERLAY`（无障碍窗口），可显示在系统设置等界面上方且不依赖悬浮窗权限；关闭后使用 `TYPE_APPLICATION_OVERLAY` |
| 「获取授权」/ 付费协议 / 作者邮箱 / 检查更新 | 移除 |
| 图标中的 “PRO” 字样 | 移除 |

### 其它改动

- **界面适配**：自绘标题栏并统一处理状态栏、刘海与底部导航栏 insets，在 Android 9 ~ 17 上表现一致（Android 15+ 强制边到边）。
- **最高层级显示**：默认使用无障碍窗口层级，可在系统设置上方显示，锁屏时自动隐藏、解锁后恢复；关闭该选项时退回普通应用悬浮窗并需要悬浮窗权限。
- **横竖屏位置修复**：方向与窗口尺寸统一取系统真实值，横竖屏位置分别保存并按屏幕边界裁剪，在配置变化、显示变化与窗口切换时重新校正，解决相机横屏后悬浮球回不到原位的问题。
- **通知去除**：适配 Android 16 的系统通知文案，同时使用 cancel + snooze 两条路径。
- **高刷新率**：设置页会向系统请求当前分辨率下的最高刷新率，避免在 120Hz 屏幕上被限制为 60Hz。
- **权限最小化**：无障碍服务只监听窗口状态变化，不读取窗口内容，也不申请读取内容能力。
- **返回键行为**：主界面按返回（含悬浮球「返回」手势）会结束任务并从最近任务移除卡片，与旧版一致；二级页面按返回仅返回上一页。

## 兼容性

- 支持 Android 9 ~ Android 17（API 28 ~ 37）。
- Android 10+ 普通应用无法静默开关 WLAN（新悬浮会打开系统 WLAN 面板），Android 13+ 无法静默开关蓝牙（打开蓝牙设置页）；长按 WLAN / 蓝牙按钮进入对应设置页。
- Android 13+ 侧载安装后，需先在系统应用信息中「允许受限设置」，才能开启无障碍服务和通知使用权。
- 通知权限（Android 13+）用于「隐藏到状态栏」后的恢复通知。
- 部分系统（如 ColorOS 16 / realme UI 7）重启后会停用第三方无障碍服务，可在耗电管理中允许自启动/完全后台行为，或在开发者选项中开启「禁用系统优化」。
- 已在 Android 16（realme UI 7）设备上验证主要功能，其余系统版本尚未逐一实机验证。

## 项目结构

```
app/src/main/java/com/cyd/smarttouchpro/
  App.java                  Application，创建通知渠道
  Prefs.java                SharedPreferences 键
  Actions.java              动作 id 与可选动作列表
  ActionLabels.java         动作 → 文案/图标
  QuickActions.java         非 Root 快捷操作实现
  ResUtils.java             图标、应用、快捷方式、品牌等工具
  Events.java               设置页 ↔ 服务的广播 action
  service/FloatService.java 无障碍服务：悬浮球、两个面板、方向与位置管理
  service/NotificationListener.java  去除「正在应用上层显示」通知
  view/FloatBallView.java   悬浮球手势
  view/QuickPanelView.java  快捷操作面板
  view/AppPanelView.java    应用启动面板
  activity/...              各设置页与选择页
  adapter/...               列表适配器
```

## 构建

要求：JDK 21，Android SDK（platform `android-37.0`、build-tools `37.0.0`）。仓库自带 Gradle Wrapper（Gradle 9.9.4 + AGP 9.5.3）。

```bash
# macOS / Linux
./gradlew assembleDebug
# Windows
gradlew.bat assembleDebug
```

也可以直接用 Android Studio 打开项目目录。产物为 `app/build/outputs/apk/debug/app-debug.apk`。

## GitHub Actions

工作流位于 `.github/workflows/android.yml`：

- 推送到 `main` / `master`、提交 Pull Request 或手动触发：自动构建 debug APK 并运行 `lintDebug`，APK 作为 Artifact 上传。
- 推送 `v*` 标签（如 `v1.0.0`）：构建发布包并自动创建 GitHub Release；配置了签名 Secrets 时附已签名 release APK，未配置时附 debug APK。

可选的签名 Secrets：

| Secret | 说明 |
| --- | --- |
| `KEYSTORE_BASE64` | 签名 keystore 的单行 Base64 文本 |
| `KEYSTORE_PASSWORD` | keystore 密码 |
| `KEY_ALIAS` | 密钥别名 |
| `KEY_PASSWORD` | 密钥密码 |

`.gitignore` 已忽略 keystore、`local.properties`、构建产物等文件。

## 开源协议

本项目采用 [GNU General Public License v3.0](LICENSE)（GPL-3.0）开源。你可以自由使用、修改和分发本软件；如果分发修改后的版本，需要同样以 GPL-3.0 开源并提供对应源码。

## 参与贡献

欢迎提交 Issue 反馈问题或提出建议，也欢迎 Fork 后提交 Pull Request。提交代码前请先运行 `./gradlew lintDebug` 确认没有新增告警。
