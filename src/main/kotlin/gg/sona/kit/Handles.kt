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
 * Opaque, zero-allocation handle to a GPU buffer owned by a [RenderDevice].
 */
@JvmInline
public value class BufferHandle(public val bits: Long) {
    public val isValid: Boolean
        get() = bits != 0L

    public val isInvalid: Boolean
        get() = bits == 0L

    public companion object {
        public val INVALID: BufferHandle = BufferHandle(0L)
    }
}

/**
 * Opaque, zero-allocation handle to a GPU texture owned by a [RenderDevice].
 */
@JvmInline
public value class TextureHandle(public val bits: Long) {
    public val isValid: Boolean
        get() = bits != 0L

    public val isInvalid: Boolean
        get() = bits == 0L

    public companion object {
        public val INVALID: TextureHandle = TextureHandle(0L)
    }
}

/**
 * Opaque, zero-allocation handle to a texture sampler owned by a [RenderDevice].
 */
@JvmInline
public value class SamplerHandle(public val bits: Long) {
    public val isValid: Boolean
        get() = bits != 0L

    public val isInvalid: Boolean
        get() = bits == 0L

    public companion object {
        public val INVALID: SamplerHandle = SamplerHandle(0L)
    }
}

/**
 * Opaque, zero-allocation handle to a compiled shader stage owned by a [RenderDevice].
 */
@JvmInline
public value class ShaderHandle(public val bits: Long) {
    public val isValid: Boolean
        get() = bits != 0L

    public val isInvalid: Boolean
        get() = bits == 0L

    public companion object {
        public val INVALID: ShaderHandle = ShaderHandle(0L)
    }
}

/**
 * Opaque, zero-allocation handle to a compiled graphics or compute pipeline.
 */
@JvmInline
public value class PipelineHandle(public val bits: Long) {
    public val isValid: Boolean
        get() = bits != 0L

    public val isInvalid: Boolean
        get() = bits == 0L

    public companion object {
        public val INVALID: PipelineHandle = PipelineHandle(0L)
    }
}

/**
 * Opaque, zero-allocation handle to a table of bound textures, samplers, and buffers.
 */
@JvmInline
public value class BindingTableHandle(public val bits: Long) {
    public val isValid: Boolean
        get() = bits != 0L

    public val isInvalid: Boolean
        get() = bits == 0L

    public companion object {
        public val INVALID: BindingTableHandle = BindingTableHandle(0L)
    }
}
