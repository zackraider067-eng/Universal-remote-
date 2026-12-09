package com.universalir.remote.domain.ir

/**
 * A modulated consumer-IR signal ready for the Android hardware adapter.
 * Timings alternate mark/space durations, beginning with a mark, in microseconds.
 */
data class IrSignal(
    val carrierFrequencyHz: Int,
    val timingsMicros: IntArray
) {
    init {
        require(carrierFrequencyHz in 20_000..60_000) {
            "Carrier frequency must be between 20 kHz and 60 kHz."
        }
        require(timingsMicros.isNotEmpty() && timingsMicros.all { it > 0 }) {
            "Signal timings must be non-empty positive durations."
        }
        require(totalDurationMicros <= MAX_TRANSMISSION_MICROS) {
            "Android consumer IR transmissions must be shorter than 2 seconds."
        }
    }

    val totalDurationMicros: Long
        get() = timingsMicros.sumOf { it.toLong() }

    companion object {
        const val MAX_TRANSMISSION_MICROS = 1_999_999L
    }
}

enum class IrProtocol {
    NEC,
    NEC_EXT,
    NEC42,
    NEC42_EXT,
    RC5,
    RC6,
    SAMSUNG32,
    SONY_SIRC,
    KASEIKYO,
    RCA,
    PIONEER
}

interface IrProtocolEncoder {
    val protocol: IrProtocol
    fun encode(address: Int, command: Int): IrSignal
}
