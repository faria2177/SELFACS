/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.artificial.agents.compatible

import java.net.URI
import org.json.JSONObject

/**
 * Helpers for a self-hosted FreeLLMAPI router (https://github.com/tashfeenahmed/freellmapi),
 * e.g. running in Termux on the same phone. Android-free so it can be unit tested.
 *
 * The router itself aggregates many free providers and fails over between them; SELFACS only
 * talks to one local OpenAI-compatible endpoint with the router's unified `freellmapi-…` key.
 */
object FreeLlmApi {

  const val ID = "freellmapi"
  const val DEFAULT_ENDPOINT = "http://127.0.0.1:3001/v1/chat/completions"
  /** Dashboard of `npm run dev` (the Termux guide); a production build serves it on :3001. */
  const val DASHBOARD = "http://127.0.0.1:5173"
  private const val CHAT_PATH = "/v1/chat/completions"

  /**
   * Only the router's chat-completions path on this device or a private network (LAN, Tailscale).
   * Plain HTTP is accepted there because the traffic never leaves the device/network; public
   * hosts must use HTTPS.
   */
  fun isAllowedEndpoint(endpoint: String): Boolean = try {
    val uri = URI(endpoint.trim())
    val host = uri.host?.lowercase()
    val scheme = uri.scheme?.lowercase()
    host != null && (scheme == "http" || scheme == "https") &&
        uri.userInfo == null && uri.query == null && uri.fragment == null &&
        (uri.port == -1 || uri.port in 1..65535) &&
        uri.path == CHAT_PATH &&
        (scheme == "https" || isPrivateHost(host))
  } catch (_: Exception) { false }

  /** localhost or a literal private IPv4 address (no DNS lookup, so no rebinding tricks). */
  fun isPrivateHost(host: String): Boolean {
    if (host == "localhost") return true
    val parts = host.split('.')
    if (parts.size != 4) return false
    val b = parts.map { p -> if (p.isEmpty() || p.length > 3 || !p.all(Char::isDigit)) return false else p.toInt() }
    if (b.any { it > 255 }) return false
    return b[0] == 127 ||                                  // loopback
        b[0] == 10 ||                                      // 10.0.0.0/8
        (b[0] == 192 && b[1] == 168) ||                    // 192.168.0.0/16
        (b[0] == 172 && b[1] in 16..31) ||                 // 172.16.0.0/12
        (b[0] == 100 && b[1] in 64..127)                   // 100.64.0.0/10 (Tailscale / CGNAT)
  }

  /** …/v1/chat/completions → …/v1/models?available=true (only models that can serve right now). */
  fun modelsUrl(endpoint: String): String =
      endpoint.trim().removeSuffix("/chat/completions") + "/models?available=true"

  /**
   * Parses the router's /v1/models body. Router entries come first (`auto`, named chains
   * `auto:<name>`, `fusion`), then real models. Claude-family discovery aliases are skipped.
   */
  fun parseModels(body: String): List<ModelList.FreeModel> {
    val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
    val router = mutableListOf<ModelList.FreeModel>()
    val models = mutableListOf<ModelList.FreeModel>()
    for (i in 0 until data.length()) {
      val o = data.optJSONObject(i) ?: continue
      val id = o.optString("id").trim()
      if (id.isEmpty() || !o.optBoolean("available", true)) continue
      val ctx = o.optInt("context_length", o.optInt("context_window", 0))
      val isRouterEntry = id == "auto" || id == "fusion" || id.startsWith("auto:")
      if (!isRouterEntry && o.optString("owned_by") == "freellmapi") continue // claude-* aliases
      val note = when {
        id == "auto" -> "router picks"
        id == "fusion" -> "multi-model, slow"
        id.startsWith("auto:") -> "your chain"
        else -> ""
      }
      val model = ModelList.FreeModel(id, o.optString("name", id), ctx, note)
      if (isRouterEntry) router += model else models += model
    }
    val order = { m: ModelList.FreeModel -> when { m.id == "auto" -> 0; m.id.startsWith("auto:") -> 1; else -> 2 } }
    return router.sortedBy(order) + models
  }

  /** `X-Routed-Via: groq/llama-3.3-70b` → safe one-line label, or null. */
  fun routedVia(header: String?): String? =
      header?.replace(Regex("[\\r\\n\\t]"), " ")?.trim()?.take(120)?.ifEmpty { null }
}
