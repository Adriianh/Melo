package com.github.adriianh.core.domain.model.shortcuts

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val KEYBINDS_SCHEMA_VERSION: Int = 1
const val KEYBINDS_EXPORT_FORMAT: String = "melo-keybinds"
const val KEYBINDS_MAX_IMPORT_BYTES: Int = 512 * 1024

@Serializable
data class KeybindOverrides(
    val schemaVersion: Int = KEYBINDS_SCHEMA_VERSION,
    /**
     * Diff-only map:
     * - Action ID absent => user has not customized it; resolves to ActionRegistry default.
     * - Action ID mapped to emptyList() => user explicitly unassigned it ("Sin asignar").
     * - Action ID mapped to 1..2 KeyBindings => user override ("Personalizado").
     */
    val overrides: Map<String, List<KeyBinding>> = emptyMap(),
)

@Serializable
data class KeybindExportEnvelope(
    val format: String = KEYBINDS_EXPORT_FORMAT,
    val schemaVersion: Int = KEYBINDS_SCHEMA_VERSION,
    val exportedAtIso: String,
    val overrides: Map<String, List<KeyBinding>> = emptyMap(),
)

object KeybindSerializer {
    val json: Json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            encodeDefaults = true
        }

    fun encodeExport(
        overrides: KeybindOverrides?,
        exportedAtIso: String,
    ): String {
        val envelope =
            KeybindExportEnvelope(
                format = KEYBINDS_EXPORT_FORMAT,
                schemaVersion = KEYBINDS_SCHEMA_VERSION,
                exportedAtIso = exportedAtIso,
                overrides = overrides?.overrides.orEmpty(),
            )
        return json.encodeToString(KeybindExportEnvelope.serializer(), envelope)
    }

    fun decodeExport(rawJson: String): Result<KeybindExportEnvelope> =
        runCatching {
            require(rawJson.encodeToByteArray().size <= KEYBINDS_MAX_IMPORT_BYTES) {
                "Keybind file exceeds size limit"
            }
            val envelope = json.decodeFromString(KeybindExportEnvelope.serializer(), rawJson)
            require(envelope.format == KEYBINDS_EXPORT_FORMAT) {
                "Unsupported keybind file format: ${envelope.format}"
            }
            require(envelope.schemaVersion in 1..KEYBINDS_SCHEMA_VERSION) {
                "Unsupported keybind schema version: ${envelope.schemaVersion}"
            }
            envelope
        }
}
