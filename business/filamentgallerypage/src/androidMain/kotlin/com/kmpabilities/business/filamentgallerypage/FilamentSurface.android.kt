package com.kmpabilities.business.filamentgallerypage

import android.annotation.SuppressLint
import android.content.Context
import android.view.Choreographer
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.SurfaceView
import android.widget.OverScroller
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.kmpabilities.foundation.libfilament.FilamentBootstrap
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderer
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapter

@SuppressLint("ClickableViewAccessibility")
@Composable
actual fun FilamentSurface(
    modifier: Modifier,
    renderingAdapter: FilamentRenderingAdapter
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            SurfaceView(context).also { surfaceView ->
                // 在 surface 创建（引擎创建）之前同步确保原生库已加载，避免与页面侧异步 init 的竞态。
                FilamentBootstrap.init()
                FilamentBootstrap
                    .createRenderer(FilamentRenderer.FilamentRendererName.GALLERY)
                    .also { renderer ->
                        renderer.install {
                            this.renderingAdapter = renderingAdapter
                            this.renderingSink = FilamentBootstrap.createRenderingSink().also { sink ->
                                sink.presentation = surfaceView
                            }
                        }
                    }

                val flinger = GalleryScrollFlinger(context, renderingAdapter)
                val gestureDetector = GestureDetector(context, flinger)
                surfaceView.tag = flinger
                surfaceView.setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                        // 触点按下立即中断进行中的惯性滚动，避免与拖拽冲突。
                        flinger.abortFling()
                    }
                    gestureDetector.onTouchEvent(event) ||
                            event.actionMasked == MotionEvent.ACTION_DOWN
                }
            }
        },
        onRelease = { view ->
            (view.tag as? GalleryScrollFlinger)?.abortFling()
            view.setOnTouchListener(null)
            view.tag = null
        }
    )
}

/**
 * 把 [SurfaceView] 的拖拽与甩动手势统一转换成纵向滚动增量，喂给
 * [FilamentRenderingAdapter.onApplyScrollDelta]。
 *
 * - 拖拽：直接转发 [GestureDetector] 的 `distanceY`（上一帧 - 当前帧，向上滑为正）。
 * - 惯性（Flinger）：用 [OverScroller] 按初速度做减速，配合 [Choreographer] 每帧步进。
 *
 * 内容真正的滚动上界由 adapter 基类的 clamp 兜底，这里 [OverScroller] 用足够大的范围，
 * 越界的增量会被 adapter 吃掉，从而在到顶/到底处自然停住。
 */
private class GalleryScrollFlinger(
    context: Context,
    private val adapter: FilamentRenderingAdapter
) : GestureDetector.SimpleOnGestureListener() {

    private val scroller = OverScroller(context)
    private val choreographer = Choreographer.getInstance()
    private var lastFlingY = 0
    private var flinging = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!flinging) return
            val active = scroller.computeScrollOffset()
            val currentY = scroller.currY
            val delta = currentY - lastFlingY
            lastFlingY = currentY
            if (delta != 0) {
                adapter.onApplyScrollDelta(delta.toFloat())
            }
            if (active && !scroller.isFinished) {
                choreographer.postFrameCallback(this)
            } else {
                flinging = false
            }
        }
    }

    override fun onDown(e: MotionEvent): Boolean = true

    override fun onScroll(
        e1: MotionEvent?,
        e2: MotionEvent,
        distanceX: Float,
        distanceY: Float
    ): Boolean {
        adapter.onApplyScrollDelta(distanceY)
        return true
    }

    override fun onFling(
        e1: MotionEvent?,
        e2: MotionEvent,
        velocityX: Float,
        velocityY: Float
    ): Boolean {
        abortFling()
        lastFlingY = 0
        flinging = true
        // 手指向上甩 velocityY < 0，对应内容上移、scrollOffset 增大，故起始速度取 -velocityY。
        scroller.fling(
            0, 0,
            0, (-velocityY).toInt(),
            0, 0,
            Int.MIN_VALUE, Int.MAX_VALUE
        )
        choreographer.postFrameCallback(frameCallback)
        return true
    }

    fun abortFling() {
        if (!scroller.isFinished) {
            scroller.abortAnimation()
        }
        flinging = false
        choreographer.removeFrameCallback(frameCallback)
    }
}
