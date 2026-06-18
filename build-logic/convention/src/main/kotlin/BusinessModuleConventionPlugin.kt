import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * 业务模块依赖白名单校验 convention plugin。
 *
 * 强制约束：
 *  - 业务模块（位于 `:business:*`）禁止依赖其他业务模块。
 *  - 业务模块禁止直接依赖能力实现模块（`:framework:*ability`、`:framework:*ability:*`）。
 *  - 仅允许依赖 `:framework:abilityapi`、`:foundation:*` 及第三方库。
 *
 * 在 build configuration 阶段检查，违规即 build 失败。
 */
class BusinessModuleConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            applyInner()
        }
    }

    private fun Project.applyInner() {
        require(path.startsWith(":business:")) {
            "kmpabilities.business.module convention 只能应用在 :business:* 模块上，当前模块: $path"
        }

        afterEvaluate {
            val violations = mutableListOf<String>()

            configurations.forEach { config ->
                config.dependencies.withType(ProjectDependency::class.java).forEach { dep ->
                    val depPath = dep.dependencyProject.path
                    val reason = checkForbidden(selfPath = path, depPath = depPath)
                    if (reason != null) {
                        violations += "  - configuration='${config.name}' -> '$depPath' : $reason"
                    }
                }
            }

            if (violations.isNotEmpty()) {
                throw GradleException(
                    "业务模块 $path 违反依赖白名单：\n" +
                        violations.joinToString("\n") +
                        "\n业务模块仅允许依赖 :framework:abilityapi、:foundation:*、第三方库。",
                )
            }
        }
    }

    private fun checkForbidden(selfPath: String, depPath: String): String? = when {
        depPath == selfPath -> null
        depPath.startsWith(":business:") -> "禁止依赖其他业务模块"
        depPath.startsWith(":framework:") && depPath != ":framework:abilityapi" ->
            "禁止依赖能力实现模块；仅允许 :framework:abilityapi"
        depPath == ":app" || depPath == ":shared" -> "禁止反向依赖入口/聚合模块"
        else -> null
    }
}
