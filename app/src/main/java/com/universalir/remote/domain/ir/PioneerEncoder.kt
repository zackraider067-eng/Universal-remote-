package com.universalir.remote.domain.ir

/** Pioneer 33-bit frame, sent twice with the protocol's 26 ms inter-frame silence. */
class PioneerEncoder : IrProtocolEncoder {
    override val protocol = IrProtocol.PIONEER

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0xFF) { "Pioneer address must fit in 8 bits." }
        require(command in 0..0xFF) { "Pioneer command must fit in 8 bits." }
        val bits = mutableListOf<Int>()
        appendBits(bits, address, 8)
        appendBits(bits, address.inv() and 0xFF, 8)
        appendBits(bits, command, 8)
        appendBits(bits, command.inv() and 0xFF, 8)
        bits += 0

        val frame = mutableListOf(8_500, 4_225)
        bits.forEach { bit ->
            frame += 500
            frame += if (bit == 1) 1_500 else 500
        }
        frame += 500

        val timings = frame.toMutableList()
        timings += 26_000
        timings.addAll(frame)
        return IrSignal(40_000, timings.toIntArray())
    }

    private fun appendBits(target: MutableList<Int>, value: Int, count: Int) {
        repeat(count) { bit -> target += (value shr bit) and 1 }
    }
}
