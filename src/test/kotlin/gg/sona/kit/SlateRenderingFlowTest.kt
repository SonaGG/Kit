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
import gg.sona.kit.frame.FrameContext
import gg.sona.kit.frame.FrameHook
import gg.sona.kit.frame.payloadAs
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Verifies that Kit satisfies both of Slate's real rendering paths:
 * 1. The 3D world overlay DrawBackend (matrix capture + clip-space triangle/line pass).
 * 2. The 2D vector UI renderer (texture uploads, offscreen targets, stencil fills, deferred deletes).
 */
class SlateRenderingFlowTest {
    private lateinit var backend: RecordingKitBackend

    @BeforeEach
    fun setUp() {
        backend = RecordingKitBackend()
        Kit.register(backend)
    }

    @AfterEach
    fun tearDown() {
        Kit.reset()
    }

    @Test
    fun `slate draw backend flow records matrices, uploads vertices, and draws to host target`() {
        val anchor = AnchorId("slate:draw")
        val pipelines = HashMap<TextureFormat, PipelineHandle>()
        val layout = vertexLayout {
            buffer {
                float4(0, "POSITION")
                unorm8x4(1, "COLOR")
            }
        }

        val registration = Kit.hooks.register(anchor, FrameHook { ctx ->
            val vertices = ctx.payloadAs<ByteArray>() ?: return@FrameHook
            val target = ctx.target ?: return@FrameHook
            val vertexSlice = ctx.uploads.allocate(vertices, alignment = 16)
            val pipeline = pipelines.getOrPut(target.desc.format) {
                val vs = ctx.device.loadShader("slate:draw", ShaderStage.Vertex, "vertexMain")
                val fs = ctx.device.loadShader("slate:draw", ShaderStage.Fragment, "pixelMain")
                ctx.device.createGraphicsPipelineAsync(
                    GraphicsPipelineDesc(
                        vertexShader = vs,
                        fragmentShader = fs,
                        colorFormats = listOf(target.desc.format),
                        vertexLayout = layout,
                        rasterizer = RasterizerState.NO_CULL,
                        blend = BlendState.ALPHA,
                        debugName = "slate-draw",
                    ),
                ).get()
            }

            ctx.graph.addPass(
                name = "slate/draw",
                setup = { builder ->
                    builder.sideEffect()
                    builder.write(target.color, ResourceState.RenderTarget)
                },
            ) { pass ->
                val renderPass = RenderPassDesc(
                    colorAttachments = listOf(ColorAttachmentDesc(pass.resolve(target.color), loadOp = LoadOp.Load)),
                    width = target.desc.width,
                    height = target.desc.height,
                    debugName = "slate-draw",
                )
                pass.commands.renderPass(renderPass) { encoder ->
                    encoder.setViewport(0f, 0f, target.desc.width.toFloat(), target.desc.height.toFloat())
                    encoder.setVertexBuffer(vertexSlice.buffer, strideBytes = 20, offsetBytes = vertexSlice.offsetBytes)
                    encoder.setPipeline(pipeline)
                    encoder.draw(vertices.size / 20)
                }
            }
        })

        // Simulate Slate reading matrices and submitting a 6-vertex quad
        val modelview = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer()
        val projection = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer()
        Kit.matrices!!.readMatrices(modelview, projection)
        assertTrue(Kit.anchors.isCapturing)
        Kit.anchors.submit(anchor, ByteArray(6 * 20))

        val frame = backend.executeFrame()
        registration.close()

        assertEquals(listOf("readMatrices"), backend.matrixOps)
        assertEquals(1, frame.passes.size)
        assertEquals("slate/draw", frame.passes[0].name)
        assertTrue(frame.passes[0].sideEffect)
        assertTrue("draw:6" in frame.passes[0].commands)
        assertTrue("endRenderPass" in frame.passes[0].commands)
    }

