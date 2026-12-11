package df.root

/** Severity used only by the friendly log timeline. */
enum class LogKind { INFO, OK, WARN, ERROR }

/**
 * One self-explanatory log event. `raw` keeps the original reporter line so the
 * technical view and bug reports never lose detail.
 */
data class LogEntry(
    val atMs: Long,
    val stage: String,
    val title: String,
    val detail: String,
    val kind: LogKind,
    val raw: String,
)

/**
 * Turns the reporter's terse lines into stages a human can follow without
 * knowing the exploit internals. Unknown lines still become entries, so the
 * friendly view never hides anything.
 */
class LogParser {

    private var stage = "General"

    @Synchronized
    fun reset() {
        stage = "General"
    }

    @Synchronized
    fun parseChunk(chunk: String, at: Long): List<LogEntry> {
        val out = ArrayList<LogEntry>()
        var i = 0
        for (line in chunk.lineSequence()) {
            parse(line, at + i)?.let { out.add(it) }
            i++
        }
        return out
    }

    @Synchronized
    fun parse(line: String, at: Long): LogEntry? {
        val raw = line.trimEnd()
        val text = raw.trim()
        if (text.isEmpty()) {
            return null
        }

        when {
            text.startsWith("=== DFRoot") -> {
                stage = "Inicio"
                return entry(at, stage, "DFRoot iniciado",
                    text.removeSurrounding("=== ", " ==="), LogKind.INFO, raw)
            }
            text.startsWith("=== setup") -> {
                stage = "Preparación"
                return entry(at, stage, "Preparando el exploit",
                    "Socket IPsec, SPI y claves de sesión", LogKind.INFO, raw)
            }
            text.startsWith("=== exploit") -> {
                stage = "Exploit"
                return entry(at, stage, "Ejecutando el exploit",
                    "Resolviendo símbolos y parcheando page cache", LogKind.INFO, raw)
            }
            text.startsWith("=== cleanup") -> {
                stage = "Limpieza"
                return entry(at, stage, "Limpiando parches",
                    "Restaurando archivos y liberando recursos", LogKind.INFO, raw)
            }
            text.startsWith("=== re-root") -> {
                stage = "Re-root"
                return entry(at, stage, "Re-root",
                    "Overlay y supervisor sin volver a explotar", LogKind.INFO, raw)
            }
        }

        if (text.startsWith("[kg]")) {
            return kgEntry(at, text, raw)
        }
        if (text.startsWith("[kg-broadcast]")) {
            val kind = if (text.contains("skipped") || text.contains("blocked")) {
                LogKind.WARN
            } else {
                LogKind.INFO
            }
            return entry(at, "Knox Guard", "Knox Guard: limpieza del cliente",
                text.removePrefix("[kg-broadcast]").trim(), kind, raw)
        }
        if (text.startsWith("[overlay]")) {
            val kind = when {
                text.contains("skipped") || text.contains("not usable") -> LogKind.WARN
                text.contains("usable") || text.contains("applied") -> LogKind.OK
                else -> LogKind.INFO
            }
            return entry(at, "Overlay", "Overlay de KernelSU",
                text.removePrefix("[overlay]").trim(), kind, raw)
        }
        if (text.startsWith("[re-root]")) {
            val kind = if (text.contains("FAILED") || text.contains("not refreshed")) {
                LogKind.WARN
            } else {
                LogKind.OK
            }
            return entry(at, "Re-root", "Re-root",
                text.removePrefix("[re-root]").trim(), kind, raw)
        }
        if (text.startsWith("chain:")) {
            val kind = when {
                text.contains("refused") || text.contains("failed") -> LogKind.ERROR
                text.contains("rooted") || text.contains("healthy") ||
                    text.contains("root and supervisor") -> LogKind.OK
                else -> LogKind.INFO
            }
            return entry(at, "Auto-root", "Auto-root",
                text.removePrefix("chain:").trim(), kind, raw)
        }
        if (text.startsWith("target:")) {
            val ok = text.contains("ok=true")
            return entry(at, "Inicio", "Dispositivo verificado",
                text.removePrefix("target:").trim(),
                if (ok) LogKind.OK else LogKind.ERROR, raw)
        }
        if (text.startsWith("encap port:")) {
            return entry(at, "Preparación", "Puerto IPsec listo",
                text.removePrefix("encap port:").trim(), LogKind.INFO, raw)
        }
        if (text.startsWith("spi:")) {
            return entry(at, "Preparación", "SPI y claves generadas",
                text.removePrefix("spi:").trim(), LogKind.INFO, raw)
        }
        if (text.startsWith("ksud:")) {
            return entry(at, "Preparación", "ksud preparado",
                text.removePrefix("ksud:").trim(), LogKind.INFO, raw)
        }
        if (text.startsWith("ksud mfd:")) {
            return entry(at, "Preparación", "ksud en memoria",
                text.removePrefix("ksud mfd:").trim(), LogKind.INFO, raw)
        }
        if (text.startsWith("ksud staged to:")) {
            return entry(at, "Preparación", "ksud listo en disco",
                text.removePrefix("ksud staged to:").trim(), LogKind.OK, raw)
        }
        if (text.startsWith("* patch #1")) {
            return entry(at, stage, "Parcheando crash_dump64",
                detailInParens(text), LogKind.INFO, raw)
        }
        if (text.startsWith("* patch #2")) {
            return entry(at, stage, "Parcheando libbinderdebug.so",
                detailInParens(text), LogKind.INFO, raw)
        }
        if (text.startsWith("* patching")) {
            return entry(at, stage, "Parcheando librerías del sistema",
                detailInParens(text), LogKind.INFO, raw)
        }
        if (text.startsWith("* triggering")) {
            return entry(at, stage, "Disparando el exploit",
                "Esperando los marcadores de etapa", LogKind.INFO, raw)
        }
        if (text.startsWith("stage1:")) {
            return entry(at, "Exploit", "Etapa 1: mutex adquirido",
                text.removePrefix("stage1:").trim(), LogKind.OK, raw)
        }
        if (text.startsWith("stage2:")) {
            val failed = text.contains("FAILED") || text.contains("cannot") ||
                text.contains("not readable")
            val kind = if (failed) LogKind.ERROR else {
                if (text.contains("module loaded") || text.contains("launching ksud")) {
                    LogKind.OK
                } else {
                    LogKind.INFO
                }
            }
            return entry(at, "Exploit", "Etapa 2",
                text.removePrefix("stage2:").trim(), kind, raw)
        }
        if (text.startsWith("***SUCCESS***")) {
            stage = "Resultado"
            return entry(at, stage, "Exploit completado",
                "KernelSU lanzado; su debería responder", LogKind.OK, raw)
        }
        if (text.startsWith("***FAILED***")) {
            stage = "Resultado"
            return entry(at, stage, "Exploit falló",
                text.removePrefix("***FAILED***").trim().removePrefix(":").trim(),
                LogKind.ERROR, raw)
        }
        if (text.startsWith("RE-ROOT OK")) {
            stage = "Resultado"
            return entry(at, stage, "Re-root completado",
                "Overlay aplicado y supervisor al día", LogKind.OK, raw)
        }
        if (text.startsWith("RE-ROOT FAILED")) {
            stage = "Resultado"
            return entry(at, stage, "Re-root incompleto",
                "su vive, pero el supervisor o el watchdog no", LogKind.ERROR, raw)
        }
        if (text.startsWith("patched ")) {
            return entry(at, stage, "Parche verificado", text, LogKind.OK, raw)
        }
        if (text.startsWith("* restore") || text.startsWith("* RESTORE")) {
            return entry(at, "Limpieza", "Restaurando archivos", text.removePrefix("*").trim(),
                if (text.contains("FAILED")) LogKind.ERROR else LogKind.INFO, raw)
        }
        if (text.startsWith("* cache dropped")) {
            return entry(at, "Limpieza", "Caché liberada",
                text.removePrefix("* cache dropped:").trim(), LogKind.OK, raw)
        }
        if (text.startsWith("metrics:")) {
            stage = "Resultado"
            return entry(at, stage, "Métricas del run",
                text.removePrefix("metrics:").trim(), LogKind.INFO, raw)
        }
        if (text.startsWith("postroot:")) {
            val kind = if (text.contains("failed") || text.contains("dead")) {
                LogKind.ERROR
            } else {
                LogKind.INFO
            }
            return entry(at, "Supervisor", "Supervisor",
                text.removePrefix("postroot:").trim(), kind, raw)
        }

        val kind = when {
            text.contains("FAILED", true) || text.contains("failed", true) ||
                text.contains("error", true) || text.contains("Exception", true) ->
                LogKind.ERROR
            else -> LogKind.INFO
        }
        return entry(at, stage, text.removePrefix("* ").ifBlank { text }, "", kind, raw)
    }

