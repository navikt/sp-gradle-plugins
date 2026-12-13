package no.nav.sykepenger.gradleplugins

import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertContains
import kotlin.test.assertEquals

class NavnestandardTest {
    @TempDir
    lateinit var repo: File

    @Test
    fun `rotprosjekt som bygger applikasjonen får grunnavnet som navn og gruppe fra grunnavnet`() {
        lagSettings(rootProjectName = "sp-spinnvill")
        lagDeployable(sti = "")

        bygg(":jibBuildTar", ":generatePomFileForMavenPublication")

        assertEquals("sp-spinnvill", imagenavn(sti = ""))
        assertEquals("no.nav.sykepenger.spinnvill", gruppe(prosjekt = ":"))
        assertEquals("no.nav.sykepenger.spinnvill:sp-spinnvill", koordinater(sti = ""))
    }

    @Test
    fun `parent-repo med hovedmodul og suffiksmodul gir grunnavnet til hovedmodulen og suffiks til de andre`() {
        lagSettings(rootProjectName = "sp-forsikring-parent", moduler = listOf("sp-forsikring", "opprydding-dev"))
        lagRot()
        lagDeployable(sti = "sp-forsikring")
        lagDeployable(sti = "opprydding-dev")

        bygg("jibBuildTar", "generatePomFileForMavenPublication")

        assertEquals("sp-forsikring", imagenavn(sti = "sp-forsikring"))
        assertEquals("sp-forsikring-opprydding-dev", imagenavn(sti = "opprydding-dev"))
        assertEquals("no.nav.sykepenger.forsikring", gruppe(prosjekt = ":"))
        assertEquals("no.nav.sykepenger.forsikring:sp-forsikring", koordinater(sti = "sp-forsikring"))
        assertEquals("no.nav.sykepenger.forsikring:sp-forsikring-opprydding-dev", koordinater(sti = "opprydding-dev"))
    }

    @Test
    fun `parent-repo uten hovedmodul gir bare navn med suffiks`() {
        lagSettings(rootProjectName = "sp-speed-parent", moduler = listOf("api", "async"))
        lagRot()
        lagDeployable(sti = "api")
        lagDeployable(sti = "async")

        bygg("jibBuildTar", "generatePomFileForMavenPublication")

        assertEquals("sp-speed-api", imagenavn(sti = "api"))
        assertEquals("sp-speed-async", imagenavn(sti = "async"))
        assertEquals("no.nav.sykepenger.speed:sp-speed-api", koordinater(sti = "api"))
        assertEquals("no.nav.sykepenger.speed:sp-speed-async", koordinater(sti = "async"))
    }

    @Test
    fun `nestet modul bruker modulnavnet og ikke stien`() {
        lagSettings(rootProjectName = "sp-spanner-parent", moduler = listOf("apps:spannerish"))
        lagDeployable(sti = "apps/spannerish")

        bygg(":apps:spannerish:jibBuildTar", ":apps:spannerish:generatePomFileForMavenPublication")

        assertEquals("sp-spanner-spannerish", imagenavn(sti = "apps/spannerish"))
        assertEquals("no.nav.sykepenger.spanner:sp-spanner-spannerish", koordinater(sti = "apps/spannerish"))
    }

    @Test
    fun `publiseringskonvensjonen gir artifactId etter samme regel som imagenavnet`() {
        lagSettings(rootProjectName = "sp-libs-parent", moduler = listOf("logging", "sp-libs"))
        lagRot()
        lagPublisering(sti = "logging")
        lagPublisering(sti = "sp-libs")

        bygg("generatePomFileForMavenPublication")

        assertEquals("no.nav.sykepenger.libs:sp-libs-logging", koordinater(sti = "logging"))
        assertEquals("no.nav.sykepenger.libs:sp-libs", koordinater(sti = "sp-libs"))
    }

    @Test
    fun `test fixtures publiseres med capability etter artifactId, slik at testFixtures på koordinatene finner dem`() {
        lagSettings(rootProjectName = "sp-libs-parent", moduler = listOf("postgres"))
        lagRot()
        lagPublisering(sti = "postgres", ekstra = """apply(plugin = "java-test-fixtures")""")

        bygg(":postgres:generateMetadataFileForMavenPublication")

        assertContains(capabilities(sti = "postgres"), "no.nav.sykepenger.libs:sp-libs-postgres-test-fixtures")
    }

