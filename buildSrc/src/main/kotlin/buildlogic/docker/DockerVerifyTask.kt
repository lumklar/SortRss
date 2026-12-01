package buildlogic.docker

import buildlogic.constant.PropertiesContant
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import javax.inject.Inject

/** GitHub Actions 的 OIDC 签发方，也是 keyless 证书的 `issuer`。 */
internal const val DEFAULT_OIDC_ISSUER = "https://token.actions.githubusercontent.com"

/**
 * 校验镜像的 cosign 签名，作为发布流程的准入门禁。
 *
 * 校验必须同时断言**证书身份**与 **OIDC 签发方**：只校验「存在签名」没有意义，
 * 任何人都能用自己的 GitHub 身份签一个同名镜像。身份默认由 CI 环境变量推导为
 * `https://github.com/<owner>/<repo>/.github/workflows/<file>@<ref>`，即“只有这个 workflow 的这个 ref 签的才算”。
 */
internal abstract class DockerVerifyTask @Inject constructor(
    private val execOps: ExecOperations
) : DockerImageTask() {

    @get:Input
    abstract val signEnabled: Property<Boolean>

    @get:Input
    abstract val cosignBinary: Property<String>

    @get:Input
    abstract val identityRegexp: Property<String>

    @get:Input
    abstract val oidcIssuer: Property<String>

    @TaskAction
    fun verify() {
        if (!signEnabled.getOrElse(false)) {
            logger.lifecycle("Skip $name: ${PropertiesContant.DOCKER_SIGN_ENABLED} is false")
            return
        }

        val identity = identityRegexp.getOrElse("").trim()
        if (identity.isEmpty()) {
            throw GradleException(
                "Cannot determine the signing identity to verify against. " +
                    "Set -P${PropertiesContant.DOCKER_SIGN_IDENTITY}=<regex>, " +
                    "or run in GitHub Actions where GITHUB_SERVER_URL/GITHUB_WORKFLOW_REF are available."
            )
        }
        val issuer = oidcIssuer.getOrElse(DEFAULT_OIDC_ISSUER)

        val refs = targetRepositories.getOrElse(emptyList())
            .flatMap { repository -> resolvedTags().map { tag -> "$repository:$tag" } }
        if (refs.isEmpty()) {
            throw GradleException("At least one repository and one tag are required for verification")
        }

        refs.forEach { ref ->
            runDocker(
                execOps,
                listOf(ref),
                DockerTaskSupport.verifyCommand(
                    cosignBinary = cosignBinary.get(),
                    imageRef = ref,
                    identityRegexp = identity,
                    oidcIssuer = issuer
                )
            )
            logger.lifecycle("Verified signature of $ref (identity: $identity)")
        }
    }
}
