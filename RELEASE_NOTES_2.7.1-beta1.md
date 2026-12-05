# MiCTS 2.7.1-beta1

**測試版：新版桌面喚醒仍需真機驗證，其他系統相容性未知。**

- 整合 iamqwert 的 [PR #1](https://github.com/KanamiMeow/MiCTS/pull/1)（`3208b023`），加入桌面 8.01.03.308 以後的長按閉包辨識與 external completion 處理。
- 保留既有 legacy / captured completion 兩種舊桌面辨識與喚醒路徑。
- 上滑回桌面或最近任務時不觸發搜尋；未知或不明確的指令匹配仍拒絕掛鉤。
- 本機 Release 編譯、4 項權限範圍測試、新舊三種指令版面的解析及錯誤匯入／多重匹配／損壞指令／非可執行區段拒絕測試通過。解析測試在 64 位 WebAssembly 中執行實際 C++ 辨識器，不等同 Android 真機手勢測試。
- PR 作者回報桌面 8.01.03.311 及舊版 8.01.02.9248 的解析正常；本次 APK 尚未取得真機喚醒結果。

版本代碼 `68`，套件名稱 `com.parallelc.micts`，沿用本分支 2.7 的獨立簽章，可覆蓋安裝本分支的 2.7；不能覆蓋官方原版或早期 debug APK。安裝後重新啟動手機，在 MiCTS 設定選 `CSService` 並開啟長按小白條。

APK 和完整原始碼一起提供，沿用 GPL-3.0；私鑰、密碼及個人登入資訊均排除。

---

# English

**Pre-release: on-device gesture activation on the new launcher still needs verification. Compatibility with other systems is unknown.**

- Integrates iamqwert's [PR #1](https://github.com/KanamiMeow/MiCTS/pull/1), commit `3208b023`, for the external-completion closure layout in launcher 8.01.03.308 and later.
- Preserves both existing legacy and captured-completion launcher paths.
- Keeps upward Home/Recents swipes from invoking search and rejects unknown or ambiguous binary matches.
- Local release build, 4 permission-scope tests, all three instruction layouts, and rejection tests for wrong imports, ambiguous matches, damaged code and non-executable segments passed. The actual C++ resolver was tested under 64-bit WebAssembly; this does not replace Android device gesture testing.
- The PR author reports successful resolution on launchers 8.01.03.311 and 8.01.02.9248. This APK has not yet been verified on a device.

Version code `68`, package `com.parallelc.micts`. Signed with the same independent release key as this fork's 2.7, so it can update this fork's 2.7 in place. It cannot update the official APK or earlier debug builds. Reboot after installation, select `CSService` and enable the gesture-bar long-press trigger.

Full GPL-3.0 source is included; signing secrets and personal credentials are excluded.
