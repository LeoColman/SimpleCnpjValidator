import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "1.9.20"
    id("org.jetbrains.dokka") version "1.9.10"
    id("io.gitlab.arturbosch.detekt").version("1.23.4")
    id("com.vanniktech.maven.publish") version "0.34.0"
}

group = "br.com.colman.simplecnpjvalidator"
version = System.getenv("RELEASE_VERSION") ?: "local"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("io.kotest:kotest-runner-junit5:5.8.0")
    testImplementation("io.kotest:kotest-property:5.8.0")
}

kotlin {
    jvmToolchain(8)
}

tasks.withType<KotlinCompile> {
    kotlinOptions.jvmTarget = "1.8"
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// Publishes to the Sonatype Central Portal (https://central.sonatype.com), which replaced the retired OSSRH.
// Credentials are read from the mavenCentralUsername / mavenCentralPassword Gradle properties, and the GPG key from
// the signingInMemoryKey / signingInMemoryKeyPassword properties. In CI these are supplied as ORG_GRADLE_PROJECT_* env
// vars (see .github/workflows/release.yml).
mavenPublishing {
    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Dokka("dokkaHtml"),
            sourcesJar = true,
        )
    )

    publishToMavenCentral(automaticRelease = true)
    signAllPublications()

    coordinates(group.toString(), "simple-cnpj-validator", version.toString())

    pom {
        name.set("SimpleCnpjValidator")
        description.set("Simple CNPJ Validator")
        url.set("https://www.github.com/LeoColman/SimpleCnpjValidator")

        scm {
            connection.set("scm:git:http://www.github.com/LeoColman/SimpleCnpjValidator/")
            developerConnection.set("scm:git:http://github.com/LeoColman/")
            url.set("https://www.github.com/LeoColman/SimpleCnpjValidator")
        }

        licenses {
            license {
                name.set("The Apache 2.0 License")
                url.set("https://opensource.org/licenses/Apache-2.0")
            }
        }

        developers {
            developer {
                id.set("LeoColman")
                name.set("Leonardo Colman Lopes")
                email.set("dev@leonardo.colman.com.br")
            }
        }
    }
}

detekt {
    autoCorrect = true
    buildUponDefaultConfig = true
}
