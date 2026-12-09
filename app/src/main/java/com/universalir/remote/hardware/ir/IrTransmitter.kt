package com.universalir.remote.hardware.ir

import android.content.Context
import android.hardware.ConsumerIrManager

sealed interface IrCommand {
    data class Nec(val address: Int, val command: Int, val extendedAddress: Boolean = false) : IrCommand
    data class Samsung32(val address: Int, val command: Int) : IrCommand
    data class SonySirc(val value: Int, val bits: Int = 12) : IrCommand
    data class Rc5(val address: Int, val command: Int, val toggle: Boolean = false) : IrCommand
    data class Rc6(val address: Int, val command: Int, val toggle: Boolean = false) : IrCommand
    data class Raw(val carrierHz: Int, val timingsMicros: IntArray) : IrCommand
    /** Sony SIRC supports the common 12, 15 and 20-bit frame lengths. */
    private fun encodeSonySirc(code: IrCommand.SonySirc): Pair<Int, IntArray> {
        require(code.bits == 12 || code.bits == 15 || code.bits == 20) { "Sony SIRC length must be 12, 15 or 20 bits" }
        require(code.value >= 0 && (code.value ushr code.bits) == 0) { "Sony SIRC value exceeds selected bit length" }
        val timings = ArrayList<Int>(2 + code.bits * 2 + 1)
        timings += 2400
        timings += 600
        for (bit in 0 until code.bits) {
            timings += if (((code.value shr bit) and 1) == 1) 1200 else 600
            timings += 600
        }
        return 40_000 to timings.toIntArray()
    }

    /** RC5 uses a 14-bit Manchester frame and a 36 kHz carrier. */
    private fun encodeRc5(code: IrCommand.Rc5): Pair<Int, IntArray> {
        require(code.address in 0..31 && code.command in 0..127) { "RC5 address/command out of range" }
        val field = if (code.command <= 63) 1 else 0
        val command = code.command and 0x3F
        val bits = ArrayList<Int>(14)
        bits += 1 // start bit
        bits += field
        bits += if (code.toggle) 1 else 0
        for (bit in 4 downTo 0) bits += (code.address shr bit) and 1
        for (bit in 5 downTo 0) bits += (command shr bit) and 1
        val halves = ArrayList<Boolean>(bits.size * 2)
        bits.forEach { bit ->
            if (bit == 1) { halves += true; halves += false }
            else { halves += false; halves += true }
        }
        return 36_000 to runsFromHalves(halves, 889)
    }

    /** RC6 mode 0: leader, start bit, mode, toggle, 8-bit address and command. */
    private fun encodeRc6(code: IrCommand.Rc6): Pair<Int, IntArray> {
        require(code.address in 0..255 && code.command in 0..255) { "RC6 address/command out of range" }
        val halves = ArrayList<Boolean>(42)
        fun addBit(bit: Int) {
            if (bit == 1) { halves += true; halves += false }
            else { halves += false; halves += true }
        }
        addBit(1) // start
        addBit(0); addBit(0); addBit(0) // mode 0
        // Toggle bit is twice the normal bit-cell width.
        if (code.toggle) { halves += true; halves += true; halves += false; halves += false }
        else { halves += false; halves += false; halves += true; halves += true }
        for (bit in 7 downTo 0) addBit((code.address shr bit) and 1)
        for (bit in 7 downTo 0) addBit((code.command shr bit) and 1)

        val data = runsFromHalves(halves, 444)
        val frame = intArrayOf(2666, 889) + data
        return 36_000 to frame
    }

    /** Merge adjacent equal Manchester half-cells into ConsumerIrManager mark/space runs. */
    private fun runsFromHalves(halves: List<Boolean>, halfMicros: Int): IntArray {
        require(halves.isNotEmpty())
        val runs = ArrayList<Int>()
        var level = halves.first()
        var duration = halfMicros
        for (i in 1 until halves.size) {
            val next = halves[i]
            if (next == level) duration += halfMicros
            else {
                runs += duration
                duration = halfMicros
                level = next
            }
        }
        runs += duration
        // ConsumerIrManager patterns begin with a mark. If the first half is space,
        // add a minimal leading mark so the alternating pattern remains correctly phased.
        return if (halves.first()) runs.toIntArray() else intArrayOf(1) + runs
    }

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
                is IrCommand.SonySirc -> encodeSonySirc(command)
                is IrCommand.Rc5 -> encodeRc5(command)
                is IrCommand.Rc6 -> encodeRc6(command)
                is IrCommand.Raw -> {
                    if (command.timingsMicros.isEmpty())
                        return IrSendResult(false, "Raw frame cannot be empty")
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
