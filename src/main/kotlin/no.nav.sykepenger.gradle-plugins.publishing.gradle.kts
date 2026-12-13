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

publishing {
    repositories.maven("https://maven.pkg.github.com/navikt/${Navnestandard.grunnavn(project)}") {
        name = "githubPackages"
        // Leser ORG_GRADLE_PROJECT_githubPackagesUsername / ORG_GRADLE_PROJECT_githubPackagesPassword.
        credentials(PasswordCredentials::class)
    }
}
