package com.volumex.controller.audio

enum class StreamRestriction {
    NONE,
    FIXED_VOLUME,
    DND_ACTIVE,
    CALL_CONTEXT_ONLY,
    SECURITY_RESTRICTED
}

data class StreamVolumeInfo(
    val type: VolumeStreamType,
    val current: Int,
    val min: Int,
    val max: Int,
    val percentage: Int,
    val isMuted: Boolean,
    val isAdjustable: Boolean = true,
    val restriction: StreamRestriction = StreamRestriction.NONE
) {
    val canDecrease: Boolean get() = isAdjustable && current > min
    val canIncrease: Boolean get() = isAdjustable && current < max
}

data class VolumeSnapshot(
    val streams: Map<VolumeStreamType, StreamVolumeInfo> = emptyMap(),
    val isDndActive: Boolean = false,
    val hasDndPolicyAccess: Boolean = false,
    val isVolumeFixed: Boolean = false,
    val isInCallContext: Boolean = false
) {
    fun get(type: VolumeStreamType): StreamVolumeInfo =
        streams[type] ?: StreamVolumeInfo(
            type = type,
            current = 0,
            min = 0,
            max = 15,
            percentage = 0,
            isMuted = true
        )

    val media: StreamVolumeInfo get() = get(VolumeStreamType.MEDIA)
}

sealed interface VolumeOperationResult {
    data object Success : VolumeOperationResult
    data class Restricted(
        val message: String,
        val requiresDndAccess: Boolean = false
    ) : VolumeOperationResult
}
