import org.gradle.api.tasks.compile.JavaCompile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.3.21"
    id("com.gradleup.shadow") version "9.3.0"
    id("de.eldoria.plugin-yml.bukkit") version "0.8.0"
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

group = "me.gamingoninslin"
description = "SF_SimpleUtils - SimpleUtils for Slimefun Legacy"

val mainPackage = "me.gamingoninslin.sf_simpleutils"
val paperApiVersion = providers.gradleProperty("paperApiVersion").orElse("1.21.11-R0.1-SNAPSHOT")
// JitPack cannot build wickidcow/Slimefun-Legacy (its jitpack.yml still runs a Maven
// install step against a Gradle-only repo), so the API jar is pulled straight from
// the GitHub release asset instead of a JitPack coordinate.
val slimefunReleaseTag = providers.gradleProperty("slimefunReleaseTag").orElse("v4.1.51")
val slimefunReleaseVersion = providers.gradleProperty("slimefunReleaseVersion").orElse("4.1.51")
val targetJvm = providers.gradleProperty("targetJvm").orElse("21").get().toInt()
version = providers.gradleProperty("buildVersion").orElse("1.0.0").get()

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://central.sonatype.com/repository/maven-snapshots/")
    maven("https://repo.alessiodp.com/releases/")
    maven("https://jitpack.io")
    maven("https://repo.extendedclip.com/releases/")
    ivy {
        url = uri("https://github.com/wickidcow/Slimefun-Legacy/releases/download/${slimefunReleaseTag.get()}")
        patternLayout { artifact("[module]-Legacy[revision].[ext]") }
        metadataSources { artifact() }
    }
}

dependencies {
    compileOnly(kotlin("stdlib"))
    compileOnly(kotlin("reflect"))
    compileOnly("io.papermc.paper:paper-api:${paperApiVersion.get()}")
    compileOnly("Slimefun:Slimefun:${slimefunReleaseVersion.get()}")
    compileOnly("com.github.schntgaispock:SlimeHUD:1.3.0")
    compileOnly("me.clip:placeholderapi:2.11.6")
    testImplementation("junit:junit:4.13.2")
    implementation("org.bstats:bstats-bukkit:3.1.0")
}

java {
    disableAutoTargetJvm()
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    sourceCompatibility = JavaVersion.toVersion(targetJvm)
    targetCompatibility = JavaVersion.toVersion(targetJvm)
}

tasks.withType<JavaCompile>().configureEach { options.release.set(targetJvm) }

kotlin {
    jvmToolchain(21)
    compilerOptions {
        javaParameters = true
        jvmTarget = JvmTarget.fromTarget(targetJvm.toString())
    }
}

// Do not leave a second thin JAR in build/libs where packaging automation could
// accidentally select it over the shaded one.
tasks.named("jar") {
    enabled = false
}

tasks.shadowJar {
    fun doRelocate(from: String, to: String? = null) {
        val last = to ?: from.split(".").last()
        relocate(from, "$mainPackage.libs.$last")
    }
    doRelocate("org.bstats")
    minimize()
    archiveClassifier = ""
    archiveFileName.set("SF_SimpleUtils-${project.version}.jar")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

bukkit {
    main = "$mainPackage.SimpleUtils"
    apiVersion = "1.21"
    authors = listOf("GamingOnInsulin")
    description = "SF_SimpleUtils - SimpleUtils for Slimefun Legacy"
    depend = listOf("Slimefun")
    softDepend = listOf("PlaceholderAPI")
    commands {
        register("sfrecipe") {
            description = "Browse and track Slimefun or vanilla recipes"
            usage = "/sfrecipe [stop|track <Slimefun ID>]"
        }
    }
}

tasks {
    runServer {
        jvmArgs("-Dcom.mojang.eula.agree=true")
        minecraftVersion("26.3")
    }
}
