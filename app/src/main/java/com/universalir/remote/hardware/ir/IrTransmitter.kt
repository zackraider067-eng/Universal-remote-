package com.universalir.remote.hardware.ir

import android.content.Context
import android.hardware.ConsumerIrManager

sealed interface IrCommand {
    data class Nec(val address: Int, val command: Int, val extendedAddress: Boolean = false) : IrCommand
    data class Samsung32(val address: Int, val command: Int) : IrCommand
    data class Raw(val carrierHz: Int, val timingsMicros: IntArray) : IrCommand
}

data class IrSendResult(val sent: Boolean, val message: String)

/** Strict IR sender: unknown codes/protocols are never guessed or silently converted. */
class IrTransmitter(context: Context) {
    private val manager = context.applicationContext
        .getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun isAvailable(): Boolean = manager?.hasIrEmitter() == true

    fun carrierRanges(): List<ConsumerIrManager.CarrierFrequencyRange> =
        if (isAvailable()) manager!!.carrierFrequencies?.toList().orEmpty() else emptyList()

    fun send(command: IrCommand): IrSendResult {
        val ir = manager ?: return IrSendResult(false, "IR service unavailable")
        if (!ir.hasIrEmitter()) return IrSendResult(false, "This phone has no IR emitter")

        val frame = try {
            when (command) {
                is IrCommand.Nec -> encodeNec(command)
                is IrCommand.Samsung32 -> encodeSamsung32(command)
                is IrCommand.Raw -> {
                    if (command.timingsMicros.isEmpty() || command.timingsMicros.size % 2 != 0)
                        return IrSendResult(false, "Raw frame must contain an even number of timings")
                    if (command.timingsMicros.any { it <= 0 })
                        return IrSendResult(false, "Raw timings must be positive")
                    command.carrierHz to command.timingsMicros
                }
            }
        } catch (invalid: IllegalArgumentException) {
            return IrSendResult(false, invalid.message ?: "Invalid IR code")
        }

        val (frequency, pattern) = frame
        if (frequency !in 20_000..60_000)
            return IrSendResult(false, "Unsupported carrier frequency")
        if (pattern.size > 2000 || pattern.any { it <= 0 })
            return IrSendResult(false, "Invalid or oversized IR pattern")

        val supported = ir.carrierFrequencies
        if (supported != null && supported.none { frequency in it.minFrequency..it.maxFrequency })
            return IrSendResult(false, "Phone hardware does not support ${frequency}Hz carrier")

        return try {
            ir.transmit(frequency, pattern)
            IrSendResult(true, "IR command transmitted; verify the target device")
        } catch (error: RuntimeException) {
            IrSendResult(false, error.message ?: "IR transmission failed")
        }
    }

    private fun encodeNec(code: IrCommand.Nec): Pair<Int, IntArray> {
        require(code.address in 0..0xFFFF && code.command in 0..0xFF) { "NEC code out of range" }
        val addressBytes = if (code.extendedAddress) {
            intArrayOf(code.address and 0xFF, (code.address shr 8) and 0xFF)
        } else {
            val address = code.address and 0xFF
            intArrayOf(address, address xor 0xFF)
        }
        val bytes = addressBytes + intArrayOf(code.command, code.command xor 0xFF)
        val timings = ArrayList<Int>(68)
        timings += 9000
        timings += 4500
        bytes.forEach { byte ->
            for (bit in 0 until 8) {
                timings += 560
                timings += if (((byte shr bit) and 1) == 1) 1690 else 560
            }
        }
        timings += 560
        return 38_000 to timings.toIntArray()
    }

    private fun encodeSamsung32(code: IrCommand.Samsung32): Pair<Int, IntArray> {
        require(code.address in 0..0xFFFF && code.command in 0..0xFFFF) { "Samsung32 code out of range" }
        val value = (code.address shl 16) or code.command
        val timings = ArrayList<Int>(68)
        timings += 4500
        timings += 4500
        for (bit in 0 until 32) {
            timings += 560
            timings += if (((value shr bit) and 1) == 1) 1690 else 560
        }
        timings += 560
        return 38_000 to timings.toIntArray()
    }
}
