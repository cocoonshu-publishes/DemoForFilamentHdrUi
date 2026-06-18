/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GalleryLayoutMetrics.kt
 * Description: 一行四列、1:1 网格的布局与世界坐标换算（纯计算，无 Filament 依赖）。
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import kotlin.math.ceil
import kotlin.math.floor

/**
 * 负责把"格子数量 + 视口尺寸 + 滚动偏移"换算成行列布局、缓冲区间与每个格子的世界坐标。
 *
 * 正交相机已由渲染循环配置为 x ∈ [-aspect, aspect]、y ∈ [-1, 1]，因此屏幕像素到世界
 * 单位是各向同性的：`unitsPerPixel = 2 / viewportHeightPx`。
 */
internal class GalleryLayoutMetrics(val columns: Int = 4) {

    var viewportWidthPx: Int = 0
    var viewportHeightPx: Int = 0
    var slotCount: Int = 0

    val cellSizePx: Float
        get() = if (columns > 0 && viewportWidthPx > 0) viewportWidthPx.toFloat() / columns else 0f

    val rowCount: Int
        get() = if (slotCount <= 0) 0 else (slotCount + columns - 1) / columns

    val contentHeightPx: Float
        get() = rowCount * cellSizePx

    /** 内容超出一屏的部分，即最大可滚动距离（px）。 */
    val maxScrollPx: Float
        get() = (contentHeightPx - viewportHeightPx).coerceAtLeast(0f)

    private val unitsPerPixel: Float
        get() = if (viewportHeightPx > 0) 2f / viewportHeightPx else 0f

    private val aspect: Float
        get() = if (viewportHeightPx > 0) viewportWidthPx.toFloat() / viewportHeightPx else 1f

    fun rowOf(index: Int): Int = index / columns

    fun colOf(index: Int): Int = index % columns

    fun isReady(): Boolean = viewportWidthPx > 0 && viewportHeightPx > 0 && slotCount > 0

    /** 单位四边形需要缩放到的世界边长（保证 1:1）。 */
    fun cellWorldSize(): Float = cellSizePx * unitsPerPixel

    fun worldCenterX(index: Int): Float {
        val centerPx = colOf(index) * cellSizePx + cellSizePx / 2f
        return -aspect + centerPx * unitsPerPixel
    }

    fun worldCenterY(index: Int, scrollPx: Float): Float {
        val centerPxFromTop = rowOf(index) * cellSizePx + cellSizePx / 2f - scrollPx
        // 上屏画面在垂直方向是镜像的（world +Y 落在屏幕下方），故这里把世界 Y 取反，
        // 使第一行落在屏幕顶部、行号向下递增，并让"上滑内容上移"的滚动方向符合直觉。
        return centerPxFromTop * unitsPerPixel - 1f
    }

    /**
     * 计算需要持有内容的 slot 索引区间：可见区 + 上半屏 + 下半屏缓冲。
     * 返回的区间已收敛到 `[0, slotCount - 1]`，无内容时返回空区间。
     */
    fun bufferedSlotRange(scrollPx: Float): IntRange {
        if (!isReady() || cellSizePx <= 0f) return IntRange.EMPTY

        val rowHeightPx = cellSizePx
        val firstVisibleRow = floor(scrollPx / rowHeightPx).toInt()
        val lastVisibleRow = floor((scrollPx + viewportHeightPx) / rowHeightPx).toInt()
        val bufferRows = ceil((viewportHeightPx / 2f) / rowHeightPx).toInt()

        val firstRow = (firstVisibleRow - bufferRows).coerceAtLeast(0)
        val lastRow = (lastVisibleRow + bufferRows).coerceAtMost(rowCount - 1)
        if (firstRow > lastRow) return IntRange.EMPTY

        val firstIndex = firstRow * columns
        val lastIndex = (lastRow * columns + columns - 1).coerceAtMost(slotCount - 1)
        return firstIndex..lastIndex
    }

    /**
     * 构建列主序 4x4 变换矩阵：先按 [cellWorldSize] 等比缩放，再平移到格子中心。
     */
    fun buildTransform(index: Int, scrollPx: Float, out: FloatArray) {
        val s = cellWorldSize()
        val tx = worldCenterX(index)
        val ty = worldCenterY(index, scrollPx)

        out[0] = s; out[1] = 0f; out[2] = 0f; out[3] = 0f
        out[4] = 0f; out[5] = s; out[6] = 0f; out[7] = 0f
        out[8] = 0f; out[9] = 0f; out[10] = 1f; out[11] = 0f
        out[12] = tx; out[13] = ty; out[14] = CELL_Z; out[15] = 1f
    }

    companion object {
        /** 格子所在的世界 Z（相机近 0 远 10，置于相机前方）。 */
        private const val CELL_Z = 1f
    }
}
