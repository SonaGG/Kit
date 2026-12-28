/*
 * Copyright 2026 Sona Interactive, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package gg.sona.kit

/**
 * Geometric primitive assembly mode for draw calls.
 */
public enum class PrimitiveTopology {
    TriangleList,
    TriangleStrip,
    LineList,
    LineStrip,
    PointList,
}

/**
 * Triangle face culling mode.
 */
public enum class CullMode {
    None,
    Front,
    Back,
}

/**
 * Winding order considered front-facing.
 */
public enum class FrontFace {
    CounterClockwise,
    Clockwise,
}

/**
 * Polygon rasterization fill mode.
 */
public enum class FillMode {
    Solid,
    Wireframe,
}

/**
 * Comparison function used by depth, stencil, and shadow sampler operations.
 */
public enum class CompareOp {
    Never,
    Less,
    Equal,
    LessOrEqual,
    Greater,
    NotEqual,
    GreaterOrEqual,
    Always,
}

/**
 * Action applied to the stencil buffer on test pass or fail.
 */
public enum class StencilOp {
    Keep,
    Zero,
    Replace,
    IncrementClamp,
    DecrementClamp,
    Invert,
    IncrementWrap,
    DecrementWrap,
}

/**
 * Stencil test and update operations for one polygon winding face.
 */
public data class StencilFaceState(
    public val failOp: StencilOp = StencilOp.Keep,
    public val depthFailOp: StencilOp = StencilOp.Keep,
    public val passOp: StencilOp = StencilOp.Keep,
    public val compareOp: CompareOp = CompareOp.Always,
) {
    public companion object {
        public val KEEP: StencilFaceState = StencilFaceState()
    }
}

/**
 * Depth and stencil testing configuration for a graphics pipeline.
 */
public data class DepthStencilState(
    public val depthTest: Boolean = false,
    public val depthWrite: Boolean = false,
    public val depthCompare: CompareOp = CompareOp.LessOrEqual,
    public val stencilEnabled: Boolean = false,
    public val stencilReadMask: Int = 0xFF,
    public val stencilWriteMask: Int = 0xFF,
    public val frontFace: StencilFaceState = StencilFaceState.KEEP,
    public val backFace: StencilFaceState = StencilFaceState.KEEP,
) {
    public companion object {
        public val DISABLED: DepthStencilState = DepthStencilState()

        public val DEPTH_READ_WRITE: DepthStencilState = DepthStencilState(
            depthTest = true,
            depthWrite = true,
            depthCompare = CompareOp.LessOrEqual,
        )

        public val DEPTH_READ_ONLY: DepthStencilState = DepthStencilState(
            depthTest = true,
            depthWrite = false,
            depthCompare = CompareOp.LessOrEqual,
        )
    }
}

/**
 * Source or destination blend factor.
 */
public enum class BlendFactor {
    Zero,
    One,
    SrcColor,
    OneMinusSrcColor,
    DstColor,
    OneMinusDstColor,
    SrcAlpha,
    OneMinusSrcAlpha,
    DstAlpha,
    OneMinusDstAlpha,
    SrcAlphaSaturate,
    ConstantColor,
    OneMinusConstantColor,
}

/**
 * Arithmetic blend operation combining source and destination channels.
 */
public enum class BlendOp {
    Add,
    Subtract,
    ReverseSubtract,
    Min,
    Max,
}

/**
 * Bitmask controlling which color channels are written to a render target.
 */
@JvmInline
public value class ColorWriteMask(public val bits: Int) {
    public infix fun or(other: ColorWriteMask): ColorWriteMask = ColorWriteMask(bits or other.bits)

    public operator fun contains(flag: ColorWriteMask): Boolean = (bits and flag.bits) == flag.bits

    public companion object {
        public val NONE: ColorWriteMask = ColorWriteMask(0)
        public val RED: ColorWriteMask = ColorWriteMask(1 shl 0)
        public val GREEN: ColorWriteMask = ColorWriteMask(1 shl 1)
        public val BLUE: ColorWriteMask = ColorWriteMask(1 shl 2)
        public val ALPHA: ColorWriteMask = ColorWriteMask(1 shl 3)
        public val RGB: ColorWriteMask = RED or GREEN or BLUE
        public val ALL: ColorWriteMask = RGB or ALPHA
    }
}

/**
 * Per-target color and alpha blending state.
 */
