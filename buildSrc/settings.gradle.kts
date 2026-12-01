// buildSrc 是独立构建，plugins {} 块的解析走这里的 pluginManagement，
// 与 build.gradle.kts 里的 dependency repositories 是两套配置，不能互相替代。
// 之前这里没有 pluginManagement，buildSrc 只走默认 Gradle Plugin Portal；
// CI 上偶发出现 `org.gradle.kotlin.kotlin-dsl` 解析失败（仅个别 runner），
// 补上与根 settings.gradle.kts 一致的多仓库 fallback 降低偶发概率。
pluginManagement {
    repositories {
        val isCI = providers.environmentVariable("CI").map { it.toBoolean() }.getOrElse(false)
        mavenLocal()
        if (isCI) {
            mavenCentral()
            gradlePluginPortal()
            google()
        } else {
            // 本地开发环境：使用阿里云镜像加速
            maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            mavenCentral()
            gradlePluginPortal()
        }
    }
}

//dependencyResolutionManagement {
//    versionCatalogs {
//        create("libs") {
//            from(files("../gradle/libs.versions.toml"))   // 引用根项目下的版本目录文件
//        }
//    }
//}
