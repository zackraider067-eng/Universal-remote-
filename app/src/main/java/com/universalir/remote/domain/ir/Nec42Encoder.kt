package com.universalir.remote.domain.ir

/** Flipper NEC42 and NEC42ext encodings, transmitted least-significant bit first. */
class Nec42Encoder(private val extended: Boolean = false) : IrProtocolEncoder {
    override val protocol = if (extended) IrProtocol.NEC42_EXT else IrProtocol.NEC42

    override fun encode(address: Int, command: Int): IrSignal {
        val bits = mutableListOf<Int>()
        if (extended) {
            require(address in 0..0x3FFFFFF) { "NEC42ext address must fit in 26 bits." }
            require(command in 0..0xFFFF) { "NEC42ext command must fit in 16 bits." }
            appendBits(bits, address, 26)
            appendBits(bits, command, 16)
        } else {
            require(address in 0..0x1FFF) { "NEC42 address must fit in 13 bits." }
            require(command in 0..0xFF) { "NEC42 command must fit in 8 bits." }
            appendBits(bits, address, 13)
            appendBits(bits, address.inv() and 0x1FFF, 13)
            appendBits(bits, command, 8)
            appendBits(bits, command.inv() and 0xFF, 8)
        }
        val timings = pulseDistanceFrame(bits, 9_000, 4_500, 560, 1_690, 560, 560)
        return IrSignal(38_000, timings)
    }

    private fun appendBits(target: MutableList<Int>, value: Int, count: Int) {
        repeat(count) { bit -> target += (value shr bit) and 1 }
    }

    private fun pulseDistanceFrame(
        bits: List<Int>, headerMark: Int, headerSpace: Int,
        oneMark: Int, oneSpace: Int, zeroMark: Int, zeroSpace: Int
    ): IntArray {
        val timings = mutableListOf(headerMark, headerSpace)
        bits.forEach { bit ->
            timings += if (bit == 1) oneMark else zeroMark
            timings += if (bit == 1) oneSpace else zeroSpace
        }
        timings += oneMark
        return timings.toIntArray()
    }
}
