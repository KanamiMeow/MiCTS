package com.parallelc.micts

import android.content.Context
import android.os.Build
import android.util.Log
import com.parallelc.micts.config.TriggerService
import com.parallelc.micts.config.XposedConfig.CONFIG_NAME
import com.parallelc.micts.config.XposedConfig.DEFAULT_CONFIG
import com.parallelc.micts.config.XposedConfig.KEY_DEVICE_SPOOF
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_BOARD
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_BRAND
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_DEVICE
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_FINGERPRINT
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_HARDWARE
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_MANUFACTURER
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_MODEL
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_PRODUCT
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_SOC_MANUFACTURER
import com.parallelc.micts.config.XposedConfig.KEY_SPOOF_SOC_MODEL
import com.parallelc.micts.hooker.CircleToSearchHooker
import com.parallelc.micts.hooker.CSMSHooker
import com.parallelc.micts.hooker.InvokeOmniHooker
import com.parallelc.micts.hooker.LongPressHomeHooker
import com.parallelc.micts.hooker.NativeLauncherTriggerHooker
import com.parallelc.micts.hooker.NavBarActionsConfigHooker
import com.parallelc.micts.hooker.NavBarEventHelperHooker
import com.parallelc.micts.hooker.NavStubGestureEventManagerHooker
import com.parallelc.micts.hooker.NavStubViewHooker
import com.parallelc.micts.hooker.PixelFeatureHooker
import com.parallelc.micts.hooker.VIMSHooker
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import java.lang.reflect.Field

var module: ModuleMain? = null

