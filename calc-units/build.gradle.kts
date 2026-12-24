plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":calc-core"))

    testImplementation(libs.junit)
}

// Golden vectors live in the repository's testdata directory and are read by the tests.
tasks.withType<Test>().configureEach {
    val testdata = rootProject.layout.projectDirectory.dir("testdata")
    inputs.dir(testdata)
    systemProperty("testdata.dir", testdata.asFile.absolutePath)
}
