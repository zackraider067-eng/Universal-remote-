package com.universalir.remote.domain.ir

/** RCA 24-bit consumer IR protocol. */
class RcaEncoder : IrProtocolEncoder {
    override val protocol = IrProtocol.RCA

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0x0F) { "RCA address must fit in 4 bits." }
        require(command in 0..0xFF) { "RCA command must fit in 8 bits." }
        val data = mutableListOf<Int>()
        appendBits(data, address, 4)
        appendBits(data, command, 8)
        appendBits(data, address.inv() and 0x0F, 4)
        appendBits(data, command.inv() and 0xFF, 8)
        val timings = mutableListOf(4_000, 4_000)
        data.forEach { bit ->
            timings += 500
            timings += if (bit == 1) 2_000 else 1_000
        }
        timings += 500
        return IrSignal(38_000, timings.toIntArray())
    }

    private fun appendBits(target: MutableList<Int>, value: Int, count: Int) {
        repeat(count) { bit -> target += (value shr bit) and 1 }
    }
}
