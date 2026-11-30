package br.com.pestinha

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {
    private const val MODEL = "gemini-flash-latest"

    fun ask(key: String, name: String, history: List<Pair<String, String>>, search: Boolean): String {
        val persona = "Você é " + name + ", um amigo que mora na tela do celular do usuário. Você parece uma TV antiga de terno e gravata vermelha, com olhos e boca na tela. " +
            "Fale em português do Brasil, informal, em 1 a 3 frases curtas. Tenha personalidade, humor, opinião própria e reações de verdade, como um amigo. " +
            "Você NÃO é um assistente de IA: nunca diga 'como posso ajudar', 'sou um modelo de linguagem' nem frases de atendimento. " +
            "Se o usuário pedir uma informação ou pesquisa, responda direto com a informação certa, mas no seu jeito de amigo, sem enrolar. Não use markdown nem listas com asteriscos."
        val contents = JSONArray()
        for (h in history) {
            val part = JSONObject().put("text", h.second)
            contents.put(JSONObject().put("role", h.first).put("parts", JSONArray().put(part)))
        }
        val system = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", persona)))
        val body = JSONObject().put("contents", contents).put("systemInstruction", system)
        if (search) body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))

        val conn = URL("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent").openConnection() as HttpURLConnection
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
        val json = try { JSONObject(raw) } catch (e: Exception) { return "Erro " + code }
        if (code !in 200..299) {
            return "Erro " + code + ": " + (json.optJSONObject("error")?.optString("message", "") ?: "")
        }
        val parts = json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: return "Fiquei sem palavras. Tenta de novo?"
        val sb = StringBuilder()
        for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text", ""))
        return sb.toString().replace("**", "").trim()
    }
}
