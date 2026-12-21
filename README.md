# 小满记工 · Xiaoman Hours

一键记工时、算加班、估工资的 Android 小工具。本地优先，**完全免费、完全开源**（Apache-2.0）。

> A free, open-source, offline-first work-hours tracker for Android (Jetpack Compose, liquid-glass UI). No ads, no tracking, no in-app purchases, no INTERNET permission.

## 特点

- **100% 免费**：没有会员、没有付费功能、没有数量限制，所有功能一开始就可用。
- **数据只在本机**：不申请网络权限（`INTERNET`），没有广告、统计或崩溃上报，可在「备份」中导出。
- **一键记工时**：自定义班次（上下班时间、扣餐、加减时），点 ✓ 记今天，已记过不会重复记。
- **自动记工时**：把一个班次设为「自动」，每天 23:59:59 自动按该班次记当天工时（当天已手动记录的不会被覆盖）。
- **日历与统计**：月历、出勤热力、本周 / 本月统计、加班。
- **工资计算器**：按时薪、平日 / 周末 / 节假日加班倍率估算本月工资。
- **导入导出**：JSON 备份 / 恢复，CSV 导出，分享海报。
- **桌面组件**：9 款（今日工时、一键打卡、本月工时、一键记工时列表、工时看板、工资预估、出勤日历、班次快捷、玻璃大卡片）。
- **外观**：深色 / 浅色 / 跟随系统、4 款主题色、模块透明度、自定义背景图、中文 / English。Android 13+ 有 AGSL 液态玻璃折射，Android 12 为模糊，更早系统为半透明底。

## 构建

需要：JDK 17、Android SDK（compileSdk 36，build-tools 36）。Gradle 由仓库自带的 wrapper 提供（8.14.3）。

```bash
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

## 第三方库

- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（`io.github.kyant0:backdrop:1.0.6`、`io.github.kyant0:shapes:1.2.0`）：AGSL 液态玻璃效果，Apache-2.0。
- AndroidX / Jetpack Compose：Apache-2.0。

详见 [NOTICE](NOTICE)。

## 许可证

[Apache License 2.0](LICENSE)
