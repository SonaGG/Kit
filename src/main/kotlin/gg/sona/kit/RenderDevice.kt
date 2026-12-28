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
 * Hardware alignment and capacity limits reported by a [RenderDevice].
 */
public data class DeviceLimits(
    public val uniformBufferOffsetAlignment: Int = 256,
    public val maxTextureDimension2D: Int = 8192,
    public val maxColorAttachments: Int = 4,
    public val maxVertexBuffers: Int = 8,
    public val maxPushConstantBytes: Int = 128,
    public val maxAnisotropy: Int = 16,
)

/**
 * Optional GPU features supported by a [RenderDevice].
 */
public data class DeviceFeatures(
    public val depthClamp: Boolean = false,
    public val anisotropy: Boolean = true,
    public val computeShaders: Boolean = true,
    public val indirectDraw: Boolean = false,
    public val bindlessTextures: Boolean = false,
    public val wireframeFill: Boolean = false,
)

/**
 * Combined limits and feature flags for a [RenderDevice].
 */
public data class DeviceCapabilities(
    public val limits: DeviceLimits = DeviceLimits(),
    public val features: DeviceFeatures = DeviceFeatures(),
)

/**
 * Handle to a graphics pipeline that may be compiling on a background worker.
 */
public interface AsyncPipeline {
    /**
     * True once compilation has finished (successfully or with an error).
     */
    public val isReady: Boolean

    /**
     * Waits for compilation to finish and returns the resulting [PipelineHandle].
     *
     * @throws ResourceCreationException if pipeline compilation failed.
     */
    public fun get(): PipelineHandle
}

/**
 * Primary GPU resource factory and capability surface exposed by Kit.
 *
 * All resource creation methods throw [KitException] subclasses on failure so callers
 * do not need to unwrap a result wrapper on every call.
 */
public interface RenderDevice {
    /**
     * Graphics API backing this device.
     */
    public val backend: BackendKind

    /**
     * Human-readable adapter or driver name.
     */
    public val name: String

    /**
     * Hardware limits and optional features supported by this device.
     */
    public val capabilities: DeviceCapabilities

    /**
     * Shader loader and compiler targeting this device's backend.
     */
    public val shaders: ShaderCompiler

    public fun createBuffer(desc: BufferDesc): BufferHandle

    public fun createTexture(desc: TextureDesc): TextureHandle

    public fun createSampler(desc: SamplerDesc): SamplerHandle

    public fun createShader(desc: ShaderDesc): ShaderHandle

    public fun createGraphicsPipeline(desc: GraphicsPipelineDesc): PipelineHandle

    /**
     * Starts asynchronous pipeline compilation where supported by the backend.
     * Backends without background compilation may complete synchronously.
     */
    public fun createGraphicsPipelineAsync(desc: GraphicsPipelineDesc): AsyncPipeline {
        val handle = createGraphicsPipeline(desc)
        return ReadyAsyncPipeline(handle)
    }

    public fun createComputePipeline(desc: ComputePipelineDesc): PipelineHandle

    public fun createBindingTable(desc: BindingTableDesc): BindingTableHandle

    public fun destroyBuffer(handle: BufferHandle)

    public fun destroyTexture(handle: TextureHandle)

    public fun destroySampler(handle: SamplerHandle)

    public fun destroyShader(handle: ShaderHandle)

    public fun destroyPipeline(handle: PipelineHandle)

    public fun destroyBindingTable(handle: BindingTableHandle)

    /**
     * Blocks until all submitted GPU work on this device has finished.
     */
    public fun waitIdle()
}

private class ReadyAsyncPipeline(private val handle: PipelineHandle) : AsyncPipeline {
    override val isReady: Boolean = true
    override fun get(): PipelineHandle = handle
}

/**
 * Compiles a shader resource via [RenderDevice.shaders] and creates a [ShaderHandle] in one call.
 */
public fun RenderDevice.loadShader(
    id: String,
    stage: ShaderStage,
    entryPoint: String = ShaderCompiler.defaultEntryPoint(stage),
    classLoader: ClassLoader = Thread.currentThread().contextClassLoader ?: RenderDevice::class.java.classLoader,
): ShaderHandle = createShader(shaders.compile(id, stage, entryPoint, classLoader))

/**
 * Aligns [sizeBytes] up to this device's [DeviceLimits.uniformBufferOffsetAlignment].
 */
public fun RenderDevice.alignUniformOffset(sizeBytes: Long): Long {
    val alignment = capabilities.limits.uniformBufferOffsetAlignment.toLong().coerceAtLeast(1L)
    return ((sizeBytes + alignment - 1L) / alignment) * alignment
}
