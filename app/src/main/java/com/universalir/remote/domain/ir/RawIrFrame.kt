package com.universalir.remote.domain.ir

/** Raw timing profile for devices whose protocol is not yet implemented by an encoder. */
data class RawIrFrame(
    val carrierFrequencyHz: Int,
    val timingsMicros: List<Int>
) {
    fun toSignal(): IrSignal = IrSignal(
        carrierFrequencyHz = carrierFrequencyHz,
        timingsMicros = timingsMicros.toIntArray()
    )
}
