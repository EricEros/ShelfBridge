package com.example.shelfbridge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LibraryStorage(context: Context) {
    private val prefs = context.getSharedPreferences("shelf_bridge_prefs", Context.MODE_PRIVATE)

    fun loadCustomLibraries(): List<LibraryTarget> {
        val rawJson = prefs.getString("custom_libraries", "[]") ?: "[]"
        val array = JSONArray(rawJson)
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val url = obj.optString("urlTemplate").takeIf { it.isNotBlank() } ?: continue
                add(LibraryTarget(id = id, name = name, urlTemplate = url, isCustom = true))
            }
        }
    }

    fun saveCustomLibraries(libraries: List<LibraryTarget>) {
        val array = JSONArray()
        libraries.filter { it.isCustom }.forEach { lib ->
            val obj = JSONObject()
                .put("id", lib.id)
                .put("name", lib.name)
                .put("urlTemplate", lib.urlTemplate)
            array.put(obj)
        }
        prefs.edit().putString("custom_libraries", array.toString()).apply()
    }
}
