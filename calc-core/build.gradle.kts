plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.junit)
}

// Golden vectors live in the repository's testdata directory and are read by the tests.
tasks.withType<Test>().configureEach {
    val testdata = rootProject.layout.projectDirectory.dir("testdata")
    inputs.dir(testdata)
    systemProperty("testdata.dir", testdata.asFile.absolutePath)
    // The vector replays are CPU-bound and independent; run test classes in parallel JVMs.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 6)
}
