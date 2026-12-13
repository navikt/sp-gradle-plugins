package no.nav.sykepenger.gradleplugins

import org.gradle.api.provider.Property

interface SykepengerDeployableExtension {
    val mainClass: Property<String>

    /** Image-navn (uten registry/tag). Default følger navnestandarden i ADR 33, se [Navnestandard]. */
    val imageName: Property<String>
}
