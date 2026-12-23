package com.fulldex.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RomEntry(
    val name: String,
    val uriString: String,
    val system: String // "3DS", "NDS", "GBA"
)

object LibraryStore {
    private const val PREFS = "fulldex_library"
    private const val KEY_ROMS = "roms_json"

    fun detectSystem(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".3ds") || lower.endsWith(".cia") ||
            lower.endsWith(".zcci") || lower.endsWith(".3dsx") -> "3DS"
            lower.endsWith(".nds") || lower.endsWith(".dsi") -> "NDS"
            lower.endsWith(".gba") -> "GBA"
            else -> "OTRO"
        }
    }

    fun load(context: Context): MutableList<RomEntry> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ROMS, "[]") ?: "[]"
        val list = mutableListOf<RomEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    RomEntry(
                        name = obj.optString("name", "Juego"),
                        uriString = obj.optString("uri", ""),
                        system = obj.optString("system", "OTRO")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun save(context: Context, list: List<RomEntry>) {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("name", item.name)
            obj.put("uri", item.uriString)
            obj.put("system", item.system)
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ROMS, arr.toString())
            .apply()
    }
}
