/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.artificial.agentic

import java.io.File

/**
 * What the on-device Android Code Studio build environment and the open project actually use, so
 * the AI writes code and build changes that build *here* (installed JDK/SDK, the project's own
 * Gradle/AGP/Kotlin versions and style). Plain file reads; no Android APIs, unit tested.
 */
object IdeEnvironment {

  data class Profile(
      val jdk: String?,
      val sdkPlatforms: List<Int>,
      val buildTools: List<String>,
      val ndk: List<String>,
      val gradle: String?,
      val agp: String?,
      val kotlin: String?,
      val compileSdk: Int?,
      val minSdk: Int?,
      val targetSdk: Int?,
      val compose: Boolean,
      val versionCatalog: Boolean,
      val kotlinDsl: Boolean,
      val language: String,
  )

  private const val MAX_READ = 200_000L

  private fun read(f: File): String = if (f.isFile && f.length() <= MAX_READ) runCatching { f.readText() }.getOrDefault("") else ""

  /** java-17-openjdk → 17; also reads the JDK's `release` file. */
  fun jdkVersion(javaHome: File?): String? {
    if (javaHome == null) return null
    Regex("""JAVA_VERSION="?([0-9][0-9.]*)""").find(read(File(javaHome, "release")))?.let { return it.groupValues[1] }
    return Regex("""java-(\d+)""").find(javaHome.name)?.groupValues?.get(1)
  }

  fun sdkPlatforms(androidHome: File?): List<Int> =
      androidHome?.let { File(it, "platforms").listFiles() }.orEmpty()
          .mapNotNull { Regex("""^android-(\d+)""").find(it.name)?.groupValues?.get(1)?.toIntOrNull() }
          .distinct().sorted()

  private fun subdirs(dir: File?): List<String> =
      dir?.listFiles().orEmpty().filter { it.isDirectory }.map { it.name }.sorted()

  /** All Gradle build scripts of the project (bounded, build/ and hidden folders skipped). */
  fun buildScripts(root: File): List<File> =
      root.walkTopDown()
          .onEnter { it == root || (!it.name.startsWith(".") && it.name != "build" && it.name != "node_modules") }
          .maxDepth(3)
          .filter { it.isFile && (it.name.endsWith(".gradle") || it.name.endsWith(".gradle.kts")) }
          .take(30)
          .toList()

