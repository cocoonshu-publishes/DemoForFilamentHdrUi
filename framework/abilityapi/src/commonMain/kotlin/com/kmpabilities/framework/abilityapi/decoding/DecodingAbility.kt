package com.kmpabilities.framework.abilityapi.decoding

import com.kmpabilities.foundation.libabilities.Ability

/**
 * 媒体文件解码能力。
 */
interface DecodingAbility : Ability {

    /**
     * 解码 [bytes] 并返回基本媒体信息描述。
     *
     * @return 演示用：仅返回字符串描述，真实业务可换成结构化 DecodeResult。
     */
    suspend fun decode(bytes: ByteArray): String

    /** 当前支持的解码格式列表（演示用）。 */
    val supportedFormats: List<String>
}
