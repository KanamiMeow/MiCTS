# MiCTS 2.7 — 澎湃 OS 4 / Android 17

**只在澎湃 OS 4（Android 17）測試，其他系統相容性未知。**

這是基於 [parallelcc/MiCTS](https://github.com/parallelcc/MiCTS) 的社群修改版，非原作者官方發行。使用者已回報前一測試 APK 在澎湃 OS 4 的 Google 畫圈搜尋與小橫條喚醒正常；本次 2.7 Release 經本機建置與檢查，尚未另外取得正式 APK 的真機複驗結果。不代表所有澎湃 OS 4 機型及桌面版本都已測試。

## 更新內容

- 適配 Android 17 搜尋服務入口，修復 CSService 觸發。
- 加入澎湃 OS 4 原生桌面的小橫條長按掛鉤。
- 修復桌面程式碼頁面重新映射後長按掛鉤失效的情況。
- 適配新版 Home 按鍵規則，保留舊版觸發程式碼。
- 限定搜尋轉接的權限覆寫範圍，並在完成後恢復呼叫者身分。
- 以實際呼叫者識別桌面，避免使用者切換或重新安裝後 UID 快取過期。

## 安裝

- APK 版本：`2.7`，versionCode：`67`，套件名稱：`com.parallelc.micts`。
- **使用獨立正式簽章，不能直接覆蓋官方 APK，也不能直接覆蓋先前的 debug 測試版。** 請先記下設定，移除原版後安裝；移除應用會清除其資料。
- 後續此分支使用同一把正式金鑰簽署、且版本代碼較高的版本，才可覆蓋本版。
- 在支援原生入口及 libxposed API 101 的 LSPosed 啟用模組，勾選系統框架、系統桌面及 Google 作用域，然後重新啟動手機。
- 長按 MiCTS 圖示進入設定，選擇 `CSService`，開啟「長按小白條觸發」。Google 應用須允許背景執行。
- 小橫條原生掛鉤限 ARM64 澎湃桌面；無法識別的桌面版本會拒絕安裝掛鉤。

## 來源

- 澎湃 OS 4 原生適配：[上游 PR #183](https://github.com/parallelcc/MiCTS/pull/183)，整合至 `0524859`。
- 系統搜尋管理器入口：[上游 PR #184](https://github.com/parallelcc/MiCTS/pull/184)，`7660d6d`。
- 原生程式衍生自 [MiuiBackGestureHook](https://github.com/wxxsfxyzm/MiuiBackGestureHook)，授權及修改說明保留於 `native/`。
- 專案沿用 GPL-3.0，原始碼一併提供；簽署私鑰與密碼不包含在原始碼或發佈附件中。

---

# MiCTS 2.7 — English

**Tested on HyperOS 4 (Android 17) only. Compatibility with other systems is unknown.**

This is an independently maintained community fork of [parallelcc/MiCTS](https://github.com/parallelcc/MiCTS), not an official release by the original author. The user reports that Circle to Search and the gesture-bar long press work on HyperOS 4 with the previous test APK. The 2.7 release APK has been built and checked locally; it has not yet been separately retested on a device. This does not imply compatibility with every HyperOS 4 device or launcher version.

## Changes

- Adapt the CSService trigger to Android 17's contextual-search API.
- Add native launcher hooks for long-pressing the gesture bar on HyperOS 4.
- Restore the long-press hook after launcher code pages are remapped.
- Adapt Home-button handling to newer Xiaomi key-rule classes.
- Scope permission overrides to module-owned requests and restore the caller's Binder identity afterwards.
- Identify the actual launcher caller without relying on a cached owner-user UID.

## Installation

- Version: `2.7`; version code: `67`; package: `com.parallelc.micts`.
- **Independently release-signed. Cannot install over the official APK or the previous debug APK.** Record your settings, uninstall the existing app, then install this APK. Uninstalling removes the app's data.
- Future updates from this fork can update this release only when signed with the same release key and assigned a higher version code.
- Enable the module in an LSPosed build supporting native entries and libxposed API 101. Select System Framework, System Launcher and Google, then reboot the phone.
- Open MiCTS settings by long-pressing its app icon. Select `CSService` and enable the gesture-bar long-press trigger. Allow Google to run in the background.
- The native gesture hook targets the ARM64 HyperOS launcher. Unrecognized launcher binaries are left unmodified.

## Credits and license

Includes work from upstream [PR #183](https://github.com/parallelcc/MiCTS/pull/183) and [PR #184](https://github.com/parallelcc/MiCTS/pull/184). Native code is derived from [MiuiBackGestureHook](https://github.com/wxxsfxyzm/MiuiBackGestureHook); attribution and Apache-2.0 license text are retained in `native/`. MiCTS remains GPL-3.0. Source code is provided; private signing keys and passwords are excluded.
