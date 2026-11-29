/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.artificial.agents.compatible

import com.tom.rv2ide.artificial.exceptions.InsufficientBalanceException
import com.tom.rv2ide.artificial.exceptions.InvalidApiKeyException
import java.net.UnknownHostException

/** Pure helpers for multi-model provider configs (Android-free, unit tested). */
object ModelList {

  const val MAX_MODELS = 40
  private val validId = Regex("""^[A-Za-z0-9._:/@+\-]{1,200}$""")

  /** "a, b\nc" → [a, b, c]; trims, drops blanks/duplicates, keeps order, caps the count. */
  fun parse(text: String): List<String> =
      text.split(',', '\n', ';').map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_MODELS)

  fun isValid(models: List<String>): Boolean =
      models.isNotEmpty() && models.size <= MAX_MODELS && models.all { validId.matches(it) }

  fun join(models: List<String>): String = models.joinToString(",")

  /**
   * Whether the next model of the same provider may succeed after [error]. Key/billing problems
   * and a missing network affect every model, so they stop the model fallback.
   */
  fun tryNextModel(error: Throwable): Boolean =
      when (error) {
        is InvalidApiKeyException, is InsufficientBalanceException, is UnknownHostException -> false
        else -> true
      }

  data class FreeModel(val id: String, val name: String, val contextLength: Int, val note: String = "")

  private val nonChatGemini = listOf("embed", "tts", "image", "imagen", "live", "audio", "veo", "aqa", "robotics", "computer-use", "learnlm")

  /** Google AI Studio model IDs (from /openai/models) usable for chat; Flash first (free tier). */
  fun geminiChatModels(ids: List<String>): List<FreeModel> =
      ids.asSequence()
          .map { it.removePrefix("models/").trim() }
          .filter { it.startsWith("gemini") || it.startsWith("gemma") }
          .filter { id -> nonChatGemini.none { it in id } }
          .distinct()
          .map { FreeModel(it, it, 0) }
          .sortedWith(
              compareBy<FreeModel> { m ->
                when {
                  "flash-lite" in m.id -> 1
                  "flash" in m.id -> 0
                  m.id.startsWith("gemma") -> 3
                  "pro" in m.id -> 2
                  else -> 4
                }
              }
                  .thenBy { if ("preview" in it.id || "exp" in it.id) 1 else 0 }
                  .thenByDescending { it.id }
          )
          .toList()

  /**
   * GitHub Models catalog entries (id, name, rate-limit tier, outputs text?). "low" tier models
   * allow the most free requests, so they come first.
   */
  fun githubChatModels(entries: List<Triple<String, String, Pair<String, Boolean>>>): List<FreeModel> =
      entries.asSequence()
          .filter { (id, _, t) -> id.isNotBlank() && t.second && "embedding" !in id }
          .map { (id, name, t) -> FreeModel(id, name, 0, t.first) }
          .distinctBy { it.id }
          .sortedWith(
              compareBy<FreeModel> { when (it.note) { "low" -> 0; "high" -> 1; else -> 2 } }.thenBy { it.id }
          )
          .toList()

  /** OpenRouter /models entries that cost nothing, coding models first, then larger context. */
  fun freeModels(all: List<Triple<String, String, Pair<String, Int>>>): List<FreeModel> =
      all.asSequence()
          .filter { (id, _, pc) -> id.endsWith(":free") || pc.first == "free" }
          .map { (id, name, pc) -> FreeModel(id, name, pc.second) }
          .distinctBy { it.id }
          .sortedWith(
              compareByDescending<FreeModel> { "coder" in it.id || "code" in it.name.lowercase() }
                  .thenByDescending { it.contextLength }
                  .thenBy { it.id }
          )
          .toList()
}
