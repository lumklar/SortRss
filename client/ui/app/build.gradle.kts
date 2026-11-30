import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(21)

    jvm{
    }

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    android {
        namespace = "io.github.lumklar.sortrss.client.ui.app"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        androidResources {
            enable = true
        }
    }

    // 配置源集（source sets）
    sourceSets {
        // 公共代码（所有平台共享）
        commonMain.dependencies {
            implementation(project(":client:contract:all"))
            implementation(project(":client:ui:navigation"))
            implementation(project(":client:ui:theme"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.navigation)
        }
        commonTest.dependencies {
        }
        jsMain.dependencies {
            implementation(libs.wrappers.browser)
        }
    }
}

// AGP 9 的 KMP library 插件下，预览渲染工具必须通过该配置挂到 Android classpath
dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}
