# 澎湃 OS 4 / Android 17 適配

## 修改

- 整合 MiCTS 上游 PR #183（截至 `0524859`）：以 LSPosed 原生入口處理小橫條長按，並在系統服務轉接至使用者選定的搜尋服務。包含桌面程式碼頁面被重新映射後重新安裝掛鉤的修正。
- 採用 PR #184（`7660d6d`）的系統 `ContextualSearchManager` 包裝入口，讓 Android 15–17 由系統處理 Binder 參數差異。
- 權限與 Google 搜尋服務覆寫限制在模組自身呼叫的執行緒內；其他呼叫維持系統行為。
- 以實際呼叫者 UID 查詢桌面套件，支援其他使用者且避免快取 UID 過期。
- 搜尋轉接完成或失敗時恢復 Binder 呼叫者身分。
- 適配新版 Home 鍵規則類別，保留舊版 Java 手勢掛鉤。

原生手勢掛鉤目前限 ARM64 澎湃原生桌面程序，無法識別的桌面二進位會拒絕安裝掛鉤。各桌面版本仍需實機驗證，建置成功不代表所有機型均可喚醒。

## 安裝與設定

1. 安裝 Google 應用，允許自啟動與背景執行。
2. 安裝測試 APK，在支援原生入口及 libxposed API 101 的 LSPosed 中啟用模組。
3. 勾選「系統框架」、「系統桌面」及 Google 作用域，重新啟動手機。單純重啟桌面可能不會重新載入原生 spawner 中的模組。
4. 長按 MiCTS 圖示進入設定，系統觸發服務選 `CSService`，開啟「長按小白條觸發」。
5. 若 Google 阻擋機型，可開啟 Google 機型偽裝並強制停止後重新開啟 Google。

2.7 正式版使用獨立簽章，無法覆蓋官方 APK 或先前 debug 測試版；請先記下設定，再移除原版後安裝。簽署私鑰與密碼僅保留於本機已排除上傳的 `.signing/`，未包含在原始碼壓縮檔中。後續維護者必須備份同一把金鑰，才能發佈可覆蓋本版的更新。

## 真機驗收

使用者已回報前一測試 APK 在澎湃 OS 4（Android 17）的畫圈搜尋及小橫條喚醒正常，其他系統未知。此回報不等於所有機型或本次 2.7 Release 都已完成真機驗證。

前次本機驗證：MiCTS / VISTrigger Debug 建置成功；兩個版本各 2 項權限範圍測試通過；兩個 APK 的簽章、16KB ZIP 對齊、ARM64 原生入口及 ELF 載入區段對齊檢查通過。以下為後續完整驗收項目。

- 分別從 MiCTS 圖示與快捷磁貼啟動，應開啟 Google 畫圈搜尋。
- 在桌面及其他應用中長按小橫條，確認每次只喚醒一次；上滑回桌面及最近任務仍正常。
- 關閉長按開關後應不再由小橫條喚醒；開啟及關閉震動各測一次。
- 鎖屏再解鎖、待機、重啟桌面及重啟手機後重測，檢查掛鉤是否持續有效。
- 若有第二使用者，在該使用者環境中重測。
- 若失敗，記錄機型、完整 OS 版本、桌面版本、LSPosed 版本及 Google 版本，並擷取包含 `MiCTS`、`MiCTSNative`、`MiCTSNativeGuard` 的開機與觸發日誌。

## 建置

保留上游 compileSdk / targetSdk 36；執行時相容性由反射與原生掛鉤處理，不必為此改變目標 SDK 行為。

使用專案 Gradle wrapper，JDK 17 工具鏈、SDK Platform 36、Build Tools 36.0.0、NDK 26.2.11394342、CMake 3.22.1：

```powershell
.\gradlew.bat :app:assembleMiCTSDebug :app:assembleVISTriggerDebug
```

正式版需設定 `.signing/release.properties` 或對應 Gradle 屬性：`androidStoreFile`、`androidStorePassword`、`androidKeyAlias`、`androidKeyPassword`，再執行 `:app:assembleMiCTSRelease`。缺少簽署設定時拒絕組裝正式 APK，不會自動使用 debug 簽章。

## 來源及授權

- https://github.com/parallelcc/MiCTS/pull/183
- https://github.com/parallelcc/MiCTS/pull/184
- 原生程式衍生自 https://github.com/wxxsfxyzm/MiuiBackGestureHook ，Apache-2.0 授權及修改說明保留於 `native/`。
- MiCTS 原有 GPL-3.0 授權保留於 `LICENSE`。
