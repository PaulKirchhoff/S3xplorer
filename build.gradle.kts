import org.jetbrains.changelog.Changelog
import org.jetbrains.changelog.markdownToHTML
import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.changelog")
}

// Single shared target version for the 2025.2.x line. Bump deliberately; keep in sync with `sinceBuild` below.
val platformVersion = "2025.2.6.1"

// AWS SDK v2 for the S3/Ceph adapter (see ai-context/tasks.md T4.1). BOM keeps module versions aligned;
// dependabot updates the BOM version.
val awsSdkVersion = "2.28.0"

dependencies {
    // Storage adapter: AWS SDK v2 S3 + JDK URL-connection HTTP client (lightweight, no Apache dep).
    implementation(platform("software.amazon.awssdk:bom:$awsSdkVersion"))
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:url-connection-client")

    // Unit tests for domain/application use JUnit 5 via kotlin.test (see ai-context/requirements.md T5).
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // IntelliJ platform Gradle plugin's prepareTest adds platform jars that reference JUnit 4 classes
    // (e.g. org.junit.rules.TestRule). Provide them at runtime only; JUnit 4 tests are not discovered
    // because useJUnitPlatform() runs only the Jupiter engine.
    testRuntimeOnly("junit:junit:4.13.2")

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        // Compile against IntelliJ IDEA Community: smallest cross-IDE base (see ai-context/decisions.md ADR-0006).
        // The plugin only declares <depends>com.intellij.modules.platform</depends>, so it runs in all target IDEs.
        intellijIdeaCommunity(platformVersion)
        // Platform test framework deliberately omitted until T7.4 (plugin-integration tests).
        // It registers a JUnit 5 SessionListener that only boots inside an IntelliJ test sandbox
        // and breaks plain JUnit 5 runs. Re-add via a dedicated source set for Platform tests.
    }
}

// Configure IntelliJ Platform Gradle Plugin - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-extension.html
intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            // 2025.2.x branch. untilBuild intentionally left at the plugin's default (current branch wildcard);
            // review before each release (see ai-context/tasks.md T1.4).
            sinceBuild = "252"
        }

        // Extract the <!-- Plugin description --> section from README.md and provide for the plugin's manifest
        description = providers.fileContents(layout.projectDirectory.file("README.md")).asText.map {
            val start = "<!-- Plugin description -->"
            val end = "<!-- Plugin description end -->"

            with(it.lines()) {
                if (!containsAll(listOf(start, end))) {
                    throw GradleException("Plugin description section not found in README.md:\n$start ... $end")
                }
                subList(indexOf(start) + 1, indexOf(end)).joinToString("\n").let(::markdownToHTML)
            }
        }

        val changelog = project.changelog // local variable for configuration cache compatibility
        // Get the latest available change notes from the changelog file
        changeNotes = version.map { pluginVersion ->
            with(changelog) {
                renderItem(
                    (getOrNull(pluginVersion) ?: getUnreleased())
                        .withHeader(false)
                        .withEmptySections(false),
                    Changelog.OutputType.HTML,
                )
            }
        }
    }

    // Cross-IDE verification matrix (ai-context/requirements.md N2 / T5, ai-context/tasks.md T8.5).
    // Version strings may drift per product; adjust as needed if a specific IDE has no matching release.
    pluginVerification {
        ides {
            create(IntelliJPlatformType.IntellijIdeaCommunity, platformVersion)
            create(IntelliJPlatformType.WebStorm,              platformVersion)
            create(IntelliJPlatformType.PhpStorm,              platformVersion)
            create(IntelliJPlatformType.PyCharmCommunity,      platformVersion)
            create(IntelliJPlatformType.GoLand,                platformVersion)
        }
    }
}

// Configure Gradle Changelog Plugin - read more: https://github.com/JetBrains/gradle-changelog-plugin
changelog {
    groups.empty()
    repositoryUrl = providers.gradleProperty("pluginRepositoryUrl")
    versionPrefix = ""
}

tasks {
    test {
        useJUnitPlatform()
    }

    publishPlugin {
        dependsOn(patchChangelog)
    }
}