    @Test
    fun `slate vector UI flow handles texture uploads, stencil fill passes, and deferred release`() {
        val anchor = AnchorId("slate:ui")
        val device = Kit.requireDevice()

        // Create a font atlas texture and an offscreen render target
        val atlasDesc = TextureDesc(
            width = 512,
            height = 512,
            format = TextureFormat.R8Unorm,
            usage = TextureUsage.SAMPLED or TextureUsage.COPY_DST,
            initialState = ResourceState.CopyDestination,
            debugName = "slate-font-atlas",
        )
        val atlas = device.createTexture(atlasDesc)

        val offscreenDesc = TextureDesc(
            width = 400,
            height = 300,
            format = TextureFormat.RGBA8Unorm,
            usage = TextureUsage.RENDER_TARGET or TextureUsage.SAMPLED,
            initialState = ResourceState.ShaderResource,
            debugName = "slate-ui-offscreen",
        )
        val offscreen = device.createTexture(offscreenDesc)

        val stencilFill = DepthStencilState(
            depthTest = false,
            depthWrite = false,
            stencilEnabled = true,
            frontFace = StencilFaceState(StencilOp.Keep, StencilOp.Keep, StencilOp.IncrementWrap, CompareOp.Always),
            backFace = StencilFaceState(StencilOp.Keep, StencilOp.Keep, StencilOp.DecrementWrap, CompareOp.Always),
        )
        val uiLayout = vertexLayout {
            buffer {
                float2(0, "POSITION")
                float2(1, "TEXCOORD")
            }
        }

        val vs = device.loadShader("slate:ui", ShaderStage.Vertex, "vertexMain")
        val fs = device.loadShader("slate:ui", ShaderStage.Fragment, "pixelMain")
        val stencilPipeline = device.createGraphicsPipeline(
            GraphicsPipelineDesc(
                vertexShader = vs,
                fragmentShader = fs,
                colorFormats = listOf(TextureFormat.RGBA8Unorm),
                depthFormat = TextureFormat.D24UnormS8Uint,
                vertexLayout = uiLayout,
                rasterizer = RasterizerState.NO_CULL,
                depthStencil = stencilFill,
                blend = BlendState(listOf(RenderTargetBlend.NONE)),
                debugName = "slate-ui-stencil",
            ),
        )
        val coverPipeline = device.createGraphicsPipeline(
            GraphicsPipelineDesc(
                vertexShader = vs,
                fragmentShader = fs,
                colorFormats = listOf(TextureFormat.RGBA8Unorm),
                depthFormat = TextureFormat.D24UnormS8Uint,
                vertexLayout = uiLayout,
                rasterizer = RasterizerState.NO_CULL,
                depthStencil = DepthStencilState(
                    stencilEnabled = true,
                    frontFace = StencilFaceState(StencilOp.Zero, StencilOp.Zero, StencilOp.Zero, CompareOp.NotEqual),
                    backFace = StencilFaceState(StencilOp.Zero, StencilOp.Zero, StencilOp.Zero, CompareOp.NotEqual),
                ),
                blend = BlendState.PREMULTIPLIED_ALPHA,
                debugName = "slate-ui-cover",
            ),
        )

        val registration = Kit.hooks.register(anchor, FrameHook { ctx: FrameContext ->
            // 1. Deferred release of an old texture
            ctx.destroyAfterFrame(offscreen)

            // 2. Upload glyph region into font atlas
            ctx.graph.addPass(
                name = "slate/ui-upload",
                setup = { it.sideEffect() },
            ) { pass ->
                pass.commands.copyPass("slate-ui-upload") { copy ->
                    copy.updateTexture(atlas, TextureRegion(0, 0, width = 16, height = 16), ByteArray(256), rowPitchBytes = 16)
                    copy.barrier(atlas, ResourceState.CopyDestination, ResourceState.ShaderResource)
                }
            }

            // 3. Draw stencil + cover pass into host framebuffer
            val target = ctx.target ?: return@FrameHook
            val uniformStride = ctx.device.alignUniformOffset(192L)
            val uniforms = ctx.uploads.allocate(ByteArray((uniformStride * 2).toInt()), alignment = uniformStride.toInt())
            val vertices = ctx.uploads.allocate(ByteArray(16 * 8), alignment = 16)
            val indices = ctx.uploads.allocate(ByteArray(4 * 12), alignment = 4)

            val sampler = ctx.resources.sampler(SamplerDesc.LINEAR_CLAMP)
            val table = ctx.resources.textureTable(atlas, sampler)

            var stencil = gg.sona.kit.graph.GraphTexture.INVALID
            ctx.graph.addPass(
                name = "slate/ui",
                setup = { builder ->
                    builder.sideEffect()
                    builder.write(target.color, ResourceState.RenderTarget)
                    stencil = builder.createTexture(
                        "slate/ui-stencil",
                        TextureDesc(
                            width = target.desc.width,
                            height = target.desc.height,
                            format = TextureFormat.D24UnormS8Uint,
                            usage = TextureUsage.DEPTH_STENCIL,
                        ),
                    )
                    builder.write(stencil, ResourceState.DepthWrite)
                },
            ) { pass ->
                val renderPass = RenderPassDesc(
                    colorAttachments = listOf(ColorAttachmentDesc(pass.resolve(target.color), loadOp = LoadOp.Load)),
                    depthStencilAttachment = DepthStencilAttachmentDesc(
                        texture = pass.resolve(stencil),
                        depthLoadOp = LoadOp.Clear,
                        stencilLoadOp = LoadOp.Clear,
                    ),
                    width = target.desc.width,
                    height = target.desc.height,
                    debugName = "slate-ui",
                )
                pass.commands.renderPass(renderPass) { encoder ->
                    encoder.setViewport(0f, 0f, target.desc.width.toFloat(), target.desc.height.toFloat())
                    encoder.setVertexBuffer(vertices.buffer, strideBytes = 16, offsetBytes = vertices.offsetBytes)
                    encoder.setIndexBuffer(indices.buffer, IndexFormat.Uint32, offsetBytes = indices.offsetBytes)

                    encoder.setPipeline(stencilPipeline)
                    encoder.setBindings(ShaderBindings(uniforms.buffer, uniforms.offsetBytes, table))
                    encoder.drawIndexed(indexCount = 6, firstIndex = 0)

                    encoder.setPipeline(coverPipeline)
                    encoder.setBindings(ShaderBindings(uniforms.buffer, uniforms.offsetBytes + uniformStride, table))
                    encoder.drawIndexed(indexCount = 6, firstIndex = 6)
                }
            }
        })

        Kit.anchors.submit(anchor)
        val frame = backend.executeFrame()
        registration.close()

        assertEquals(2, frame.passes.size)
        assertEquals("slate/ui-upload", frame.passes[0].name)
        assertTrue("updateTexture:16x16:256" in frame.passes[0].commands)
        assertTrue("barrier:CopyDestination->ShaderResource" in frame.passes[0].commands)

        assertEquals("slate/ui", frame.passes[1].name)
        assertTrue("drawIndexed:6:0" in frame.passes[1].commands)
        assertTrue("drawIndexed:6:6" in frame.passes[1].commands)
        assertEquals(listOf("texture:${offscreen.bits}"), frame.deferredDestroys)
    }
}
