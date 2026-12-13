import no.nav.sykepenger.gradleplugins.Navnestandard
import no.nav.sykepenger.gradleplugins.SykepengerDeployableExtension

plugins {
    id("no.nav.sykepenger.gradle-plugins.kotlin")
    id("com.google.cloud.tools.jib")
}

val sykepengerDeployable = extensions.create<SykepengerDeployableExtension>("sykepengerDeployable")
sykepengerDeployable.imageName.convention(Navnestandard.artefaktnavn(project))

jib {
    from {
        image = "europe-north1-docker.pkg.dev/cgr-nav/pull-through/nav.no/jre:openjdk-25-headless"
    }
    container {
        environment = mapOf("TZ" to "Europe/Oslo")
        jvmFlags = listOf("-XX:MaxRAMPercentage=75")
        creationTime = "USE_CURRENT_TIMESTAMP"
    }
}

// Verdiene fra `sykepengerDeployable`-blokken er først tilgjengelige etter at modulen er evaluert.
afterEvaluate {
    val registry = providers.gradleProperty("image.registry").orNull
    val tag = providers.gradleProperty("image.tag").orNull
    val targetImage = registry?.let { "$it/" }.orEmpty() + sykepengerDeployable.imageName.get() + tag?.let { ":$it" }.orEmpty()
    configure<com.google.cloud.tools.jib.gradle.JibExtension> {
        to {
            image = targetImage
        }
        container {
            mainClass = sykepengerDeployable.mainClass.get()
        }
    }

    // Jib skriver kun _digesten_ (ikke selve image-navnet) til en dokumentert output-fil
    // (`build/jib-image.digest`, se `jib.outputPaths.digest`). Vi kjenner det fulle image-navnet
    // her, så vi skriver det til en `build/jib-image.name`-fil ved siden av digesten. Dermed kan
    // CI finne begge dokumenterte filene selv og sette sammen en full referanse (navn@digest)
    // uten at workflowen trenger å vite hvilke moduler som bygger images eller hva de heter.
    val imageNameFile = layout.buildDirectory.file("jib-image.name")
    tasks.matching { it.name in setOf("jib", "jibDockerBuild", "jibBuildTar") }.configureEach {
        outputs.file(imageNameFile)
        doLast {
            imageNameFile.get().asFile.writeText(targetImage)
        }
    }
}
