/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GallerySceneRenderering.kt
 * Description: 一行四列、可纵向滚动的图片网格场景渲染。
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/6/4     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import android.os.Handler
import android.os.Looper
import com.google.android.filament.Material
import com.kmpabilities.foundation.libfilament.renderer.FilamentSceneRendering
import com.kmpabilities.foundation.logger.Logger

/**
 * 画廊场景：把 adapter 提供的图片以"一行四列、每格 1:1"的网格渲染，并支持纵向滚动。
 *
 * 关键职责：
 *  - 布局：4 列等宽方格，行高 = 列宽，行数由 [com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapter.onGetSlotCount] 决定；
 *  - 缓冲：可见区 + 上半屏 + 下半屏，滚出缓冲区的格子销毁 Filament 资源；
 *  - 内容：每格初始为"纯色 + 序号"placeholder，再异步加载 adapter 缩略图并切换纹理；
 *  - 滚动：读取 adapter.scrollOffsetY，并把精确滚动上界写回 adapter.maxScrollOffsetY；
 *  - 脏数据：adapter.onContentDirty 触发后重算数量/上界并刷新可见内容。
 */
internal class GallerySceneRendering : FilamentSceneRendering() {

    private val metrics = GalleryLayoutMetrics(columns = COLUMN_COUNT)
    private val slots = HashMap<Int, GallerySlot>()
    private val transformScratch = FloatArray(16)
    private val uploadHandler = Handler(Looper.getMainLooper())

    private var quad: GalleryQuadGeometry? = null
    private var slotMaterial: Material? = null

    @Volatile
    private var pendingContentRefresh: Boolean = false

    override fun onCreateScene() {
        Logger.d(TAG, "onCreateScene: adapter=${renderingAdapter != null}")
        quad = GalleryQuadGeometry.create(engine)
        slotMaterial = GalleryHdrMaterial.build(engine)
        Logger.d(TAG, "onCreateScene: quad & HDR material created")

        renderingAdapter?.let { adapter ->
            adapter.onContentDirty = {
                // 可能来自任意线程，仅置标志并请求重绘，真正的重建在 onDrawFrame（渲染线程）
                pendingContentRefresh = true
                onRequestRender()
            }
            adapter.onScrollChanged = {
                onRequestRender()
            }
        }
    }

    override fun onResize(width: Int, height: Int) {
        Logger.d(TAG, "onResize: ${width}x$height")
        metrics.viewportWidthPx = width
        metrics.viewportHeightPx = height
        onRequestRender()
    }

    override fun onDrawFrame() {
        val adapter = renderingAdapter
        val geometry = quad
        val material = slotMaterial
        if (adapter == null || geometry == null || material == null) {
            Logger.w(TAG, "onDrawFrame: not ready (adapter=${adapter != null}, quad=${geometry != null}, material=${material != null})")
            return
        }
        if (metrics.viewportWidthPx <= 0 || metrics.viewportHeightPx <= 0) {
            Logger.w(TAG, "onDrawFrame: invalid viewport ${metrics.viewportWidthPx}x${metrics.viewportHeightPx}")
            return
        }

        if (pendingContentRefresh) {
            pendingContentRefresh = false
            clearAllSlots()
        }

        metrics.slotCount = adapter.onGetSlotCount()
        // 回写精确滚动上界，基类会据此收敛 scrollOffsetY
        adapter.maxScrollOffsetY = metrics.maxScrollPx
        val scroll = adapter.scrollOffsetY

        val bufferedRange = metrics.bufferedSlotRange(scroll)

        // 回收缓冲区外的格子
        val iterator = slots.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (bufferedRange.isEmpty() || entry.key !in bufferedRange) {
                entry.value.dispose()
                iterator.remove()
            }
        }

        if (bufferedRange.isEmpty()) {
            Logger.w(TAG, "onDrawFrame: bufferedRange empty (slotCount=${metrics.slotCount}, cellSizePx=${metrics.cellSizePx}, rowCount=${metrics.rowCount}, scroll=$scroll)")
            return
        }

        // 补齐缓冲区内的格子并更新位置 / 触发加载
        var created = 0
        for (index in bufferedRange) {
            val slot = slots[index] ?: createSlot(index, geometry, material)?.also {
                slots[index] = it
                created++
            }
            if (slot != null) {
                metrics.buildTransform(index, scroll, transformScratch)
                slot.setTransform(transformScratch)
                slot.loadThumbnailIfNeeded(adapter)
            }
        }
        Logger.d(TAG, "onDrawFrame: range=$bufferedRange, slotsAlive=${slots.size}, createdThisFrame=$created, scroll=$scroll, cellWorld=${metrics.cellWorldSize()}")
    }

    override fun onDestroyScene() {
        renderingAdapter?.let { adapter ->
            adapter.onContentDirty = {}
            adapter.onScrollChanged = {}
        }

        clearAllSlots()

        slotMaterial?.let { material ->
            engine.destroyMaterial(material)
        }
        slotMaterial = null

        quad?.destroy(engine)
        quad = null
    }

    private fun createSlot(
        index: Int,
        geometry: GalleryQuadGeometry,
        material: Material
    ): GallerySlot? {
        val materialInstance = material.createInstance()
        if (materialInstance == null) {
            Logger.e(TAG, "createSlot[$index]: material.createInstance() returned null")
            return null
        }
        val slot = GallerySlot(
            index = index,
            engine = engine,
            scene = rootScene,
            geometry = geometry,
            materialInstance = materialInstance,
            uploadHandler = uploadHandler,
            onNeedRender = onRequestRender
        )
        slot.init(GalleryTextures.makePlaceholderBitmap(index, PLACEHOLDER_SIZE_PX))
        return slot
    }

    private fun clearAllSlots() {
        slots.values.forEach { it.dispose() }
        slots.clear()
    }

    companion object {
        private const val TAG = "GallerySceneRendering"
        private const val COLUMN_COUNT = 4
        private const val PLACEHOLDER_SIZE_PX = 192
    }
}
