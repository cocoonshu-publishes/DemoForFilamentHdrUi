/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GalleryQuadGeometry.kt
 * Description: 画廊格子共享的单位四边形几何（VertexBuffer + IndexBuffer）。
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import com.google.android.filament.Engine
import com.google.android.filament.IndexBuffer
import com.google.android.filament.RenderableManager
import com.google.android.filament.VertexBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 所有格子复用同一个边长为 1、以原点为中心、位于 XY 平面的单位四边形。
 *
 * 顶点属性按 gltfio ubershader 的期望提供 POSITION / TANGENTS / UV0 / COLOR，
 * 每个格子只通过各自的 Transform 与 MaterialInstance 区分位置与贴图。
 */
internal class GalleryQuadGeometry private constructor(
    val vertexBuffer: VertexBuffer,
    val indexBuffer: IndexBuffer
) {

    /** 单位四边形的本地半边长，用于构建包围盒。 */
    val halfExtent: Float = 0.5f

    val indexCount: Int = INDEX_COUNT

    val primitiveType: RenderableManager.PrimitiveType = RenderableManager.PrimitiveType.TRIANGLES

    fun destroy(engine: Engine) {
        engine.destroyVertexBuffer(vertexBuffer)
        engine.destroyIndexBuffer(indexBuffer)
    }

    companion object {
        private const val VERTEX_COUNT = 4
        private const val INDEX_COUNT = 6

        // POSITION(float3=12) + TANGENTS(float4=16) + UV0(float2=8) + UV1(float2=8) + COLOR(ubyte4=4)
        // ubershader 材质同时要求 UV0 与 UV1，故补一条 UV1（与 UV0 取相同值），否则 renderable
        // 会因 "missing required attributes" 被 Filament 跳过而不绘制。
        private const val STRIDE = 12 + 16 + 8 + 8 + 4
        private const val OFFSET_POSITION = 0
        private const val OFFSET_TANGENTS = 12
        private const val OFFSET_UV0 = 28
        private const val OFFSET_UV1 = 36
        private const val OFFSET_COLOR = 44

        fun create(engine: Engine): GalleryQuadGeometry {
            val vertexData = ByteBuffer
                .allocate(VERTEX_COUNT * STRIDE)
                .order(ByteOrder.nativeOrder())
                .apply {
                    // pos(x, y), uv(u, v)；与 TextureHelper.setBitmap 上传的纹理朝向对齐：
                    // 左右用 u（左 u=1、右 u=0）修正水平镜像，上下用 v（底 v=0、顶 v=1）修正垂直翻转。
                    putVertex(-0.5f, -0.5f, 1f, 1f) // 左下
                    putVertex(0.5f, -0.5f, 0f, 1f)  // 右下
                    putVertex(0.5f, 0.5f, 0f, 0f)   // 右上
                    putVertex(-0.5f, 0.5f, 1f, 0f)  // 左上
                    flip()
                }

            val indexData = ByteBuffer
                .allocate(INDEX_COUNT * Short.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
                .apply {
                    putShort(0).putShort(1).putShort(2)
                    putShort(0).putShort(2).putShort(3)
                    flip()
                }

            val vertexBuffer = VertexBuffer.Builder()
                .bufferCount(1)
                .vertexCount(VERTEX_COUNT)
                .attribute(
                    VertexBuffer.VertexAttribute.POSITION, 0,
                    VertexBuffer.AttributeType.FLOAT3, OFFSET_POSITION, STRIDE
                )
                .attribute(
                    VertexBuffer.VertexAttribute.TANGENTS, 0,
                    VertexBuffer.AttributeType.FLOAT4, OFFSET_TANGENTS, STRIDE
                )
                .attribute(
                    VertexBuffer.VertexAttribute.UV0, 0,
                    VertexBuffer.AttributeType.FLOAT2, OFFSET_UV0, STRIDE
                )
                .attribute(
                    VertexBuffer.VertexAttribute.UV1, 0,
                    VertexBuffer.AttributeType.FLOAT2, OFFSET_UV1, STRIDE
                )
                .attribute(
                    VertexBuffer.VertexAttribute.COLOR, 0,
                    VertexBuffer.AttributeType.UBYTE4, OFFSET_COLOR, STRIDE
                )
                .normalized(VertexBuffer.VertexAttribute.COLOR)
                .build(engine)
                .also { it.setBufferAt(engine, 0, vertexData) }

            val indexBuffer = IndexBuffer.Builder()
                .indexCount(INDEX_COUNT)
                .bufferType(IndexBuffer.Builder.IndexType.USHORT)
                .build(engine)
                .also { it.setBuffer(engine, indexData) }

            return GalleryQuadGeometry(vertexBuffer, indexBuffer)
        }

        /**
         * 写入一个顶点：位置 (x,y,z=0)、单位四元数切线 (0,0,0,1)、UV0/UV1 (u,v)、白色顶点色。
         */
        private fun ByteBuffer.putVertex(x: Float, y: Float, u: Float, v: Float) {
            putFloat(x).putFloat(y).putFloat(0f)
            putFloat(0f).putFloat(0f).putFloat(0f).putFloat(1f)
            putFloat(u).putFloat(v)
            putFloat(u).putFloat(v)
            put(0xFF.toByte()).put(0xFF.toByte()).put(0xFF.toByte()).put(0xFF.toByte())
        }
    }
}
