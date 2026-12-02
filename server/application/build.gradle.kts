plugins {
    // Kotlin 核心插件
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    // Spring Boot 生态
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    //其他插件
    alias(libs.plugins.dependency.check.jvm)
}

kotlin {
    jvmToolchain(21)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

dependencyCheck {
    // 在此处指定NVD API Key的值
    nvd {
        apiKey.set(
            (project.findProperty("nvdApiKey") as? String) ?: System.getenv("NVD_API_KEY")
        )
    }
}


dependencies {
    implementation(project(":common:domain"))
    // 用例出参直接复用 common:api 的契约 DTO，避免应用层与契约层两份同构模型
    api(project(":common:api"))
    api(project(":common:business"))

    // Kotlin
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlinx.coroutines.core.jvm)

    //日志
    implementation(libs.kotlin.logging.jvm)

    // spring boot
    implementation(libs.spring.boot.starter)
    implementation(libs.spring.boot.starter.aspectj)

    //事务
    implementation(libs.spring.tx)

    // 缓存
    implementation(libs.spring.boot.starter.cache)
    runtimeOnly(libs.caffeine)

    // RSS
    implementation(libs.rome)
    implementation(libs.rome.modules)
    implementation(libs.rome.utils)

    // JSON 视图（Digest 结构化出口）
    implementation(libs.jackson.core)
    implementation(libs.jackson.module)

    // 测试
    testImplementation(libs.spring.boot.starter.test)
    // Gradle 9 不再自动向测试运行时注入 JUnit Platform launcher
    testRuntimeOnly(libs.junit.platform.launcher)
}
