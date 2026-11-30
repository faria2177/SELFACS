package com.tom.rv2ide.artificial.agentic

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class DeepBuildAnalysisTest {

  private fun project(): File {
    val root = Files.createTempDirectory("deep").toFile().canonicalFile
    File(root, "app/src/main/java/demo").mkdirs()
    File(root, "app/src/main/java/demo/Main.kt").writeText((1..30).joinToString("\n") { if (it == 12) "  val x = fooBar()" else "// line $it" } + "\n")
    File(root, "gradle/wrapper").mkdirs()
    File(root, "gradle/wrapper/gradle-wrapper.properties").writeText("distributionUrl=https\\://services.gradle.org/distributions/gradle-9.0.0-bin.zip\n")
    File(root, "gradle/libs.versions.toml").writeText("[versions]\nagp = \"8.13.0\"\nkotlin = \"2.1.0\"\n")
    File(root, "app/build.gradle.kts").writeText("plugins { id(\"com.android.application\") }\nandroid {\n  compileSdk = 35\n  defaultConfig { minSdk = 24\n targetSdk = 35 }\n  buildFeatures { compose = true }\n}\n")
    return root
  }

  @Test
  fun categorisesCommonFailures() {
    assertEquals(BuildErrors.Category.COMPILE, BuildErrors.categories("e: file:///p/A.kt:3:1 Unresolved reference 'x'").first())
    assertTrue(BuildErrors.Category.DEPENDENCY in BuildErrors.categories("Could not resolve com.foo:bar:1.0."))
    assertTrue(BuildErrors.Category.SDK_MISSING in BuildErrors.categories("Failed to find target with hash string 'android-36'"))
    assertTrue(BuildErrors.Category.VERSION_MISMATCH in BuildErrors.categories("Inconsistent JVM-target compatibility detected"))
    assertTrue(BuildErrors.Category.MANIFEST in BuildErrors.categories("Manifest merger failed : android:exported needs"))
    assertTrue(BuildErrors.Category.NETWORK in BuildErrors.categories("java.net.UnknownHostException: dl.google.com"))
    assertTrue(BuildErrors.categories("BUILD SUCCESSFUL").isEmpty())
  }

  @Test
  fun extractsCodeAroundErrorLines() {
    val root = project()
    val log = "e: file://${root.path}/app/src/main/java/demo/Main.kt:12:11 Unresolved reference 'fooBar'.\n" +
        "e: file:///etc/passwd:1:1 outside\n"
    val locs = BuildErrors.locations(log)
    assertEquals(12, locs.first().line)
    val ctx = BuildErrors.codeContext(root, locs)
    assertTrue(ctx.contains("app/src/main/java/demo/Main.kt (error at line 12)"))
    assertTrue(ctx.contains(">   12 |   val x = fooBar()"))
    assertTrue(ctx.contains("    4 | // line 4"))
    assertFalse(ctx.contains("passwd"))
    val prompt = BuildErrors.prompt(BuildLogCapture.Snapshot(BuildLogCapture.State.FAILED, listOf(":app:assembleDebug"), log, 0), "", root)
    assertTrue(prompt.contains("ROOT CAUSE"))
    assertTrue(prompt.contains("Kotlin/Java compile error"))
    assertTrue(prompt.contains("CODE AT THE ERROR LOCATIONS"))
  }

  @Test
  fun detectsProjectAndInstalledEnvironment() {
    val root = project()
    val sdk = Files.createTempDirectory("sdk").toFile()
    File(sdk, "platforms/android-34").mkdirs(); File(sdk, "platforms/android-35").mkdirs()
    File(sdk, "build-tools/35.0.0").mkdirs()
    val jdk = Files.createTempDirectory("jdk").toFile().let { File(it, "java-17-openjdk").apply { mkdirs() } }
    val p = IdeEnvironment.detect(root, jdk, sdk)
    assertEquals("17", p.jdk)
    assertEquals(listOf(34, 35), p.sdkPlatforms)
    assertEquals(listOf("35.0.0"), p.buildTools)
    assertTrue(p.ndk.isEmpty())
    assertEquals("9.0.0", p.gradle)
    assertEquals("8.13.0", p.agp)
    assertEquals("2.1.0", p.kotlin)
    assertEquals(35, p.compileSdk); assertEquals(24, p.minSdk); assertEquals(35, p.targetSdk)
    assertTrue(p.compose); assertTrue(p.versionCatalog); assertTrue(p.kotlinDsl)
    assertEquals("Kotlin", p.language)
    val text = IdeEnvironment.prompt(p)
    assertTrue(text.contains("Never set compileSdk/targetSdk above 35"))
    assertTrue(text.contains("NDK: not installed"))
    assertTrue(text.contains("Gradle 9.0.0, AGP 8.13.0, Kotlin 2.1.0"))
  }
}
