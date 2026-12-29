import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier

plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// ---- Module boundaries (spec: module-boundaries) ---------------------------------------
// Engine modules must stay pure Kotlin/JVM: no Android/AndroidX/Compose/Glance artifacts,
// and only the project edges listed here.
val allowedProjectEdges = mapOf(
    ":calc-core" to emptySet(),
    ":calc-units" to setOf(":calc-core"),
    ":calc-dates" to setOf(":calc-core"),
)
val forbiddenGroupPrefixes = listOf(
    "android", "androidx", "com.android", "com.google.android", "org.jetbrains.compose",
)
val checkedConfigurations = listOf(
    "compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath",
)

val verifyModuleBoundaries by tasks.registering {
    group = "verification"
    description = "Fails if an engine module depends on Android/Compose or on a forbidden module."
    doLast {
        val violations = sortedSetOf<String>()
        allowedProjectEdges.forEach { (path, allowedEdges) ->
            val module = project(path)
            checkedConfigurations.forEach { configName ->
                val configuration = module.configurations.findByName(configName) ?: return@forEach
                configuration.incoming.resolutionResult.allComponents.forEach { component ->
                    when (val id = component.id) {
                        is ModuleComponentIdentifier -> {
                            val group = id.group
                            if (forbiddenGroupPrefixes.any { group == it || group.startsWith("$it.") }) {
                                violations += "$path ($configName) depends on forbidden artifact ${id.displayName}"
                            }
                        }
                        is ProjectComponentIdentifier -> {
                            val target = id.projectPath
                            if (target != path && target !in allowedEdges) {
                                violations += "$path ($configName) depends on forbidden project $target"
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Module boundary violations:\n" + violations.joinToString("\n") { "  - $it" },
            )
        }
    }
}

tasks.named("check") { dependsOn(verifyModuleBoundaries) }

// ---- License compliance (spec: license-compliance) -------------------------------------
// Source files derived from Microsoft Calculator carry a marker line; any file with the marker
// must start with the Microsoft copyright + MIT header and name its upstream file(s).
// See docs/derived-file-header.md. The marker text is assembled so this script never matches itself.
val derivedMarker = "Derived from microsoft/" + "calculator:"
val requiredHeaderLines = listOf(
    "// Copyright (c) Microsoft Corporation. All rights reserved.",
    "// Licensed under the MIT License.",
)

// Main source directories that hold only ports of upstream files (the Ratpack and the engine packages).
val derivedPackages = listOf(
    "calc-core/src/main/kotlin/io/github/svijaykoushik/exact/calccore/ratpack/",
    "calc-core/src/main/kotlin/io/github/svijaykoushik/exact/calccore/engine/",
    "calc-core/src/main/kotlin/io/github/svijaykoushik/exact/calccore/paste/",
    "calc-core/src/main/kotlin/io/github/svijaykoushik/exact/calccore/session/",
)

// Single files of mixed packages that are ports (the rest of `localization` is original work).
val derivedFiles = listOf(
    "calc-core/src/main/kotlin/io/github/svijaykoushik/exact/calccore/localization/LocalizationSettings.kt",
)

val verifyLicenseHeaders by tasks.registering {
    group = "verification"
    description = "Fails if Microsoft-derived files lack the copyright/MIT header, or notice files are missing."
    val sources = fileTree(rootDir) {
        include("*/src/**/*.kt", "*/src/**/*.kts", "*/src/**/*.java")
        exclude("**/build/**")
    }
    val projectLicenseFile = layout.projectDirectory.file("LICENSE")
    val licenseFile = layout.projectDirectory.file("LICENSE-MICROSOFT")
    val noticeFile = layout.projectDirectory.file("NOTICE")
    doLast {
        val problems = mutableListOf<String>()

        fun checkMitLicense(regularFile: org.gradle.api.file.RegularFile, name: String, copyrightLine: String) {
            val file = regularFile.asFile
            if (!file.exists()) {
                problems += "$name is missing"
            } else {
                val text = file.readText()
                if (!text.contains(copyrightLine)) problems += "$name lacks the expected copyright line"
                if (!text.contains("Permission is hereby granted, free of charge")) problems += "$name lacks the MIT permission text"
            }
        }

        checkMitLicense(projectLicenseFile, "LICENSE", "Copyright (c) 2026 Vijaykoushik, S.")
        checkMitLicense(licenseFile, "LICENSE-MICROSOFT", "Copyright (c) Microsoft Corporation")
        val notice = noticeFile.asFile
        if (!notice.exists()) {
            problems += "NOTICE is missing"
        } else if (!notice.readText().contains("github.com/microsoft/calculator")) {
            problems += "NOTICE does not reference github.com/microsoft/calculator"
        }

        sources.files.sortedBy { it.path }.forEach { file ->
            val lines = file.readLines()
            val markerIndex = lines.indexOfFirst { it.contains(derivedMarker) }
            val rel = file.relativeTo(rootDir).path
            // Whole packages are ports of upstream code: every main source file in them must carry the marker.
            if (markerIndex < 0 && (derivedPackages.any { rel.startsWith(it) } || rel in derivedFiles)) {
                problems += "$rel: files of a derived package must name their upstream file(s)"
            }
            if (markerIndex < 0) return@forEach
            val leadingComments = lines.takeWhile { it.startsWith("//") }
            val missing = requiredHeaderLines.filterIndexed { i, expected -> lines.getOrNull(i)?.trim() != expected }
            if (missing.isNotEmpty()) {
                problems += "$rel: derived file must start with the Microsoft copyright and MIT header"
            }
            val markerLine = lines[markerIndex]
            if (markerIndex >= leadingComments.size) {
                problems += "$rel: derived-from marker must be in the header comment block at the top of the file"
            }
            if (markerLine.substringAfter(derivedMarker).isBlank()) {
                problems += "$rel: derived-from marker must name the upstream file(s)"
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException("License verification failed:\n" + problems.joinToString("\n") { "  - $it" })
        }
    }
}

tasks.named("check") { dependsOn(verifyLicenseHeaders) }

// ---- App uses the session API only (spec: module-boundaries) ---------------------------
// The app module may use calc-core's public packages (session, localization, paste) and nothing of its
// engine or Ratpack packages. Kotlin `internal` already stops it at compile time; this check also
// catches a file that gets those packages through a future public re-export.
val verifyAppBoundary by tasks.registering {
    group = "verification"
    description = "Fails if an app source file mentions the calc-core engine or ratpack packages."
    val override = providers.gradleProperty("appSourceDir")
    val appDir = layout.projectDirectory.dir("app/src")
    doLast {
        val root = override.map { File(it) }.getOrElse(appDir.asFile)
        val forbidden = Regex("""io\.github\.svijaykoushik\.exact\.calccore\.(engine|ratpack)\b""")
        val problems = root.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
            .flatMap { file ->
                file.readLines().withIndex().filter { forbidden.containsMatchIn(it.value) }
                    .map { "${file.relativeTo(root).path}:${it.index + 1}: ${it.value.trim()}" }
            }.toList()
        if (problems.isNotEmpty()) {
            throw GradleException("App sources use calc-core internals:\n" + problems.joinToString("\n") { "  - $it" })
        }
    }
}

tasks.named("check") { dependsOn(verifyAppBoundary) }
