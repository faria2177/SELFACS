/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.artificial.agents.compatible

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject

/** Live model lists, so SELFACS never depends on hardcoded (quickly outdated) model names. */
object ProviderModels {

  fun supports(providerId: String) = providerId in setOf("openrouter", "aistudio", "github", FreeLlmApi.ID)

  fun needsKey(providerId: String) = providerId != "openrouter"

  fun pickerTitle(providerId: String) = when (providerId) {
    "openrouter" -> "Free OpenRouter models"
    "aistudio" -> "Google AI Studio models"
    "github" -> "GitHub Models"
    FreeLlmApi.ID -> "FreeLLMAPI models (ready now)"
    else -> "Models"
  }

  /** [endpoint] is only used by self-hosted providers (FreeLLMAPI). */
  fun fetch(providerId: String, key: String, endpoint: String? = null): List<ModelList.FreeModel> = when (providerId) {
    FreeLlmApi.ID -> {
      val chat = endpoint ?: FreeLlmApi.DEFAULT_ENDPOINT
      require(FreeLlmApi.isAllowedEndpoint(chat)) { "Invalid FreeLLMAPI endpoint" }
      FreeLlmApi.parseModels(get(FreeLlmApi.modelsUrl(chat), key, github = false))
    }
    "openrouter" -> OpenRouterModels.fetchFree()
    "aistudio" -> {
      val body = get("https://generativelanguage.googleapis.com/v1beta/openai/models", key, github = false)
      val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
      ModelList.geminiChatModels((0 until data.length()).map { data.getJSONObject(it).optString("id") })
    }
    "github" -> {
      val body = get("https://models.github.ai/catalog/models", key, github = true)
      val arr = JSONArray(body)
      ModelList.githubChatModels((0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        val outputs = o.optJSONArray("supported_output_modalities")
        val text = outputs == null || (0 until outputs.length()).any { outputs.optString(it) == "text" }
        Triple(o.optString("id"), o.optString("name", o.optString("id")), o.optString("rate_limit_tier") to text)
      })
    }
    else -> emptyList()
  }

  private fun get(url: String, key: String, github: Boolean): String {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
      connectTimeout = 15000
      readTimeout = 30000
      setRequestProperty("Authorization", "Bearer $key")
      setRequestProperty("User-Agent", "SELFACS")
      if (github) {
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
      } else setRequestProperty("Accept", "application/json")
    }
    try {
      val code = conn.responseCode
      if (code != 200) {
        val detail = runCatching { conn.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
            .replace(key, "***").replace(Regex("\\s+"), " ").take(200)
        val hint = when (code) {
          401, 403 -> if (github) " — the token needs the \"Models: Read\" permission" else " — check the API key"
          else -> ""
        }
        throw IllegalStateException("Model list: HTTP $code$hint${if (detail.isNotBlank()) "\n$detail" else ""}")
      }
      return conn.inputStream.bufferedReader().use { r ->
        val sb = StringBuilder(); val buf = CharArray(8192)
        while (true) { val n = r.read(buf); if (n < 0) break; check(sb.length + n <= 8_000_000) { "Model list too large" }; sb.append(buf, 0, n) }
        sb.toString()
      }
    } finally {
      conn.disconnect()
    }
  }
}
