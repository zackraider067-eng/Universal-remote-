package com.universalir.remote.domain.ir

/** Extended NEC: 16-bit address followed by 8-bit command and its complement. */
class NecExtendedEncoder : IrProtocolEncoder {
    override val protocol = IrProtocol.NEC_EXT

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0xFFFF) { "NEC extended address must fit in 16 bits." }
        require(command in 0..0xFF) { "NEC command must fit in 8 bits." }
        val timings = mutableListOf(9_000, 4_500)
        appendBits(timings, address, 16)
        appendBits(timings, command, 8)
        appendBits(timings, command.inv() and 0xFF, 8)
        timings += 560
        return IrSignal(38_000, timings.toIntArray())
    }

    private fun appendBits(target: MutableList<Int>, value: Int, count: Int) {
        repeat(count) { bit ->
            target += 560
            target += if ((value shr bit) and 1 == 1) 1_690 else 560
        }
    }
}
