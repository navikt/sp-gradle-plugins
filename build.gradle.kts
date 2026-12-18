buildscript {
    dependencies {
        constraints {
            classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0") {
                because("GHSA-r937-wjx7-w2jp: kotlin-dsl drar inn sårbar kotlin-gradle-plugin 2.4.10")
            }
        }
    }
}

plugins {
    `kotlin-dsl`
    `maven-publish`
}

group = "no.nav.sykepenger.gradle-plugins"

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    implementation("com.google.cloud.tools:jib-gradle-plugin:3.5.5")
    implementation("com.fasterxml.jackson:jackson-bom:2.23.0") // Jib drar inn en gammel versjon ellers
    implementation("org.jlleitschuh.gradle:ktlint-gradle:15.0.1")

    testImplementation(gradleTestKit())
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(kotlin("test"))

    constraints {
        implementation("org.apache.commons:commons-lang3:3.22.0")
        implementation("com.google.guava:guava:33.8.0-jre") {
            because("GHSA-xxph-c9ww-hj94: jib-gradle-plugin drar inn sårbar Guava 32.1.2-jre")
        }
    }
}

kotlin {
    jvmToolchain(25)
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// Dependabot ser ikke inn i precompiled script plugins (src/main/kotlin/*.gradle.kts), men holder
// gradle/libs.versions.toml oppdatert. Derfor genererer vi et konstantobjekt fra versjonskatalogen
// som pluginene refererer til, slik at det finnes én kilde til sannhet for versjoner.
val libraryNotations =
    versionCatalogs.named("libs").let { catalog ->
        catalog.libraryAliases.associate { alias ->
            val dependency = catalog.findLibrary(alias).orElseThrow().get()
            val constantName = alias.replace(Regex("[^A-Za-z0-9]"), "_").uppercase()
            constantName to "${dependency.module.group}:${dependency.module.name}:${dependency.versionConstraint.requiredVersion}"
        }
    }

val generatedVersionsDir = layout.buildDirectory.dir("generated/sykepenger-versions/kotlin")

val generateSykepengerVersions =
    tasks.register("generateSykepengerVersions") {
        val notations = libraryNotations
        val outputDir = generatedVersionsDir
        inputs.property("notations", notations)
        outputs.dir(outputDir)
        doLast {
            val packageDir = outputDir.get().asFile.resolve("no/nav/sykepenger/gradleplugins")
            packageDir.mkdirs()
            packageDir.resolve("SykepengerVersions.kt").writeText(
                buildString {
                    appendLine("// Generert fra gradle/libs.versions.toml av tasken `generateSykepengerVersions`. Ikke rediger.")
                    appendLine("package no.nav.sykepenger.gradleplugins")
                    appendLine()
                    appendLine("object SykepengerVersions {")
                    notations.toSortedMap().forEach { (constantName, notation) ->
                        appendLine("""    const val $constantName = "$notation"""")
                    }
                    appendLine("}")
                },
            )
        }
    }

kotlin.sourceSets.named("main") {
    kotlin.srcDir(generateSykepengerVersions)
}

publishing {
    repositories {
        maven {
            url = uri("https://maven.pkg.github.com/navikt/sp-gradle-plugins")
            credentials {
                username = "token"
                password = providers.environmentVariable("GITHUB_TOKEN").orNull
            }
        }
    }
}