  fun detect(root: File, javaHome: File?, androidHome: File?): Profile {
    val scripts = buildScripts(root)
    val scriptText = scripts.joinToString("\n") { read(it) }
    val catalog = File(root, "gradle/libs.versions.toml")
    val toml = read(catalog)
    val all = scriptText + "\n" + toml
    val wrapper = read(File(root, "gradle/wrapper/gradle-wrapper.properties"))

    fun tomlVersion(vararg keys: String): String? = keys.firstNotNullOfOrNull { k ->
      Regex("""(?m)^\s*$k\s*=\s*"([^"]+)"""").find(toml)?.groupValues?.get(1)
    }
    val agp = tomlVersion("agp", "androidGradlePlugin", "android-gradle-plugin", "androidGradle")
        ?: Regex("""com\.android\.tools\.build:gradle:([0-9][\w.\-]*)""").find(all)?.groupValues?.get(1)
        ?: Regex("""id\s*\(?\s*["']com\.android\.(?:application|library)["']\s*\)?\s*version\s*["']([^"']+)""").find(all)?.groupValues?.get(1)
    val kotlin = tomlVersion("kotlin", "kotlinVersion", "kotlin-version")
        ?: Regex("""org\.jetbrains\.kotlin:kotlin-gradle-plugin:([0-9][\w.\-]*)""").find(all)?.groupValues?.get(1)
        ?: Regex("""(?:id\s*\(?\s*["']org\.jetbrains\.kotlin\.android["']\s*\)?|kotlin\s*\(\s*["']android["']\s*\))\s*version\s*["']([^"']+)""").find(all)?.groupValues?.get(1)
        ?: Regex("""kotlin_version\s*=\s*["']([^"']+)""").find(all)?.groupValues?.get(1)
    fun sdk(name: String): Int? =
        Regex("""\b$name(?:Version)?\s*(?:=|\()?\s*(\d{2})\b""").find(scriptText)?.groupValues?.get(1)?.toIntOrNull()
    val src = File(root, "app/src/main")
    val kotlinFiles = src.walkTopDown().maxDepth(12).take(4000).count { it.extension == "kt" }
    val javaFiles = src.walkTopDown().maxDepth(12).take(4000).count { it.extension == "java" }

    return Profile(
        jdk = jdkVersion(javaHome),
        sdkPlatforms = sdkPlatforms(androidHome),
        buildTools = subdirs(androidHome?.let { File(it, "build-tools") }),
        ndk = subdirs(androidHome?.let { File(it, "ndk") }),
        gradle = Regex("""gradle-([0-9][\w.\-]*?)-(?:bin|all)\.zip""").find(wrapper)?.groupValues?.get(1),
        agp = agp,
        kotlin = kotlin,
        compileSdk = sdk("compileSdk"),
        minSdk = sdk("minSdk"),
        targetSdk = sdk("targetSdk"),
        compose = Regex("""compose\s*=\s*true|compose\s+true|androidx\.compose""").containsMatchIn(all),
        versionCatalog = toml.isNotBlank(),
        kotlinDsl = scripts.any { it.name.endsWith(".kts") },
        language = when { kotlinFiles > 0 && javaFiles == 0 -> "Kotlin"; javaFiles > 0 && kotlinFiles == 0 -> "Java"; kotlinFiles + javaFiles == 0 -> "unknown"; else -> "Kotlin + Java" },
    )
  }

  /** Instructions given to the AI with every project request. */
  fun prompt(p: Profile): String = buildString {
    appendLine("ANDROID CODE STUDIO BUILD ENVIRONMENT (builds run on this phone; your changes must build here):")
    appendLine("- JDK: ${p.jdk ?: "unknown"} (the IDE's own JDK; keep Java/Kotlin jvmTarget ≤ ${p.jdk?.substringBefore('.') ?: "17"})")
    appendLine("- Installed Android SDK platforms: ${p.sdkPlatforms.ifEmpty { null }?.joinToString { "android-$it" } ?: "unknown"}")
    if (p.buildTools.isNotEmpty()) appendLine("- Installed build-tools: ${p.buildTools.joinToString()}")
    appendLine("- NDK: ${if (p.ndk.isEmpty()) "not installed (do not add native/C++ code or externalNativeBuild)" else p.ndk.joinToString()}")
    appendLine("- Project: Gradle ${p.gradle ?: "?"}, AGP ${p.agp ?: "?"}, Kotlin ${p.kotlin ?: "?"}, compileSdk ${p.compileSdk ?: "?"}, minSdk ${p.minSdk ?: "?"}, targetSdk ${p.targetSdk ?: "?"}")
    appendLine("- Style: ${p.language}${if (p.compose) ", Jetpack Compose" else ", XML views"}, ${if (p.kotlinDsl) "Kotlin DSL (.gradle.kts)" else "Groovy (.gradle)"}${if (p.versionCatalog) ", version catalog (gradle/libs.versions.toml)" else ""}")
    appendLine("RULES FOR THIS ENVIRONMENT:")
    val maxSdk = p.sdkPlatforms.maxOrNull()
    if (maxSdk != null) appendLine("- Never set compileSdk/targetSdk above $maxSdk (highest installed platform).")
    appendLine("- Keep the project's Gradle, AGP and Kotlin versions. Change them only if the error is a version incompatibility, and say why.")
    appendLine("- Follow the project's existing style (language, UI toolkit, DSL, version catalog). Do not convert between them.")
    appendLine("- Prefer libraries already used by the project; add a dependency only when needed, with a version that exists, in the same way the project declares others.")
    appendLine("- Do not add annotation processors/plugins (kapt, ksp, Hilt, Room compiler) unless the task requires them.")
    appendLine("- Never edit local.properties, sdk.dir, signing configs or files under build/.")
  }.trimEnd()
}
