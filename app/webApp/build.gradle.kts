import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// 品牌图标来自共用模块 app:brand，web 分发目录自动带上 favicon。
// 用 Provider 引用产物目录，保持配置缓存兼容。
val brandWebIcons = project(":app:brand").layout.buildDirectory.dir("icons/web")

tasks.matching { it.name in setOf("jsBrowserDistribution", "wasmJsBrowserDistribution") }.configureEach {
    dependsOn(":app:brand:generateIcons")
    // Kotlin/JS 的浏览器分发任务是 Sync，用 from 追加静态文件
    (this as org.gradle.api.tasks.Sync).from(brandWebIcons) {
        include("favicon.svg", "favicon.ico")
    }
}

kotlin {
    // 配置 Kotlin/JS target
    js {
        // 以浏览器为目标环境
        browser()
        // 明确告诉编译器，需要生成可执行的 .js 文件
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    // 配置 Kotlin/Wasm target
    wasmJs {
        // 浏览器配置
        browser()
        // 明确告诉编译器，需要生成可执行文件
        binaries.executable()
    }

    // 配置源集（source sets）
    sourceSets {
        // 公共代码（所有平台共享）
        commonMain.dependencies {
            implementation(project(":client:composer"))
            implementation(libs.compose.ui)
        }
        commonTest.dependencies {
        }
    }
}
