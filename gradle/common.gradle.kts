
// 子项目配置
subprojects {
    // Compose 插件的 checkComposeUiTestConfiguration* 会要求 js/wasmJs 声明 binaries.executable()，
    // 否则无法为 Compose UI 测试打包 Skiko 运行时。本仓库各模块都是库或应用壳、没有任何
    // Compose UI 测试（未依赖 compose.uiTest），给库模块加可执行产物会生成没有 main 的 bundle
    // 并拖慢构建，因此统一关闭这两个检查。
    // 将来真要写 Compose UI 测试：给对应 target 加 binaries.executable()，并删掉本段。
    tasks.matching {
        it.name == "checkComposeUiTestConfigurationForJs" ||
                it.name == "checkComposeUiTestConfigurationForWasmJs"
    }.configureEach {
        enabled = false
    }
}
