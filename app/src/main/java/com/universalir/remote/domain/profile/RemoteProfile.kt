package com.universalir.remote.domain.profile

import com.universalir.remote.domain.ir.IrProtocol

enum class RemoteKey {
    POWER, MUTE, VOLUME_UP, VOLUME_DOWN, CHANNEL_UP, CHANNEL_DOWN,
    UP, DOWN, LEFT, RIGHT, OK, BACK, MENU, HOME, SOURCE,
    PLAY, PAUSE, STOP, REWIND, FAST_FORWARD, NEXT_TRACK, PREVIOUS_TRACK,
    DIGIT_0, DIGIT_1, DIGIT_2, DIGIT_3, DIGIT_4,
    DIGIT_5, DIGIT_6, DIGIT_7, DIGIT_8, DIGIT_9,
    TEMP_UP, TEMP_DOWN,
    TEMP_16, TEMP_17, TEMP_18, TEMP_19, TEMP_20, TEMP_21, TEMP_22, TEMP_23,
    TEMP_24, TEMP_25, TEMP_26, TEMP_27, TEMP_28, TEMP_29, TEMP_30,
    MODE, COOL, COOL_HIGH, COOL_LOW, HEAT, HEAT_HIGH, HEAT_LOW, AUTO, DRY, FAN_ONLY, FAN_SPEED, FAN_LOW, FAN_MEDIUM, FAN_HIGH,
    SWING, TIMER, ECO, TURBO, LIGHT, IONIZER, DISPLAY,
    GUIDE, INFO, SUBTITLE, AUDIO_DESCRIPTION, SMART_HUB, RECORD, EJECT, OPEN_CLOSE, LAST_CHANNEL,
    SETUP, SEARCH, ANGLE, FAVORITES, CHANNEL_LIST, PICTURE_MODE, SOUND_MODE,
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
    val notes: String = "",
    /** Commands whose original database button labels do not map to a standard key. */
    val extraCommands: Map<String, RemoteCommand> = emptyMap()
)
