package dev.slne.surf.unstuck.core.common.usage

import dev.slne.surf.api.core.serializer.java.datetime.datetime.zdt.SerializableZonedDateTime
import dev.slne.surf.api.core.serializer.java.uuid.SerializableUUID
import dev.slne.surf.unstuck.core.common.util.WorldLocation
import kotlinx.serialization.Serializable

@Serializable
data class UnstuckUsage(
    val uuid: SerializableUUID,
    val executedAt: SerializableZonedDateTime,
    val server: String,
    val location: WorldLocation,
    var result: DbResult? = null,
    var acknowledgedBy: SerializableUUID? = null,
) {
    enum class DbResult {
        SUCCESS,
        FAILED_CAN_BUILD,
    }
}