    @Test
    fun `group, imageName og artifactId satt i repoet vinner over navnestandarden`() {
        lagSettings(rootProjectName = "sp-spleis-parent", moduler = listOf("app", "bibliotek"))
        lagDeployable(
            sti = "app",
            ekstra =
                """
                group = "no.nav.helse.eget"
                sykepengerDeployable.imageName = "eget-image"
                """.trimIndent(),
        )
        lagPublisering(
            sti = "bibliotek",
            ekstra =
                """
                group = "no.nav.helse.bibliotek"
                publishing.publications.named<MavenPublication>("maven") {
                    artifactId = "egen-artefakt"
                }
                """.trimIndent(),
        )

        bygg(":app:jibBuildTar", ":bibliotek:generatePomFileForMavenPublication")

        assertEquals("eget-image", imagenavn(sti = "app"))
        assertEquals("no.nav.helse.eget", gruppe(prosjekt = ":app"))
        assertEquals("no.nav.helse.bibliotek:egen-artefakt", koordinater(sti = "bibliotek"))
    }

    private fun lagSettings(
        rootProjectName: String,
        moduler: List<String> = emptyList(),
    ) {
        repo.resolve("settings.gradle.kts").writeText(
            buildString {
                appendLine("""rootProject.name = "$rootProjectName"""")
                moduler.forEach { appendLine("""include("$it")""") }
                appendLine(
                    """
                    dependencyResolutionManagement {
                        repositories {
                            mavenCentral()
                        }
                    }
                    """.trimIndent(),
                )
            },
        )
    }

    private fun lagRot() {
        lagByggeskript(sti = "", innhold = """plugins { id("no.nav.sykepenger.gradle-plugins.root") }""")
    }

    private fun lagDeployable(
        sti: String,
        ekstra: String = "",
    ) {
        lagByggeskript(
            sti = sti,
            innhold =
                """
                plugins {
                    id("no.nav.sykepenger.gradle-plugins.deployable")
                    id("no.nav.sykepenger.gradle-plugins.publishing")
                }

                sykepengerDeployable {
                    mainClass = "no.nav.sykepenger.AppKt"
                }

                // Unngår nedlasting av base-image i testen
                jib {
                    from {
                        image = "scratch"
                    }
                }

                $ekstra
                """.trimIndent(),
        )
    }

    private fun lagPublisering(
        sti: String,
        ekstra: String = "",
    ) {
        lagByggeskript(
            sti = sti,
            innhold =
                """
                plugins {
                    id("no.nav.sykepenger.gradle-plugins.kotlin")
                    id("no.nav.sykepenger.gradle-plugins.publishing")
                }

                $ekstra
                """.trimIndent(),
        )
    }

    private fun lagByggeskript(
        sti: String,
        innhold: String,
    ) {
        val mappe = repo.resolve(sti)
        mappe.mkdirs()
        mappe.resolve("build.gradle.kts").writeText(innhold)
    }

    private fun bygg(vararg argumenter: String): String =
        GradleRunner
            .create()
            .withProjectDir(repo)
            .withPluginClasspath()
            // Jib leser og skriver global konfigurasjon og cache under XDG-mappene. Hold dem i testmappen.
            .withEnvironment(
                System.getenv() +
                    mapOf(
                        "XDG_CONFIG_HOME" to repo.resolve(".xdg/config").path,
                        "XDG_CACHE_HOME" to repo.resolve(".xdg/cache").path,
                    ),
            )
            .withArguments(*argumenter, "--stacktrace")
            .forwardOutput()
            .build()
            .output

    private fun imagenavn(sti: String) = repo.resolve(sti).resolve("build/jib-image.name").readText()

    private fun gruppe(prosjekt: String): String {
        val task = if (prosjekt == ":") ":properties" else "$prosjekt:properties"
        return bygg(task, "-q")
            .lineSequence()
            .single { it.startsWith("group: ") }
            .removePrefix("group: ")
    }

    private fun koordinater(sti: String): String {
        val pom = repo.resolve(sti).resolve("build/publications/maven/pom-default.xml").readText()

        fun verdi(tag: String) =
            checkNotNull(Regex("<$tag>(.*?)</$tag>").find(pom)) { "Fant ikke <$tag> i pom-en:\n$pom" }.groupValues[1]
        return "${verdi("groupId")}:${verdi("artifactId")}"
    }

    private fun capabilities(sti: String): Set<String> {
        val metadata = repo.resolve(sti).resolve("build/publications/maven/module.json").readText()
        return Regex(""""group": "([^"]+)",\s*"name": "([^"]+)"""")
            .findAll(metadata)
            .map { "${it.groupValues[1]}:${it.groupValues[2]}" }
            .toSet()
    }
}
