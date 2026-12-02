package br.com.pestinha

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ScreenGemini {
    fun ask(key: String, name: String, question: String, image: ByteArray): String {
        val prompt = "Você é " + name + ", amigo do usuário. Analise a imagem da tela e responda em português do Brasil, de forma clara e útil. " +
            "Ajude a traduzir textos, entender mensagens de erro e código, ou responder perguntas sobre o que aparece. " +
            "Não invente texto que não consiga ler. Pergunta do usuário: " + question

        val parts = JSONArray()
            .put(JSONObject().put("text", prompt))
            .put(JSONObject().put("inline_data", JSONObject()
                .put("mime_type", "image/jpeg")
                .put("data", Base64.encodeToString(image, Base64.NO_WRAP))))

        val contents = JSONArray().put(JSONObject()
            .put("role", "user")
            .put("parts", parts))
        val body = JSONObject()
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", 500))

        val models = listOf("gemini-2.5-flash-lite", "gemini-2.5-flash")
        for (model in models) {
            try {
                val conn = URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent")
                    .openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 15000
                conn.readTimeout = 45000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", key)
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toString().toByteArray()) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() } ?: ""
                if (code in 200..299) {
                    val result = JSONObject(raw)
                        .optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        ?.trim()
                    if (!result.isNullOrBlank()) return result
                } else if (code == 400 || code == 401 || code == 403) {
                    return "Erro " + code + ": confira a chave do Gemini e tente de novo."
                }
            } catch (_: Exception) {
            }
        }
        return "Não consegui analisar a tela agora. Confere a internet e tenta de novo."
    }
}
