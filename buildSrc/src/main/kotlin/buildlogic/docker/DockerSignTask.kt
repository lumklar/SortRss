package buildlogic.docker

import buildlogic.constant.PropertiesContant
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.io.File
import java.time.Instant
import javax.inject.Inject

/**
 * 用 Sigstore cosign 对已推送的镜像做 keyless 签名（身份来自 GitHub Actions OIDC）。
 *
 * 签名对象是 registry 返回的**索引 digest**（`repo@sha256:...`）：一个签名覆盖多架构清单
 * 下的全部子镜像，且 digest 不可被 tag 重指篡改；`--recursive` 让 cosign 同时给子清单签名，
 * 避免只签索引时单个平台镜像可被替换。
 *
 * 任务只负责签名，不含构建推送：顺序由 dependsOn 对应 push/merge 任务保证。
 * 默认关闭，CI 显式传 `-Pdocker.sign.enabled=true`；本地无 cosign / 无 OIDC 时不会误触发。
 */
internal abstract class DockerSignTask @Inject constructor(
    private val execOps: ExecOperations
) : DockerImageTask() {

    @get:Input
    abstract val signEnabled: Property<Boolean>

    @get:Input
    abstract val cosignBinary: Property<String>

    @get:Input
    abstract val extraSignArgs: ListProperty<String>

    /** 签名清单（ref + digest），供审计与后续验证使用；关闭签名时不产出。 */
    @get:Optional
    @get:OutputFile
    abstract val signatureManifest: RegularFileProperty

    @TaskAction
    fun sign() {
        if (!signEnabled.getOrElse(false)) {
            logger.lifecycle(
                "Skip $name: ${PropertiesContant.DOCKER_SIGN_ENABLED} is false " +
                    "(pass -P${PropertiesContant.DOCKER_SIGN_ENABLED}=true to sign)"
            )
            return
        }

        val refs = targetRepositories.getOrElse(emptyList())
            .flatMap { repository -> resolvedTags().map { tag -> "$repository:$tag" } }
        if (refs.isEmpty()) {
            throw GradleException("At least one repository and one tag are required for signing")
        }

        val records = refs.map { ref ->
            // 先取 digest 再签：保证签的是 registry 里此刻的真实内容，而不是 tag 的期望值。
            val digest = DockerTaskSupport.resolveRemoteDigest(execOps, rootProjectDir.get(), ref)
            runDocker(
                execOps,
                listOf(ref),
                DockerTaskSupport.signCommand(
                    cosignBinary = cosignBinary.get(),
                    imageRef = ref,
                    digest = digest,
                    extraArgs = extraSignArgs.getOrElse(emptyList())
                )
            )
            logger.lifecycle("Signed $ref@$digest")
            SignatureRecord(ref = ref, digest = digest, signedAt = Instant.now().toString())
        }

        signatureManifest.orNull?.asFile?.let { file ->
            writeManifest(file, records)
            logger.lifecycle("Signature manifest written to ${file.absolutePath}")
        }
    }

    private fun writeManifest(file: File, records: List<SignatureRecord>) {
        file.parentFile?.mkdirs()
        file.writeText(
            buildString {
                appendLine("[")
                records.forEachIndexed { index, record ->
                    val comma = if (index == records.lastIndex) "" else ","
                    appendLine(
                        "  {\"ref\": \"${record.ref.escapeJson()}\", " +
                            "\"digest\": \"${record.digest.escapeJson()}\", " +
                            "\"signedAt\": \"${record.signedAt}\"}$comma"
                    )
                }
                appendLine("]")
            }
        )
    }

    private fun String.escapeJson(): String = replace("\\", "\\\\").replace("\"", "\\\"")

    private data class SignatureRecord(val ref: String, val digest: String, val signedAt: String)
}
