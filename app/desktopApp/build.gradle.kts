import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import buildlogic.release.ReleaseNames

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":client:composer"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}
// 安装包图标来自共用品牌模块 app:brand；各平台只吃自己认的格式。
// 用 Provider 引用产物，保持配置缓存兼容；打包任务前先生成图标。
val brandDesktopIcons = project(":app:brand").layout.buildDirectory.dir("icons/desktop")
tasks.matching {
    it.name.startsWith("package") || it.name.contains("Distribution") || it.name.contains("Distributable")
}.configureEach {
    dependsOn(":app:brand:generateIcons")
}

compose.desktop {
    application {
        mainClass = "io.github.lumklar.sortrss.app.desktop.MainKt"

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg,  // macOS
                TargetFormat.Pkg,  // macOS
                TargetFormat.Exe,  // Windows
                TargetFormat.Msi,  // Windows
                TargetFormat.Deb,  // Linux (Debian/Ubuntu)
                TargetFormat.Rpm,  // Linux (Red Hat/Fedora/CentOS)
                TargetFormat.AppImage, // Linux
            )

            // 各平台只接受自己的图标格式，统一从 brand 产物取
            windows {
                iconFile.set(brandDesktopIcons.map { it.file("icon.ico") })
            }
            macOS {
                iconFile.set(brandDesktopIcons.map { it.file("icon.icns") })
            }
            linux {
                iconFile.set(brandDesktopIcons.map { it.file("icon.png") })
            }
            // 安装名与发布产物名统一从 ReleaseNames 读取，避免两处字面量漂移：
            // 安装名 SortRSS（用户可见），产物名小写 sortrss-*（下载文件名）。
            packageName = ReleaseNames.PACKAGE_NAME
            // jpackage 不接受 SNAPSHOT 后缀，统一去掉后作为安装包版本。
            // 项目版本已升到 1.0.0，首位非 0，macOS 无需再做 0→1 映射；
            // 产物文件名由 release 的 renameTo 控制（用 project.version），不受影响。
            packageVersion = project.version.toString().replace("-SNAPSHOT", "")
            // deb/rpm/msi 的元数据：不设置时包内 Maintainer / License 会写成 Unknown
            vendor = "lumklar"
            description = "${ReleaseNames.PACKAGE_NAME} - RSS aggregation, sorting and management"
            copyright = "Copyright 2026 lumklar"
        }
    }
}
