package com.parallelc.micts.hooker

import android.util.Log
import com.parallelc.micts.module
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.reflect.Method
import java.util.Collections

/**
 * 解除 Google 应用对圈定即搜（Circle to Search，内部代号 Robin/Omnient）的入口门控。
 * 不是 Pixel 设备时该判定会以 "no invocation type" 为由拒绝启动 CTS。
 */
class CircleToSearchHooker {
    companion object {
        private const val TAG = "MiCTS"

        // Omnient 可用性判定：b = isOmnientAvailable(), a = 异步版本
        private const val OMNIENT_AVAILABILITY_CHECKER = "dkla"

        private val logged = Collections.synchronizedSet(HashSet<String>())

        fun hook(param: PackageReadyParam) {
            val omnientChecker = runCatching {
                param.classLoader.loadClass(OMNIENT_AVAILABILITY_CHECKER)
            }.getOrElse { e ->
                log(Log.WARN, "cts hook: OmnientAvailabilityChecker not found (${e.message})")
                return
            }
            omnientChecker.declaredMethods.filter { method ->
                (method.name == "b" && method.parameterTypes.isEmpty()) ||
                    (method.name == "a" && method.parameterTypes.size == 2 &&
                        method.parameterTypes[0] == Boolean::class.javaPrimitiveType)
            }.forEach { method ->
                hookMethod(method, "cts hook OmnientAvailability.${method.name}")
            }
        }

        private fun hookMethod(method: Method, name: String) {
            runCatching {
                module!!.hook(method).intercept(ForceTrueHooker(name))
            }.onFailure { e ->
                log(Log.ERROR, "hook $name fail", e)
            }
        }

        fun log(priority: Int, msg: String, tr: Throwable? = null) {
            if (tr == null) {
                module!!.log(priority, TAG, msg)
            } else {
                module!!.log(priority, TAG, msg, tr)
            }
            Log.println(priority, TAG, msg)
        }

        fun logOnce(msg: String) {
            if (logged.add(msg)) log(Log.INFO, msg)
        }
    }

    class ForceTrueHooker(private val name: String) : Hooker {
        override fun intercept(chain: Chain): Any? {
            logOnce("$name -> true")
            return true
        }
    }
}
