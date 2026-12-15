# 塔克斯吉他谱编辑器（TuxGuitar）浩科优化版 · Haoke Edition

> **当前正式版本 / Current Release**: `2.1.1-haoke.1`（`versionCode: 26121503`）  
> **上游基线 / Upstream Baseline**: [helge17/tuxguitar](https://github.com/helge17/tuxguitar) `2.1.1`  
> **开源许可证 / License**: GNU Lesser General Public License v2.1 only (`LGPL-2.1-only`)，详见 [docs/LICENSE](docs/LICENSE)  
> **三端安装包公开下载页 / Official Haoke Download Page**: [https://www.haoke.org/software/b2a9469761dae069](https://www.haoke.org/software/b2a9469761dae069)

---

## 中文说明

### 项目简介

**塔克斯吉他谱编辑器（TuxGuitar）浩科优化版**基于开源跨平台多轨吉他六线谱与乐谱编辑器 [TuxGuitar](https://www.tuxguitar.app/) `2.1.1` 构建，完整保留上游免费开源、离线可用、多轨编配、Guitar Pro / MIDI 读写与内置 Gervill 音色回放等核心能力，并针对 **Android、Windows（x64）与 macOS（Apple Silicon arm64 / Intel x64）** 进行了统一视觉重塑、中文本地化打磨、原生安装包封装与签名更新通知接入。

### 本版核心改动（`2.1.1-haoke.1`）

1. **三端统一「原木制琴坊质感（Style D）」视觉与定制图标**
   - 定制全新原木制琴坊应用图标（深松林绿 `#1E4D3B`、云杉木吉他拨片共鸣箱、深玫瑰木指板与黄铜品丝），同步替换 Android 自适应图标、Windows `.ico`、macOS `.icns`、皮肤图标与启动图。
   - 桌面与移动端默认乐谱画布采用护眼浅云杉暖白 `#F4F0E8`、深胡桃墨黑音符与复古黄铜拍位高亮，并新增「夜间护眼深色谱面（`#1E2127`）」一键切换（导出 PDF / 打印仍保持纯白底黑字）。
2. **Android 端界面与练琴交互重塑**
   - 深松林绿顶栏实时联动曲名与音轨信息、黄铜圆形播放键与速度胶囊；下方常驻浅暖沙练琴条，支持 `50% / 75% / 90% / 100%` 快捷倍速、`A/B` 段落循环、节拍器独立音量调节、深浅谱面切换与沉浸看谱模式。
   - 全新深玫瑰木 5×2 品位指板键盘（黄铜品丝 + 贝母品记 + 6 项时值键与操作条），统一治理和弦指法弹窗、侧边抽屉、溢出菜单、设置页与 Android 17 Edge-to-Edge 底部手势栏融色。
3. **Windows 与 macOS 原生封装与体验优化**
   - **Windows x64**：新增可复用 Inno Setup 6 安装脚本（`desktop/build-scripts/tuxguitar-windows-swt-x86_64/installer/tuxguitar-haoke-setup.iss`），内置 `jlink` 精简 JRE 21、支持中英文安装向导与可选吉他谱文件关联、卸载保留 `%APPDATA%\tuxguitar` 用户配置。
   - **macOS 原生双架构（arm64 & x64）**：新增原生 Mach-O C 启动器（进程内 `JLI_Launch`、支持系统代理感知与 HiDPI Retina 声明）、按 Apple 规范将内置 Adoptium Temurin JRE 21 置于 `Contents/PlugIns/temurin-21.jre`，并通过可复用脚本（`desktop/build-scripts/tuxguitar-macosx-swt-cocoa/package-macos-dmg.sh`）生成独立 `arm64` 与 `x64` UDZO 拖拽安装镜像，修复内置示范谱与文档符号链接问题。
4. **跨平台 Ed25519 签名更新通知**
   - 在共享层 `common/TuxGuitar-lib` 实现零依赖 RFC 8032 纯 Java `TGEd25519Verifier` 与 `TGHaokeUpdateClient`，固定信任浩科工具站 Ed25519 公钥（`haoke-updates-000ef7a45a5a58d5`），校验签名、身份、有效期、版本号防回滚与 `https://haoke.org` 链接白名单；仅提供更新提示并由用户在浏览器打开版本页，绝不后台静默下载或执行安装包。

### 正式版安装包核验信息（`2.1.1-haoke.1`）

安装包统一由 [浩科工具站软件详情页](https://www.haoke.org/software/b2a9469761dae069) 获取；以下为本源码版本对应的 4 份正式安装包校验值：

| 平台 | 文件名 | 大小 | SHA-256 | 系统要求与签名身份 |
| --- | --- | ---: | --- | --- |
| Android | `塔克斯吉他谱编辑器_2.1.1-haoke.1_Android.apk` | 17,881,458 B | `d4fbf22fbd9b181fe543a2545a49810140664ae1735c3ec70b02c81c1ba24c87` | Android 7.0+ (API 24+)，`app.tuxguitar.android.application`，独立 RSA-4096 签名（证书 SHA-256 `343feffb518dd1a1ff4dbb6662f73cbf11dfd86335b8ac421df5223194744024`） |
| Windows x64 | `塔克斯吉他谱编辑器_2.1.1-haoke.1_Windows_x64_Setup.exe` | 111,197,840 B | `73788bffed0d7c4f065b0613d5a19589173d2d9e8d02eed684a7be3e5e66fc03` | Windows 10/11 64 位（`x64`），`app.tuxguitar.windows`，Authenticode `CN=Haoke Tools` + DigiCert RFC 3161 时间戳签名（证书 SHA-256 `7b901b9abb66eb94a376de231ba1df28d421cbec23e7f129923de66826591620`） |
| macOS (Apple Silicon) | `塔克斯吉他谱编辑器_2.1.1-haoke.1_macOS_arm64.dmg` | 130,483,865 B | `607164d54fe42549d6534cc983a19e84d174585670640ead14fb18f777d2fb02` | macOS 12.0+（`arm64`），Bundle ID `app.tuxguitar`，原生自底向上 ad-hoc 签名（`codesign --verify --deep --strict` 通过，无 Apple Developer ID 公证） |
| macOS (Intel) | `塔克斯吉他谱编辑器_2.1.1-haoke.1_macOS_x64.dmg` | 124,479,823 B | `6fb913b9ea4012d3189c6ae1532a0df3f905b932d01ad7150b35c163ba174f14` | macOS 12.0+（`x64`），Bundle ID `app.tuxguitar`，原生自底向上 ad-hoc 签名（`codesign --verify --deep --strict` 通过，无 Apple Developer ID 公证） |

### 验证记录与已知边界

- **Android 物理真机验收通过**：在 Android 17（SDK 37，`1080×2376 @ 480dpi`）实机完成覆盖安装、冷启动、品位录入、练琴条控制、深浅谱面切换、和弦弹窗、抽屉/菜单/设置页、沉浸看谱与更新检查全流程实测，零崩溃。
- **Windows x64 宿主机验收通过**：完成静默安装、双重 Authenticode 与时间戳验签、GUI 实机启动与静默卸载零残留验证。
- **macOS Apple Silicon (`arm64`) 真机验收通过**：在 Apple Silicon Mac 上完成双架构 Maven 全量构建与 64 项单元测试（0 失败）、挂载最终 `arm64` DMG 实机启动、原木风格图标与启动图、中文菜单栏、浅/深色谱面切换、24 品玫瑰木指板、Gervill 音频回放及 HTTPS 更新检查全流程验证；`x64` DMG 已通过三方架构校验、严格代码签名校验及本机 Rosetta 2 启动验证。
- **已知边界**：
  - `macOS Intel (x64)` 尚未在原生 Intel 芯片 Mac 物理机上实机验证（仅通过架构隔离、严格签名校验与 Apple Silicon 上的 Rosetta 2 启动验证）。
  - macOS 版采用原生 ad-hoc 代码签名，未包含 Apple Developer ID 商业公证；从外网下载首次打开若遇到系统 Gatekeeper 提示，请右键选择「打开」或在「系统设置 → 隐私与安全性」中点击「仍要打开」。

### 从源码构建

基础构建依赖（JDK 17/21、Maven 3.3+、对应平台 Eclipse SWT 4.37）见 [INSTALL.md](INSTALL.md)。浩科优化版各端构建入口：

- **Android**：进入 `android/build-scripts/tuxguitar-android`，配置环境变量 `TG_RELEASE_STORE_FILE` / `TG_RELEASE_STORE_PASSWORD` / `TG_RELEASE_KEY_ALIAS` / `TG_RELEASE_KEY_PASSWORD` 后运行 `./gradlew :apk:assembleRelease`（不配签名环境变量则生成未签名 release/debug APK）。
- **Windows x64**：在 `desktop/build-scripts/tuxguitar-windows-swt-x86_64` 执行 Maven 构建后，使用 Inno Setup 6 编译 `desktop/build-scripts/tuxguitar-windows-swt-x86_64/installer/tuxguitar-haoke-setup.iss`。
- **macOS (`arm64` / `x64`)**：在 macOS 环境下安装 JDK 21、Maven 与对应架构 SWT 4.37，运行 `desktop/build-scripts/tuxguitar-macosx-swt-cocoa/package-macos-dmg.sh` 即可构建并打包对应架构原生 `.dmg`。

---

## English Overview

### About This Edition

**TuxGuitar Haoke Edition (`2.1.1-haoke.1`)** is a cross-platform corresponding-source release derived from upstream [helge17/tuxguitar](https://github.com/helge17/tuxguitar) `2.1.1` under **LGPL-2.1-only**. It preserves TuxGuitar's free, open-source, offline-first multitrack tablature/score editing, Guitar Pro / MIDI import-export, and Gervill MIDI synthesis, while delivering unified visual polish, native packaging, and signed update checks across **Android**, **Windows (x64)**, and **macOS (Apple Silicon `arm64` & Intel `x64`)**.

- **Official Download Page (All Platforms)**: [https://www.haoke.org/software/b2a9469761dae069](https://www.haoke.org/software/b2a9469761dae069)
- **Upstream Project**: [https://www.tuxguitar.app/](https://www.tuxguitar.app/) · [https://github.com/helge17/tuxguitar](https://github.com/helge17/tuxguitar)

### Key Changes in `2.1.1-haoke.1`

- **Unified "Acoustic Luthier Craft (Style D)" Visual System & Custom Icon**: Deep pine green (`#1E4D3B`), warm spruce canvas (`#F4F0E8`), vintage brass accents (`#C58F36`), rosewood fretboard (`#2C211D`), plus a one-click dark eye-care score canvas (`#1E2127`) while keeping white-paper printing/PDF export intact.
- **Android UI & Practice Experience**: Redesigned top bar, persistent warm-sand practice strip (`50%/75%/90%/100%` speed presets, `A/B` loop, independent metronome volume, dark canvas toggle, immersive reading mode), rosewood 5×2 fretboard keypad with brass frets and inlays, unified chord dialog/drawer/settings styling, and Android 17 Edge-to-Edge navigation bar integration.
- **Native Desktop Packaging**:
  - **Windows x64**: Bilingual Inno Setup 6 installer (`tuxguitar-haoke-setup.iss`) with bundled `jlink` JRE 21, optional file associations, and non-destructive uninstall preserving `%APPDATA%\tuxguitar`.
  - **macOS (`arm64` & `x64`)**: Native Mach-O C launcher using in-process `JLI_Launch` (with system proxy awareness and Retina `NSHighResolutionCapable`), Apple-compliant nested `Contents/PlugIns/temurin-21.jre`, dereferenced demo song and docs, and reusable UDZO DMG packaging (`package-macos-dmg.sh`).
- **Ed25519 Signed Update Notifications**: Zero-dependency RFC 8032 pure-Java `TGEd25519Verifier` and `TGHaokeUpdateClient` pinned to `https://www.haoke.org` (`haoke-updates-000ef7a45a5a58d5`). Verifies signature, identity, expiry, monotonic revision anti-rollback, and `https://haoke.org` URL allowlist; never auto-downloads or executes installers.

### Verification & Known Limitations

- **Verified**: Android physical device (Android 17 / API 37) end-to-end UI & update check PASS; Windows x64 installer/Authenticode signature/GUI/uninstall E2E PASS; macOS Apple Silicon (`arm64`) native build (64 unit tests, 0 failures), strict `codesign`, real Mac E2E (UI, dark canvas, 24-fret board, Gervill playback, HTTPS update check) PASS; macOS `x64` architecture isolation, strict `codesign`, and Rosetta 2 launch PASS.
- **Limitations**: Native Intel Mac hardware testing for the `x64` DMG has not been performed (Rosetta 2 launch verified only). macOS builds use bottom-up ad-hoc signing without Apple Developer ID notarization; Gatekeeper may require right-click → Open or System Settings → Privacy & Security → Open Anyway on first launch after internet download.

### Build from Source

See [INSTALL.md](INSTALL.md) for upstream JDK 17+/21, Maven 3.3+, and Eclipse SWT 4.37 prerequisites, plus the Haoke build scripts under `android/build-scripts/tuxguitar-android`, `desktop/build-scripts/tuxguitar-windows-swt-x86_64/installer/`, and `desktop/build-scripts/tuxguitar-macosx-swt-cocoa/package-macos-dmg.sh`.

---

## License & Third-Party Attribution

TuxGuitar and this Haoke Edition are released under the **GNU Lesser General Public License v2.1 (`LGPL-2.1-only`)**. See [docs/LICENSE](docs/LICENSE) for the full license text and [docs/AUTHORS](docs/AUTHORS) / [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md) for upstream contributors.

Upstream copyright notices retained:

```text
Copyright (C) 2005-2022 Julián Casadesús
              2023-2025 guiv42, helge17
```

Third-party components included/used by upstream TuxGuitar retain their own licenses:

- Eclipse SWT (Standard Widget Toolkit): https://www.eclipse.org/swt/
- OpenJFX / JavaFX: https://openjfx.io/
- Gervill (Java Software Synthesizer)
- iText (PDF library): https://itextpdf.com/
- Magic Sound Font v2.0 — Contributed by Dennis Deutschmann
- Noto Sans SC (SIL OFL 1.1) for rendered desktop branding artwork
