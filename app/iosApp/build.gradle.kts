import buildlogic.toolchain.createAssembleXcFrameworkTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(21)

    // Compose 1.12.2 未提供 iosX64 的 klib；XCFramework 也只含 device(arm64) + simulator(arm64)
    val iosTargets = listOf(iosArm64(), iosSimulatorArm64())
    iosTargets.forEach { target ->
        target.binaries.framework {
            baseName = "SortRss"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":client:composer"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
        }
    }
}

// 发布用的 XCFramework：device(arm64) + simulator(arm64)。
// xcodebuild 只在 macOS 上存在，因此该任务只能由 macOS runner 执行。
// 任务实现在 buildSrc 的 XcFrameworkTask：用 @Inject ExecOperations 执行外部命令，
// 避免脚本中的 Exec + doFirst 闭包在 configuration cache 下捕获脚本对象（见 release iOS job）。
createAssembleXcFrameworkTask()
