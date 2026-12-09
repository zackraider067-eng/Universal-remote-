package com.universalir.remote.hardware.ir

import android.content.Context
import android.hardware.ConsumerIrManager

/**
 * Android hardware boundary for consumer infrared transmission.
 * This API can transmit IR patterns; it cannot receive or learn remote signals.
 */
class IRHardwareManager(context: Context) {
    private val consumerIrManager =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun isIrEmitterAvailable(): Boolean =
        consumerIrManager?.hasIrEmitter() == true

    fun supportedCarrierFrequencies(): List<CarrierFrequencyRange> {
        val ranges = consumerIrManager?.carrierFrequencies ?: return emptyList()
        return ranges.map { CarrierFrequencyRange(it.minFrequency, it.maxFrequency) }
    }

    fun transmit(frequencyHz: Int, patternMicros: IntArray): IRTransmitResult {
        val manager = consumerIrManager
            ?: return IRTransmitResult.Failure("IR service is unavailable on this device.")

        if (!manager.hasIrEmitter()) {
            return IRTransmitResult.Failure("This device does not have an IR emitter.")
        }
        if (frequencyHz <= 0) {
            return IRTransmitResult.Failure("Carrier frequency must be positive.")
        }
        if (patternMicros.isEmpty() || patternMicros.any { it <= 0 }) {
            return IRTransmitResult.Failure("IR pattern must contain positive timing values.")
        }

        return try {
            manager.transmit(frequencyHz, patternMicros)
            IRTransmitResult.Sent
        } catch (securityException: SecurityException) {
            IRTransmitResult.Failure("IR transmission is not permitted: ${securityException.message}")
        } catch (illegalArgumentException: IllegalArgumentException) {
            IRTransmitResult.Failure("Unsupported IR pattern: ${illegalArgumentException.message}")
        } catch (exception: RuntimeException) {
            IRTransmitResult.Failure("IR transmission failed: ${exception.message}")
        }
    }
}

data class CarrierFrequencyRange(
    val minimumHz: Int,
    val maximumHz: Int
)

sealed interface IRTransmitResult {
    data object Sent : IRTransmitResult
    data class Failure(val reason: String) : IRTransmitResult
}
