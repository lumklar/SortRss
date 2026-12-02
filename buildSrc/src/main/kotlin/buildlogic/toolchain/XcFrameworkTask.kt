package buildlogic.toolchain

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import javax.inject.Inject

/**
 * 用 `xcodebuild -create-xcframework` 把 device(arm64) 与 simulator(arm64)
 * 两个 framework 合成 SortRss.xcframework。只能在 macOS + Xcode 环境执行。
 *
 * 用 @Inject ExecOperations 而不是脚本里的 Exec 任务：脚本中的 doFirst/doLast
 * 闭包会捕获 Kotlin DSL 脚本对象，configuration cache（gradle.properties 已开启）
 * 无法序列化该引用，会在存储配置缓存时报错并让构建失败。
 */
abstract class XcFrameworkTask @Inject constructor(
    private val execOps: ExecOperations
) : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.ABSOLUTE)
    abstract val deviceFramework: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.ABSOLUTE)
    abstract val simulatorFramework: DirectoryProperty

    @get:OutputDirectory
    abstract val xcFramework: DirectoryProperty

    @TaskAction
    fun assemble() {
        val device = deviceFramework.get().asFile
        val simulator = simulatorFramework.get().asFile
        val output = xcFramework.get().asFile

        // xcodebuild -create-xcframework 要求输出路径不存在，先清理旧产物。
        output.deleteRecursively()

        execOps.exec {
            commandLine(
                "xcodebuild", "-create-xcframework",
                "-framework", device.absolutePath,
                "-framework", simulator.absolutePath,
                "-output", output.absolutePath
            )
        }
    }
}

/**
 * 注册发布用的 XCFramework 组装任务。
 *
 * 路径 Provider 与依赖都在这里装配，Kotlin DSL 脚本侧只调用本函数，
 * 不持有捕获脚本对象的任务配置闭包。
 */
fun Project.createAssembleXcFrameworkTask() {
    val buildDir = layout.buildDirectory
    tasks.register("assembleReleaseXCFramework", XcFrameworkTask::class.java) {
        group = "release"
        description = "构建 iOS Release framework 并用 xcodebuild 合成 SortRss.xcframework"
        dependsOn("linkReleaseFrameworkIosArm64", "linkReleaseFrameworkIosSimulatorArm64")
        deviceFramework.set(buildDir.dir("bin/iosArm64/releaseFramework/SortRss.framework"))
        simulatorFramework.set(buildDir.dir("bin/iosSimulatorArm64/releaseFramework/SortRss.framework"))
        xcFramework.set(buildDir.dir("xcframework/SortRss.xcframework"))
    }

    // configuration cache 会隐式开启 link* 任务并行（KT-70915）：两个 target 的
    // Kotlin/Native LTO 同时跑，内存峰值翻倍，在 7GB 的 macos-15 M1 runner 上必现 OOM。
    // 用 mustRunAfter 串行化两个 link，把峰值从 2×LTO 降为 1×LTO；不改动依赖图本身。
    // 单进程内调度顺序由 Gradle 保证，与 ReleasePublishTask 的跨进程文件锁互补。
    tasks.named("linkReleaseFrameworkIosSimulatorArm64") {
        mustRunAfter("linkReleaseFrameworkIosArm64")
    }
}
