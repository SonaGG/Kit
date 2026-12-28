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

import java.nio.ByteBuffer

/**
 * Records graphics state changes and draw calls inside an active render pass.
 */
public interface RenderPassEncoder {
    public fun setPipeline(pipeline: PipelineHandle)

    public fun setViewport(viewport: Viewport)

    public fun setViewport(x: Float, y: Float, width: Float, height: Float) {
        setViewport(Viewport(x, y, width, height))
    }

    public fun setScissor(scissor: ScissorRect)

    public fun setScissor(x: Int, y: Int, width: Int, height: Int) {
        setScissor(ScissorRect(x, y, width, height))
    }

    public fun setStencilReference(reference: Int)

    public fun setBlendConstants(r: Float, g: Float, b: Float, a: Float)

    public fun setVertexBuffer(
        buffer: BufferHandle,
        strideBytes: Int,
        offsetBytes: Long = 0L,
        slot: Int = 0,
    )

    public fun setIndexBuffer(
        buffer: BufferHandle,
        format: IndexFormat,
        offsetBytes: Long = 0L,
    )

    public fun setBindings(bindings: ShaderBindings)

    public fun pushConstants(data: ByteArray, offsetBytes: Int = 0)

    public fun pushConstants(data: ByteBuffer, offsetBytes: Int = 0) {
        val slice = data.duplicate()
        val bytes = ByteArray(slice.remaining())
        slice.get(bytes)
        pushConstants(bytes, offsetBytes)
    }

    public fun draw(
        vertexCount: Int,
        instanceCount: Int = 1,
        firstVertex: Int = 0,
        firstInstance: Int = 0,
    )

    public fun drawIndexed(
        indexCount: Int,
        instanceCount: Int = 1,
        firstIndex: Int = 0,
        baseVertex: Int = 0,
        firstInstance: Int = 0,
    )
}

/**
 * Records compute pipeline bindings and dispatches inside an active compute pass.
 */
public interface ComputePassEncoder {
    public fun setPipeline(pipeline: PipelineHandle)

    public fun setBindings(bindings: ShaderBindings)

    public fun pushConstants(data: ByteArray, offsetBytes: Int = 0)

    public fun dispatch(groupsX: Int, groupsY: Int = 1, groupsZ: Int = 1)
}

/**
 * Records GPU buffer and texture transfers and explicit resource barriers.
 */
public interface CopyEncoder {
    public fun barrier(barrier: TextureBarrier)

    public fun barrier(barrier: BufferBarrier)

    public fun barrier(texture: TextureHandle, before: ResourceState, after: ResourceState) {
        barrier(TextureBarrier(texture, before, after))
    }

    public fun copyBuffer(
        src: BufferHandle,
        srcOffsetBytes: Long,
        dst: BufferHandle,
        dstOffsetBytes: Long,
        sizeBytes: Long,
    )

    public fun updateTexture(
        texture: TextureHandle,
        region: TextureRegion,
        data: ByteArray,
        rowPitchBytes: Int,
        slicePitchBytes: Int = 0,
    )

    public fun updateTexture(
        texture: TextureHandle,
        region: TextureRegion,
        data: ByteBuffer,
        rowPitchBytes: Int,
        slicePitchBytes: Int = 0,
    ) {
        val slice = data.duplicate()
        val bytes = ByteArray(slice.remaining())
        slice.get(bytes)
        updateTexture(texture, region, bytes, rowPitchBytes, slicePitchBytes)
    }

    public fun copyTexture(
        src: TextureHandle,
        srcRegion: TextureRegion,
        dst: TextureHandle,
        dstX: Int = 0,
        dstY: Int = 0,
        dstZ: Int = 0,
        dstMipLevel: Int = 0,
        dstArrayLayer: Int = 0,
    )
}

/**
 * Command recording surface passed into render graph passes.
 *
 * Prefer the inline [renderPass], [computePass], [copyPass], and [debugGroup]
 * helpers so pass scopes always close cleanly even if an exception is thrown.
 */
public interface CommandList {
    public fun beginRenderPass(desc: RenderPassDesc): RenderPassEncoder

    public fun endRenderPass()

    public fun beginComputePass(debugName: String? = null): ComputePassEncoder

    public fun endComputePass()

    public fun beginCopyPass(debugName: String? = null): CopyEncoder

    public fun endCopyPass()

    public fun pushDebugGroup(label: String)

    public fun popDebugGroup()
}

/**
 * Opens a render pass described by [desc], runs [block], and guarantees [CommandList.endRenderPass].
 */
public inline fun CommandList.renderPass(
    desc: RenderPassDesc,
    block: (RenderPassEncoder) -> Unit,
) {
    val encoder = beginRenderPass(desc)
    try {
        block(encoder)
    } finally {
        endRenderPass()
    }
}

/**
 * Opens a compute pass, runs [block], and guarantees [CommandList.endComputePass].
 */
public inline fun CommandList.computePass(
    debugName: String? = null,
    block: (ComputePassEncoder) -> Unit,
) {
    val encoder = beginComputePass(debugName)
    try {
        block(encoder)
    } finally {
        endComputePass()
    }
}

/**
 * Opens a copy pass, runs [block], and guarantees [CommandList.endCopyPass].
 */
public inline fun CommandList.copyPass(
    debugName: String? = null,
    block: (CopyEncoder) -> Unit,
) {
    val encoder = beginCopyPass(debugName)
    try {
        block(encoder)
    } finally {
        endCopyPass()
    }
}

/**
 * Wraps [block] in a GPU profiler debug marker scope.
 */
public inline fun CommandList.debugGroup(
    label: String,
    block: () -> Unit,
) {
    pushDebugGroup(label)
    try {
        block()
    } finally {
        popDebugGroup()
    }
}
