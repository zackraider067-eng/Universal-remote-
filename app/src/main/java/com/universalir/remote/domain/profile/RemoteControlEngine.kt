package com.universalir.remote.domain.profile

import com.universalir.remote.domain.ir.IrProtocol
import com.universalir.remote.domain.ir.NecEncoder
import com.universalir.remote.domain.ir.NecExtendedEncoder
import com.universalir.remote.domain.ir.Nec42Encoder
import com.universalir.remote.domain.ir.Rc6Encoder
import com.universalir.remote.domain.ir.KaseikyoEncoder
import com.universalir.remote.domain.ir.RcaEncoder
import com.universalir.remote.domain.ir.PioneerEncoder
import com.universalir.remote.domain.ir.Samsung32Encoder
import com.universalir.remote.domain.ir.SonySircEncoder
import com.universalir.remote.domain.ir.RawIrFrame
import com.universalir.remote.domain.ir.Rc5Encoder
import com.universalir.remote.hardware.ir.IRHardwareManager
import com.universalir.remote.hardware.ir.IRTransmitResult

class RemoteControlEngine(private val hardware: IRHardwareManager) {
    private var rc5ToggleBit = false
    private var rc6ToggleBit = false

    @Synchronized
    fun send(profile: RemoteProfile, key: RemoteKey): IRTransmitResult {
        val errors = RemoteProfileValidator.validate(profile)
        if (errors.isNotEmpty()) return IRTransmitResult.Failure("Invalid remote profile: ${errors.joinToString()}")
        val command = profile.commands[key]
            ?: return IRTransmitResult.Failure("No ${key.name} command is available in this profile.")
        return transmit(command, key.name)
    }

    @Synchronized
    fun sendCustom(profile: RemoteProfile, label: String): IRTransmitResult {
        val errors = RemoteProfileValidator.validate(profile)
        if (errors.isNotEmpty()) return IRTransmitResult.Failure("Invalid remote profile: ${errors.joinToString()}")
        val command = profile.extraCommands[label]
            ?: return IRTransmitResult.Failure("No '${label}' command is available in this profile.")
        return transmit(command, label)
    }

    private fun transmit(command: RemoteCommand, label: String): IRTransmitResult {
        val signal = try {
            when (command) {
                is RemoteCommand.Raw -> RawIrFrame(command.carrierFrequencyHz, command.timingsMicros).toSignal()
                is RemoteCommand.Protocol -> when (command.protocol) {
                    IrProtocol.NEC -> NecEncoder().encode(command.address, command.command)
                    IrProtocol.NEC_EXT -> NecExtendedEncoder().encode(command.address, command.command)
                    IrProtocol.NEC42 -> Nec42Encoder().encode(command.address, command.command)
                    IrProtocol.NEC42_EXT -> Nec42Encoder(extended = true).encode(command.address, command.command)
                    IrProtocol.RC5 -> {
                        val toggle = rc5ToggleBit
                        rc5ToggleBit = !rc5ToggleBit
                        Rc5Encoder(toggle).encode(command.address, command.command)
                    }
                    IrProtocol.RC6 -> {
                        val toggle = rc6ToggleBit
                        rc6ToggleBit = !rc6ToggleBit
                        Rc6Encoder(toggle).encode(command.address, command.command)
                    }
                    IrProtocol.KASEIKYO -> KaseikyoEncoder().encode(command.address, command.command)
                    IrProtocol.RCA -> RcaEncoder().encode(command.address, command.command)
                    IrProtocol.PIONEER -> PioneerEncoder().encode(command.address, command.command)
                    IrProtocol.SAMSUNG32 -> Samsung32Encoder().encode(command.address, command.command)
                    IrProtocol.SONY_SIRC -> SonySircEncoder(command.sonyBitCount).encode(command.address, command.command)
                }
            }
        } catch (exception: IllegalArgumentException) {
            return IRTransmitResult.Failure("Could not encode '${label}': ${exception.message}")
        }
        return hardware.transmit(signal)
    }
}
