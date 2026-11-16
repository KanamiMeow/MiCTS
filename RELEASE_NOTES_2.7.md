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
