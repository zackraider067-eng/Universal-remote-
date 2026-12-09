package com.universalir.remote.domain.ir

/** Samsung 32-bit layout: address, inverted address, command, inverted command. */
class Samsung32Encoder : IrProtocolEncoder {
    override val protocol = IrProtocol.SAMSUNG32

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0xFF) { "Samsung address must fit in 8 bits." }
        require(command in 0..0xFF) { "Samsung command must fit in 8 bits." }

        val timings = mutableListOf(HEADER_MARK_MICROS, HEADER_SPACE_MICROS)
        appendByteLsbFirst(timings, address)
        appendByteLsbFirst(timings, address.inv() and 0xFF)
        appendByteLsbFirst(timings, command)
        appendByteLsbFirst(timings, command.inv() and 0xFF)
        timings += BIT_MARK_MICROS

        return IrSignal(CARRIER_FREQUENCY_HZ, timings.toIntArray())
    }

    private fun appendByteLsbFirst(target: MutableList<Int>, value: Int) {
        repeat(8) { bit ->
            target += BIT_MARK_MICROS
            target += if ((value shr bit) and 1 == 1) ONE_SPACE_MICROS else ZERO_SPACE_MICROS
        }
    }

    private companion object {
        const val CARRIER_FREQUENCY_HZ = 38_000
        const val HEADER_MARK_MICROS = 4_500
        const val HEADER_SPACE_MICROS = 4_500
        const val BIT_MARK_MICROS = 560
        const val ZERO_SPACE_MICROS = 560
        const val ONE_SPACE_MICROS = 1_690
    }
}