public data class RenderTargetBlend(
    public val enabled: Boolean = false,
    public val srcColor: BlendFactor = BlendFactor.One,
    public val dstColor: BlendFactor = BlendFactor.Zero,
    public val colorOp: BlendOp = BlendOp.Add,
    public val srcAlpha: BlendFactor = BlendFactor.One,
    public val dstAlpha: BlendFactor = BlendFactor.Zero,
    public val alphaOp: BlendOp = BlendOp.Add,
    public val writeMask: ColorWriteMask = ColorWriteMask.ALL,
) {
    public companion object {
        public val OPAQUE: RenderTargetBlend = RenderTargetBlend(enabled = false)

        public val NONE: RenderTargetBlend = RenderTargetBlend(
            enabled = false,
            writeMask = ColorWriteMask.NONE,
        )

        public val ALPHA: RenderTargetBlend = RenderTargetBlend(
            enabled = true,
            srcColor = BlendFactor.SrcAlpha,
            dstColor = BlendFactor.OneMinusSrcAlpha,
            srcAlpha = BlendFactor.SrcAlpha,
            dstAlpha = BlendFactor.OneMinusSrcAlpha,
        )

        public val PREMULTIPLIED_ALPHA: RenderTargetBlend = RenderTargetBlend(
            enabled = true,
            srcColor = BlendFactor.One,
            dstColor = BlendFactor.OneMinusSrcAlpha,
            srcAlpha = BlendFactor.One,
            dstAlpha = BlendFactor.OneMinusSrcAlpha,
        )

        public val ADDITIVE: RenderTargetBlend = RenderTargetBlend(
            enabled = true,
            srcColor = BlendFactor.SrcAlpha,
            dstColor = BlendFactor.One,
            srcAlpha = BlendFactor.One,
            dstAlpha = BlendFactor.One,
        )
    }
}

/**
 * Blend configuration across all color attachments of a graphics pipeline.
 */
public data class BlendState(
    public val targets: List<RenderTargetBlend> = listOf(RenderTargetBlend.OPAQUE),
    public val independentBlend: Boolean = false,
) {
    public companion object {
        public val OPAQUE: BlendState = BlendState(listOf(RenderTargetBlend.OPAQUE))
        public val ALPHA: BlendState = BlendState(listOf(RenderTargetBlend.ALPHA))
        public val PREMULTIPLIED_ALPHA: BlendState = BlendState(listOf(RenderTargetBlend.PREMULTIPLIED_ALPHA))
    }
}

/**
 * Fixed-function rasterizer state for a graphics pipeline.
 */
public data class RasterizerState(
    public val cullMode: CullMode = CullMode.Back,
    public val frontFace: FrontFace = FrontFace.CounterClockwise,
    public val fillMode: FillMode = FillMode.Solid,
    public val depthBias: Int = 0,
    public val depthBiasSlope: Float = 0f,
    public val depthClamp: Boolean = false,
) {
    public companion object {
        public val DEFAULT: RasterizerState = RasterizerState()
        public val NO_CULL: RasterizerState = RasterizerState(cullMode = CullMode.None)
        public val WIREFRAME: RasterizerState = RasterizerState(cullMode = CullMode.None, fillMode = FillMode.Wireframe)
    }
}

/**
 * Rate at which a vertex buffer advances.
 */
public enum class VertexStepMode {
    PerVertex,
    PerInstance,
}

/**
 * Single vertex input attribute bound to a shader location.
 */
public data class VertexAttribute(
    public val location: Int,
    public val format: VertexFormat,
    public val offsetBytes: Int,
    public val bufferSlot: Int = 0,
    public val semantic: String? = null,
) {
    init {
        require(location >= 0) { "VertexAttribute location must be non-negative, was $location." }
        require(offsetBytes >= 0) { "VertexAttribute offsetBytes must be non-negative, was $offsetBytes." }
        require(bufferSlot >= 0) { "VertexAttribute bufferSlot must be non-negative, was $bufferSlot." }
    }
}

/**
 * Stride and step mode for one bound vertex buffer slot.
 */
public data class VertexBufferLayout(
    public val strideBytes: Int,
    public val stepMode: VertexStepMode = VertexStepMode.PerVertex,
    public val stepRate: Int = 1,
) {
    init {
        require(strideBytes > 0) { "VertexBufferLayout strideBytes must be positive, was $strideBytes." }
        require(stepRate > 0) { "VertexBufferLayout stepRate must be positive, was $stepRate." }
    }
}

