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
import gg.sona.kit.frame.AnchorSink
import gg.sona.kit.frame.FrameContext
import gg.sona.kit.frame.FrameResources
import gg.sona.kit.frame.TargetInfo
import gg.sona.kit.frame.UploadArena
import gg.sona.kit.frame.UploadSlice
import gg.sona.kit.graph.GraphBuffer
import gg.sona.kit.graph.GraphTexture
import gg.sona.kit.graph.PassBuilder
import gg.sona.kit.graph.PassContext
import gg.sona.kit.graph.RenderGraph
import gg.sona.kit.interop.HostMatrixStack
import gg.sona.kit.spi.KitBackend
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicLong

/**
 * In-memory recording backend used to verify Kit contracts without requiring a GPU.
 */
internal class RecordingKitBackend(
    override val name: String = "recording",
    backendKind: BackendKind = BackendKind.Vulkan,
    limits: DeviceLimits = DeviceLimits(),
) : KitBackend {
    val recordedDevice = RecordingRenderDevice(backendKind, limits)
    val submittedAnchors = ArrayList<Pair<AnchorId, Any?>>()
    val matrixOps = ArrayList<String>()

    var capturing: Boolean = true

    override val device: RenderDevice get() = recordedDevice

    override val anchors: AnchorSink = object : AnchorSink {
        override val isCapturing: Boolean get() = capturing
        override fun submit(anchor: AnchorId, payload: Any?) {
            if (!capturing) return
            submittedAnchors += anchor to payload
        }
    }

    override val matrices: HostMatrixStack = object : HostMatrixStack {
        override fun readMatrices(modelview: FloatBuffer, projection: FloatBuffer) {
            matrixOps += "readMatrices"
            putIdentity(modelview)
            putIdentity(projection)
        }

        override fun pushMatrix(matrix: FloatBuffer) {
            matrixOps += "pushMatrix"
        }

        override fun popMatrix() {
            matrixOps += "popMatrix"
        }

        private fun putIdentity(target: FloatBuffer) {
            for (i in 0 until 16) {
                target.put(i, if (i % 5 == 0) 1f else 0f)
            }
        }
    }

    fun executeFrame(
        frameIndex: Long = 1L,
        targetWidth: Int = 1920,
        targetHeight: Int = 1080,
        targetFormat: TextureFormat = TextureFormat.RGBA8Unorm,
    ): ExecutedFrame {
        val graph = RecordingRenderGraph(recordedDevice)
        val uploads = RecordingUploadArena(recordedDevice)
        val resources = RecordingFrameResources(recordedDevice)
        val targetDesc = TextureDesc(
            width = targetWidth,
            height = targetHeight,
            format = targetFormat,
            usage = TextureUsage.RENDER_TARGET or TextureUsage.SAMPLED,
            initialState = ResourceState.RenderTarget,
            debugName = "host-swapchain",
        )
        val targetHandle = recordedDevice.createTexture(targetDesc)
        val targetGraphTexture = graph.importTexture(
            name = "host-swapchain",
            handle = targetHandle,
            desc = targetDesc,
            initialState = ResourceState.RenderTarget,
            finalState = ResourceState.Present,
        )
        val deferredDestroys = ArrayList<String>()

        val pending = submittedAnchors.toList()
        submittedAnchors.clear()

        for ((anchor, payload) in pending) {
            val ctx = object : FrameContext {
                override val frameIndex: Long = frameIndex
                override val device: RenderDevice = recordedDevice
                override val graph: RenderGraph = graph
                override val uploads: UploadArena = uploads
                override val resources: FrameResources = resources
                override val target: TargetInfo = TargetInfo(targetGraphTexture, targetDesc)
                override val payload: Any? = payload

                override fun destroyAfterFrame(handle: BufferHandle) {
                    deferredDestroys += "buffer:${handle.bits}"
                    recordedDevice.destroyBuffer(handle)
                }

                override fun destroyAfterFrame(handle: TextureHandle) {
                    deferredDestroys += "texture:${handle.bits}"
                    recordedDevice.destroyTexture(handle)
                }

                override fun destroyAfterFrame(handle: SamplerHandle) {
                    deferredDestroys += "sampler:${handle.bits}"
                    recordedDevice.destroySampler(handle)
                }

                override fun destroyAfterFrame(handle: ShaderHandle) {
                    deferredDestroys += "shader:${handle.bits}"
                    recordedDevice.destroyShader(handle)
                }

                override fun destroyAfterFrame(handle: PipelineHandle) {
                    deferredDestroys += "pipeline:${handle.bits}"
                    recordedDevice.destroyPipeline(handle)
                }

                override fun destroyAfterFrame(handle: BindingTableHandle) {
                    deferredDestroys += "bindingTable:${handle.bits}"
                    recordedDevice.destroyBindingTable(handle)
                }
            }
            Kit.hooks.dispatch(anchor, ctx)
        }

        val executedPasses = graph.executeAll()
        return ExecutedFrame(
            passes = executedPasses,
            uploadedBytes = uploads.totalBytes,
            deferredDestroys = deferredDestroys,
        )
    }
}

