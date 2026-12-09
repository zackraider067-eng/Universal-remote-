package com.universalir.remote.domain.ir

/**
 * Philips RC-5 encoder (36 kHz, Manchester/biphase, MSB first).
 * The toggle bit changes on each new key press so repeated presses are distinct.
 */
class Rc5Encoder(private val toggleBit: Boolean = false) : IrProtocolEncoder {
    override val protocol = IrProtocol.RC5

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0x1F) { "RC5 address must fit in 5 bits." }
        require(command in 0..0x7F) { "RC5 command must fit in 7 bits." }

        val fieldBit = if (command < 0x40) 1 else 0
        val sixBitCommand = command and 0x3F
        var data = (address shl 6) or sixBitCommand
        if (fieldBit == 1) data = data or (1 shl 12)
        if (toggleBit) data = data or (1 shl 11)

        // RC5 start bit is logical 1 (space then mark), followed by
        // 13 MSB-first data bits. ConsumerIrManager requires the first
        // duration to be a mark, so use a 1us leading mark placeholder.
        val levels = mutableListOf(false, true)
        for (bit in 12 downTo 0) {
            if (((data shr bit) and 1) == 1) {
                levels += listOf(false, true) // logical 1: space then mark
            } else {
                levels += listOf(true, false) // logical 0: mark then space
            }
        }

        val timings = mutableListOf<Int>()
        if (!levels.first()) timings += 1
        var previous = levels.first()
        var duration = UNIT_MICROS
        for (level in levels.drop(1)) {
            if (level == previous) {
                duration += UNIT_MICROS
            } else {
                timings += duration
                duration = UNIT_MICROS
                previous = level
            }
        }
        timings += duration
        return IrSignal(CARRIER_FREQUENCY_HZ, timings.toIntArray())
    }

    private companion object {
        const val UNIT_MICROS = 889
        const val CARRIER_FREQUENCY_HZ = 36_000
    }
}
