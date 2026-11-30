package com.tom.rv2ide.artificial.agents.compatible

import org.junit.Assert.*
import org.junit.Test

class FreeLlmApiTest {

  @Test
  fun acceptsLocalAndPrivateRouterEndpoints() {
    listOf(
        FreeLlmApi.DEFAULT_ENDPOINT,
        "http://localhost:3001/v1/chat/completions",
        "http://192.168.1.25:3001/v1/chat/completions",
        "http://10.0.0.7:3001/v1/chat/completions",
        "http://172.20.1.2:3001/v1/chat/completions",
        "http://100.101.5.9:3001/v1/chat/completions",
        "https://router.example.com/v1/chat/completions",
    ).forEach { assertTrue(it, FreeLlmApi.isAllowedEndpoint(it)) }
  }

  @Test
  fun rejectsPublicHttpAndOddUrls() {
    listOf(
        "http://example.com:3001/v1/chat/completions",   // public host over HTTP
        "http://8.8.8.8:3001/v1/chat/completions",
        "http://172.32.0.1:3001/v1/chat/completions",    // outside 172.16/12
        "http://192.168.1.256:3001/v1/chat/completions",
        "http://127.0.0.1:3001/v1/models",               // wrong path
        "http://user:pw@127.0.0.1:3001/v1/chat/completions",
        "http://127.0.0.1:3001/v1/chat/completions?x=1",
        "ftp://127.0.0.1/v1/chat/completions",
        "not a url",
    ).forEach { assertFalse(it, FreeLlmApi.isAllowedEndpoint(it)) }
  }

  @Test
  fun buildsModelsUrl() {
    assertEquals("http://127.0.0.1:3001/v1/models?available=true", FreeLlmApi.modelsUrl(FreeLlmApi.DEFAULT_ENDPOINT))
  }

  @Test
  fun parsesRouterModelsWithRouterEntriesFirst() {
    val body = """
      {"object":"list","data":[
        {"id":"fusion","owned_by":"freellmapi","available":true,"context_length":32000},
        {"id":"auto","owned_by":"freellmapi","available":true,"context_length":128000},
        {"id":"claude-sonnet","owned_by":"freellmapi","available":true},
        {"id":"auto:coding","owned_by":"freellmapi","available":true},
        {"id":"auto:empty","owned_by":"freellmapi","available":false},
        {"id":"llama-3.3-70b","owned_by":"groq","available":true,"context_length":131072},
        {"id":"off-model","owned_by":"x","available":false}
      ]}
    """.trimIndent()
    val ids = FreeLlmApi.parseModels(body).map { it.id }
    assertEquals(listOf("auto", "auto:coding", "fusion", "llama-3.3-70b"), ids)
    assertTrue(ModelList.isValid(ids))
  }

  @Test
  fun sanitizesRoutedViaHeader() {
    assertEquals("groq/llama-3.3-70b", FreeLlmApi.routedVia(" groq/llama-3.3-70b "))
    assertEquals("a b", FreeLlmApi.routedVia("a\nb"))
    assertNull(FreeLlmApi.routedVia(""))
    assertNull(FreeLlmApi.routedVia(null))
  }
}
