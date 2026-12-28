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
 * Pixel and depth/stencil formats supported by textures and render targets.
 */
public enum class TextureFormat(
    public val bytesPerPixel: Int,
    public val isDepth: Boolean = false,
    public val hasStencil: Boolean = false,
    public val isSrgb: Boolean = false,
) {
    R8Unorm(1),
    RG8Unorm(2),
    RGBA8Unorm(4),
    RGBA8UnormSrgb(4, isSrgb = true),
    BGRA8Unorm(4),
    BGRA8UnormSrgb(4, isSrgb = true),
    R16Float(2),
    RG16Float(4),
    RGBA16Float(8),
    R32Float(4),
    RG32Float(8),
    RGBA32Float(16),
    D24UnormS8Uint(4, isDepth = true, hasStencil = true),
    D32Float(4, isDepth = true, hasStencil = false),
    D32FloatS8Uint(8, isDepth = true, hasStencil = true),
    ;

    public val isColor: Boolean
        get() = !isDepth && !hasStencil
}

/**
 * Per-attribute storage formats for vertex buffers.
 */
public enum class VertexFormat(public val byteSize: Int) {
    Float1(4),
    Float2(8),
    Float3(12),
    Float4(16),
    Int1(4),
    Int2(8),
    Int3(12),
    Int4(16),
    Uint1(4),
    Uint2(8),
    Uint3(12),
    Uint4(16),
    Unorm8x4(4),
    Snorm8x4(4),
    Uint8x4(4),
    Unorm16x2(4),
    Unorm16x4(8),
    Half2(4),
    Half4(8),
}

/**
 * Element width of an index buffer.
 */
public enum class IndexFormat(public val byteSize: Int) {
    Uint16(2),
    Uint32(4),
}