internal data class ExecutedFrame(
    val passes: List<RecordedPass>,
    val uploadedBytes: Long,
    val deferredDestroys: List<String>,
)

internal data class RecordedPass(
    val name: String,
    val sideEffect: Boolean,
    val reads: List<String>,
    val writes: List<String>,
    val commands: List<String>,
)

internal class RecordingRenderDevice(
    override val backend: BackendKind,
    limits: DeviceLimits,
) : RenderDevice {
    private val nextId = AtomicLong(1L)

    override val name: String = "RecordingDevice($backend)"
    override val capabilities: DeviceCapabilities = DeviceCapabilities(limits = limits)

    val createdTextures = HashMap<TextureHandle, TextureDesc>()
    val createdPipelines = HashMap<PipelineHandle, GraphicsPipelineDesc>()
    val destroyedTextures = ArrayList<TextureHandle>()
    val compiledShaders = ArrayList<String>()

    override val shaders: ShaderCompiler = object : ShaderCompiler {
        override fun compile(
            id: String,
            stage: ShaderStage,
            entryPoint: String,
            classLoader: ClassLoader,
        ): ShaderDesc {
            compiledShaders += "$id:$stage:$entryPoint"
            return ShaderDesc.source(stage, ShaderFormat.Msl, "// $id $entryPoint", entryPoint, id)
        }

        override fun compileSource(
            source: String,
            format: ShaderFormat,
            stage: ShaderStage,
            entryPoint: String,
            debugName: String?,
        ): ShaderDesc {
            compiledShaders += "${debugName ?: "inline"}:$stage:$entryPoint"
            return ShaderDesc.source(stage, format, source, entryPoint, debugName)
        }
    }

    override fun createBuffer(desc: BufferDesc): BufferHandle = BufferHandle(nextId.getAndIncrement())

    override fun createTexture(desc: TextureDesc): TextureHandle {
        val handle = TextureHandle(nextId.getAndIncrement())
        createdTextures[handle] = desc
        return handle
    }

    override fun createSampler(desc: SamplerDesc): SamplerHandle = SamplerHandle(nextId.getAndIncrement())

    override fun createShader(desc: ShaderDesc): ShaderHandle = ShaderHandle(nextId.getAndIncrement())

    override fun createGraphicsPipeline(desc: GraphicsPipelineDesc): PipelineHandle {
        val handle = PipelineHandle(nextId.getAndIncrement())
        createdPipelines[handle] = desc
        return handle
    }

    override fun createComputePipeline(desc: ComputePipelineDesc): PipelineHandle =
        PipelineHandle(nextId.getAndIncrement())

    override fun createBindingTable(desc: BindingTableDesc): BindingTableHandle =
        BindingTableHandle(nextId.getAndIncrement())

    override fun destroyBuffer(handle: BufferHandle) = Unit

    override fun destroyTexture(handle: TextureHandle) {
        destroyedTextures += handle
    }

    override fun destroySampler(handle: SamplerHandle) = Unit
    override fun destroyShader(handle: ShaderHandle) = Unit
    override fun destroyPipeline(handle: PipelineHandle) = Unit
    override fun destroyBindingTable(handle: BindingTableHandle) = Unit
    override fun waitIdle() = Unit
}

private class RecordingUploadArena(device: RenderDevice) : UploadArena {
    private val buffer = device.createBuffer(
        BufferDesc(1024L * 1024L, BufferUsage.VERTEX or BufferUsage.INDEX or BufferUsage.UNIFORM, BufferMemory.HostUpload),
    )
    var totalBytes: Long = 0L
        private set

