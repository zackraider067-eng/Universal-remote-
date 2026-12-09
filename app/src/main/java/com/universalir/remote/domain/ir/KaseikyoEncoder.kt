package com.universalir.remote.domain.ir

/** Panasonic-family Kaseikyo 48-bit frame using Flipper's address/command layout. */
class KaseikyoEncoder : IrProtocolEncoder {
    override val protocol = IrProtocol.KASEIKYO

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0x3FFFFFF) { "Kaseikyo address must fit in 26 bits." }
        require(command in 0..0x3FF) { "Kaseikyo command must fit in 10 bits." }

        val id = (address shr 24) and 0x03
        val vendorId = (address shr 8) and 0xFFFF
        val genre1 = (address shr 4) and 0x0F
        val genre2 = address and 0x0F

        val data = IntArray(6)
        data[0] = vendorId and 0xFF
        data[1] = (vendorId shr 8) and 0xFF
        var vendorParity = data[0] xor data[1]
        vendorParity = (vendorParity and 0x0F) xor (vendorParity shr 4)
        data[2] = (vendorParity and 0x0F) or (genre1 shl 4)
        data[3] = genre2 or ((command and 0x0F) shl 4)
        data[4] = (id shl 6) or ((command shr 4) and 0x3F)
        data[5] = data[2] xor data[3] xor data[4]

        val timings = mutableListOf(3_456, 1_728)
        data.forEach { byte ->
            repeat(8) { bit ->
                timings += 432
                timings += if (((byte shr bit) and 1) == 1) 1_296 else 432
            }
        }
        timings += 432
        return IrSignal(38_000, timings.toIntArray())
    }
}
