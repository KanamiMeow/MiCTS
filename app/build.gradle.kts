import com.android.build.api.variant.impl.VariantOutputImpl
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val privateSigning = Properties().apply {
    val file = rootProject.file(".signing/release.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
fun signingValue(name: String): String? =
    providers.gradleProperty(name).orNull ?: privateSigning.getProperty(name)
val signingNames = listOf("androidStoreFile", "androidStorePassword", "androidKeyAlias", "androidKeyPassword")
val hasReleaseSigning = signingNames.all { !signingValue(it).isNullOrBlank() }

android {
    namespace = "com.parallelc.micts"
    compileSdk = 36
    ndkVersion = "26.2.11394342"

    defaultConfig {
        minSdk = 28
        targetSdk = 36
        versionCode = 68
        versionName = "2.7.1-beta1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        externalNativeBuild {
            cmake {
                targets += "micts_hyos_lsp"
                // The payload is arm64 only. Restrict the native build, not
                // the APK — that would strip the dependencies' own libraries
                // from 32-bit devices, which still use the Java trigger paths.
                abiFilters += "arm64-v8a"
            }
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(signingValue("androidStoreFile")!!)
                storePassword = signingValue("androidStorePassword")
                keyAlias = signingValue("androidKeyAlias")
                keyPassword = signingValue("androidKeyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    flavorDimensions += "app"

    productFlavors {
        create("MiCTS") {
            dimension = "app"
            applicationId = "com.parallelc.micts"
            buildConfigField("String", "APP_NAME", "\"MiCTS\"")
        }

        create("VISTrigger") {
            dimension = "app"
            applicationId = "com.parallelc.vistrigger"
            resValue("string", "app_name", "VISTrigger")
            resValue("string", "tile_label", "VIS")
            resValue("string", "xposed_description", "Trigger Voice Interaction Service on any Android 9–17 device")
            buildConfigField("String", "APP_NAME", "\"VISTrigger\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    externalNativeBuild {
        cmake {
            path = rootProject.file("native/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        // LSPosed maps the entry straight out of the APK: keep it uncompressed.
        jniLibs.useLegacyPackaging = false
        resources.merges += "META-INF/xposed/*"
    }
}

// Never silently publish an APK signed with a disposable debug key.
tasks.configureEach {
    if (name.matches(Regex("assemble.*Release"))) {
        doFirst {
            check(hasReleaseSigning) { "Release signing is required; configure .signing/release.properties or Gradle signing properties." }
        }
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            require(output is VariantOutputImpl)

            val vName = output.versionName.get()
            val vCode = output.versionCode.get()

            output.outputFileName.set("MiCTS_${vName}_${vCode}_${variant.name}.apk")
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.material)
    implementation(libs.material3)
    implementation(libs.animation.core.android)
    implementation(libs.animation.android)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.accompanist.drawablepainter)
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)
    implementation(libs.hiddenapibypass)
    testImplementation("junit:junit:4.13.2")
    testImplementation(libs.libxposed.api)
}