    override fun allocate(bytes: ByteArray, alignment: Int): UploadSlice {
        val align = alignment.coerceAtLeast(1).toLong()
        val offset = ((totalBytes + align - 1L) / align) * align
        totalBytes = offset + bytes.size.toLong()
        return UploadSlice(buffer, offset, bytes.size.toLong())
    }
}

private class RecordingFrameResources(private val device: RenderDevice) : FrameResources {
    override val whiteTexture: TextureHandle = device.createTexture(
        TextureDesc(1, 1, TextureFormat.RGBA8Unorm, TextureUsage.SAMPLED, debugName = "white"),
    )
    override val blackTexture: TextureHandle = device.createTexture(
        TextureDesc(1, 1, TextureFormat.RGBA8Unorm, TextureUsage.SAMPLED, debugName = "black"),
    )
    private val samplers = HashMap<SamplerDesc, SamplerHandle>()

    override fun sampler(desc: SamplerDesc): SamplerHandle =
        samplers.getOrPut(desc) { device.createSampler(desc) }

    override fun bindingTable(desc: BindingTableDesc): BindingTableHandle =
        device.createBindingTable(desc)
}

private class RecordingRenderGraph(private val device: RenderDevice) : RenderGraph {
    private class PassEntry(
        val name: String,
        val sideEffect: Boolean,
        val reads: List<String>,
        val writes: List<String>,
        val execute: (PassContext) -> Unit,
    )

    private val textures = ArrayList<TextureHandle>()
    private val buffers = ArrayList<BufferHandle>()
    private val passes = ArrayList<PassEntry>()

    override fun importTexture(
        name: String,
        handle: TextureHandle,
        desc: TextureDesc,
        initialState: ResourceState,
        finalState: ResourceState,
    ): GraphTexture {
        val id = textures.size
        textures += handle
        return GraphTexture(id)
    }

    override fun importBuffer(
        name: String,
        handle: BufferHandle,
        desc: BufferDesc,
        initialState: ResourceState,
        finalState: ResourceState,
    ): GraphBuffer {
        val id = buffers.size
        buffers += handle
        return GraphBuffer(id)
    }

    override fun addPass(
        name: String,
        setup: (PassBuilder) -> Unit,
        execute: (PassContext) -> Unit,
    ) {
        var isSideEffect = false
        val reads = ArrayList<String>()
        val writes = ArrayList<String>()
        val builder = object : PassBuilder {
            override fun sideEffect() {
                isSideEffect = true
            }

            override fun read(texture: GraphTexture, state: ResourceState) {
                reads += "tex:${texture.id}:$state"
            }

            override fun write(texture: GraphTexture, state: ResourceState) {
                writes += "tex:${texture.id}:$state"
            }

            override fun read(buffer: GraphBuffer, state: ResourceState) {
                reads += "buf:${buffer.id}:$state"
            }

            override fun write(buffer: GraphBuffer, state: ResourceState) {
                writes += "buf:${buffer.id}:$state"
            }

            override fun createTexture(name: String, desc: TextureDesc): GraphTexture {
                val id = textures.size
                textures += device.createTexture(desc)
                return GraphTexture(id)
            }

            override fun createBuffer(name: String, desc: BufferDesc): GraphBuffer {
                val id = buffers.size
                buffers += device.createBuffer(desc)
                return GraphBuffer(id)
            }
        }
        setup(builder)
        passes += PassEntry(name, isSideEffect, reads, writes, execute)
    }

    fun executeAll(): List<RecordedPass> {
        val results = ArrayList<RecordedPass>(passes.size)
        for (pass in passes) {
            val commandList = RecordingCommandList()
            val ctx = object : PassContext {
                override val commands: CommandList = commandList
                override fun resolve(texture: GraphTexture): TextureHandle = textures[texture.id]
                override fun resolve(buffer: GraphBuffer): BufferHandle = buffers[buffer.id]
            }
            pass.execute(ctx)
            results += RecordedPass(pass.name, pass.sideEffect, pass.reads, pass.writes, commandList.events)
        }
        return results
    }
}

private class RecordingCommandList : CommandList {
    val events = ArrayList<String>()

