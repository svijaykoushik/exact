pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Even Design System (private). Credentials are only used for group com.even, and
        // only when something actually resolves from here, so the pure-Kotlin engine
        // modules build and test without them.
        maven {
            url = uri("https://maven.pkg.github.com/svijaykoushik/even-design-system")
            credentials {
                username = providers.gradleProperty("gpr.user").orNull
                    ?: System.getenv("GITHUB_ACTOR")
                password = providers.gradleProperty("gpr.key").orNull
                    ?: System.getenv("GITHUB_TOKEN")
            }
            content { includeGroup("com.even") }
        }
    }
}

rootProject.name = "even-calc"
include(":calc-core", ":calc-units", ":calc-dates", ":app")
