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
 * Normalized viewport transform applied during rasterization.
 */
public data class Viewport(
    public val x: Float = 0f,
    public val y: Float = 0f,
    public val width: Float,
    public val height: Float,
    public val minDepth: Float = 0f,
    public val maxDepth: Float = 1f,
)

/**
 * Pixel-space scissor clipping rectangle.
 */
public data class ScissorRect(
    public val x: Int = 0,
    public val y: Int = 0,
    public val width: Int,
    public val height: Int,
) {
    init {
        require(width >= 0 && height >= 0) { "ScissorRect width and height must be non-negative." }
    }
}

/**
 * RGBA clear value for color attachments.
 */
public data class ClearColor(
    public val r: Float = 0f,
    public val g: Float = 0f,
    public val b: Float = 0f,
    public val a: Float = 0f,
) {
    public companion object {
        public val TRANSPARENT: ClearColor = ClearColor(0f, 0f, 0f, 0f)
        public val BLACK: ClearColor = ClearColor(0f, 0f, 0f, 1f)
        public val WHITE: ClearColor = ClearColor(1f, 1f, 1f, 1f)
    }
}

/**
 * Depth and stencil clear values for depth-stencil attachments.
 */
public data class ClearDepthStencil(
    public val depth: Float = 1f,
    public val stencil: Int = 0,
) {
    public companion object {
        public val DEFAULT: ClearDepthStencil = ClearDepthStencil(1f, 0)
    }
}

/**
 * Action performed on an attachment when a render pass begins.
 */
public enum class LoadOp {
    Load,
    Clear,
    DontCare,
}

/**
 * Action performed on an attachment when a render pass ends.
 */
public enum class StoreOp {
    Store,
    DontCare,
}

/**
 * Color target binding for a [RenderPassDesc].
 */
public data class ColorAttachmentDesc(
    public val texture: TextureHandle,
    public val loadOp: LoadOp = LoadOp.Load,
    public val storeOp: StoreOp = StoreOp.Store,
    public val clearColor: ClearColor = ClearColor.TRANSPARENT,
) {
    init {
        require(texture.isValid) { "ColorAttachmentDesc requires a valid texture handle." }
    }
}

/**
 * Depth and stencil target binding for a [RenderPassDesc].
 */
public data class DepthStencilAttachmentDesc(
    public val texture: TextureHandle,
    public val depthLoadOp: LoadOp = LoadOp.Clear,
    public val depthStoreOp: StoreOp = StoreOp.DontCare,
    public val stencilLoadOp: LoadOp = LoadOp.Clear,
    public val stencilStoreOp: StoreOp = StoreOp.DontCare,
    public val clear: ClearDepthStencil = ClearDepthStencil.DEFAULT,
) {
    init {
        require(texture.isValid) { "DepthStencilAttachmentDesc requires a valid texture handle." }
    }
}

/**
 * Descriptor for opening a render pass on a [CommandList].
 */
public data class RenderPassDesc(
    public val colorAttachments: List<ColorAttachmentDesc>,
    public val depthStencilAttachment: DepthStencilAttachmentDesc? = null,
    public val width: Int,
    public val height: Int,
    public val debugName: String? = null,
) {
    init {
        require(colorAttachments.isNotEmpty() || depthStencilAttachment != null) {
            "RenderPassDesc requires at least one color or depth-stencil attachment."
        }
        require(width > 0 && height > 0) { "RenderPassDesc dimensions must be positive." }
    }
}

/**
 * Explicit state transition for a texture inside a copy pass.
 */
public data class TextureBarrier(
    public val texture: TextureHandle,
    public val before: ResourceState,
    public val after: ResourceState,
) {
    init {
        require(texture.isValid) { "TextureBarrier requires a valid texture handle." }
    }
}

/**
 * Explicit state transition for a buffer inside a copy pass.
 */
public data class BufferBarrier(
    public val buffer: BufferHandle,
    public val before: ResourceState,
    public val after: ResourceState,
) {
    init {
        require(buffer.isValid) { "BufferBarrier requires a valid buffer handle." }
    }
}

/**
 * Single sampled texture and sampler bound to a shader slot.
 */
public data class TextureBinding(
    public val slot: Int,
    public val texture: TextureHandle,
    public val sampler: SamplerHandle,
) {
    init {
        require(slot >= 0) { "TextureBinding slot must be non-negative, was $slot." }
        require(texture.isValid) { "TextureBinding requires a valid texture handle." }
        require(sampler.isValid) { "TextureBinding requires a valid sampler handle." }
    }
}

/**
 * Single buffer range bound to a shader slot.
 */
public data class BufferBinding(
    public val slot: Int,
    public val buffer: BufferHandle,
    public val offsetBytes: Long = 0L,
    public val sizeBytes: Long = -1L,
) {
    init {
        require(slot >= 0) { "BufferBinding slot must be non-negative, was $slot." }
        require(buffer.isValid) { "BufferBinding requires a valid buffer handle." }
        require(offsetBytes >= 0L) { "BufferBinding offsetBytes must be non-negative." }
    }
}

/**
 * Descriptor for creating a reusable [BindingTableHandle].
 */
public data class BindingTableDesc(
    public val textures: List<TextureBinding> = emptyList(),
    public val buffers: List<BufferBinding> = emptyList(),
    public val debugName: String? = null,
)

/**
 * Builder for constructing [BindingTableDesc] instances.
 */
public class BindingTableBuilder {
    private val textures = ArrayList<TextureBinding>()
    private val buffers = ArrayList<BufferBinding>()
    public var debugName: String? = null

    public fun texture(slot: Int, texture: TextureHandle, sampler: SamplerHandle) {
        textures.add(TextureBinding(slot, texture, sampler))
    }

    public fun buffer(slot: Int, buffer: BufferHandle, offsetBytes: Long = 0L, sizeBytes: Long = -1L) {
        buffers.add(BufferBinding(slot, buffer, offsetBytes, sizeBytes))
    }

    public fun build(): BindingTableDesc = BindingTableDesc(textures.toList(), buffers.toList(), debugName)
}

/**
 * Builds a [BindingTableDesc] using [BindingTableBuilder].
 */
public inline fun bindingTable(block: BindingTableBuilder.() -> Unit): BindingTableDesc =
    BindingTableBuilder().apply(block).build()

/**
 * Per-draw or per-dispatch shader resource bindings.
 *
 * Combines a dynamic uniform buffer slice (at slot 0) with an optional [BindingTableHandle]
 * for sampled textures and storage buffers.
 */
public data class ShaderBindings(
    public val uniformBuffer: BufferHandle = BufferHandle.INVALID,
    public val uniformOffsetBytes: Long = 0L,
    public val bindingTable: BindingTableHandle = BindingTableHandle.INVALID,
) {
    init {
        require(uniformOffsetBytes >= 0L) { "ShaderBindings uniformOffsetBytes must be non-negative." }
    }

    public companion object {
        public val EMPTY: ShaderBindings = ShaderBindings()
    }
}
