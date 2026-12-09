package com.universalir.remote.domain.profile

import com.universalir.remote.domain.ir.IrProtocol

enum class RemoteKey {
    POWER, MUTE, VOLUME_UP, VOLUME_DOWN, CHANNEL_UP, CHANNEL_DOWN,
    UP, DOWN, LEFT, RIGHT, OK, BACK, MENU, HOME, SOURCE,
    PLAY, PAUSE, STOP, REWIND, FAST_FORWARD,
    DIGIT_0, DIGIT_1, DIGIT_2, DIGIT_3, DIGIT_4,
    DIGIT_5, DIGIT_6, DIGIT_7, DIGIT_8, DIGIT_9,
    TEMP_UP, TEMP_DOWN, MODE, FAN_SPEED, SWING, TIMER,
    CUSTOM_1, CUSTOM_2, CUSTOM_3
}

sealed interface RemoteCommand {
    data class Protocol(
        val protocol: IrProtocol,
        val address: Int,
        val command: Int,
        val sonyBitCount: Int = 12
    ) : RemoteCommand

    data class Raw(
        val carrierFrequencyHz: Int,
        val timingsMicros: List<Int>
    ) : RemoteCommand
}

/** One concrete code set for a device family; brand alone is never treated as a code profile. */
data class RemoteProfile(
    val id: String,
    val categoryId: String,
    val brand: String,
    val modelOrFamily: String,
    val displayName: String,
    val commands: Map<RemoteKey, RemoteCommand>,
    val source: String,
    val verified: Boolean = false,
    val notes: String = ""
)
