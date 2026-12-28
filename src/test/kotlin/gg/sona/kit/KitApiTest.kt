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

import gg.sona.kit.frame.AnchorId
import gg.sona.kit.frame.FrameHook
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KitApiTest {
    @AfterEach
    fun tearDown() {
        Kit.reset()
    }

    @Test
    fun `typed handles distinguish valid and invalid values`() {
        assertTrue(BufferHandle.INVALID.isInvalid)
        assertFalse(BufferHandle.INVALID.isValid)
        assertTrue(TextureHandle(42L).isValid)
        assertEquals(42L, TextureHandle(42L).bits)
    }

    @Test
    fun `bitmask usage flags combine and query cleanly`() {
        val usage = TextureUsage.RENDER_TARGET or TextureUsage.SAMPLED
        assertTrue(TextureUsage.RENDER_TARGET in usage)
        assertTrue(TextureUsage.SAMPLED in usage)
        assertFalse(TextureUsage.DEPTH_STENCIL in usage)

        val mask = ColorWriteMask.RED or ColorWriteMask.ALPHA
        assertTrue(ColorWriteMask.RED in mask)
        assertTrue(ColorWriteMask.ALPHA in mask)
        assertFalse(ColorWriteMask.GREEN in mask)
        assertEquals(ColorWriteMask.ALL, ColorWriteMask.RGB or ColorWriteMask.ALPHA)
    }

    @Test
    fun `vertex layout DSL computes offsets and stride automatically`() {
        val layout = vertexLayout {
            buffer {
                float4(0, "POSITION")
                unorm8x4(1, "COLOR")
            }
        }

        assertEquals(1, layout.buffers.size)
        assertEquals(20, layout.buffers[0].strideBytes)
        assertEquals(2, layout.attributes.size)
        assertEquals(0, layout.attributes[0].offsetBytes)
        assertEquals(16, layout.attributes[1].offsetBytes)
        assertEquals("COLOR", layout.attributes[1].semantic)
    }

    @Test
    fun `binding table DSL builds texture and buffer bindings`() {
        val table = bindingTable {
            debugName = "ui-bindings"
            texture(0, TextureHandle(10L), SamplerHandle(20L))
            buffer(1, BufferHandle(30L), offsetBytes = 64L, sizeBytes = 128L)
        }

        assertEquals("ui-bindings", table.debugName)
        assertEquals(1, table.textures.size)
        assertEquals(1, table.buffers.size)
        assertEquals(64L, table.buffers[0].offsetBytes)
    }

    @Test
    fun `device helpers align uniform offsets and load shaders`() {
        val backend = RecordingKitBackend(limits = DeviceLimits(uniformBufferOffsetAlignment = 256))
        Kit.register(backend)

        val device = Kit.requireDevice()
        assertEquals(256L, device.alignUniformOffset(192L))
        assertEquals(512L, device.alignUniformOffset(257L))

        val shader = device.loadShader("slate:draw", ShaderStage.Vertex, "vertexMain")
        assertTrue(shader.isValid)
        assertEquals(listOf("slate:draw:Vertex:vertexMain"), backend.recordedDevice.compiledShaders)
    }

    @Test
    fun `backend registration and hook handles manage lifecycle cleanly`() {
        assertFalse(Kit.isAvailable)
        assertNull(Kit.device)
        assertThrows<KitException> { Kit.requireDevice() }

        val backend = RecordingKitBackend()
        Kit.register(backend)
        assertTrue(Kit.isAvailable)
        assertNotNull(Kit.device)

        val anchor = AnchorId("test:hook")
        val hook = FrameHook {}
        val registration = Kit.hooks.register(anchor, hook)
        assertEquals(1, Kit.hooks.hooksFor(anchor).size)

        registration.close()
        assertEquals(0, Kit.hooks.hooksFor(anchor).size)

        Kit.unregister(backend)
        assertFalse(Kit.isAvailable)
    }

    @Test
    fun `descriptors reject invalid dimensions and handles`() {
        assertThrows<IllegalArgumentException> {
            TextureDesc(0, 64, TextureFormat.RGBA8Unorm, TextureUsage.SAMPLED)
        }
        assertThrows<IllegalArgumentException> {
            BufferDesc(128L, BufferUsage.NONE)
        }
        assertThrows<IllegalArgumentException> {
            GraphicsPipelineDesc(
                vertexShader = ShaderHandle.INVALID,
                fragmentShader = ShaderHandle(1L),
                colorFormats = listOf(TextureFormat.RGBA8Unorm),
            )
        }
    }
}
