package com.tom.rv2ide.artificial.agentic

import org.junit.Assert.*
import org.junit.Test

class AgentPlanTest {

  private val reply = """
    Here is my plan.
    **PLAN_TITLE:** Add dark mode toggle
    STEPS:
    1. Add a preference key
    2) Read it in MainActivity
    FILES:
    - modify `app/src/main/java/demo/MainActivity.kt` — apply theme
    - create app/src/main/res/xml/prefs.xml – settings screen
    - update app/build.gradle.kts
    RISKS:
    * Recreating the activity loses state
    VERIFY:
    - :app:assembleDebug
    Files are listed above.
  """.trimIndent()

  @Test
  fun parsesStructuredPlan() {
    val p = AgentPlan.parse(reply)
    assertTrue(p.structured)
    assertEquals("Add dark mode toggle", p.title)
    assertEquals(listOf("Add a preference key", "Read it in MainActivity"), p.steps)
    assertEquals(3, p.files.size)
    assertEquals(AgentPlan.FileChange("modify", "app/src/main/java/demo/MainActivity.kt", "apply theme"), p.files[0])
    assertEquals("create", p.files[1].action)
    assertEquals("modify", p.files[2].action) // "update" normalised
    assertEquals(listOf("Recreating the activity loses state"), p.risks)
    assertEquals(listOf(":app:assembleDebug"), p.verify)
  }

  @Test
  fun formatRoundTrips() {
    val p = AgentPlan.parse(reply)
    val again = AgentPlan.parse(AgentPlan.format(p))
    assertEquals(p.title, again.title)
    assertEquals(p.steps, again.steps)
    assertEquals(p.files, again.files)
    assertEquals(p.verify, again.verify)
  }

  @Test
  fun unstructuredReplyKeptRaw() {
    val p = AgentPlan.parse("I would first look at the manifest and then add a service.")
    assertFalse(p.structured)
    assertEquals("Plan", p.title)
    assertTrue(AgentPlan.format(p).contains("manifest"))
  }

  @Test
  fun promptsSeparatePlanningFromBuilding() {
    val planning = AgentPlan.planningPrompt("add login", "use Firebase")
    assertTrue(planning.contains("PLANNING ONLY"))
    assertTrue(planning.contains("use Firebase"))
    val build = AgentPlan.buildPrompt("add login", "STEPS:\n1. x")
    assertTrue(build.contains("IMPLEMENT THE APPROVED PLAN"))
    assertTrue(build.contains("1. x"))
    assertTrue(AgentPlan.walkthrough(AgentPlan.parse(reply), 2).contains("2 file(s) changed"))
  }
}
