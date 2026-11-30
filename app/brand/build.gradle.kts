import com.github.gradle.node.npm.task.NpmTask

plugins {
    id("base")
    alias(libs.plugins.node)
}

// 使用系统 Node：node-gradle 下载的 npm 11.19.1 在本机 Windows 上会异常退出
// （NTSTATUS 0xC0000005），而系统 npm 正常。图标是低频构建步骤，不锁定版本可接受。
// 独立模块是为了让所有客户端共用同一份品牌源，而不是寄生在某个消费方里。
node {
    download = false
}

val iconsDir = layout.buildDirectory.dir("icons")

/**
 * 从唯一的 src/favicon.svg 生成各端图标：
 * - web/     : favicon.svg + favicon.ico（webApp / home 静态站）
 * - android/ : 5 档 mipmap ic_launcher.png
 * - desktop/ : icon.ico（Windows）+ icon.icns（macOS）+ icon.png（Linux）
 *
 * 所有客户端模块只依赖这个任务，不再各自维护转换脚本。
 */
val generateIcons = tasks.register<NpmTask>("generateIcons") {
    group = "build"
    description = "从单一 SVG 生成 web/android/desktop 各端图标"
    dependsOn("npmInstall")
    args.set(listOf("run", "generate-icons"))
    inputs.file("src/favicon.svg")
    inputs.file("generate-icons.js")
    inputs.file("package.json")
    outputs.dir(iconsDir)
}

tasks.named("assemble") {
    dependsOn(generateIcons)
}
