package com.kmpabilities.foundation.libfilament

/**
 * 构建期注入的常量（与 `gradle/libs.versions.toml` 中的 `filament` 版本保持一致）。
 *
 * 之所以放在 commonMain 而不是用 BuildConfig：foundation 层希望 iOS/Android 看到完全相同的字符串，
 * 避免出现"Android 报版本 X、iOS 报 unknown"的情况；当升级 Filament 版本时，请同步修改这里。
 */
internal const val FILAMENT_LIB_VERSION: String = "1.71.3"