    private fun kgEntry(at: Long, text: String, raw: String): LogEntry {
        if (text.contains("client prefs unreadable")) {
            return entry(at, "Knox Guard", "Knox Guard: flag ilegible",
                "No se pudo leer simPolicyUnlock del cliente",
                LogKind.WARN, raw)
        }
        if (text.contains("su did not answer")) {
            return entry(at, "Knox Guard", "Knox Guard: sin respuesta",
                "su no contestó al intentar el desbloqueo",
                LogKind.ERROR, raw)
        }
        if (text.contains("not unlockable")) {
            return entry(at, "Knox Guard", "Knox Guard: no se puede desbloquear",
                text.removePrefix("[kg]").trim(), LogKind.WARN, raw)
        }
        val pre = key(text, "pre") ?: "?"
        val post = key(text, "post") ?: "?"
        val flag = key(text, "flag") == "true"
        val client = key(text, "client") ?: "?"
        val title = when {
            flag -> "Knox Guard neutralizado"
            post == "Completed" -> "Knox Guard completado"
            post == "Locked" -> "Knox Guard bloqueado"
            else -> "Knox Guard revisado"
        }
        val kind = when {
            flag || post == "Completed" -> LogKind.OK
            post == "Locked" -> LogKind.WARN
            else -> LogKind.INFO
        }
        val detail = "TA: $pre → $post · flag: " +
            (if (flag) "confirmado" else "pendiente") + " · cliente: $client"
        return entry(at, "Knox Guard", title, detail, kind, raw)
    }

    private fun key(text: String, name: String): String? =
        Regex("(?:^|\\s)$name=([^\\s]+)").find(text)?.groupValues?.get(1)

    private fun detailInParens(text: String): String {
        val open = text.indexOf('(')
        val close = text.indexOf(')', open + 1)
        return if (open >= 0 && close > open) text.substring(open + 1, close).trim() else ""
    }

    private fun entry(
        at: Long,
        stage: String,
        title: String,
        detail: String,
        kind: LogKind,
        raw: String,
    ) = LogEntry(at, stage, title, detail, kind, raw)
}
