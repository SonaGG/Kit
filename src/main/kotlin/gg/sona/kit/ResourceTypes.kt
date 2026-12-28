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
 * Bitmask describing how a GPU buffer will be used.
 */
@JvmInline
public value class BufferUsage(public val bits: Int) {
    public infix fun or(other: BufferUsage): BufferUsage = BufferUsage(bits or other.bits)

    public operator fun contains(flag: BufferUsage): Boolean = (bits and flag.bits) == flag.bits

    public val isEmpty: Boolean
        get() = bits == 0

    public companion object {
        public val NONE: BufferUsage = BufferUsage(0)
        public val VERTEX: BufferUsage = BufferUsage(1 shl 0)
        public val INDEX: BufferUsage = BufferUsage(1 shl 1)
        public val UNIFORM: BufferUsage = BufferUsage(1 shl 2)
        public val STORAGE: BufferUsage = BufferUsage(1 shl 3)
        public val INDIRECT: BufferUsage = BufferUsage(1 shl 4)
        public val COPY_SRC: BufferUsage = BufferUsage(1 shl 5)
        public val COPY_DST: BufferUsage = BufferUsage(1 shl 6)
    }
}

/**
 * Bitmask describing how a GPU texture will be used.
 */
@JvmInline
public value class TextureUsage(public val bits: Int) {
    public infix fun or(other: TextureUsage): TextureUsage = TextureUsage(bits or other.bits)

    public operator fun contains(flag: TextureUsage): Boolean = (bits and flag.bits) == flag.bits

    public val isEmpty: Boolean
        get() = bits == 0

    public companion object {
        public val NONE: TextureUsage = TextureUsage(0)
        public val SAMPLED: TextureUsage = TextureUsage(1 shl 0)
        public val RENDER_TARGET: TextureUsage = TextureUsage(1 shl 1)
        public val DEPTH_STENCIL: TextureUsage = TextureUsage(1 shl 2)
        public val STORAGE: TextureUsage = TextureUsage(1 shl 3)
        public val COPY_SRC: TextureUsage = TextureUsage(1 shl 4)
        public val COPY_DST: TextureUsage = TextureUsage(1 shl 5)
    }
}

/**
 * Memory placement hint for a GPU buffer.
 */
public enum class BufferMemory {
    /**
     * Fast GPU-resident memory updated via copy commands.
     */
    DeviceLocal,

    /**
     * CPU-writable staging or dynamic memory readable by the GPU.
     */
    HostUpload,

    /**
     * GPU-writable memory readable by the CPU for readbacks.
     */
    HostReadback,
}

/**
 * Synchronization and layout state of a GPU resource.
 */
public enum class ResourceState {
    Undefined,
    General,
    VertexBuffer,
    IndexBuffer,
    UniformBuffer,
    ShaderResource,
    UnorderedAccess,
    RenderTarget,
    DepthRead,
    DepthWrite,
    CopySource,
    CopyDestination,
    Present,
}

/**
 * Descriptor for creating a GPU buffer.
 */
public data class BufferDesc(
    public val sizeBytes: Long,
    public val usage: BufferUsage,
    public val memory: BufferMemory = BufferMemory.DeviceLocal,
    public val debugName: String? = null,
) {
    init {
        require(sizeBytes > 0L) { "Buffer sizeBytes must be positive, was $sizeBytes." }
        require(!usage.isEmpty) { "Buffer usage must include at least one flag." }
    }
}

/**
 * Descriptor for creating a 2D or layered GPU texture.
 */
public data class TextureDesc(
    public val width: Int,
    public val height: Int,
    public val format: TextureFormat,
    public val usage: TextureUsage,
    public val depthOrLayers: Int = 1,
    public val mipLevels: Int = 1,
    public val sampleCount: Int = 1,
    public val initialState: ResourceState = ResourceState.Undefined,
    public val debugName: String? = null,
) {
    init {
        require(width > 0) { "Texture width must be positive, was $width." }
        require(height > 0) { "Texture height must be positive, was $height." }
        require(depthOrLayers > 0) { "Texture depthOrLayers must be positive, was $depthOrLayers." }
        require(mipLevels > 0) { "Texture mipLevels must be positive, was $mipLevels." }
        require(sampleCount > 0) { "Texture sampleCount must be positive, was $sampleCount." }
        require(!usage.isEmpty) { "Texture usage must include at least one flag." }
    }
}

/**
 * Sub-rectangle of a texture used for uploads and copies.
 */
public data class TextureRegion(
    public val x: Int = 0,
    public val y: Int = 0,
    public val z: Int = 0,
    public val width: Int,
    public val height: Int,
    public val depth: Int = 1,
    public val mipLevel: Int = 0,
    public val arrayLayer: Int = 0,
) {
    init {
        require(x >= 0 && y >= 0 && z >= 0) { "TextureRegion origin must be non-negative." }
        require(width > 0 && height > 0 && depth > 0) { "TextureRegion extent must be positive." }
        require(mipLevel >= 0 && arrayLayer >= 0) { "TextureRegion mipLevel and arrayLayer must be non-negative." }
    }
}

/**
 * Texture sampling filter mode.
 */
public enum class FilterMode {
    Nearest,
    Linear,
}

/**
 * Texture coordinate wrapping mode.
 */
public enum class AddressMode {
    Repeat,
    MirroredRepeat,
    ClampToEdge,
    ClampToBorder,
}

/**
 * Descriptor for creating or looking up a texture sampler.
 */
public data class SamplerDesc(
    public val minFilter: FilterMode = FilterMode.Linear,
    public val magFilter: FilterMode = FilterMode.Linear,
    public val mipFilter: FilterMode = FilterMode.Linear,
    public val addressU: AddressMode = AddressMode.ClampToEdge,
    public val addressV: AddressMode = AddressMode.ClampToEdge,
    public val addressW: AddressMode = AddressMode.ClampToEdge,
    public val maxAnisotropy: Int = 1,
    public val lodMin: Float = 0f,
    public val lodMax: Float = Float.MAX_VALUE,
    public val compareOp: CompareOp? = null,
    public val debugName: String? = null,
) {
    init {
        require(maxAnisotropy >= 1) { "Sampler maxAnisotropy must be at least 1, was $maxAnisotropy." }
    }

    public companion object {
        public val LINEAR_CLAMP: SamplerDesc = SamplerDesc(
            minFilter = FilterMode.Linear,
            magFilter = FilterMode.Linear,
            mipFilter = FilterMode.Nearest,
            addressU = AddressMode.ClampToEdge,
            addressV = AddressMode.ClampToEdge,
        )

        public val NEAREST_CLAMP: SamplerDesc = SamplerDesc(
            minFilter = FilterMode.Nearest,
            magFilter = FilterMode.Nearest,
            mipFilter = FilterMode.Nearest,
            addressU = AddressMode.ClampToEdge,
            addressV = AddressMode.ClampToEdge,
        )

        public val LINEAR_REPEAT: SamplerDesc = SamplerDesc(
            minFilter = FilterMode.Linear,
            magFilter = FilterMode.Linear,
            mipFilter = FilterMode.Nearest,
            addressU = AddressMode.Repeat,
            addressV = AddressMode.Repeat,
        )

        public val NEAREST_REPEAT: SamplerDesc = SamplerDesc(
            minFilter = FilterMode.Nearest,
            magFilter = FilterMode.Nearest,
            mipFilter = FilterMode.Nearest,
            addressU = AddressMode.Repeat,
            addressV = AddressMode.Repeat,
        )
    }
}
