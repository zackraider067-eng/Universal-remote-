package com.universalir.remote.data.catalog

data class IrRemoteProfile(val fileType: String, val version: Int, val buttons: List<IrCatalogButton>)
data class IrCatalogButton(val name: String, val signal: IrCatalogSignal)

sealed interface IrCatalogSignal {
    data class Parsed(
        val protocol: String,
        /** Four bytes, preserved in Flipper's least-significant-byte-first order. */
        val addressBytes: List<Int>,
        val commandBytes: List<Int>
    ) : IrCatalogSignal {
        val addressValue: Long get() = addressBytes.toLittleEndianLong()
        val commandValue: Long get() = commandBytes.toLittleEndianLong()
    }

    data class Raw(
        val frequencyHz: Int,
        val dutyCycle: Double,
        /** Alternating mark/space timings in microseconds, beginning with a mark. */
        val timingsMicros: IntArray
    ) : IrCatalogSignal
}

class IrCatalogParseException(message: String) : IllegalArgumentException(message)

/**
 * Strict parser for Flipper .ir signal/library files.
 * Unknown parsed protocols are retained verbatim; they are never guessed or converted.
 */
object FlipperIrParser {
    private const val MAX_RAW_TIMINGS = 1024
    private const val MAX_FREQUENCY_HZ = 1_000_000

    fun parse(source: String): IrRemoteProfile {
        var fileType = "IR signals file"
        var version = 1
        val records = mutableListOf<MutableMap<String, String>>()
        var current: MutableMap<String, String>? = null

        source.lineSequence().forEachIndexed { lineIndex, original ->
            val line = original.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            val colon = line.indexOf(':')
            if (colon <= 0) fail(lineIndex + 1, "Expected 'key: value'")
            val key = line.substring(0, colon).trim().lowercase()
            val value = line.substring(colon + 1).trim()
            if (value.isEmpty()) fail(lineIndex + 1, "Empty value for '$key'")

            if (current == null && key == "filetype") {
                fileType = value
            } else if (current == null && key == "version") {
                version = value.toIntOrNull() ?: fail(lineIndex + 1, "Invalid file version")
            } else if (key == "name") {
                current = linkedMapOf("name" to value)
                records += current!!
            } else {
                val record = current ?: fail(lineIndex + 1, "Button field appears before name")
                if (record.put(key, value) != null) fail(lineIndex + 1, "Duplicate field '$key'")
            }
        }

        if (fileType != "IR signals file" && fileType != "IR library file") {
            throw IrCatalogParseException("Unsupported file type: $fileType")
        }
        if (version != 1) throw IrCatalogParseException("Unsupported .ir file version: $version")
        if (records.isEmpty()) throw IrCatalogParseException("No IR buttons found")

        val buttons = records.mapIndexed { index, fields ->
            val label = fields.required("name", index)
            if (label.any { it.code !in 0x20..0x7E }) {
                throw IrCatalogParseException("Button " + (index + 1) + ": name must be printable ASCII")
            }
            val signal = when (fields.required("type", index).lowercase()) {
                "parsed" -> IrCatalogSignal.Parsed(
                    protocol = fields.required("protocol", index),
                    addressBytes = parseHexBytes(fields.required("address", index), "address", index),
                    commandBytes = parseHexBytes(fields.required("command", index), "command", index)
                )
                "raw" -> {
                    val frequency = fields.required("frequency", index).toIntOrNull()
                        ?: throw IrCatalogParseException("Button " + (index + 1) + ": invalid frequency")
                    if (frequency !in 1..MAX_FREQUENCY_HZ) {
                        throw IrCatalogParseException("Button " + (index + 1) + ": frequency out of range")
                    }
                    val duty = fields.required("duty_cycle", index).toDoubleOrNull()
                        ?: throw IrCatalogParseException("Button " + (index + 1) + ": invalid duty_cycle")
                    if (!duty.isFinite() || duty <= 0.0 || duty > 1.0) {
                        throw IrCatalogParseException("Button " + (index + 1) + ": duty_cycle must be > 0 and <= 1")
                    }
                    val timings = fields.required("data", index).trim().split(Regex("\\s+")).map {
                        it.toIntOrNull()
                            ?: throw IrCatalogParseException("Button " + (index + 1) + ": invalid raw timing")
                    }
                    if (timings.isEmpty() || timings.size > MAX_RAW_TIMINGS || timings.any { it <= 0 }) {
                        throw IrCatalogParseException(
                            "Button " + (index + 1) + ": raw data must contain 1.." + MAX_RAW_TIMINGS + " positive timings"
                        )
                    }
                    IrCatalogSignal.Raw(frequency, duty, timings.toIntArray())
                }
                else -> throw IrCatalogParseException("Button " + (index + 1) + ": unknown signal type")
            }
            IrCatalogButton(label, signal)
        }
        return IrRemoteProfile(fileType, version, buttons)
    }

    private fun parseHexBytes(value: String, field: String, index: Int): List<Int> {
        val bytes = value.trim().split(Regex("\\s+")).map { token ->
            token.toIntOrNull(16)?.takeIf { it in 0..255 }
                ?: throw IrCatalogParseException("Button " + (index + 1) + ": invalid " + field + " byte")
        }
        if (bytes.size != 4) {
            throw IrCatalogParseException("Button " + (index + 1) + ": " + field + " must contain exactly 4 bytes")
        }
        return bytes
    }

    private fun Map<String, String>.required(key: String, index: Int): String =
        this[key]?.takeIf { it.isNotBlank() }
            ?: throw IrCatalogParseException("Button " + (index + 1) + ": missing '" + key + "'")

    private fun fail(line: Int, message: String): Nothing =
        throw IrCatalogParseException("Line " + line + ": " + message)
}

private fun List<Int>.toLittleEndianLong(): Long =
    foldIndexed(0L) { index, result, byte -> result or (byte.toLong() shl (index * 8)) }
