plugins {
    kotlin("jvm") version "2.4.0"
    id("com.vanniktech.maven.publish") version "0.37.0"
}

group = "io.github.junggikim"
version = providers.gradleProperty("version").getOrElse("0.1.0-SNAPSHOT")

repositories {
    mavenCentral()
}

dependencies {
    compileOnly("dev.detekt:detekt-api:2.0.0-alpha.5")
    testImplementation(kotlin("test"))
    testImplementation("dev.detekt:detekt-api:2.0.0-alpha.5")
    testImplementation("dev.detekt:detekt-cli:2.0.0-alpha.5")
    testImplementation(gradleTestKit())
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(17)
}

tasks.test {
    dependsOn(tasks.jar)
    systemProperty("pluginJar", tasks.jar.get().archiveFile.get().asFile.absolutePath)
    useJUnitPlatform()
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates(group.toString(), "detekt-baseline-fragments", version.toString())

    pom {
        name.set("detekt baseline fragments")
        description.set("Conflict-resistant baseline fragments for detekt")
        url.set("https://github.com/JunggiKim/detekt-baseline-fragments")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("JunggiKim")
                name.set("Junggi Kim")
                email.set("junggikim@users.noreply.github.com")
                organization.set("JunggiKim")
                organizationUrl.set("https://github.com/JunggiKim")
            }
        }
        scm {
            url.set("https://github.com/JunggiKim/detekt-baseline-fragments")
            connection.set("scm:git:git://github.com/JunggiKim/detekt-baseline-fragments.git")
            developerConnection.set("scm:git:ssh://git@github.com/JunggiKim/detekt-baseline-fragments.git")
        }
    }
}
