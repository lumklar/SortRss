package buildlogic.docker

import buildlogic.constant.EnvConstant
import buildlogic.constant.PropertiesContant
import buildlogic.flavors.StringEnum
import buildlogic.utils.NameUtils
import buildlogic.utils.getConfigBoolean
import buildlogic.utils.getConfigString
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider

/**
 * 装配 Docker 任务。
 *
 * - build / flavor build：`docker build` 单镜像
 * - push：`docker buildx` 一次构建推送多架构镜像（兼容原有 CI 入口）
 * - pushArch + mergeArch：逐平台推送单架构镜像，再用 imagetools 合成清单
 * - sign / verify：对已推送镜像做 cosign keyless 签名与校验，默认关闭
 *
 * 环境变量（DOCKER_IMAGE_VERSION / DOCKER_PLATFORMS）以 Provider 形式传入任务，
 * 在执行期解析；任务图只取决于 DockerConfig，不因环境变量变化。
 */
fun Project.createDockerTask(
    configs: List<DockerConfig> = emptyList()
) {
    val buildProviders = mutableListOf<TaskProvider<*>>()
    val flavorBuildProviders = mutableListOf<TaskProvider<*>>()
    val pushProviders = mutableListOf<TaskProvider<*>>()
    val archBuildProviders = mutableListOf<TaskProvider<*>>()
    val mergeProviders = mutableListOf<TaskProvider<*>>()
    val signProviders = mutableListOf<TaskProvider<*>>()
    val archSignProviders = mutableListOf<TaskProvider<*>>()
    val verifyProviders = mutableListOf<TaskProvider<*>>()

    val projectVersion = project.version.toString()
    NameUtils.validateVersion(projectVersion)
    val version = projectVersion.lowercase()
    val envImageVersion = providers.environmentVariable(EnvConstant.DOCKER_IMAGE_VERSION).orElse("")
    val envPlatforms = providers.environmentVariable(EnvConstant.DOCKER_PLATFORMS).orElse("")

    // 签名相关配置：开关属于项目配置（-P 生效），身份优先级为显式配置 > GitHub Actions 环境推导。
    val signEnabled = getConfigBoolean(PropertiesContant.DOCKER_SIGN_ENABLED, false)
    val cosignBinary = providers.environmentVariable(EnvConstant.COSIGN_BIN).orElse("cosign")
    val oidcIssuer = getConfigString(PropertiesContant.DOCKER_SIGN_OIDC_ISSUER, DEFAULT_OIDC_ISSUER)
    val configuredIdentity = getConfigString(PropertiesContant.DOCKER_SIGN_IDENTITY, "")
    val identityRegexp: Provider<String> = if (configuredIdentity.isNotBlank()) {
        providers.provider { configuredIdentity }
    } else {
        // GITHUB_WORKFLOW_REF 形如 `owner/repo/.github/workflows/x.yml@refs/tags/v1`，
        // 拼上 server 前缀正好等于 keyless 证书里的 SAN，锚定到“这个 workflow 的这个 ref”。
        providers.environmentVariable("GITHUB_SERVER_URL")
            .zip(providers.environmentVariable("GITHUB_WORKFLOW_REF")) { server, workflowRef ->
                "^" + Regex.escape("$server/$workflowRef") + "$"
            }
            .orElse("")
    }

    for (config in configs) {
        val buildProvider = createDockerBuildTask(
            taskName = getTaskName("buildDockerImage", config.targetName),
            dockerfileDir = config.dockerfileDir,
            namespace = config.namespace,
            repository = config.repository,
            targetName = config.targetName,
            imageVersion = version,
            envVars = config.envVars,
            dependencies = config.dependencies
        )
        buildProviders.add(buildProvider)

        val targetRepositories = config.registryList.map { "$it/${config.namespace}/${config.repository}" }

        for (enums in config.stringEnums) {
            val flavorBuildProvider = createDockerBuildTask(
                taskName = getTaskName("buildFlavorDockerImage", config.targetName, enums),
                dockerfileDir = config.dockerfileDir,
                namespace = config.namespace,
                repository = config.repository,
                targetName = config.targetName,
                imageVersion = version,
                envVars = config.envVars,
                dependencies = config.dependencies,
                stringEnums = enums
            )
            flavorBuildProviders.add(flavorBuildProvider)

            val pushProvider = createDockerPublishMultiArchTask(
                taskName = getTaskName("pushMultiArchFlavorDockerImage", config.targetName, enums),
                targetName = config.targetName,
                dockerfileDir = config.dockerfileDir,
                projectVersion = version,
                envImageVersion = envImageVersion,
                envPlatforms = envPlatforms,
                versionLatest = config.versionLatest,
                latest = config.latest,
                targetRepositories = targetRepositories,
                configuredPlatforms = config.platforms,
                envVars = config.envVars,
                dependencies = config.dependencies,
                stringEnums = enums
            )
            pushProviders.add(pushProvider)

            val signProvider = createDockerSignTask(
                taskName = getTaskName("signDockerImage", config.targetName, enums),
                targetName = config.targetName,
                dockerfileDir = config.dockerfileDir,
                projectVersion = version,
                envImageVersion = envImageVersion,
                envPlatforms = envPlatforms,
                versionLatest = config.versionLatest,
                targetRepositories = targetRepositories,
                configuredPlatforms = config.platforms,
                signEnabled = signEnabled,
                cosignBinary = cosignBinary,
                stringEnums = enums
            ).also { provider -> provider.configure { dependsOn(pushProvider) } }
            signProviders.add(signProvider)

            // 校验只挂在主路径：逐架构流程最终发布的是同一批裸标签，重复校验没有额外信息。
            verifyProviders.add(
                createDockerVerifyTask(
                    taskName = getTaskName("verifyDockerImage", config.targetName, enums),
                    targetName = config.targetName,
                    dockerfileDir = config.dockerfileDir,
                    projectVersion = version,
                    envImageVersion = envImageVersion,
                    envPlatforms = envPlatforms,
                    versionLatest = config.versionLatest,
                    targetRepositories = targetRepositories,
                    configuredPlatforms = config.platforms,
                    signEnabled = signEnabled,
                    cosignBinary = cosignBinary,
                    identityRegexp = identityRegexp,
                    oidcIssuer = oidcIssuer,
                    stringEnums = enums
                ).also { provider -> provider.configure { dependsOn(signProvider) } }
            )

            val archProviders = config.platforms.map { platform ->
                createDockerArchBuildTask(
                    taskName = getTaskName("pushArchDockerImage", config.targetName, enums, platform),
                    targetName = config.targetName,
                    dockerfileDir = config.dockerfileDir,
                    projectVersion = version,
                    envImageVersion = envImageVersion,
                    envPlatforms = envPlatforms,
                    versionLatest = config.versionLatest,
                    targetRepositories = targetRepositories,
                    configuredPlatforms = config.platforms,
                    platform = platform,
                    envVars = config.envVars,
                    dependencies = config.dependencies,
                    stringEnums = enums
                )
            }
            archBuildProviders.addAll(archProviders)

            val mergeProvider = createDockerArchMergeTask(
                taskName = getTaskName("mergeArchDockerImage", config.targetName, enums),
                targetName = config.targetName,
                dockerfileDir = config.dockerfileDir,
                projectVersion = version,
                envImageVersion = envImageVersion,
                envPlatforms = envPlatforms,
                versionLatest = config.versionLatest,
                latest = config.latest,
                targetRepositories = targetRepositories,
                configuredPlatforms = config.platforms,
                stringEnums = enums
            )
            archProviders.forEach { provider -> mergeProvider.configure { dependsOn(provider) } }
            mergeProviders.add(mergeProvider)

            // 逐架构流程的签名必须落在合并后的裸标签上，否则签的是 `tag-linux-amd64` 这类中间镜像。
            archSignProviders.add(
                createDockerSignTask(
                    taskName = getTaskName("signArchDockerImage", config.targetName, enums),
                    targetName = config.targetName,
                    dockerfileDir = config.dockerfileDir,
                    projectVersion = version,
                    envImageVersion = envImageVersion,
                    envPlatforms = envPlatforms,
                    versionLatest = config.versionLatest,
                    targetRepositories = targetRepositories,
                    configuredPlatforms = config.platforms,
                    signEnabled = signEnabled,
                    cosignBinary = cosignBinary,
                    stringEnums = enums
                ).also { provider -> provider.configure { dependsOn(mergeProvider) } }
            )
        }
    }

    fun registerAggregateTask(name: String, providers: Collection<TaskProvider<*>>, groupName: String, desc: String) {
        val existing = project.tasks.findByName(name)
        if (existing == null) {
            project.tasks.register(name) {
                group = groupName
                description = desc
                dependsOn(providers)
            }
        } else {
            existing.dependsOn(providers)
        }
    }

    registerAggregateTask(
        name = "buildAllDockerImages",
        providers = buildProviders,
        groupName = "docker-build",
        desc = "Build All Docker image"
    )
    registerAggregateTask(
        name = "buildAllFlavorDockerImages",
        providers = flavorBuildProviders,
        groupName = "docker-build-flavor",
        desc = "Build All Flavor Docker image"
    )
    registerAggregateTask(
        name = "pushAllMultiArchFlavorDockerImage",
        providers = pushProviders,
        groupName = "docker-publish-arch",
        desc = "Build All multi-arch Docker image and push"
    )
    registerAggregateTask(
        name = "pushAllArchFlavorDockerImage",
        providers = archBuildProviders,
        groupName = "docker-publish-arch",
        desc = "Build and push all per-arch Docker images"
    )
    registerAggregateTask(
        name = "mergeAllArchFlavorDockerImage",
        providers = mergeProviders,
        groupName = "docker-publish-arch",
        desc = "Merge all per-arch images into multi-arch manifests"
    )
    registerAggregateTask(
        name = "signAllDockerImages",
        providers = signProviders,
        groupName = "docker-sign",
        desc = "Sign all multi-arch Docker images with Sigstore cosign (keyless)"
    )
    registerAggregateTask(
        name = "signAllArchDockerImages",
        providers = archSignProviders,
        groupName = "docker-sign",
        desc = "Sign all images published by the per-arch pipeline"
    )
    registerAggregateTask(
        name = "verifyAllDockerImages",
        providers = verifyProviders,
        groupName = "docker-verify",
        desc = "Verify signatures of all multi-arch Docker images"
    )
}

fun getTaskName(
    namePrefix: String,
    targetName: String,
    stringEnums: List<StringEnum> = emptyList(),
    platform: String? = null
): String {
    var name = namePrefix + "-" + targetName + stringEnums.joinToString("") { "-" + it.value }
    if (!platform.isNullOrBlank()) {
        name += "-" + DockerTaskSupport.platformTagSuffix(platform)
    }
    return NameUtils.toLowerCamelCase(name)
}
