package com.kmpabilities.business.filamentgallerypage

import android.graphics.Bitmap
import android.graphics.Bitmap.Config
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Gainmap
import android.graphics.Paint
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.RequiresApi
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapter
import androidx.core.graphics.createBitmap
import com.kmpabilities.foundation.libfilament.misc.androidSdkVersionAtLeast
import kotlin.random.Random
import androidx.core.graphics.withTranslation
import androidx.core.util.Pools
import androidx.lifecycle.ViewModel
import com.kmpabilities.foundation.libfilament.misc.FilamentLoanReceipt
import com.kmpabilities.foundation.libfilament.renderer.AbsFilamentRenderingAdapter
import com.kmpabilities.foundation.libfilament.renderer.AndroidRenderingImageData
import kotlin.math.min

actual class FilamentGalleryPageViewModel : ViewModel() {
    actual val galleryRenderingAdapter: FilamentRenderingAdapter = object : AbsFilamentRenderingAdapter() {

        private val mainBmpPool = Pools.SynchronizedPool<Bitmap>(64)
        private val gainmapPool = Pools.SynchronizedPool<Bitmap>(64)
        private val circleMaskPaint = Paint().also {
            it.color = Color.WHITE
            it.style = Paint.Style.FILL
        }

        init {
            // 本测试示例使用了静态数据，不必调用notifyDirty()来通知数据变更
            // notifyDirty()
        }

        override fun onGetSlotCount(): Int = 100

        override fun onGetSlotThumbnail(index: Int): FilamentLoanReceipt<out FilamentRenderingAdapter.RenderingImageData> {
            val text = "$index"
            val palette = makeRandomPalette()

            // 池里复用的 bitmap 仍要重绘当前 index,避免显示上一轮残留的数字,
            // 也保证下方 gainmap 的文字几何能与主图严格对齐。
            val mainBmp = (mainBmpPool.acquire() ?: createBitmap(256, 256, Config.RGB_565)).also { bmp ->
                drawGlyph(
                    target = bmp,
                    text = text,
                    foregroundColor = palette.foregroundColor,
                    backgroundColor = palette.backgroundColor
                )
            }

            androidSdkVersionAtLeast(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Gainmap 是一张"增益强度图":像素越亮的位置在 HDR 显示时被提亮得越多。
                // 这里用与主图完全相同的文字几何,把数字笔画画成纯白(映射到 ratioMax 满增益),
                // 背景画成纯黑(映射到 ratioMin,即不提亮)。于是在支持 HDR 的屏幕上,
                // 只有数字会被额外提亮到最高 4× SDR,形成一眼可见的发光效果。
                val gainBmp = (gainmapPool.acquire() ?: createBitmap(256, 256, Config.RGB_565)).also { bmp ->
                    Canvas(bmp).let { canvas ->
                        canvas.drawColor(Color.BLACK)
                        canvas.drawCircle(
                            canvas.width * 0.5f, canvas.height * 0.5f,
                            min(canvas.width * 0.25f, canvas.height * 0.25f),
                            circleMaskPaint
                            )
                    }
//                    drawGlyph(
//                        target = bmp,
//                        text = text,
//                        foregroundColor = Color.WHITE,
//                        backgroundColor = Color.BLACK
//                    )
                }
                mainBmp.gainmap = Gainmap(gainBmp).also(::fillGainmapInfo)
            }

            return GalleryFilamentLoanReceipt(mainBmp) { bmp ->
                runCatching {
                    if (mainBmpPool.release(bmp).not()) {
                        bmp.recycle()
                    }
                }.onFailure {
                    // bmp has in pool, do nothing
                }
            }
        }

        /**
         * 把 [text] 居中绘制到 [target] 上,背景填充 [backgroundColor],文字使用 [foregroundColor]。
         *
         * 主图与 gainmap 共用本函数,确保二者的文字位置、大小完全一致——这是 gainmap 提亮区域
         * 能精确落在数字笔画上的前提。
         */
        private fun drawGlyph(
            target: Bitmap,
            text: String,
            foregroundColor: Int,
            backgroundColor: Int
        ) {
            Canvas(target).also { canvas ->
                val textPaint = TextPaint().apply {
                    isAntiAlias = true
                    color = foregroundColor
                }
                canvas.drawColor(backgroundColor)

                // 以参考字号测一次,根据宽高里更紧的一边等比缩放,留 ~20% padding
                val targetExtent = canvas.height * 0.8f
                val referenceSize = 200f
                textPaint.textSize = referenceSize
                val measuredWidth = textPaint.measureText(text)
                val referenceFm = textPaint.fontMetrics
                val measuredHeight = referenceFm.descent - referenceFm.ascent
                val fitScale = minOf(targetExtent / measuredWidth, targetExtent / measuredHeight)
                textPaint.textSize = referenceSize * fitScale

                StaticLayout.Builder
                    .obtain(text, 0, text.length, textPaint, canvas.width)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setIncludePad(false)
                    .build().let { layout ->
                        canvas.withTranslation(
                            x = 0f,
                            y = (canvas.height - layout.height) / 2f
                        ) {
                            layout.draw(this)
                        }
                    }
            }
        }

        /**
         * 填充一份"标准且具备明显提亮效果"的 Gainmap 元数据。
         *
         * 设计目标：在支持 HDR 显示的设备上，让缩略图相对 SDR 基线最多被提亮 4 倍
         * （约 +2 EV），形成一眼可见的高光增益效果；在 SDR 显示器或低 Headroom 场景
         * 下，则自然回退为原始 SDR 图像。
         */
        @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        private fun fillGainmapInfo(outGainmap: Gainmap): Gainmap {
            // 暗部保持 SDR 基线,不做衰减
            outGainmap.setRatioMin(1.0f, 1.0f, 1.0f)
            // 高光最高可提亮到 4× SDR(约 +2 EV),肉眼可感知明显提亮
            outGainmap.setRatioMax(4.0f, 4.0f, 4.0f)
            // gamma=1 表示线性增益曲线,行为最直观也最常用
            outGainmap.setGamma(1.0f, 1.0f, 1.0f)
            // 不引入额外偏置,保持 log 空间映射干净
            outGainmap.setEpsilonSdr(0.0f, 0.0f, 0.0f)
            outGainmap.setEpsilonHdr(0.0f, 0.0f, 0.0f)
            // 显示器 HDR Headroom 达到 4× SDR 时启用满增益
            outGainmap.setDisplayRatioForFullHdr(4.0f)
            // 一旦显示器超过 SDR 上限就开始混入 HDR 增益,过渡更早、更明显
            outGainmap.setMinDisplayRatioForHdrTransition(1.0f)
            return outGainmap
        }

        private fun makeRandomPalette(): ThumbPalette {
            // 随机选择"暗背景 + 亮前景"或"亮背景 + 暗前景"两种风格,确保两者明度差异显著
            val isDarkBackground = Random.nextBoolean()

            val bgHue = Random.nextFloat() * 360f
            val bgSaturation = 0.45f + Random.nextFloat() * 0.45f // 0.45 ~ 0.90,避免发灰
            val bgValue = if (isDarkBackground) {
                0.15f + Random.nextFloat() * 0.20f // 0.15 ~ 0.35,深色背景
            } else {
                0.75f + Random.nextFloat() * 0.20f // 0.75 ~ 0.95,浅色背景
            }

            // 前景色相在背景色相基础上偏移 150°~210°(即近似互补色,带些许扰动),增加视觉层次
            val fgHue = (bgHue + 180f + (Random.nextFloat() - 0.5f) * 60f).mod(360f)
            val fgSaturation = 0.35f + Random.nextFloat() * 0.45f
            val fgValue = if (isDarkBackground) {
                0.85f + Random.nextFloat() * 0.15f // 浅色前景
            } else {
                0.10f + Random.nextFloat() * 0.20f // 深色前景
            }

            val backgroundColor = Color.HSVToColor(floatArrayOf(bgHue, bgSaturation, bgValue))
            val foregroundColor = Color.HSVToColor(floatArrayOf(fgHue, fgSaturation, fgValue))
            return ThumbPalette(backgroundColor = backgroundColor, foregroundColor = foregroundColor)
        }
    }

    /**
     *
     */
    private class GalleryFilamentLoanReceipt(
        loan: Bitmap,
        private val onReturnBack: (Bitmap) -> Unit = { it.recycle() }
    ) : FilamentLoanReceipt<AndroidRenderingImageData> {
        override val payload: AndroidRenderingImageData = GalleryRenderingImageData(loan)
        override fun returnBack() {
            onReturnBack(payload.data)
        }
    }

    /**
     *
     */
    private class GalleryRenderingImageData(override val data: Bitmap) : AndroidRenderingImageData

    /**
     * 
     */
    private data class ThumbPalette(
        val backgroundColor: Int,
        val foregroundColor: Int
    )
}

