/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GalleryHdrMaterial.kt
 * Description: 画廊格子用的自定义 unlit 材质：base 纹理 + gainmap 纹理在片元着色器里
 *              做 UltraHDR 风格的高光增益混合，使数字笔画输出 >1.0 的 HDR 值。
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import com.google.android.filament.Engine
import com.google.android.filament.Material
import com.google.android.filament.filamat.MaterialBuilder
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 构建画廊缩略图专用材质。
 *
 * gltfio 的 ubershader 只有单个 baseColor 贴图槽，无法做"base × gainmap"的双纹理混合，
 * 因此这里用 filamat 运行时编译一个自定义 unlit 材质：
 *  - baseMap：SDR 基线图像；
 *  - gainMap：增益强度图（取 r 通道，0=不提亮，1=满增益）；
 *  - gainMaxRatio：满增益时相对 SDR 的最大倍率（来自 Gainmap.getRatioMax）；
 *  - hdrWeight：显示侧增益权重（0~1，这里强制 1.0 以保证肉眼可见）；
 *  - hasGainmap：是否启用增益（placeholder 等无 gainmap 时为 0）。
 *
 * 提亮公式采用 UltraHDR 在 min=1、gamma=1、epsilon=0 下的简化形式：
 *   hdr = base * ratioMax ^ (gain * weight)
 * 背景 gain≈0 → 倍率 1（保持 SDR），数字 gain≈1 → 倍率 ratioMax（如 4×）。
 */
internal object GalleryHdrMaterial {

    private const val FRAGMENT_CODE = """
        void material(inout MaterialInputs material) {
            prepareMaterial(material);
            highp vec2 uv = getUV0();
            vec4 base = texture(materialParams_baseMap, uv);
            vec3 color = base.rgb;
            if (materialParams.hasGainmap != 0) {
                float gain = texture(materialParams_gainMap, uv).r;
                vec3 ratio = max(materialParams.gainMaxRatio, vec3(1.0));
                vec3 mult = pow(ratio, vec3(gain * materialParams.hdrWeight));
                color = base.rgb * mult;
            }
            material.baseColor = vec4(color, base.a);
        }
    """

    /**
     * 编译并返回材质。必须在持有 [engine] 的线程调用（[MaterialBuilder.build] 复用引擎的 job system）。
     */
    fun build(engine: Engine): Material {
        MaterialBuilder.init()
        try {
            val pkg = MaterialBuilder()
                .name("galleryHdr")
                .platform(MaterialBuilder.Platform.MOBILE)
                .targetApi(MaterialBuilder.TargetApi.OPENGL)
                .optimization(MaterialBuilder.Optimization.PERFORMANCE)
                .shading(MaterialBuilder.Shading.UNLIT)
                .blending(MaterialBuilder.BlendingMode.OPAQUE)
                .doubleSided(true)
                .require(MaterialBuilder.VertexAttribute.UV0)
                .samplerParameter(
                    MaterialBuilder.SamplerType.SAMPLER_2D,
                    MaterialBuilder.SamplerFormat.FLOAT,
                    MaterialBuilder.ParameterPrecision.DEFAULT,
                    "baseMap"
                )
                .samplerParameter(
                    MaterialBuilder.SamplerType.SAMPLER_2D,
                    MaterialBuilder.SamplerFormat.FLOAT,
                    MaterialBuilder.ParameterPrecision.DEFAULT,
                    "gainMap"
                )
                .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "gainMaxRatio")
                .uniformParameter(MaterialBuilder.UniformType.FLOAT, "hdrWeight")
                .uniformParameter(MaterialBuilder.UniformType.INT, "hasGainmap")
                .material(FRAGMENT_CODE)
                .build(engine)

            check(pkg.isValid) { "GalleryHdrMaterial: filamat failed to compile material package" }

            // filamat 返回的是 heap ByteBuffer，Filament 的 payload 走 JNI 需要 direct buffer，故拷贝一份。
            val src = pkg.buffer
            val direct = ByteBuffer
                .allocateDirect(src.remaining())
                .order(ByteOrder.nativeOrder())
                .also { it.put(src); it.flip() }

            return Material.Builder()
                .payload(direct, direct.remaining())
                .build(engine)
        } finally {
            MaterialBuilder.shutdown()
        }
    }
}
