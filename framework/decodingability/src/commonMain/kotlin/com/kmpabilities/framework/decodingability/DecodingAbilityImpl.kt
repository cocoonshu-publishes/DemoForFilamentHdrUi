package com.kmpabilities.framework.decodingability

import com.kmpabilities.foundation.logger.Logger
import com.kmpabilities.framework.abilityapi.decoding.DecodingAbility

/**
 * [DecodingAbility] 的演示实现。
 *
 * 仅以字节长度生成一段描述字符串，不做真实解码。
 * 平台特化的具体编解码器（如 MediaCodec / AVAssetReader）可在 androidMain / iosMain 接入。
 */
class DecodingAbilityImpl : DecodingAbility {

    override val supportedFormats: List<String> = listOf("MP4", "MP3", "AAC", "OGG")

    override suspend fun decode(bytes: ByteArray): String {
        Logger.d(TAG, "decode bytes=${bytes.size} on ${platformDecoderName()}")
        return "decoded ${bytes.size}B with ${platformDecoderName()}"
    }

    private companion object {
        const val TAG = "DecodingAbility"
    }
}

internal expect fun platformDecoderName(): String
