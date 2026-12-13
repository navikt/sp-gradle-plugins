# sp-gradle-plugins

Felles Gradle-plugins for byggene i team SAS (tbd). De gir alle prosjektene samme oppsett for Kotlin, tester, formatering, sikkerhetsfikser i avhengigheter, publisering av biblioteker og bygging av container-image.

## Plugins

| Plugin | Brukes i | Hva den gir |
|---|---|---|
| `no.nav.sykepenger.gradle-plugins.root` | Rotprosjektet | Det samme som `module` |
| `no.nav.sykepenger.gradle-plugins.module` | Alle moduler | Gruppe etter navnestandarden og formatering med ktlint. `check` formaterer koden, og lokalt legges det inn en git-hook som formaterer før commit. |
| `no.nav.sykepenger.gradle-plugins.kotlin` | Biblioteker og apper | Det samme som `module`, pluss Kotlin og JVM 25, JUnit 5, felles BOM-er for blant annet Ktor, Jackson og Micrometer, og versjonskrav som tvinger fram versjoner uten kjente sårbarheter. |
| `no.nav.sykepenger.gradle-plugins.deployable` | Apper | Det samme som `kotlin`, pluss bygging av container-image med Jib på Navs Java 25-image. |
| `no.nav.sykepenger.gradle-plugins.publishing` | Biblioteker | Det samme som `module`, pluss publisering av biblioteket med kildekode til GitHub Packages i repoet. |

En app setter `mainClass` i en `sykepengerDeployable`-blokk:

```kotlin
plugins {
    id("no.nav.sykepenger.gradle-plugins.deployable")
}

sykepengerDeployable {
    mainClass = "no.nav.helse.minapp.AppKt"
}
```

## Navn på gruppe, image og artefakt

Pluginene utleder navnene fra `rootProject.name` etter navnestandarden i [ADR 33](https://github.com/navikt/helse-sas-meta/blob/main/docs/adr/0033-navnestandard-pa-repoer-images-og-applikasjoner.md). Grunnavnet er `rootProject.name` uten `-parent`.

- Gruppen er `no.nav.sykepenger.<navn>`, der `<navn>` er grunnavnet uten `sp-`. `sp-libs-parent` gir `no.nav.sykepenger.libs`.
- Rotprosjektet og modulen som heter det samme som grunnavnet, får grunnavnet som navn på image og artefakt. Andre moduler får `<grunnavn>-<modul>`, også når de ligger lenger ned i repoet. Modulen `logging` i `sp-libs-parent` publiseres som `no.nav.sykepenger.libs:sp-libs-logging`.
- Test fixtures fra `java-test-fixtures` får capabilityen `<artifactId>-test-fixtures`, der artifactId er den pluginen har utledet. Gradle bygger ellers capabilityen fra prosjektnavnet, og da finner ikke `testFixtures(...)` på de publiserte koordinatene test fixtures.

Repoene skal ikke sette navnene selv. Setter byggeskriptet til en modul `group` etter `plugins`-blokken, `sykepengerDeployable.imageName` eller `artifactId` på publikasjonen `maven`, vinner verdien fra modulen. `allprojects { group = … }` i rotprosjektet vinner ikke.

## Hvem bruker dem

De fleste Kotlin-repoene i team SAS, for eksempel Spleis, Spesialist, Sparkel og Spre. Prosjektene angir versjonen i `gradle/libs.versions.toml` og henter pluginene fra GitHub Packages. I CI går det via `navikt/maven-release`, og lokalt via Navs mirror `github-package-registry-mirror.gc.nav.no`, som ikke krever token.

## Versjoner av avhengigheter

Versjonene pluginene bruker, står i `gradle/libs.versions.toml`. Bygget lager et konstantobjekt fra katalogen, slik at Dependabot kan holde versjonene oppdatert på ett sted.

## Bygg og publisering

Hver push til `main` bygger og publiserer en ny versjon av `no.nav.sykepenger.gradle-plugins:sp-gradle-plugins` til GitHub Packages. Versjonsnummeret er tidspunktet for bygget, på formen `ÅÅÅÅMMDD.TTMM`.
