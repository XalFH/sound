package com.volumex.controller.presets

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.settings.volumeXDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class PresetRepository(private val context: Context) {

    private object Keys {
        val CUSTOM_PRESETS_JSON = stringPreferencesKey("custom_presets_json")
    }

    val customPresetsFlow: Flow<List<VolumePreset>> =
        context.applicationContext.volumeXDataStore.data.map { prefs ->
            decodePresets(prefs[Keys.CUSTOM_PRESETS_JSON].orEmpty())
        }

    suspend fun addPreset(preset: VolumePreset) {
        val current = customPresetsFlow.first().toMutableList()
        current.add(preset.copy(isCustom = true))
        savePresets(current)
    }

    suspend fun updatePreset(preset: VolumePreset) {
        val current = customPresetsFlow.first().map { existing ->
            if (existing.id == preset.id) preset.copy(isCustom = true) else existing
        }
        savePresets(current)
    }

    suspend fun deletePreset(id: String) {
        val current = customPresetsFlow.first().filterNot { it.id == id }
        savePresets(current)
    }

    private suspend fun savePresets(list: List<VolumePreset>) {
        val encoded = encodePresets(list)
        context.applicationContext.volumeXDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PRESETS_JSON] = encoded
        }
    }

    companion object {
        fun encodePresets(presets: List<VolumePreset>): String {
            val array = JSONArray()
            presets.forEach { preset ->
                val obj = JSONObject()
                obj.put("id", preset.id)
                obj.put("name", preset.name)
                obj.put("description", preset.description)
                obj.put("icon", preset.icon.id)
                val levelsObj = JSONObject()
                preset.levels.forEach { (stream, pct) ->
                    levelsObj.put(stream.id, pct.coerceIn(0, 100))
                }
                obj.put("levels", levelsObj)
                array.put(obj)
            }
            return array.toString()
        }

        fun decodePresets(json: String): List<VolumePreset> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val levelsObj = obj.optJSONObject("levels") ?: JSONObject()
                        val levels = mutableMapOf<VolumeStreamType, Int>()
                        VolumeStreamType.entries.forEach { type ->
                            if (levelsObj.has(type.id)) {
                                levels[type] = levelsObj.optInt(type.id, 0).coerceIn(0, 100)
                            }
                        }
                        add(
                            VolumePreset(
                                id = obj.getString("id"),
                                name = obj.optString("name", "Custom"),
                                description = obj.optString("description", ""),
                                icon = PresetIcon.fromId(obj.optString("icon")),
                                levels = levels,
                                isCustom = true
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
