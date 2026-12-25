package com.movtery.zalithlauncher.ai

/** Regra de erro: palavras que aparecem no log, causa e solução */
data class CrashRule(val keys: List<String>, val title: String, val fix: String)

/** IA própria do Haze: analisa crash logs e responde perguntas com regras, sem internet */
object HazeBrain {
    /** Lista de erros conhecidos. Acrescente novas regras aqui. */
    private val rules = listOf(
        CrashRule(
            listOf("OutOfMemoryError", "Java heap space"),
            "Falta de memória",
            "Aumente a memória da versão na aba Extra (Equilíbrio ou Turbo), feche outros apps e tire mods pesados."
        ),
        CrashRule(
            listOf("UnsupportedClassVersionError"),
            "Versão do Java errada",
            "O Java não é compatível com o jogo. Use Java 17 para 1.17 até 1.20.4 e Java 21 para versões mais novas."
        ),
        CrashRule(
            listOf("Mixin apply failed", "MixinApplyError", "InvalidInjectionException"),
            "Conflito entre mods (mixins)",
            "Dois mods mexem na mesma parte do jogo. Remova o mod mais recente ou atualize os dois."
        ),
        CrashRule(
            listOf("DuplicateModsFoundException", "Duplicate mod"),
            "Mod instalado duas vezes",
            "A pasta mods tem o mesmo mod repetido. Apague uma das cópias."
        ),
        CrashRule(
            listOf("requires", "Missing dependency", "depends on"),
            "Falta um mod exigido por outro",
            "Um mod depende de outro que não está instalado. Veja a página do mod e instale a dependência da mesma versão."
        ),
        CrashRule(
            listOf("ClassNotFoundException", "NoClassDefFoundError"),
            "Mod ou biblioteca faltando",
            "Algum mod precisa de uma biblioteca que não está na pasta mods. Confira as dependências dos mods instalados."
        ),
        CrashRule(
            listOf("Could not find or load main class"),
            "Instalação da versão quebrada",
            "Reinstale a versão pela aba Versões. Se continuar, apague a pasta da versão e baixe de novo."
        ),
        CrashRule(
            listOf("EGL", "GLFW error", "OpenGL", "Failed to create the GLFW window"),
            "Problema de renderização",
            "Troque o renderizador nos Ajustes ou use outro driver. Em celulares fracos, o modo Leve costuma resolver."
        ),
        CrashRule(
            listOf("Failed to load shader", "shaderc", "Shader compilation"),
            "Shader incompatível",
            "Desative o shader ou atualize para uma versão compatível com o jogo."
        ),
        CrashRule(
            listOf("Invalid session", "Failed to login", "InvalidCredentialsException"),
            "Login inválido",
            "Entre de novo na conta na aba Contas. Se for conta de servidor, confira a senha."
        ),
        CrashRule(
            listOf("Connection refused", "Connection timed out", "UnknownHostException"),
            "Sem conexão",
            "Verifique a internet ou se o servidor está online."
        ),
        CrashRule(
            listOf("NullPointerException"),
            "Erro interno de um mod",
            "Geralmente é um mod incompatível com essa versão. Remova o último mod que você instalou e teste de novo."
        )
    )

    /** Acha o primeiro erro conhecido no log e explica a causa e a solução */
    fun analyzeLog(log: String): String {
        val lines = log.lines()
        val hit = rules.firstNotNullOfOrNull { rule ->
            lines.firstOrNull { line -> rule.keys.any { line.contains(it, ignoreCase = true) } }
                ?.let { rule to it }
        }
        if (hit == null) {
            val tail = lines.filter { it.isNotBlank() }.takeLast(12).joinToString("\n")
            return "Não reconheci esse erro ainda. Estas são as últimas linhas do log:\n\n$tail\n\n" +
                    "Se quiser, mande esse log que eu acrescento a regra."
        }
        val (rule, line) = hit
        return "Causa provável: ${rule.title}\n\nComo resolver: ${rule.fix}\n\nLinha do log que levou a isso:\n${line.trim().take(300)}"
    }

    /** Responde perguntas comuns pelas palavras-chave */
    fun answer(question: String): String {
        val q = question.lowercase()
        return when {
            listOf("memória", "memoria", "ram", "lento", "lag", "trava").any { q.contains(it) } ->
                "Para ficar mais leve: use o modo Leve na aba Extra, diminua a resolução na mesma aba e tire mods pesados. Se der erro de memória, use o modo Equilíbrio."
            q.contains("java") ->
                "Java 17 para versões de 1.17 até 1.20.4. Java 21 para 1.20.5 em diante. Confira a versão do seu jogo antes de escolher."
            listOf("fps", "frame", "quadro").any { q.contains(it) } ->
                "Para mais FPS: use o modo Turbo na aba Extra e feche apps que rodam em segundo plano."
            q.contains("mod") ->
                "Confira se o mod é da mesma versão do jogo e do loader (Fabric, Forge ou NeoForge). Mods de versões diferentes costumam dar erro."
            else ->
                "Ainda não tenho resposta pronta para isso. Tente perguntar sobre memória, Java, FPS ou mods, ou escolha Crash log e cole o erro."
        }
    }
}
