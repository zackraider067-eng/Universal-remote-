package com.universalir.remote.domain.ir

/** Philips RC6 mode-0 encoder with per-press toggle and doubled toggle-bit timing. */
class Rc6Encoder(private val toggleBit: Boolean = false) : IrProtocolEncoder {
    override val protocol = IrProtocol.RC6

    override fun encode(address: Int, command: Int): IrSignal {
        require(address in 0..0xFF) { "RC6 address must fit in 8 bits." }
        require(command in 0..0xFF) { "RC6 command must fit in 8 bits." }

        val bits = buildList {
            add(1) // start
            add(0); add(0); add(0) // mode 0
            add(if (toggleBit) 1 else 0)
            for (bit in 7 downTo 0) add((address shr bit) and 1)
            for (bit in 7 downTo 0) add((command shr bit) and 1)
        }

        val timings = mutableListOf(2_666, 889)
        var previousLevel = false // preamble ends in space
        var currentDuration = 0
        bits.forEachIndexed { index, bit ->
            val half = if (index == 4) 888 else 444
            val first = bit == 1 // RC6: mark->space is logical 1
            val levels = if (first) listOf(true, false) else listOf(false, true)
            levels.forEach { level ->
                if (currentDuration == 0) {
                    previousLevel = level
                    currentDuration = half
                } else if (level == previousLevel) {
                    currentDuration += half
                } else {
                    timings += currentDuration
                    previousLevel = level
                    currentDuration = half
                }
            }
        }
        if (currentDuration > 0) timings += currentDuration
        return IrSignal(36_000, timings.toIntArray())
    }
}