class ModuleMain : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        module = this
    }

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        super.onSystemServerStarting(param)
        spoofLog(Log.INFO, "system server hooks starting")

        val supportsNativeLauncherTrigger =
            Build.MANUFACTURER == "Xiaomi" && NativeLauncherTriggerHooker.isSupported()

        if (BuildConfig.APP_NAME == "MiCTS") {
            if (TriggerService.getSupportedServices().contains(TriggerService.CSHelper)) {
                runCatching {
                    VIMSHooker.hook(param)
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook VIMS fail", e)
                }
            }

            if (TriggerService.getSupportedServices().contains(TriggerService.CSService)) {
                runCatching {
                    CSMSHooker.hook(param)
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook CSMS fail", e)
                }
            }
        } else if (supportsNativeLauncherTrigger) {
            // The native launcher aborts if this service was omitted at boot.
            // VISTrigger consumes its request and forwards it to VIS, so it only
            // needs the service bootstrap, not MiCTS's provider bypass hooks.
            runCatching {
                CSMSHooker.hookServiceBootstrap(param)
            }.onFailure { e ->
                log(Log.ERROR, BuildConfig.APP_NAME, "hook contextual search bootstrap fail", e)
            }
        }

        // HyperOS 4 moved the launcher gesture pipeline out of ART. Both MiCTS
        // and VISTrigger therefore bridge the native launcher request in the
        // system server; earlier releases still use the Java launcher hooks.
        if (supportsNativeLauncherTrigger) {
            runCatching {
                NativeLauncherTriggerHooker.hook(param)
            }.onFailure { e ->
                log(Log.ERROR, BuildConfig.APP_NAME, "hook native launcher trigger fail", e)
            }
        }

        if (Build.MANUFACTURER == "Xiaomi") {
            runCatching {
                LongPressHomeHooker.hook(param)
            }.onFailure { e ->
                log(Log.ERROR, "MiCTS", "hook LongPressHome fail", e)
            }
        }
    }

    override fun onPackageReady(param: PackageReadyParam) {
        super.onPackageReady(param)
        if (!param.isFirstPackage) return

        val prefs = getRemotePreferences(CONFIG_NAME)

        when (param.packageName) {
            "com.miui.home", "com.mi.android.globallauncher" -> {
                val skipHookTouch = runCatching {
                    NavStubGestureEventManagerHooker.hook(param)
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook NavStubGestureEventManager fail", e)
                }.recoverCatching {
                    val circleToSearchHelper = param.classLoader.loadClass("com.miui.home.recents.cts.CircleToSearchHelper")
                    hook(
                        circleToSearchHelper.getDeclaredMethod("invokeOmni", Context::class.java, Int::class.java, Int::class.java)
                    ).intercept(InvokeOmniHooker())
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook CircleToSearchHelper fail", e)
                }.recoverCatching {
                    NavBarEventHelperHooker.hook(param)
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook NavBarEventHelper fail", e)
                }.isSuccess

                runCatching {
                    NavStubViewHooker.hook(param, skipHookTouch)
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook NavStubView fail", e)
                }
            }
            "com.google.android.googlequicksearchbox" -> {
                if (!prefs.getBoolean(KEY_DEVICE_SPOOF, DEFAULT_CONFIG[KEY_DEVICE_SPOOF] as Boolean)) {
                    spoofLog(Log.INFO, "device spoof skipped: disabled")
                    return
                }
                val buildClass = param.classLoader.loadClass("android.os.Build")
                spoofLog(Log.INFO, "device spoof start in ${param.packageName}")
                listOf(
                    "MANUFACTURER" to KEY_SPOOF_MANUFACTURER,
                    "BRAND" to KEY_SPOOF_BRAND,
                    "MODEL" to KEY_SPOOF_MODEL,
                    "DEVICE" to KEY_SPOOF_DEVICE,
                    "PRODUCT" to KEY_SPOOF_PRODUCT,
                    "BOARD" to KEY_SPOOF_BOARD,
                    "HARDWARE" to KEY_SPOOF_HARDWARE,
                    "SOC_MANUFACTURER" to KEY_SPOOF_SOC_MANUFACTURER,
                    "SOC_MODEL" to KEY_SPOOF_SOC_MODEL,
                    "FINGERPRINT" to KEY_SPOOF_FINGERPRINT,
                ).forEach { (fieldName, key) ->
                    spoofBuildField(buildClass, fieldName, prefs.getString(key, DEFAULT_CONFIG[key] as String))
                }
                PixelFeatureHooker.hook(param)
                CircleToSearchHooker.hook(param)
            }
            "com.android.systemui" -> {
                if (Build.MANUFACTURER != "meizu") return
                runCatching {
                    NavBarActionsConfigHooker.hook(param)
                }.onFailure { e ->
                    log(Log.ERROR, "MiCTS", "hook NavBarActionsConfig fail", e)
                }
            }
        }
    }

    private fun spoofBuildField(buildClass: Class<*>, fieldName: String, value: String?) {
        if (value == null) {
            spoofLog(Log.WARN, "device spoof $fieldName skipped: no configured value")
            return
        }
        // 旧系统没有 Build.SOC_* 等字段，缺失时静默跳过，不算失败。
        val field = runCatching { buildClass.getDeclaredField(fieldName) }.getOrElse { e ->
            if (e is NoSuchFieldException) {
                spoofLog(Log.INFO, "device spoof $fieldName skipped: field not present on this ROM")
            } else {
                spoofLog(Log.ERROR, "device spoof $fieldName to $value fail", e)
            }
            return
        }
        runCatching {
            field.isAccessible = true
            val before = field.get(null) as? String
            try {
                field.set(null, value)
            } catch (e: IllegalAccessException) {
                // Android 14 起 ART 拒绝反射写 static final 字段，退回 Unsafe 直接写静态存储区。
                spoofLog(Log.INFO, "device spoof $fieldName: final field rejected, fallback to Unsafe")
                setStaticFieldUnsafe(field, buildClass, value)
            }
            // 回读确认字段真的被改写：读回值不变说明写入被 ART 拒绝。
            val after = field.get(null) as? String
            if (after == value) {
                spoofLog(Log.INFO, "device spoof $fieldName: $before -> $after")
            } else {
                spoofLog(Log.WARN, "device spoof $fieldName not applied: expected $value, still $after")
            }
        }.onFailure { e ->
            spoofLog(Log.ERROR, "device spoof $fieldName to $value fail", e)
        }
    }

    // Android 14 起 ART 拒绝反射写 static final 字段，改用 Unsafe 按 Field.offset 写静态存储区。
    private fun setStaticFieldUnsafe(field: Field, declaringClass: Class<*>, value: Any) {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").run {
            isAccessible = true
            get(null)
        }
        val offset = Field::class.java.getDeclaredField("offset").run {
            isAccessible = true
            (get(field) as Int).toLong()
        }
        unsafeClass.getMethod("putObject", Any::class.java, Long::class.javaPrimitiveType, Any::class.java)
            .invoke(unsafe, declaringClass, offset, value)
    }

    private fun spoofLog(priority: Int, msg: String, tr: Throwable? = null) {
        if (tr == null) {
            log(priority, BuildConfig.APP_NAME, msg)
        } else {
            log(priority, BuildConfig.APP_NAME, msg, tr)
        }
        // 同时写入 logcat，便于用 adb 直接取证该功能是否生效。
        Log.println(priority, BuildConfig.APP_NAME, msg)
        if (tr != null) {
            Log.println(Log.ERROR, BuildConfig.APP_NAME, Log.getStackTraceString(tr))
        }
    }
}