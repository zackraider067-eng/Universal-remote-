package com.universalir.remote.data.catalog

import com.universalir.remote.domain.profile.RemoteCommand
import com.universalir.remote.domain.profile.RemoteKey
import com.universalir.remote.domain.profile.RemoteProfile
import com.universalir.remote.domain.ir.IrProtocol

/**
 * Imports Flipper IR signal files into the app's neutral profile model.
 * Unsupported parsed protocols and raw frames that exceed Android's 2-second
 * transmit limit are deliberately skipped rather than silently altered.
 */
object FlipperIrFileParser {
    private const val MAX_RAW_TIMINGS = 1_024

    fun parse(
        content: String,
        categoryId: String,
        brand: String,
        model: String,
        sourcePath: String
    ): RemoteProfile? {
        require(categoryId.isNotBlank() && brand.isNotBlank() && model.isNotBlank())
        val blocks = mutableListOf<Map<String, String>>()
        var current = linkedMapOf<String, String>()
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            val separator = line.indexOf(':')
            if (separator <= 0) return@forEach
            val key = line.substring(0, separator).trim().lowercase()
            val value = line.substring(separator + 1).trim()
            if (key == "name") {
                if (current.isNotEmpty()) blocks += current
                current = linkedMapOf("name" to value)
            } else if (current.isNotEmpty()) {
                current[key] = value
            }
        }
        if (current.isNotEmpty()) blocks += current

        val commands = linkedMapOf<RemoteKey, RemoteCommand>()
        val extraCommands = linkedMapOf<String, RemoteCommand>()
        blocks.forEach { block ->
            val originalLabel = block["name"].orEmpty().trim().take(80).ifBlank { "Unlabelled command" }
            val key = mapKey(originalLabel)
            val duplicateMappedKey = key != null && commands.containsKey(key)
            // Flipper's *_r records are repeat variants of the same physical key.
            // Other duplicate aliases (for example Power On and Power Off) are kept
            // as separately named alternatives instead of being silently discarded.
            if (duplicateMappedKey && originalLabel.endsWith("_r", ignoreCase = true)) return@forEach
            val command = when (block["type"]?.lowercase()) {
                "raw" -> parseRaw(block)
                "parsed" -> parseProtocol(block)
                else -> null
            } ?: return@forEach
            if (key != null && !duplicateMappedKey) commands[key] = command
            else extraCommands[uniqueLabel(originalLabel, extraCommands.keys)] = command
        }
        if (commands.isEmpty() && extraCommands.isEmpty()) return null

