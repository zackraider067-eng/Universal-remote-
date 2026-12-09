package com.universalir.remote.domain.model

data class DeviceCategory(
    val id: String,
    val name: String,
    val description: String,
    val emoji: String
)

object DeviceCategories {
    val all = listOf(
        DeviceCategory("tv", "TV", "Televisions", "📺"),
        DeviceCategory("receiver", "Receiver", "Satellite receivers", "📡"),
        DeviceCategory("ac", "Air Conditioner", "Cooling and heating", "❄️"),
        DeviceCategory("audio", "Audio", "Speakers and sound systems", "🔊"),
        DeviceCategory("projector", "Projector", "Projectors", "📽️"),
        DeviceCategory("fan", "Fan", "Remote-controlled fans", "🌀"),
        DeviceCategory("led", "LED & Lighting", "LED strips and lights", "💡"),
        DeviceCategory("purifier", "Air Purifier", "Air treatment devices", "🌬️"),
        DeviceCategory("heater", "Heater", "Infrared heaters", "🔥"),
        DeviceCategory("other", "Other Devices", "More IR-controlled devices", "🏠")
    )
}
