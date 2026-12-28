/*
 * Copyright 2026 Sona Interactive, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.20"
    `java-library`
    `maven-publish`
}

group = property("project.group").toString()
version = property("project.version").toString()

repositories {
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
    withJavadocJar()
}

kotlin {
    jvmToolchain(25)
    explicitApi()
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
        freeCompilerArgs.addAll(
            "-jvm-default=no-compatibility",
            "-Xno-param-assertions",
            "-Xno-call-assertions",
            "-Xno-receiver-assertions",
        )
    }
}

dependencies {
    testImplementation(kotlin("test"))
    testImplementation(kotlin("test-junit5"))
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_kit" }
    }
    manifest {
        attributes(
            "Implementation-Title" to "Kit",
            "Implementation-Version" to project.version,
            "Implementation-Vendor" to "Sona Interactive, Inc.",
        )
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "kit"
            pom {
                name = "Kit"
                description = "High performance RHI interface for mods."
                url = "https://github.com/SonaGG/kit"
                licenses {
                    license {
                        name = "Apache-2.0"
                        url = "https://www.apache.org/licenses/LICENSE-2.0"
                    }
                }
                developers {
                    developer {
                        id = "sona"
                        name = "Sona Interactive"
                    }
                }
                scm {
                    connection = "scm:git:git://github.com/SonaGG/kit.git"
                    developerConnection = "scm:git:ssh://github.com/SonaGG/kit.git"
                    url = "https://github.com/SonaGG/kit"
                }
            }
        }
    }
    repositories {
        maven {
            name = "Clover"
            url = uri(
                setting("cloverUrl", "CLOVER_MAVEN_URL")
                    ?: if (version.toString().endsWith("SNAPSHOT")) {
                        "https://maven.cloverclient.com/snapshots"
                    } else {
                        "https://maven.cloverclient.com/releases"
                    },
            )
            credentials {
                username = setting("cloverUsername", "CLOVER_MAVEN_USERNAME")
                password = setting("cloverPassword", "CLOVER_MAVEN_PASSWORD")
            }
        }
    }
}

fun setting(property: String, environment: String): String? =
    (providers.gradleProperty(property).orNull ?: providers.environmentVariable(environment).orNull)
        ?.takeIf { it.isNotBlank() }