        val safePath = sourcePath.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_").trim('_').take(60) + "_" + sourcePath.hashCode().toString(16)
        return RemoteProfile(
            id = "flipper_$safePath",
            categoryId = categoryId,
            brand = brand,
            modelOrFamily = model,
            displayName = "$brand $model",
            commands = commands,
            extraCommands = extraCommands,
            source = "Flipper-IRDB (CC0-1.0) · $sourcePath",
            verified = false,
            notes = "Community database candidate. Not tested on the target device. Unsupported commands may be omitted."
        )
    }

    private fun uniqueLabel(label: String, existing: Set<String>): String {
        if (existing.none { it.equals(label, ignoreCase = true) }) return label
        var suffix = 2
        while (existing.any { it.equals("$label ($suffix)", ignoreCase = true) }) suffix++
        return "$label ($suffix)"
    }

    private fun parseRaw(block: Map<String, String>): RemoteCommand.Raw? {
        val frequency = block["frequency"]?.toIntOrNull() ?: return null
        val dutyCycle = block["duty_cycle"]?.toDoubleOrNull() ?: return null
        val timings = block["data"]?.trim()?.split(Regex("\\s+"))
            ?.map { it.toIntOrNull() ?: return null } ?: return null
        if (frequency !in 20_000..60_000 ||
            !dutyCycle.isFinite() || dutyCycle <= 0.0 || dutyCycle > 1.0 ||
            timings.isEmpty() || timings.size > MAX_RAW_TIMINGS ||
            timings.any { it <= 0 } || timings.sumOf { it.toLong() } >= 2_000_000L
        ) return null
        return RemoteCommand.Raw(frequency, timings)
    }

    private fun parseProtocol(block: Map<String, String>): RemoteCommand.Protocol? {
        val protocolName = block["protocol"]?.uppercase() ?: return null
        val protocol = when (protocolName) {
            "NEC" -> IrProtocol.NEC
            "NECEXT" -> IrProtocol.NEC_EXT
            "NEC42" -> IrProtocol.NEC42
            "NEC42EXT" -> IrProtocol.NEC42_EXT
            "RC5" -> IrProtocol.RC5
            "RC6" -> IrProtocol.RC6
            "SAMSUNG32" -> IrProtocol.SAMSUNG32
            "SIRC", "SIRC15", "SIRC20", "SONY12", "SONY15", "SONY20" -> IrProtocol.SONY_SIRC
            "KASEIKYO" -> IrProtocol.KASEIKYO
            "RCA" -> IrProtocol.RCA
            "PIONEER" -> IrProtocol.PIONEER
            else -> return null
        }
        val addressBytes = parseHexBytes(block["address"] ?: return null) ?: return null
        val commandBytes = parseHexBytes(block["command"] ?: return null) ?: return null
        val addressBytesNeeded = when (protocol) {
            IrProtocol.NEC_EXT -> 2
            IrProtocol.NEC42 -> 2
            IrProtocol.KASEIKYO, IrProtocol.NEC42_EXT -> 4
            IrProtocol.SONY_SIRC -> when (protocolName) {
                "SIRC20", "SONY20" -> 2
                "SIRC15", "SONY15" -> 1
                else -> 1
            }
            else -> 1
        }
        val commandBytesNeeded = when (protocol) {
            IrProtocol.NEC_EXT, IrProtocol.NEC42_EXT, IrProtocol.KASEIKYO -> 2
            else -> 1
        }
        if (addressBytes.size < addressBytesNeeded || commandBytes.size < commandBytesNeeded) return null
        val address = (0 until addressBytesNeeded).sumOf { addressBytes[it] shl (8 * it) }
        val command = (0 until commandBytesNeeded).sumOf { commandBytes[it] shl (8 * it) }
        val sonyBits = when (protocolName) {
            "SIRC15", "SONY15" -> 15
            "SIRC20", "SONY20" -> 20
            else -> 12
        }
        return RemoteCommand.Protocol(protocol, address, command, sonyBits)
    }

    private fun parseHexBytes(value: String): List<Int>? {
        val parts = value.trim().split(Regex("\\s+"))
        if (parts.size != 4) return null
        return parts.map { it.toIntOrNull(16)?.takeIf { byte -> byte in 0..255 } ?: return null }
    }

    private fun mapKey(label: String): RemoteKey? {
        val cleaned = label.trim().lowercase().removeSuffix("_r")
        // Preserve +/- before punctuation is stripped: Flipper uses labels such as vol+ and ch-.
        when (cleaned) {
            "vol+", "volume+" -> return RemoteKey.VOLUME_UP
            "vol-", "volume-" -> return RemoteKey.VOLUME_DOWN
            "ch+", "channel+" -> return RemoteKey.CHANNEL_UP
            "ch-", "channel-" -> return RemoteKey.CHANNEL_DOWN
            "tv_av", "tv/av", "tv-av" -> return RemoteKey.SOURCE
        }
        val normalized = cleaned.replace(Regex("[^a-z0-9]"), "")
        Regex("temp(1[6-9]|2[0-9]|30)").matchEntire(normalized)?.let { match ->
            return RemoteKey.valueOf("TEMP_${match.groupValues[1]}")
        }
        return when (normalized) {
            "power", "poweron", "poweroff", "off", "on" -> RemoteKey.POWER
            "mute" -> RemoteKey.MUTE
            "volup", "volumeup", "volumeplus" -> RemoteKey.VOLUME_UP
            "voldown", "voldn", "volminus", "volumedown" -> RemoteKey.VOLUME_DOWN
            "chup", "chnext", "channelup", "10channelsup" -> RemoteKey.CHANNEL_UP
            "chdown", "chdn", "chprev", "channeldown", "10channelsdn", "10channelsdown" -> RemoteKey.CHANNEL_DOWN
            "last", "recall", "prevchannel" -> RemoteKey.LAST_CHANNEL
            "up", "arrowup" -> RemoteKey.UP
            "down", "arrowdown" -> RemoteKey.DOWN
            "left", "arrowleft" -> RemoteKey.LEFT
            "right", "arrowright" -> RemoteKey.RIGHT
            "ok", "enter", "select", "center" -> RemoteKey.OK
            "back", "return", "exit" -> RemoteKey.BACK
            "menu", "settings" -> RemoteKey.MENU
            "home" -> RemoteKey.HOME
            "smarthub", "smarttv", "smart" -> RemoteKey.SMART_HUB
            "source", "input", "tvav" -> RemoteKey.SOURCE
            "play" -> RemoteKey.PLAY
            "pause" -> RemoteKey.PAUSE
            "stop" -> RemoteKey.STOP
            "rewind", "reverse", "rew" -> RemoteKey.REWIND
            "fastforward", "forward", "ff" -> RemoteKey.FAST_FORWARD
            "next", "nexttrack", "skipnext" -> RemoteKey.NEXT_TRACK
            "prev", "previous", "prevtrack", "previoustrack", "skipprevious" -> RemoteKey.PREVIOUS_TRACK
            "0" -> RemoteKey.DIGIT_0
            "1" -> RemoteKey.DIGIT_1
            "2" -> RemoteKey.DIGIT_2
            "3" -> RemoteKey.DIGIT_3
            "4" -> RemoteKey.DIGIT_4
            "5" -> RemoteKey.DIGIT_5
            "6" -> RemoteKey.DIGIT_6
            "7" -> RemoteKey.DIGIT_7
            "8" -> RemoteKey.DIGIT_8
            "9" -> RemoteKey.DIGIT_9
            "tempup", "temperatureup" -> RemoteKey.TEMP_UP
            "tempdown", "temperaturedown" -> RemoteKey.TEMP_DOWN
            "mode" -> RemoteKey.MODE
            "cool", "modecool" -> RemoteKey.COOL
            "coolhi", "coolhigh" -> RemoteKey.COOL_HIGH
            "coollo", "coollow" -> RemoteKey.COOL_LOW
            "heat", "modeheat" -> RemoteKey.HEAT
            "heathi", "heathigh" -> RemoteKey.HEAT_HIGH
            "heatlo", "heatlow" -> RemoteKey.HEAT_LOW
            "dh", "dehumidify", "dehumidification" -> RemoteKey.DRY
            "auto", "modeauto" -> RemoteKey.AUTO
            "dry", "modedry" -> RemoteKey.DRY
            "fanonly" -> RemoteKey.FAN_ONLY
            "fanspeed", "fan", "windspeed", "speed" -> RemoteKey.FAN_SPEED
            "low", "fanlow" -> RemoteKey.FAN_LOW
            "medium", "fanmedium" -> RemoteKey.FAN_MEDIUM
            "high", "fanhigh" -> RemoteKey.FAN_HIGH
            "swing", "shakewind" -> RemoteKey.SWING
            "timer", "sleep" -> RemoteKey.TIMER
            "eco", "energy" -> RemoteKey.ECO
            "turbo", "boost" -> RemoteKey.TURBO
            "light", "lamp" -> RemoteKey.LIGHT
            "anion", "ionizer", "health" -> RemoteKey.IONIZER
            "display", "screen" -> RemoteKey.DISPLAY
            "guide", "epg" -> RemoteKey.GUIDE
            "info", "information" -> RemoteKey.INFO
            "subtitle", "subtitles", "caption", "captions" -> RemoteKey.SUBTITLE
            "audiodescription", "descriptionaudio" -> RemoteKey.AUDIO_DESCRIPTION
            "record", "rec" -> RemoteKey.RECORD
            "eject" -> RemoteKey.EJECT
            "openc", "openclose", "ejectopen" -> RemoteKey.OPEN_CLOSE
            "setup", "install" -> RemoteKey.SETUP
            "search", "find" -> RemoteKey.SEARCH
            "angle" -> RemoteKey.ANGLE
            "favorites", "favourites" -> RemoteKey.FAVORITES
            "channellist", "list" -> RemoteKey.CHANNEL_LIST
            "picturemode", "pictmode" -> RemoteKey.PICTURE_MODE
            "soundmode", "audiomode" -> RemoteKey.SOUND_MODE
            "pip", "pictureinpicture" -> RemoteKey.CUSTOM_1
            "system", "scanning", "scan" -> RemoteKey.CUSTOM_2
            "jump", "ninepictures", "9pictures", "texton", "textoff", "texthold" -> RemoteKey.CUSTOM_3
            else -> null
        }
    }
}

