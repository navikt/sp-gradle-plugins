import no.nav.sykepenger.gradleplugins.Navnestandard

plugins {
    id("no.nav.sykepenger.gradle-plugins.module")
    `maven-publish`
}

// Publiserer JVM-biblioteket som modulen bygger, med artifactId etter navnestandarden i ADR 33.
plugins.withType<JavaPlugin> {
    configure<JavaPluginExtension> {
        withSourcesJar()
    }
    publishing {
        publications.register<MavenPublication>("maven") {
            from(components["java"])
            artifactId = Navnestandard.artefaktnavn(project)
        }
    }
}

// Test fixtures skal ha capability etter artifactId som utledes over, ikke etter prosjektnavnet som Gradle bruker.
// testFixtures(...) på de publiserte koordinatene ber om <artifactId>-test-fixtures.
plugins.withId("java-test-fixtures") {
    val publikasjon = publishing.publications.named<MavenPublication>("maven")
    listOf("testFixturesApiElements", "testFixturesRuntimeElements").forEach { konfigurasjon ->
        configurations.named(konfigurasjon) {
            outgoing.capability(publikasjon.map { "${project.group}:${it.artifactId}-test-fixtures:${project.version}" })
        }
    }
}

publishing {
    repositories.maven("https://maven.pkg.github.com/navikt/${Navnestandard.grunnavn(project)}") {
        name = "githubPackages"
        // Leser ORG_GRADLE_PROJECT_githubPackagesUsername / ORG_GRADLE_PROJECT_githubPackagesPassword.
        credentials(PasswordCredentials::class)
    }
}
