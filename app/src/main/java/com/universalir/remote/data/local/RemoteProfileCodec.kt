package com.universalir.remote.data.local

import com.universalir.remote.domain.ir.IrProtocol
import com.universalir.remote.domain.profile.RemoteCommand
import com.universalir.remote.domain.profile.RemoteKey
import com.universalir.remote.domain.profile.RemoteProfile

/**
 * Versioned, line-oriented profile format. Text fields are UTF-8 hex encoded so
 * delimiters/newlines in user-entered names and notes cannot corrupt the file.
 *
 * V2 adds arbitrary named commands while retaining read compatibility with V1.
 */
object RemoteProfileCodec {
    private const val HEADER_V1 = "UNIVERSAL_IR_PROFILE_V1"
    private const val HEADER_V2 = "UNIVERSAL_IR_PROFILE_V2"
    private const val MAX_PROFILE_BYTES = 256 * 1024
    private const val MAX_RAW_TIMINGS = 4_096
    private const val MAX_COMMANDS = 2_048
    private const val MAX_CUSTOM_LABEL_LENGTH = 80

    fun encode(profile: RemoteProfile): String = buildString {
        appendLine(HEADER_V2)
        append("P|")
        append(listOf(
            profile.id, profile.categoryId, profile.brand, profile.modelOrFamily,
            profile.displayName, profile.source, profile.verified.toString(), profile.notes
        ).joinToString("|") { it.toHex() })
        appendLine()

        profile.commands.toSortedMap(compareBy { it.name }).forEach { (key, command) ->
            appendCommandRecord("C|${key.name}|", command)
        }
        profile.extraCommands.toSortedMap(String.CASE_INSENSITIVE_ORDER).forEach { (label, command) ->
            appendCommandRecord("X|${label.toHex()}|", command)
        }
    }.trimEnd()

    private fun StringBuilder.appendCommandRecord(prefix: String, command: RemoteCommand) {
        append(prefix)
        when (command) {
            is RemoteCommand.Protocol -> {
                append("P|")
                append(command.protocol.name).append("|")
                append(command.address).append("|")
                append(command.command).append("|")
                append(command.sonyBitCount).appendLine()
            }
            is RemoteCommand.Raw -> {
                append("R|")
                append(command.carrierFrequencyHz).append("|")
                append(command.timingsMicros.joinToString(",")).appendLine()
            }
        }
    }

    fun decode(encoded: String): RemoteProfile {
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_PROFILE_BYTES) {
            "Remote profile file is too large."
        }
        val lines = encoded.lineSequence().toList()
        val version = lines.firstOrNull()
        require(version == HEADER_V1 || version == HEADER_V2) {
            "Unsupported remote profile format."
        }
        val metadata = lines.getOrNull(1)?.split("|")
            ?: throw IllegalArgumentException("Remote profile metadata is missing.")
        require(metadata.size == 9 && metadata[0] == "P") { "Remote profile metadata is invalid." }
        val values = metadata.drop(1).map { it.fromHex() }

        val commands = linkedMapOf<RemoteKey, RemoteCommand>()
        val extraCommands = linkedMapOf<String, RemoteCommand>()
        val commandLines = lines.drop(2).filter { it.isNotBlank() }
        val maxAllowed = if (version == HEADER_V1) RemoteKey.values().size else MAX_COMMANDS
        require(commandLines.size <= maxAllowed) { "Remote profile contains too many commands." }

        commandLines.forEach { line ->
            val fields = line.split("|")
            require(fields.size >= 5) { "Invalid command record." }
            when (fields[0]) {
                "C" -> {
                    val key = RemoteKey.valueOf(fields[1])
                    val command = decodeCommand(fields, 2)
                    require(commands.put(key, command) == null) { "Duplicate remote key: $key" }
                }
                "X" -> {
                    require(version == HEADER_V2) { "Custom commands require profile format V2." }
                    val label = fields[1].fromHex()
                    require(label.isNotBlank() && label.length <= MAX_CUSTOM_LABEL_LENGTH) {
                        "Custom command label is invalid."
                    }
                    require(extraCommands.keys.none { it.equals(label, ignoreCase = true) }) {
                        "Duplicate custom command label: $label"
                    }
                    extraCommands[label] = decodeCommand(fields, 2)
                }
                else -> throw IllegalArgumentException("Unknown command record type.")
            }
        }

        val profile = RemoteProfile(
            id = values[0],
            categoryId = values[1],
            brand = values[2],
            modelOrFamily = values[3],
            displayName = values[4],
            commands = commands,
            source = values[5],
            verified = values[6].toBooleanStrict(),
            notes = values[7],
            extraCommands = extraCommands
        )
        val validationErrors = com.universalir.remote.domain.profile.RemoteProfileValidator.validate(profile)
        require(validationErrors.isEmpty()) {
            "Decoded profile failed validation: ${validationErrors.joinToString()}"
        }
        return profile
    }

    private fun decodeCommand(fields: List<String>, typeIndex: Int): RemoteCommand {
        return when (fields[typeIndex]) {
            "P" -> {
                require(fields.size == typeIndex + 5) { "Invalid protocol command record." }
                RemoteCommand.Protocol(
                    protocol = IrProtocol.valueOf(fields[typeIndex + 1]),
                    address = fields[typeIndex + 2].toInt(),
                    command = fields[typeIndex + 3].toInt(),
                    sonyBitCount = fields[typeIndex + 4].toInt()
                )
            }
            "R" -> {
                require(fields.size == typeIndex + 3) { "Invalid raw command record." }
                val encodedTimings = fields[typeIndex + 2]
                require(encodedTimings.count { it == ',' } < MAX_RAW_TIMINGS) {
                    "Raw command contains too many timing values."
                }
                val timings = encodedTimings.split(",").map { it.toInt() }
                RemoteCommand.Raw(fields[typeIndex + 1].toInt(), timings)
            }
            else -> throw IllegalArgumentException("Unknown command encoding.")
        }
    }

    private fun String.toHex(): String = toByteArray(Charsets.UTF_8).joinToString("") {
        "%02x".format(it.toInt() and 0xff)
    }

    private fun String.fromHex(): String {
        require(length % 2 == 0) { "Invalid encoded text field." }
        val bytes = ByteArray(length / 2) { index ->
            substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
        return bytes.toString(Charsets.UTF_8)
    }
}
