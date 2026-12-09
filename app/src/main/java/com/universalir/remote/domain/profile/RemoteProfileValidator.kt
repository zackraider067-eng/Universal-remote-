package com.universalir.remote.domain.profile

import com.universalir.remote.domain.ir.IrProtocol

object RemoteProfileValidator {
    fun validate(profile: RemoteProfile): List<String> {
        val errors = mutableListOf<String>()
        if (profile.id.isBlank()) errors += "Profile ID is required."
        if (profile.categoryId.isBlank()) errors += "Device category is required."
        if (profile.brand.isBlank()) errors += "Brand is required."
        if (profile.modelOrFamily.isBlank()) errors += "Model or model family is required."
        if (profile.displayName.isBlank()) errors += "Display name is required."
        if (profile.source.isBlank()) errors += "Code source/provenance is required."
        if (profile.commands.isEmpty() && profile.extraCommands.isEmpty()) errors += "At least one command is required."
        if (profile.extraCommands.keys.any { it.isBlank() || it.length > 80 }) {
            errors += "Custom command labels must contain 1 to 80 characters."
        }
        val normalizedExtraLabels = profile.extraCommands.keys.map { it.lowercase() }
        if (normalizedExtraLabels.distinct().size != normalizedExtraLabels.size) {
            errors += "Custom command labels must be unique, ignoring letter case."
        }

        (profile.commands.map { it.key.name to it.value } + profile.extraCommands.toList()).forEach { (key, command) ->
            when (command) {
                is RemoteCommand.Protocol -> when (command.protocol) {
                    IrProtocol.NEC, IrProtocol.SAMSUNG32 -> {
                        if (command.address !in 0..255) errors += "$key: address must fit in 8 bits."
                        if (command.command !in 0..255) errors += "$key: command must fit in 8 bits."
                    }
                    IrProtocol.NEC_EXT -> {
                        if (command.address !in 0..65535) errors += "$key: extended NEC address must fit in 16 bits."
                        if (command.command !in 0..65535) errors += "$key: extended NEC command must fit in 16 bits."
                    }
                    IrProtocol.NEC42 -> {
                        if (command.address !in 0..0x1FFF) errors += "$key: NEC42 address must fit in 13 bits."
                        if (command.command !in 0..0xFF) errors += "$key: NEC42 command must fit in 8 bits."
                    }
                    IrProtocol.NEC42_EXT -> {
                        if (command.address !in 0..0x3FFFFFF) errors += "$key: NEC42ext address must fit in 26 bits."
                        if (command.command !in 0..0xFFFF) errors += "$key: NEC42ext command must fit in 16 bits."
                    }
                    IrProtocol.RC5 -> {
                        if (command.address !in 0..31) errors += "$key: RC5 address must fit in 5 bits."
                        if (command.command !in 0..127) errors += "$key: RC5 command must fit in 7 bits."
                    }
                    IrProtocol.RC6, IrProtocol.PIONEER -> {
                        if (command.address !in 0..255) errors += "$key: address must fit in 8 bits."
                        if (command.command !in 0..255) errors += "$key: command must fit in 8 bits."
                    }
                    IrProtocol.KASEIKYO -> {
                        if (command.address !in 0..0x3FFFFFF) errors += "$key: Kaseikyo address must fit in 26 bits."
                        if (command.command !in 0..0x3FF) errors += "$key: Kaseikyo command must fit in 10 bits."
                    }
                    IrProtocol.RCA -> {
                        if (command.address !in 0..15) errors += "$key: RCA address must fit in 4 bits."
                        if (command.command !in 0..255) errors += "$key: RCA command must fit in 8 bits."
                    }
                    IrProtocol.SONY_SIRC -> {
                        val bits = command.sonyBitCount - 7
                        if (command.sonyBitCount !in listOf(12, 15, 20)) {
                            errors += "$key: Sony SIRC frame size must be 12, 15, or 20 bits."
                        } else if (command.address !in 0 until (1 shl bits)) {
                            errors += "$key: address does not fit Sony SIRC frame size."
                        }
                        if (command.command !in 0..127) errors += "$key: Sony SIRC command must fit in 7 bits."
                    }
                }
                is RemoteCommand.Raw -> {
                    if (command.carrierFrequencyHz !in 20_000..60_000) {
                        errors += "$key: carrier frequency must be between 20 kHz and 60 kHz."
                    }
                    if (command.timingsMicros.isEmpty() || command.timingsMicros.any { it <= 0 }) {
                        errors += "$key: raw timings must be non-empty positive durations."
                    } else if (command.timingsMicros.size > 4_096) {
                        errors += "$key: raw command contains too many timing values."
                    } else if (command.timingsMicros.sumOf { it.toLong() } >= 2_000_000L) {
                        errors += "$key: raw transmission must be shorter than 2 seconds."
                    }
                }
            }
        }
        return errors
    }
}
