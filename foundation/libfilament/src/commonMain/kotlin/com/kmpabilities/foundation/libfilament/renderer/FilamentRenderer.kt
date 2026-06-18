/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - FilamentRenderer.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/5/26
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/5/26     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer

import com.kmpabilities.foundation.libfilament.misc.FilamentLoanReceipt

/**
 *
 */
interface FilamentRenderer {
    
    /**
     *
     */
    fun install(scope: InstallScope.() -> Unit)

    /**
     *
     */
    enum class FilamentRendererName {
        GALLERY, PHOTO
    }
}

/**
 *
 */
expect interface InstallScope

/**
 *
 */
expect interface FilamentRenderingSink

/**
 *
 */
interface FilamentRenderingAdapter {

    /**
     *
     */
    fun onGetSlotCount(): Int

    /**
     *
     */
    fun onGetSlotThumbnail(index: Int): FilamentLoanReceipt<out RenderingImageData>

    /**
     * UI 层（拖拽与 Flinger 每帧步进）注入纵向滚动增量（px）。
     * 增量会被累加到 [FilamentRenderingAdapterCtrl.scrollOffsetY] 并收敛到
     * `[0, maxScrollOffsetY]`，越界部分被吃掉，以便 UI 侧的惯性滚动自然停住。
     */
    fun onApplyScrollDelta(deltaY: Float)

    /**
     *
     */
    interface RenderingImageData
}

/**
 * 渲染场景侧使用的内部控制面：在公开的 [FilamentRenderingAdapter] 之上额外暴露
 * 脏数据通知与滚动状态，供 Scene 读取 / 注册回调。
 */
internal interface FilamentRenderingAdapterCtrl : FilamentRenderingAdapter {
    /**
     * 数据发生变化时触发（由业务侧 [AbsFilamentRenderingAdapter.notifyDirty] 调用）。
     * Scene 在此重新计算布局数量、滚动上界并刷新可见内容。
     */
    var onContentDirty: () -> Unit

    /**
     * 当前纵向滚动偏移（px），已 clamp 到 `[0, maxScrollOffsetY]`。
     */
    val scrollOffsetY: Float

    /**
     * Scene 每次 layout 后写回的精确滚动上界（px），用于收敛偏移与 UI 侧 Flinger 边界。
     */
    var maxScrollOffsetY: Float

    /**
     * 滚动偏移发生变化时触发；Scene 注册为 onRequestRender 以驱动重绘。
     */
    var onScrollChanged: () -> Unit
}

/**
 * 业务侧 Adapter 基类：实现脏数据通知与滚动通道的全部默认逻辑，业务只需覆写
 * [onGetSlotCount] / [onGetSlotThumbnail]。
 */
abstract class AbsFilamentRenderingAdapter : FilamentRenderingAdapter, FilamentRenderingAdapterCtrl {

    override var onContentDirty: () -> Unit = {}

    override var onScrollChanged: () -> Unit = {}

    private var _scrollOffsetY: Float = 0f
    override val scrollOffsetY: Float get() = _scrollOffsetY

    override var maxScrollOffsetY: Float = Float.MAX_VALUE
        set(value) {
            field = value.coerceAtLeast(0f)
            val clamped = _scrollOffsetY.coerceIn(0f, field)
            if (clamped != _scrollOffsetY) {
                _scrollOffsetY = clamped
                onScrollChanged()
            }
        }

    override fun onApplyScrollDelta(deltaY: Float) {
        val next = (_scrollOffsetY + deltaY).coerceIn(0f, maxScrollOffsetY)
        if (next != _scrollOffsetY) {
            _scrollOffsetY = next
            onScrollChanged()
        }
    }

    /**
     *
     */
    fun notifyDirty() = onContentDirty()
}