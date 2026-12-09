package com.universalir.remote.data.local

import com.universalir.remote.domain.ir.IrProtocol
import com.universalir.remote.domain.profile.RemoteCommand
import com.universalir.remote.domain.profile.RemoteKey
import com.universalir.remote.domain.profile.RemoteProfile

/**
 * Versioned, line-oriented profile format. Text fields are UTF-8 hex encoded so
 * delimiters/newlines in user-entered names and notes cannot corrupt the file.
 */
object RemoteProfileCodec {
    private const val HEADER = "UNIVERSAL_IR_PROFILE_V1"
    private const val MAX_PROFILE_BYTES = 256 * 1024
    private const val MAX_RAW_TIMINGS = 4_096

    fun encode(profile: RemoteProfile): String = buildString {
        appendLine(HEADER)
        append("P|")
        append(listOf(
            profile.id, profile.categoryId, profile.brand, profile.modelOrFamily,
            profile.displayName, profile.source, profile.verified.toString(), profile.notes
        ).joinToString("|") { it.toHex() })
        appendLine()
        profile.commands.toSortedMap(compareBy { it.name }).forEach { (key, command) ->
            when (command) {
                is RemoteCommand.Protocol -> {
                    append("C|").append(key.name).append("|P|")
                    append(command.protocol.name).append("|")
                    append(command.address).append("|")
                    append(command.command).append("|")
                    append(command.sonyBitCount).appendLine()
                }
                is RemoteCommand.Raw -> {
                    append("C|").append(key.name).append("|R|")
                    append(command.carrierFrequencyHz).append("|")
                    append(command.timingsMicros.joinToString(",")).appendLine()
                }
            }
        }
    }.trimEnd()

    fun decode(encoded: String): RemoteProfile {
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_PROFILE_BYTES) {
            "Remote profile file is too large."
        }
        val lines = encoded.lineSequence().toList()
        require(lines.firstOrNull() == HEADER) { "Unsupported remote profile format." }
        val metadata = lines.getOrNull(1)?.split("|")
            ?: throw IllegalArgumentException("Remote profile metadata is missing.")
        require(metadata.size == 9 && metadata[0] == "P") { "Remote profile metadata is invalid." }
        val values = metadata.drop(1).map { it.fromHex() }
        val commands = linkedMapOf<RemoteKey, RemoteCommand>()
        val commandLines = lines.drop(2).filter { it.isNotBlank() }
        require(commandLines.size <= RemoteKey.values().size) { "Remote profile contains too many commands." }
        commandLines.forEach { line ->
            val fields = line.split("|")
            require(fields.size >= 5 && fields[0] == "C") { "Invalid command record." }
            val key = RemoteKey.valueOf(fields[1])
            val command = when (fields[2]) {
                "P" -> {
                    require(fields.size == 7) { "Invalid protocol command record." }
                    RemoteCommand.Protocol(
                        protocol = IrProtocol.valueOf(fields[3]),
                        address = fields[4].toInt(),
                        command = fields[5].toInt(),
                        sonyBitCount = fields[6].toInt()
                    )
                }
                "R" -> {
                    require(fields.size == 5) { "Invalid raw command record." }
                    require(fields[4].count { it == ',' } < MAX_RAW_TIMINGS) {
                        "Raw command contains too many timing values."
                    }
                    val timings = fields[4].split(",").map { it.toInt() }
                    RemoteCommand.Raw(fields[3].toInt(), timings)
                }
                else -> throw IllegalArgumentException("Unknown command encoding.")
            }
            require(commands.put(key, command) == null) { "Duplicate remote key: $key" }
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
            notes = values[7]
        )
        val validationErrors = com.universalir.remote.domain.profile.RemoteProfileValidator.validate(profile)
        require(validationErrors.isEmpty()) {
            "Decoded profile failed validation: ${validationErrors.joinToString()}"
        }
        return profile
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
