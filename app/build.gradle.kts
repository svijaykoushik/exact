import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.svijaykoushik.exact"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.svijaykoushik.exact"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // a test that waits for an activity that never opens fails after 60 s instead of hanging the run
        testInstrumentationRunnerArguments["timeout_msec"] = "60000"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Fall back to debug signing for local release benchmarking when no release keystore is configured.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.even.design.system) {
        // The design system exposes Glance (home-screen widgets) as an api dependency; the calculator has no widgets.
        exclude(group = "androidx.glance")
    }
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    // The calculation engine: its public packages only (session, localization, paste); verifyAppBoundary enforces it.
    implementation(project(":calc-core"))
    // The unit converter: pure Kotlin, used through its public classes (UnitConverter, ConverterState, ConverterKey).
    implementation(project(":calc-units"))

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Fail early with an actionable message instead of Gradle's "Username must not be null!".
// Only the app needs credentials (Even Design System lives in private GitHub Packages);
// the pure-Kotlin engine modules build without them.
val checkGithubPackagesCredentials by tasks.registering {
    val user = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR"))
    val key = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN"))
    doLast {
        if (!user.isPresent || !key.isPresent) {
            throw GradleException(
                "GitHub Packages credentials are missing; the Even Design System " +
                    "(com.even:even-design-system) is a private package.\n" +
                    "Provide a user and a token with read:packages, either as Gradle properties " +
                    "gpr.user / gpr.key (~/.gradle/gradle.properties) or as environment variables " +
                    "GITHUB_ACTOR / GITHUB_TOKEN.\n" +
                    "e.g. GITHUB_ACTOR=<user> GITHUB_TOKEN=\$(gh auth token --user <user>) ./gradlew :app:assembleDebug",
            )
        }
    }
}

tasks.named("preBuild") { dependsOn(checkGithubPackagesCredentials) }

// Bundle the Microsoft MIT notice (single source of truth: LICENSE-MICROSOFT at the repo root)
// as an app asset so the licenses screen can show it.
abstract class CopyMicrosoftLicense : DefaultTask() {
    @get:InputFile
    abstract val licenseFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        licenseFile.get().asFile.copyTo(outputDir.file("LICENSE-MICROSOFT.txt").get().asFile, overwrite = true)
    }
}

val copyMicrosoftLicense by tasks.registering(CopyMicrosoftLicense::class) {
    licenseFile.set(rootProject.layout.projectDirectory.file("LICENSE-MICROSOFT"))
    outputDir.set(layout.buildDirectory.dir("generated/license-assets"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyMicrosoftLicense, CopyMicrosoftLicense::outputDir)
    }
}

// Unit tests read the very file that gets packaged as an asset.
tasks.withType<Test>().configureEach {
    dependsOn(copyMicrosoftLicense)
    systemProperty("license.asset.dir", copyMicrosoftLicense.flatMap { it.outputDir }.get().asFile.absolutePath)
}
