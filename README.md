# 分贝计 (DecibelMeter)

一款基于 **Kotlin + Jetpack Compose + Material 3** 构建的原生 Android 实时环境分贝监测应用，采用深色精密仪器视觉风格。

## 核心功能

- **实时音频采集与分贝估算**
  - 动态申请 `android.permission.RECORD_AUDIO` 权限，未授权时提供友好的说明引导与一键跳转系统设置入口。
  - 使用 `AudioRecord`（44100 Hz / 单声道 / 16-bit PCM）实时读取音频帧，计算均方根振幅（RMS）并映射为相对分贝（dB）值。
  - 采用指数移动平均（EMA）低通滤波结合动画插值，避免数值与指针剧烈抖动。
  - 支持**暂停 / 继续**监测以及**重置**统计数据。
- **高精度自定义仪表盘**
  - 基于 Compose `Canvas` 绘制 `0–110 dB` 刻度盘，划分安全绿、提醒黄、警告红三段语义化色区。
  - 自适应屏幕尺寸，动态缩放表盘与等宽实时数字（`FontFamily.Monospace`），并同步统计 **MIN / AVG / MAX** 指标。
- **动态环境分贝提示与区间详情**
  - 底部卡片随当前分贝区间实时切换提示文案与状态色（`0–20`、`20–40`、`40–60`、`60–70`、`70–85`、`85 dB 以上`）。
  - 点击右上角**详情**按钮可平滑展开全部 6 档分贝区间对照说明并高亮当前所在区间。
- **自定义应用图标**
  - 配套深色仪器风格自适应矢量图标（`mipmap-anydpi-v26`）及兼容低版本的多密度 PNG 启动图标。

## 项目结构

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/decibelmeter/
│   ├── MainActivity.kt                  # 应用入口（Edge-to-Edge）
│   ├── DecibelViewModel.kt              # 监测状态、MIN/AVG/MAX 统计管理
│   ├── audio/
│   │   └── AudioDecibelMonitor.kt       # AudioRecord 采集、RMS 计算与平滑滤波
│   └── ui/
│       ├── DecibelMeterScreen.kt        # 主界面、权限引导、提示详情与控制栏
│       ├── components/
│       │   └── DecibelGauge.kt          # 自定义 Canvas 仪表盘与动态指针
│       └── theme/
│           └── Theme.kt                 # 深色精密仪器色板与 Material 3 主题
└── res/
    ├── drawable/                        # 自适应图标前景与背景矢量资源
    ├── mipmap-anydpi-v26/               # Android 8.0+ 自适应启动图标配置
    └── mipmap-*/                        # 兼容 API 24–25 的多密度 PNG 图标
```

## 技术栈与环境要求

- **语言**：Kotlin `2.0.21`
- **UI 框架**：Jetpack Compose（BOM `2024.10.01`）+ Material 3
- **构建配置**：AGP `8.5.2` · Gradle `8.9` · JDK 17+
- **系统要求**：Android 7.0+（`minSdk = 24`，`targetSdk = 35`）

## 本地运行

1. 克隆仓库并在 Android Studio 中打开项目：
   ```bash
   git clone https://github.com/GrizzCoder/DecibelMeter.git
   ```
2. 等待 Gradle 同步完成（[gradle-wrapper.properties](gradle/wrapper/gradle-wrapper.properties) 已配置国内镜像加速）。
3. 连接支持麦克风的 Android 真机或启用虚拟麦克风的模拟器，点击 **Run** 运行。

## 免责说明

由于不同 Android 设备的麦克风硬件灵敏度、自动增益控制（AGC）及频响特性存在差异，在未经专业声级计（SPL Meter）校准的情况下，本应用显示的数值属于**相对/估算分贝（dB）**，仅适用于日常环境音量趋势参考，不能替代专业声学测量仪器。
