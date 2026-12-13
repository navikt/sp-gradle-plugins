package no.nav.sykepenger.gradleplugins

import org.gradle.api.Project

/** Navnestandarden fra ADR 33: gruppe, imagenavn og artifactId utledes fra `rootProject.name`. */
internal object Navnestandard {
    private const val PARENT_SUFFIKS = "-parent"
    private const val REPOPREFIKS = "sp-"

    fun grunnavn(project: Project): String = project.rootProject.name.removeSuffix(PARENT_SUFFIKS)

    fun gruppe(project: Project): String = "no.nav.sykepenger.${grunnavn(project).removePrefix(REPOPREFIKS)}"

    /** Navnet på imaget eller artefakten som prosjektet lager. Nestede moduler bruker modulnavnet, ikke stien. */
    fun artefaktnavn(project: Project): String {
        val grunnavn = grunnavn(project)
        return if (project == project.rootProject || project.name == grunnavn) grunnavn else "$grunnavn-${project.name}"
    }
}
