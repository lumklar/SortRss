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
val deviceFramework = layout.buildDirectory.dir("bin/iosArm64/releaseFramework/SortRss.framework")
val simulatorFramework = layout.buildDirectory.dir("bin/iosSimulatorArm64/releaseFramework/SortRss.framework")
val xcFramework = layout.buildDirectory.dir("xcframework/SortRss.xcframework")

tasks.register<Exec>("assembleReleaseXCFramework") {
    group = "release"
    description = "构建 iOS Release framework 并用 xcodebuild 合成 SortRss.xcframework"
    dependsOn("linkReleaseFrameworkIosArm64", "linkReleaseFrameworkIosSimulatorArm64")

    inputs.dir(deviceFramework)
    inputs.dir(simulatorFramework)
    outputs.dir(xcFramework)

    doFirst {
        xcFramework.get().asFile.deleteRecursively()
    }

    commandLine(
        "xcodebuild", "-create-xcframework",
        "-framework", deviceFramework.get().asFile.absolutePath,
        "-framework", simulatorFramework.get().asFile.absolutePath,
        "-output", xcFramework.get().asFile.absolutePath
    )
}
