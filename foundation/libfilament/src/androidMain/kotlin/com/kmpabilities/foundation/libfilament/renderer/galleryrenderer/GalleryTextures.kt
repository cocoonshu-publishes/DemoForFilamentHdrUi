/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GalleryTextures.kt
 * Description: 画廊纹理相关工具：内部格式映射、按 Bitmap 建纹理、生成 placeholder 位图。
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.google.android.filament.Engine
import com.google.android.filament.Texture

/**
 * 纹理工具集合：把 Android [Bitmap] 转换为 Filament [Texture] 所需的格式映射与建纹理，
 * 以及生成"纯色底 + 序号"的 placeholder 位图。
 */
internal object GalleryTextures {

    fun internalFormatFor(config: Bitmap.Config?): Texture.InternalFormat = when (config) {
        Bitmap.Config.RGB_565 -> Texture.InternalFormat.RGB565
        Bitmap.Config.ALPHA_8 -> Texture.InternalFormat.R8
        Bitmap.Config.RGBA_F16 -> Texture.InternalFormat.RGBA16F
        else -> Texture.InternalFormat.RGBA8
    }

    /** 按 bitmap 尺寸与配置创建一张单级 2D 纹理（不含数据上传）。 */
    fun createTexture(engine: Engine, bitmap: Bitmap): Texture =
        Texture.Builder()
            .width(bitmap.width)
            .height(bitmap.height)
            .levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(internalFormatFor(bitmap.config))
            .build(engine)

    /**
     * 生成一张 placeholder 位图：根据序号生成稳定的纯色背景，并在中心绘制序号。
     */
    fun makePlaceholderBitmap(index: Int, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val hue = (index * 47f) % 360f
        val background = Color.HSVToColor(floatArrayOf(hue, 0.30f, 0.86f))
        canvas.drawColor(background)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(0x8A, 0x1A, 0x1A, 0x1A)
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.3f
        }
        val fontMetrics = paint.fontMetrics
        val baselineY = sizePx / 2f - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(index.toString(), sizePx / 2f, baselineY, paint)

        return bitmap
    }
}
