package com.movtery.zalithlauncher.ai

import com.movtery.zalithlauncher.setting.VidroSettings
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Cliente da IA (Google Gemini, plano gratuito com chave própria) */
object HazeAi {
    private const val SYSTEM =
        "Você é o assistente do Haze Launcher. Responda apenas sobre Minecraft Java, mods, versões, " +
                "Java, desempenho do jogo e análise de crash logs. Se a pergunta fugir disso, diga que só " +
                "responde esses assuntos. Responda em português, de forma curta e com passos práticos."

    /** Resposta principal: análise de log e perguntas são locais; a chave do Gemini é só opcional */
    fun respond(text: String, crash: Boolean): Result<String> {
        if (crash) return Result.success(HazeBrain.analyzeLog(text))
        val key = VidroSettings.aiKey.getValue().trim()
        if (key.isEmpty()) return Result.success(HazeBrain.answer(text))
        return ask(text)
    }

    /** Envia a pergunta e devolve a resposta, ou lança erro com a mensagem do serviço */
    fun ask(question: String): Result<String> = runCatching {
        val key = VidroSettings.aiKey.getValue().trim()
        require(key.isNotEmpty()) { "Cole sua chave na aba IA primeiro" }
        val configured = VidroSettings.aiModel.getValue().trim()
        val models = listOf(configured, "gemini-2.5-flash", "gemini-2.0-flash").filter { it.isNotEmpty() }.distinct()
        val body = buildBody(question)
        var lastError = "Nenhum modelo respondeu"
        for (model in models) {
            val (code, text) = call(key, model, body)
            if (code in 200..299) return@runCatching parse(text)
            lastError = "Erro $code ($model): " + runCatching {
                JSONObject(text).getJSONObject("error").getString("message")
            }.getOrDefault(text.take(200))
            if (code != 404) break
        }
        error(lastError)
    }

    private fun buildBody(question: String): String = JSONObject()
        .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM))))
        .put(
            "contents", JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", question.take(30000))))
            )
        )
        .toString()

    private fun call(key: String, model: String, body: String): Pair<Int, String> {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15000
            readTimeout = 60000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", key)
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        return code to text
    }

    private fun parse(text: String): String = JSONObject(text)
        .getJSONArray("candidates").getJSONObject(0)
        .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
}
