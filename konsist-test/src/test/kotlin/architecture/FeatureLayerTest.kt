package architecture

import com.lemonappdev.konsist.api.Konsist
import io.kotest.core.spec.style.FunSpec
import java.io.File

class FeatureLayerTest : FunSpec({

    val settingsFile = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "settings.gradle.kts") }
        .firstOrNull { it.exists() }
        ?: error("settings.gradle.kts not found — cannot determine included modules")

    val includeRegex = Regex("""^\s*include\s*\(\s*"([^"]+)"\s*\)""")

    val includedModuleDirs: Set<String> = settingsFile.readText()
        .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
        .lines()
        .mapNotNull { line -> includeRegex.find(line)?.groupValues?.get(1) }
        .map { it.removePrefix(":").replace(':', '/') }
        .toSet()

    fun isInIncludedModule(path: String): Boolean {
        val normalized = path.replace('\\', '/')
        return includedModuleDirs.any { moduleDir -> normalized.contains("/$moduleDir/") }
    }

    val moduleRegex = Regex("""[/\\]([A-Za-z0-9]+)-(lib|repository|module)[/\\]""")

    data class LayerInfo(val feature: String, val layer: String)

    fun layerOf(path: String): LayerInfo? =
        moduleRegex.find(path)?.let { LayerInfo(it.groupValues[1], it.groupValues[2]) }

    val allowedDeps = mapOf(
        "module" to setOf("module", "repository"),
        "repository" to setOf("repository", "lib"),
        "lib" to setOf("lib"),
    )

    val activeFiles = Konsist.scopeFromProduction()
        .files
        .filter { isInIncludedModule(it.path) }

    val packageOwner: Map<String, LayerInfo> = activeFiles
        .mapNotNull { file ->
            val info = layerOf(file.path) ?: return@mapNotNull null
            file.packagee?.name?.let { it to info }
        }
        .toMap()

    fun ownerOf(importName: String): LayerInfo? =
        packageOwner.entries
            .firstOrNull { (pkg, _) -> importName == pkg || importName.startsWith("$pkg.") }
            ?.value

    test("feature layers depend only downward: module -> repository -> lib") {
        val violations = activeFiles.flatMap { file ->
            val source = layerOf(file.path) ?: return@flatMap emptyList()

            file.imports.mapNotNull { import ->
                val target = ownerOf(import.name) ?: return@mapNotNull null
                if (target.layer !in allowedDeps.getValue(source.layer)) {
                    "${file.path}\n      imports ${import.name} " +
                            "(${source.layer} -> ${target.layer} is not allowed)"
                } else {
                    null
                }
            }
        }

        check(violations.isEmpty()) {
            buildString {
                appendLine("Architecture violation: dependencies must flow module -> repository -> lib.")
                appendLine("${violations.size} violation(s) found:")
                violations.forEach { appendLine("  - $it") }
            }
        }
    }

    test("feature module layers are private to their own feature") {
        val violations = activeFiles.flatMap { file ->
            val source = layerOf(file.path) ?: return@flatMap emptyList()

            file.imports.mapNotNull { import ->
                val target = ownerOf(import.name) ?: return@mapNotNull null
                if (target.layer == "module" && target.feature != source.feature) {
                    "${file.path}\n      imports ${import.name} " +
                            "(feature '${source.feature}' must not depend on feature '${target.feature}'s module layer)"
                } else {
                    null
                }
            }
        }

        check(violations.isEmpty()) {
            buildString {
                appendLine("Architecture violation: a feature's module layer is private; other features may only use its lib/repository.")
                appendLine("${violations.size} violation(s) found:")
                violations.forEach { appendLine("  - $it") }
            }
        }
    }
})