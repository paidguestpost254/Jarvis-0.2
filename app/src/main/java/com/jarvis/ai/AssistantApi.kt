package com.jarvis.ai

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AssistantApi {
    private val client = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
    fun ask(provider: String, apiKey: String, prompt: String): String {
        require(apiKey.isNotBlank()) { "Add your API key in Settings first." }
        val json = if (provider == "OpenAI") {
            JSONObject().put("model", "gpt-4o-mini")
                .put("messages", JSONArray().put(JSONObject().put("role","system").put("content","You are Jarvis, a warm, cute, helpful virtual assistant. Keep replies natural and concise."))
                    .put(JSONObject().put("role","user").put("content",prompt)))
                .toString()
        } else {
            JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text","You are Jarvis, a warm, cute, helpful virtual assistant. Keep replies natural and concise.\n\n$prompt")))))
                .toString()
        }
        val url = if (provider == "OpenAI") "https://api.openai.com/v1/chat/completions"
                  else "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key=$apiKey"
        val builder = Request.Builder().url(url).post(json.toRequestBody("application/json".toMediaType()))
        if (provider == "OpenAI") builder.header("Authorization", "Bearer $apiKey")
        val response = client.newCall(builder.build()).execute()
        val body = response.body?.string().orEmpty()
        if (!response.isSuccessful) throw IllegalStateException("AI error ${response.code}: ${body.take(300)}")
        val obj = JSONObject(body)
        return if (provider == "OpenAI") obj.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
               else obj.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
    }
}
