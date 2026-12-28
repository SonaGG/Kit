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

package gg.sona.kit.frame

import gg.sona.kit.BindingTableDesc
import gg.sona.kit.BindingTableHandle
import gg.sona.kit.BufferHandle
import gg.sona.kit.PipelineHandle
import gg.sona.kit.RenderDevice
import gg.sona.kit.SamplerDesc
import gg.sona.kit.SamplerHandle
import gg.sona.kit.ShaderHandle
import gg.sona.kit.TextureBinding
import gg.sona.kit.TextureDesc
import gg.sona.kit.TextureHandle
import gg.sona.kit.graph.GraphTexture
import gg.sona.kit.graph.RenderGraph
import java.nio.ByteBuffer

/**
 * Region allocated inside a frame's transient upload buffer.
 *
 * Valid only for the duration of the frame in which it was allocated.
 */
public data class UploadSlice(
    public val buffer: BufferHandle,
    public val offsetBytes: Long,
    public val sizeBytes: Long,
)

/**
 * Per-frame linear upload allocator for transient vertices, indices, and uniform blocks.
 */
public interface UploadArena {
    /**
     * Copies [bytes] into transient GPU-visible memory aligned to [alignment] bytes.
     */
    public fun allocate(bytes: ByteArray, alignment: Int = 16): UploadSlice

    /**
     * Copies the remaining bytes of [data] into transient GPU-visible memory aligned to [alignment] bytes.
     */
    public fun allocate(data: ByteBuffer, alignment: Int = 16): UploadSlice {
        val slice = data.duplicate()
        val bytes = ByteArray(slice.remaining())
        slice.get(bytes)
        return allocate(bytes, alignment)
    }
}

/**
 * Shared fallback textures, cached samplers, and transient binding tables owned by the active backend.
 */
public interface FrameResources {
    /** 1x1 opaque white RGBA8 fallback texture. */
    public val whiteTexture: TextureHandle

    /** 1x1 opaque black RGBA8 fallback texture. */
    public val blackTexture: TextureHandle

    /**
     * Returns a cached sampler matching [desc].
     */
    public fun sampler(desc: SamplerDesc): SamplerHandle

    /**
     * Allocates or looks up a frame-scoped binding table matching [desc].
     */
    public fun bindingTable(desc: BindingTableDesc): BindingTableHandle

    /**
     * Convenience helper for binding a single sampled texture at slot 0.
     */
    public fun textureTable(texture: TextureHandle, sampler: SamplerHandle): BindingTableHandle =
        bindingTable(BindingTableDesc(textures = listOf(TextureBinding(0, texture, sampler))))

    /**
     * Convenience helper for binding multiple sampled textures.
     */
    public fun textureTable(vararg bindings: TextureBinding): BindingTableHandle =
        bindingTable(BindingTableDesc(textures = bindings.asList()))
}

/**
 * Color and optional depth attachment currently targeted by the host frame.
 */
public data class TargetInfo(
    public val color: GraphTexture,
    public val desc: TextureDesc,
    public val depth: GraphTexture? = null,
)

/**
 * Context passed to a [FrameHook] while the backend builds the current frame's render graph.
 */
public interface FrameContext {
    /**
     * Monotonically increasing frame counter.
     */
    public val frameIndex: Long

    /**
     * Active GPU device for creating pipelines or long-lived resources.
     */
    public val device: RenderDevice

    /**
     * Render graph for the current frame.
     */
    public val graph: RenderGraph

    /**
     * Linear upload arena for transient per-frame vertex, index, and uniform data.
     */
    public val uploads: UploadArena

    /**
     * Shared fallback textures, cached samplers, and transient binding tables.
     */
    public val resources: FrameResources

    /**
     * Active host framebuffer target at the anchor point, or null if no target is bound.
     */
    public val target: TargetInfo?

    /**
     * Optional payload submitted with the anchor that triggered this hook.
     */
    public val payload: Any?

    /**
     * Schedules [handle] to be destroyed once the GPU finishes executing this frame.
     */
    public fun destroyAfterFrame(handle: BufferHandle)

    /**
     * Schedules [handle] to be destroyed once the GPU finishes executing this frame.
     */
    public fun destroyAfterFrame(handle: TextureHandle)

    /**
     * Schedules [handle] to be destroyed once the GPU finishes executing this frame.
     */
    public fun destroyAfterFrame(handle: SamplerHandle)

    /**
     * Schedules [handle] to be destroyed once the GPU finishes executing this frame.
     */
    public fun destroyAfterFrame(handle: ShaderHandle)

    /**
     * Schedules [handle] to be destroyed once the GPU finishes executing this frame.
     */
    public fun destroyAfterFrame(handle: PipelineHandle)

    /**
     * Schedules [handle] to be destroyed once the GPU finishes executing this frame.
     */
    public fun destroyAfterFrame(handle: BindingTableHandle)
}

/**
 * Returns [FrameContext.payload] cast to [T], or null if absent or of a different type.
 */
public inline fun <reified T> FrameContext.payloadAs(): T? = payload as? T