/** Maps upstream Flipper category directory names to the app's device categories. */
object FlipperCatalogCategories {
    fun toAppCategory(directory: String): String {
        val key = directory.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return when {
            key.contains("purifier") -> "purifier"
            key == "ac" || key == "acs" || key.contains("air_conditioner") || key.contains("air_conditioning") -> "ac"
            key.contains("projector") -> "projector"
            key == "tv" || key == "tvs" || key.contains("television") ||
                key.contains("monitor") || key.contains("universal_tv") || key.contains("touchscreen_display") -> "tv"
            key.contains("sat") || key.contains("set_top") || key.contains("cable_box") ||
                key.contains("converter") || key.contains("dvb") || key.contains("tv_tuner") ||
                key.contains("streaming_device") || key == "box" -> "receiver"
            key.contains("fan") -> "fan"
            key.contains("led") || key.contains("lighting") -> "led"
            key.contains("heater") || key.contains("fireplace") -> "heater"
            key.contains("audio_and_video_receiver") || key == "a_v_receiver" ||
                key.contains("speaker") || key.contains("soundbar") || key.contains("blu_ray") ||
                key.contains("cd_player") || key.contains("dvd") || key.contains("minidisc") ||
                key.contains("laserdisc") || key.contains("head_unit") || key.contains("car_multimedia") ||
                key.contains("audio") || key.contains("pre_amplifier") || key.contains("receiver") ||
                key == "vcr" || key == "karaoke" -> "audio"
            else -> "other"
        }
    }
}
