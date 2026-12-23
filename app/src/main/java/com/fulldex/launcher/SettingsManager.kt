package com.fulldex.launcher

import android.content.Context
import java.io.File

object SettingsManager {
    private fun configFile(context: Context): File {
        val dir = File(context.filesDir, "config")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "settings.toml")
    }

    fun getSetting(context: Context, key: String, fallback: String): String {
        val file = configFile(context)
        if (!file.exists()) return fallback
        try {
            file.forEachLine { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("$key =") || trimmed.startsWith("$key=")) {
                    val parts = trimmed.split("=", limit = 2)
                    if (parts.size == 2) {
                        return parts[1].trim().removeSurrounding("\"")
                    }
                }
            }
        } catch (_: Exception) {}
        return fallback
    }

    fun setSetting(context: Context, key: String, value: String) {
        val file = configFile(context)
        val lines = if (file.exists()) file.readLines().toMutableList() else mutableListOf()
        var found = false
        val formatted = if (value.toDoubleOrNull() != null || value == "true" || value == "false") value else "\"$value\""

        for (i in lines.indices) {
            val trimmed = lines[i].trim()
            if (trimmed.startsWith("$key =") || trimmed.startsWith("$key=")) {
                lines[i] = "$key = $formatted"
                found = true
                break
            }
        }
        if (!found) {
            lines.add(0, "$key = $formatted")
        }
        try {
            file.writeText(lines.joinToString("\n") + "\n")
        } catch (_: Exception) {}
    }
}
