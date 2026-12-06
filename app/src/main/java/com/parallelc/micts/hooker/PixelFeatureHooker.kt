package com.parallelc.micts.hooker

import android.util.Log
import com.parallelc.micts.module
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.util.Collections

/**
 * 让 Google 应用把当前设备当作 Pixel：这些特性标志来自设备权限声明，
 * 光改 Build 字段无法影响，只能在进程内把查询结果改写为 true。
 */
class PixelFeatureHooker {
    companion object {
        private const val TAG = "MiCTS"
        private const val PIXEL_FEATURE_PREFIX = "com.google.android.feature.PIXEL_"
        private const val GEMINI_FEATURE = "com.google.android.feature.GEMINI_INTELLIGENCE_EXPERIENCE"

        private val logged = Collections.synchronizedSet(HashSet<String>())

        fun hook(param: PackageReadyParam) {
            val packageManager = param.classLoader.loadClass("android.app.ApplicationPackageManager")
            packageManager.declaredMethods.filter { method ->
                method.name == "hasSystemFeature" &&
                    method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes.firstOrNull() == String::class.java
            }.forEach { method ->
                runCatching {
                    module!!.hook(method).intercept(HasPixelFeatureHooker())
                }.onFailure { e ->
                    log(Log.ERROR, "hook hasSystemFeature fail", e)
                }
            }
        }

        fun isPixelFeature(name: String): Boolean {
            return name.startsWith(PIXEL_FEATURE_PREFIX) || name == GEMINI_FEATURE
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

    class HasPixelFeatureHooker : Hooker {
        override fun intercept(chain: Chain): Any? {
            val name = chain.args.firstOrNull() as? String
            if (name != null && isPixelFeature(name)) {
                logOnce("pixel feature $name -> true")
                return true
            }
            return chain.proceed()
        }
    }
}
