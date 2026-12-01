package br.com.pestinha

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {
    private val MODELS = listOf("gemini-2.5-flash-lite", "gemini-2.5-flash", "gemini-flash-latest")
    private const val HORDE = "https://aihorde.net/api/v2/generate/text/"

    private fun call(key: String, model: String, body: JSONObject): Pair<Int, String> {
        val conn = URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent").openConnection() as HttpURLConnection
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
        return Pair(code, raw)
    }

    private fun extract(raw: String): String? {
        return try {
            val parts = JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return null
            val sb = StringBuilder()
            for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text", ""))
            val t = sb.toString().replace("**", "").trim()
            if (t.isEmpty()) null else t
        } catch (e: Exception) { null }
    }

    private fun horde(name: String, persona: String, history: List<Pair<String, String>>): String? {
        val sb = StringBuilder(persona).append("\n\n")
        for (h in history) {
            if (h.first == "user") sb.append("Você: ") else sb.append(name).append(": ")
            sb.append(h.second).append("\n")
        }
        sb.append(name).append(":")
        val stop = JSONArray().put("\nVocê:").put("\n" + name + ":")
        val params = JSONObject().put("max_length", 100).put("max_context_length", 1500).put("stop_sequence", stop)
        val body = JSONObject().put("prompt", sb.toString()).put("params", params)

        val conn = URL(HORDE + "async").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("apikey", "0000000000")
        conn.setRequestProperty("Client-Agent", "python-pet:1:amigo")
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = conn.responseCode
        if (code !in 200..299) return null
        val id = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optString("id", "")
        if (id.isEmpty()) return null

        for (i in 0 until 40) {
            Thread.sleep(3000)
            val c = URL(HORDE + "status/" + id).openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.setRequestProperty("Client-Agent", "python-pet:1:amigo")
            if (c.responseCode !in 200..299) continue
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            if (j.optBoolean("done", false)) {
                val g = j.optJSONArray("generations")?.optJSONObject(0)?.optString("text", "") ?: ""
                val t = g.replace("**", "").trim()
                return if (t.isEmpty()) null else t
            }
        }
        return null
    }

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

        val attempts = mutableListOf<Pair<String, Boolean>>()
        if (search) { for (m in MODELS) attempts.add(Pair(m, true)) }
        for (m in MODELS) attempts.add(Pair(m, false))

        var lastCode = 0
        var lastMsg = ""
        for (a in attempts) {
            val body = JSONObject().put("contents", contents).put("systemInstruction", system)
            if (a.second) body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            val res = try { call(key, a.first, body) } catch (e: Exception) { Pair(-1, "") }
            if (res.first in 200..299) {
                val text = extract(res.second)
                if (text != null) return text
                continue
            }
            lastCode = res.first
            lastMsg = try { JSONObject(res.second).optJSONObject("error")?.optString("message", "") ?: "" } catch (e: Exception) { "" }
            if (res.first == 400 || res.first == 401 || res.first == 403) {
                return "Erro " + res.first + ": " + lastMsg
            }
        }
        val backup = try { horde(name, persona, history) } catch (e: Exception) { null }
        if (backup != null) return backup
        return "Erro " + lastCode + ": o Google e o plano B estão ocupados. Espera um minutinho e tenta de novo."
    }
        fun askFast(key: String, name: String, history: List<Pair<String, String>>): String {
        val contents = JSONArray()
        for (h in history.takeLast(4)) {
            val part = JSONObject().put("text", h.second)
            contents.put(JSONObject().put("role", h.first).put("parts", JSONArray().put(part)))
        }
        val persona = "Você é " + name + ", amigo do usuário. Fale em português do Brasil, informal e natural. " +
            "Responda como numa conversa falada, em uma ou duas frases curtas. Sem emoji, lista ou markdown."
        val system = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", persona)))
        val body = JSONObject().put("contents", contents)
            .put("systemInstruction", system)
            .put("generationConfig", JSONObject().put("maxOutputTokens", 120))
        val conn = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 7000
        conn.readTimeout = 14000
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("x-goog-api-key", key)
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return if (code in 200..299) extract(raw) ?: "Não consegui pensar numa resposta." else "Erro: o Gemini está ocupado. Tenta de novo."
        }
        
}