/**
 * Complete vertex input description for a graphics pipeline.
 */
public data class VertexLayout(
    public val buffers: List<VertexBufferLayout> = emptyList(),
    public val attributes: List<VertexAttribute> = emptyList(),
) {
    public companion object {
        public val EMPTY: VertexLayout = VertexLayout()
    }
}

/**
 * Builder for defining packed [VertexLayout] descriptors without calculating byte offsets by hand.
 */
public class VertexLayoutBuilder {
    private val buffers = ArrayList<VertexBufferLayout>()
    private val attributes = ArrayList<VertexAttribute>()

    public fun buffer(
        stepMode: VertexStepMode = VertexStepMode.PerVertex,
        stepRate: Int = 1,
        strideBytes: Int? = null,
        block: VertexBufferBuilder.() -> Unit,
    ) {
        val slot = buffers.size
        val builder = VertexBufferBuilder(slot)
        builder.block()
        val computedStride = strideBytes ?: builder.currentOffset
        require(computedStride >= builder.currentOffset) {
            "Explicit stride $computedStride is smaller than attribute span ${builder.currentOffset}."
        }
        buffers.add(VertexBufferLayout(computedStride, stepMode, stepRate))
        attributes.addAll(builder.attributes)
    }

    public fun build(): VertexLayout = VertexLayout(buffers.toList(), attributes.toList())
}

/**
 * Attribute builder for a single vertex buffer slot inside [VertexLayoutBuilder].
 */
public class VertexBufferBuilder internal constructor(private val slot: Int) {
    internal val attributes: MutableList<VertexAttribute> = ArrayList()
    internal var currentOffset: Int = 0
        private set

    public fun attribute(
        location: Int,
        format: VertexFormat,
        semantic: String? = null,
        offsetBytes: Int = currentOffset,
    ) {
        attributes.add(VertexAttribute(location, format, offsetBytes, slot, semantic))
        val end = offsetBytes + format.byteSize
        if (end > currentOffset) currentOffset = end
    }

    public fun float1(location: Int, semantic: String? = null): Unit = attribute(location, VertexFormat.Float1, semantic)
    public fun float2(location: Int, semantic: String? = null): Unit = attribute(location, VertexFormat.Float2, semantic)
    public fun float3(location: Int, semantic: String? = null): Unit = attribute(location, VertexFormat.Float3, semantic)
    public fun float4(location: Int, semantic: String? = null): Unit = attribute(location, VertexFormat.Float4, semantic)
    public fun unorm8x4(location: Int, semantic: String? = null): Unit = attribute(location, VertexFormat.Unorm8x4, semantic)
    public fun padding(bytes: Int) {
        require(bytes >= 0) { "Padding must be non-negative, was $bytes." }
        currentOffset += bytes
    }
}

/**
 * Builds a [VertexLayout] with automatically computed attribute byte offsets.
 */
public inline fun vertexLayout(block: VertexLayoutBuilder.() -> Unit): VertexLayout =
    VertexLayoutBuilder().apply(block).build()

/**
 * Descriptor for creating a compiled graphics pipeline state object.
 */
public data class GraphicsPipelineDesc(
    public val vertexShader: ShaderHandle,
    public val fragmentShader: ShaderHandle,
    public val colorFormats: List<TextureFormat>,
    public val depthFormat: TextureFormat? = null,
    public val vertexLayout: VertexLayout = VertexLayout.EMPTY,
    public val topology: PrimitiveTopology = PrimitiveTopology.TriangleList,
    public val rasterizer: RasterizerState = RasterizerState.DEFAULT,
    public val depthStencil: DepthStencilState = DepthStencilState.DISABLED,
    public val blend: BlendState = BlendState.OPAQUE,
    public val sampleCount: Int = 1,
    public val debugName: String? = null,
) {
    init {
        require(vertexShader.isValid) { "GraphicsPipelineDesc requires a valid vertexShader." }
        require(fragmentShader.isValid) { "GraphicsPipelineDesc requires a valid fragmentShader." }
        require(sampleCount > 0) { "GraphicsPipelineDesc sampleCount must be positive, was $sampleCount." }
    }
}

/**
 * Descriptor for creating a compiled compute pipeline state object.
 */
public data class ComputePipelineDesc(
    public val computeShader: ShaderHandle,
    public val debugName: String? = null,
) {
    init {
        require(computeShader.isValid) { "ComputePipelineDesc requires a valid computeShader." }
    }
}
