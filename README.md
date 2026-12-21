[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md)

# 小满记工 · Xiaoman Hours

**每一小时，都算数。**

小满记工是一款**本地优先（offline-first）**的 Android 记工时小工具：一键记工时、算加班、估工资。使用 Kotlin 和 Jetpack Compose 编写，界面采用液态玻璃（毛玻璃）设计。从 v2.0.1 起，它是**完全免费、完全开源**的软件（Apache-2.0）：没有会员、没有内购、没有任何数量限制，所有功能装好就能用。

## ✨ 项目理念

- **100% 免费**：没有会员、没有付费解锁、没有班次数量或功能限制，桌面组件、自动记工时、工资计算、导出、主题等全部功能免费开放。
- **本地优先，数据只属于你**：所有工时记录只保存在手机本机，App **不申请 `INTERNET` 网络权限**，没有任何联网能力。
- **无广告、无追踪**：没有广告 SDK，没有统计、埋点或崩溃上报。
- **数据随时可带走**：支持 JSON 备份 / 恢复和 CSV 导出。
- **开源透明**：源码完全公开，任何人都可以查看、学习、修改和自行构建。

## 📱 功能一览

### 记工时
- **一键记工时**：自定义班次（例如白班、早班、晚班、半天），设置上下班时间、吃饭扣除和加减工时，点 ✓ 就按班次记今天，已记过不会重复记。
- **班次管理**：最多可保存 12 个班次，随时添加、编辑和删除（至少保留 1 个）。
- **手动记工时**：手动选择上下班时间，或调整扣餐和加减工时。
- **扣餐设置**：设置新建班次和手动记工时默认扣除的吃饭时间。
- **每日备注**：给任意一天写备注，例如「今天跟班长换了班」。
- **日历**：月历查看每天的工时，可回到今天。

### 自动记工时
- 把一个班次设为「自动」，每天 23:59:59 自动按该班次记当天工时；当天已手动记录的不会被覆盖。
- 自动记工时使用系统闹钟，Android 12 及以上需要允许「闹钟和提醒」权限才能准点执行；App 内提供闹钟权限和电池优化的检查入口。

### 统计与加班
- **本周 / 本月统计**：总工时、出勤天数、日均工时、近 7 天柱状图。
- **加班统计**：按工资设置中的「每天正常工时」计算加班时长。

### 工资计算器
- 在「我的 → 工资设置」填写时薪、每天正常工时和每月发薪日（1–28 号）。
- 分别设置平日加班、周末、节假日的加班倍率；已内置 2026、2027 年法定节假日。
- 每天前若干小时按时薪计算，超出部分按对应倍率计算加班费，自动估算本月预计工资。**仅为估算**，以实际发放为准。

### 导入导出与分享
- **JSON 备份 / 恢复**：完整导出和恢复记录。
- **CSV 导出**：导出工时记录（日期、星期、扣餐、加减、工时等），方便在表格软件中查看。
- **本月分享海报**：生成「工时月报」海报，包含本月总工时、预计工资、出勤天数、最长一天和打工人指数，可保存到相册或分享。

### 桌面组件（共 9 款，全部免费）

| 组件 | 说明 |
|---|---|
| 今日工时 | 今日工时、班次和本月合计 |
| 一键打卡 | 点 ✓ 直接记今天的默认班次，已记过不会重复记 |
| 本月工时 | 本月工时进度环，可设每月目标工时 |
| 一键记工时（列表） | 全部班次列表，点名称记今天，− / + 调整 |
| 工时看板 | 今日 / 本周 / 本月 + 加班，7 天柱状图 |
| 工资预估 | 本月预计工资、加班拆分、发薪日进度 |
| 出勤日历 | 本月热力图，深浅表示工时，小点表示有备注 |
| 班次快捷 | 最多 4 个班次一键记，显示自动模式状态 |
| 玻璃大卡片 | 跟随主题色和背景图：今日工时、备注、快捷按钮 |

### 外观与个性化
- **液态玻璃界面**：彩色流体背景上的玻璃卡片、导航栏和弹层，带边缘折射、高光和色散效果。Android 13 及以上显示完整的 AGSL 液态玻璃折射，Android 12 为模糊玻璃，更早的系统为半透明底。
- **外观模式**：浅色 / 暗黑 / 跟随系统。
- **4 款主题色**：小满、蓝紫、薄荷青、橙粉。
- **模块透明度**：调节玻璃卡片的通透程度。
- **自定义背景图**：从相册选择背景，可调节背景变暗和背景模糊。
- **字体大小**：标准 / 大。
- **昵称与头像**：可设置昵称，头像支持裁剪和缩放。
- **语言**：简体中文 / English / 跟随系统。

## 🔒 权限说明

App **不申请网络权限**。声明的权限仅用于本地功能：

| 权限 | 用途 |
|---|---|
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | 每天 23:59:59 准点自动记工时 |
| `RECEIVE_BOOT_COMPLETED` | 手机重启后重新安排自动记工时 |

## ⬇️ 下载

已签名的安装包发布在 [GitHub Releases](https://github.com/hack95VIP/xiaoman-hours/releases)。

- 当前版本：**v2.0.1**（versionCode 24），包名 `com.tong.workhours`。
- 系统要求：Android 7.0（API 24）及以上。
- 每个 Release 附带 `SHA256SUMS.txt`，可用于校验下载文件是否完整。
- 已安装旧版小满记工的用户，只要签名相同即可直接覆盖安装升级，记录会保留。

## 🛠 从源码构建

需要：JDK 17、Android SDK（compileSdk 36，build-tools 36）。Gradle 由仓库自带的 wrapper 提供（8.14.3）。

```bash
git clone https://github.com/hack95VIP/xiaoman-hours.git
cd xiaoman-hours

# 告诉 Gradle Android SDK 在哪（任选其一）
export ANDROID_HOME=/path/to/android-sdk
# 或者新建 local.properties：sdk.dir=/path/to/android-sdk   （该文件已被 .gitignore 忽略）

./gradlew assembleDebug      # 调试包：app/build/outputs/apk/debug/
./gradlew assembleRelease    # 发布包：没有签名配置时是未签名的 APK
```

### 可选：给发布包签名

签名信息不在仓库里。在仓库根目录新建 `signing.properties`（已被 .gitignore 忽略；也可以用环境变量 `XM_SIGNING` 指向任意路径）：

```properties
storeFile=/path/to/your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

再执行 `./gradlew assembleRelease`。自己签名的包与官方发布的包签名不同，不能互相覆盖安装。

## 🧩 技术栈

- 语言：Kotlin（JVM 17）
- UI：Jetpack Compose + Kyant0/AndroidLiquidGlass（AGSL 液态玻璃效果）
- 最低系统：Android 7.0（API 24），目标 API 35
- 构建：Gradle 8.14.3 + Android Gradle Plugin，R8 代码压缩与资源收缩

## 📦 第三方库

- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（`io.github.kyant0:backdrop:1.0.6`、`io.github.kyant0:shapes:1.2.0`）：AGSL 液态玻璃效果，Apache-2.0。
- AndroidX / Jetpack Compose：Apache-2.0。

详见 [NOTICE](NOTICE)。

## 📄 许可证

本项目基于 [Apache License 2.0](LICENSE) 开源，Copyright 2026 hack95VIP。
