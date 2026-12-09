package com.universalir.remote.domain.ir

/** Sony SIRC encoder. SIRC transmits command bits first, then address bits, LSB first. */
class SonySircEncoder(
    private val bitCount: Int = 12,
    private val repeatCount: Int = 3
) : IrProtocolEncoder {
    init {
        require(bitCount == 12 || bitCount == 15 || bitCount == 20) {
            "Sony SIRC supports 12, 15, or 20-bit frames."
        }
        require(repeatCount in 1..10) { "Repeat count must be between 1 and 10." }
    }

    override val protocol = IrProtocol.SONY_SIRC

    override fun encode(address: Int, command: Int): IrSignal {
        val addressBits = bitCount - 7
        require(address in 0 until (1 shl addressBits)) {
            "Address does not fit the selected SIRC frame size."
        }
        require(command in 0..0x7F) { "SIRC command must fit in 7 bits." }

        val frame = mutableListOf(HEADER_MARK_MICROS, HEADER_SPACE_MICROS)
        appendBits(frame, command, 7)
        appendBits(frame, address, addressBits)
        frame += TRAILING_MARK_MICROS

        val timings = mutableListOf<Int>()
        repeat(repeatCount) { index ->
            if (index > 0) timings += REPEAT_GAP_MICROS
            timings.addAll(frame)
        }

        return IrSignal(CARRIER_FREQUENCY_HZ, timings.toIntArray())
    }

    private fun appendBits(target: MutableList<Int>, value: Int, count: Int) {
        repeat(count) { bit ->
            target += if ((value shr bit) and 1 == 1) ONE_MARK_MICROS else ZERO_MARK_MICROS
            target += BIT_SPACE_MICROS
        }
    }

    private companion object {
        const val CARRIER_FREQUENCY_HZ = 40_000
        const val HEADER_MARK_MICROS = 2_400
        const val HEADER_SPACE_MICROS = 600
        const val ONE_MARK_MICROS = 1_200
        const val ZERO_MARK_MICROS = 600
        const val BIT_SPACE_MICROS = 600
        const val TRAILING_MARK_MICROS = 600
        const val REPEAT_GAP_MICROS = 45_000
    }
}