    private val renderEncoder = object : RenderPassEncoder {
        override fun setPipeline(pipeline: PipelineHandle) {
            events += "setPipeline:${pipeline.bits}"
        }

        override fun setViewport(viewport: Viewport) {
            events += "setViewport:${viewport.width.toInt()}x${viewport.height.toInt()}"
        }

        override fun setScissor(scissor: ScissorRect) {
            events += "setScissor:${scissor.width}x${scissor.height}"
        }

        override fun setStencilReference(reference: Int) {
            events += "setStencilRef:$reference"
        }

        override fun setBlendConstants(r: Float, g: Float, b: Float, a: Float) {
            events += "setBlendConstants"
        }

        override fun setVertexBuffer(buffer: BufferHandle, strideBytes: Int, offsetBytes: Long, slot: Int) {
            events += "setVertexBuffer:slot=$slot:stride=$strideBytes"
        }

        override fun setIndexBuffer(buffer: BufferHandle, format: IndexFormat, offsetBytes: Long) {
            events += "setIndexBuffer:$format"
        }

        override fun setBindings(bindings: ShaderBindings) {
            events += "setBindings:ubo=${bindings.uniformOffsetBytes}:table=${bindings.bindingTable.isValid}"
        }

        override fun pushConstants(data: ByteArray, offsetBytes: Int) {
            events += "pushConstants:${data.size}"
        }

        override fun draw(vertexCount: Int, instanceCount: Int, firstVertex: Int, firstInstance: Int) {
            events += "draw:$vertexCount"
        }

        override fun drawIndexed(
            indexCount: Int,
            instanceCount: Int,
            firstIndex: Int,
            baseVertex: Int,
            firstInstance: Int,
        ) {
            events += "drawIndexed:$indexCount:$firstIndex"
        }
    }

    private val computeEncoder = object : ComputePassEncoder {
        override fun setPipeline(pipeline: PipelineHandle) {
            events += "compute:setPipeline:${pipeline.bits}"
        }

        override fun setBindings(bindings: ShaderBindings) {
            events += "compute:setBindings"
        }

        override fun pushConstants(data: ByteArray, offsetBytes: Int) {
            events += "compute:pushConstants:${data.size}"
        }

        override fun dispatch(groupsX: Int, groupsY: Int, groupsZ: Int) {
            events += "dispatch:${groupsX}x${groupsY}x$groupsZ"
        }
    }

    private val copyEncoder = object : CopyEncoder {
        override fun barrier(barrier: TextureBarrier) {
            events += "barrier:${barrier.before}->${barrier.after}"
        }

        override fun barrier(barrier: BufferBarrier) {
            events += "bufferBarrier:${barrier.before}->${barrier.after}"
        }

        override fun copyBuffer(src: BufferHandle, srcOffsetBytes: Long, dst: BufferHandle, dstOffsetBytes: Long, sizeBytes: Long) {
            events += "copyBuffer:$sizeBytes"
        }

        override fun updateTexture(texture: TextureHandle, region: TextureRegion, data: ByteArray, rowPitchBytes: Int, slicePitchBytes: Int) {
            events += "updateTexture:${region.width}x${region.height}:${data.size}"
        }

        override fun copyTexture(
            src: TextureHandle,
            srcRegion: TextureRegion,
            dst: TextureHandle,
            dstX: Int,
            dstY: Int,
            dstZ: Int,
            dstMipLevel: Int,
            dstArrayLayer: Int,
        ) {
            events += "copyTexture:${srcRegion.width}x${srcRegion.height}"
        }
    }

    override fun beginRenderPass(desc: RenderPassDesc): RenderPassEncoder {
        events += "beginRenderPass:${desc.debugName ?: "unnamed"}"
        return renderEncoder
    }

    override fun endRenderPass() {
        events += "endRenderPass"
    }

    override fun beginComputePass(debugName: String?): ComputePassEncoder {
        events += "beginComputePass:${debugName ?: "unnamed"}"
        return computeEncoder
    }

    override fun endComputePass() {
        events += "endComputePass"
    }

    override fun beginCopyPass(debugName: String?): CopyEncoder {
        events += "beginCopyPass:${debugName ?: "unnamed"}"
        return copyEncoder
    }

    override fun endCopyPass() {
        events += "endCopyPass"
    }

    override fun pushDebugGroup(label: String) {
        events += "pushDebugGroup:$label"
    }

    override fun popDebugGroup() {
        events += "popDebugGroup"
    }
}
