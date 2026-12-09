plugins {
    java
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "io.mapsmessaging.development.intellij"
version = "0.1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://repository.mapsmessaging.io/repository/maps_snapshots/") {
        mavenContent { snapshotsOnly() }
    }
    intellijPlatform { defaultRepositories() }
}

val platformVersion: String by project
val jsonQueryVersion: String by project

java { toolchain { languageVersion.set(JavaLanguageVersion.of(21)) } }

dependencies {
    implementation("io.mapsmessaging:JsonQuery:$jsonQueryVersion")
    implementation("io.mapsmessaging:jms_selector_parser:2.2.0-SNAPSHOT")
    intellijPlatform {
        intellijIdea(platformVersion)
        bundledPlugin("org.jetbrains.plugins.yaml")
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "253"
            untilBuild = "253.*"
        }
    }
}

tasks.processResources { from("LICENSE") { into("META-INF") } }
