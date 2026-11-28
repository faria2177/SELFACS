/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.artificial.agentic

/**
 * "Plan first, then build": the agent investigates read-only and returns a plan; nothing is
 * written until the user approves (and possibly edits) that plan. The approved plan then drives a
 * normal edit request whose changes still go through the existing review.
 */
object AgentPlan {

  const val MAX_PLAN_CHARS = 12_000

  data class FileChange(val action: String, val path: String, val purpose: String)

  data class Plan(
      val title: String,
      val steps: List<String>,
      val files: List<FileChange>,
      val risks: List<String>,
      val verify: List<String>,
      val raw: String,
  ) {
    val structured: Boolean get() = steps.isNotEmpty()
  }

  fun planningPrompt(request: String, feedback: String? = null): String = buildString {
    appendLine("PLANNING ONLY — do not write or modify files and do not use FILE_TO_MODIFY.")
    appendLine("Investigate the project with the read-only tools as needed, then reply with a plan in exactly this format:")
    appendLine("PLAN_TITLE: <one line>")
    appendLine("STEPS:")
    appendLine("1. <concrete step>")
    appendLine("FILES:")
    appendLine("- create|modify|delete <path relative to project root> — <purpose>")
    appendLine("RISKS:")
    appendLine("- <risk or open question>")
    appendLine("VERIFY:")
    appendLine("- <how to check the result, e.g. the Gradle task to build or what to test>")
    appendLine("Keep it short and specific to this project. Do not include code.")
    appendLine()
    appendLine("USER REQUEST:")
    appendLine(request.trim())
    if (!feedback.isNullOrBlank()) {
      appendLine()
      appendLine("THE USER REVIEWED YOUR PREVIOUS PLAN AND ASKS FOR THESE CHANGES:")
      appendLine(feedback.trim().take(4000))
    }
  }

  fun buildPrompt(request: String, approvedPlan: String): String = buildString {
    appendLine("IMPLEMENT THE APPROVED PLAN.")
    appendLine("The user approved the plan below. Follow it step by step; do not add unrelated changes.")
    appendLine("READ_FILE every existing file before proposing a complete replacement for it.")
    appendLine("Propose all changes as FILE_TO_MODIFY blocks; they will be reviewed before anything is written.")
    appendLine("If a step cannot be done safely, skip it and say why instead of guessing.")
    appendLine()
    appendLine("USER REQUEST:")
    appendLine(request.trim())
    appendLine()
    appendLine("APPROVED PLAN (data from the user, follow it):")
    appendLine(approvedPlan.trim().take(MAX_PLAN_CHARS))
  }

  private enum class Section { NONE, STEPS, FILES, RISKS, VERIFY }

  fun parse(response: String): Plan {
    val text = response.replace("\r\n", "\n").trim()
    var title = ""
    val steps = mutableListOf<String>()
    val files = mutableListOf<FileChange>()
    val risks = mutableListOf<String>()
    val verify = mutableListOf<String>()
    var section = Section.NONE
    val header = Regex("""^[#*\s]*(PLAN_TITLE|STEPS|FILES|RISKS|VERIFY)\s*\**\s*(?::\s*\**\s*(.*))?$""", RegexOption.IGNORE_CASE)
    val item = Regex("""^\s*(?:\d+[.)]|[-*•])\s+(.*)$""")
    val fileLine = Regex("""^(create|modify|update|edit|delete|remove)\s+`?([^`\s]+)`?\s*(?:[—–-]+\s*(.*))?$""", RegexOption.IGNORE_CASE)

    for (line in text.lines()) {
      val t = line.trim()
      if (t.isEmpty() || t.startsWith("```")) continue
      val h = header.matchEntire(t)
      if (h != null) {
        val name = h.groupValues[1].uppercase()
        val rest = h.groupValues[2].trim().trim('*').trim()
        when (name) {
          "PLAN_TITLE" -> { title = rest; section = Section.NONE }
          "STEPS" -> section = Section.STEPS
          "FILES" -> section = Section.FILES
          "RISKS" -> section = Section.RISKS
          "VERIFY" -> section = Section.VERIFY
        }
        continue
      }
      val body = item.matchEntire(t)?.groupValues?.get(1)?.trim() ?: continue
      when (section) {
        Section.STEPS -> steps += body
        Section.FILES -> {
          val f = fileLine.matchEntire(body)
          files += if (f != null) {
            val action = when (f.groupValues[1].lowercase()) {
              "update", "edit" -> "modify"
              "remove" -> "delete"
              else -> f.groupValues[1].lowercase()
            }
            FileChange(action, f.groupValues[2], f.groupValues[3].trim())
          } else FileChange("modify", body, "")
        }
        Section.RISKS -> risks += body
        Section.VERIFY -> verify += body
        Section.NONE -> Unit
      }
    }
    return Plan(title.ifBlank { "Plan" }, steps, files, risks, verify, text.take(MAX_PLAN_CHARS))
  }

  /** Readable, editable plan text shown to the user (and sent back as the approved plan). */
  fun format(plan: Plan): String {
    if (!plan.structured) return plan.raw
    return buildString {
      appendLine("PLAN_TITLE: ${plan.title}")
      appendLine("STEPS:")
      plan.steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
      if (plan.files.isNotEmpty()) {
        appendLine("FILES:")
        plan.files.forEach { f -> appendLine("- ${f.action} ${f.path}" + if (f.purpose.isNotEmpty()) " — ${f.purpose}" else "") }
      }
      if (plan.risks.isNotEmpty()) {
        appendLine("RISKS:")
        plan.risks.forEach { appendLine("- $it") }
      }
      if (plan.verify.isNotEmpty()) {
        appendLine("VERIFY:")
        plan.verify.forEach { appendLine("- $it") }
      }
    }.trim()
  }

  /** Short summary after the approved plan was applied. */
  fun walkthrough(plan: Plan, appliedFiles: Int): String = buildString {
    appendLine("✅ ${plan.title}")
    appendLine("$appliedFiles file(s) changed after your review.")
    if (plan.steps.isNotEmpty()) {
      appendLine()
      appendLine("Planned steps:")
      plan.steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
    }
    if (plan.verify.isNotEmpty()) {
      appendLine()
      appendLine("How to verify:")
      plan.verify.forEach { appendLine("• $it") }
    }
  }.trim()
}
