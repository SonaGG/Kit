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
 * Programmable pipeline stage for a shader module.
 */
public enum class ShaderStage {
    Vertex,
    Fragment,
    Compute,
}

/**
 * Source or bytecode representation carried by a [ShaderDesc].
 */
public enum class ShaderFormat {
    Msl,
    SpirV,
    Glsl,
    Wgsl,
    Dxil,
    MetalLib,
}

/**
 * Shader payload passed to [RenderDevice.createShader].
 */
public class ShaderDesc(
    public val stage: ShaderStage,
    public val format: ShaderFormat,
    public val bytes: ByteArray,
    public val entryPoint: String = "main",
    public val debugName: String? = null,
) {
    init {
        require(bytes.isNotEmpty()) { "ShaderDesc bytes must not be empty." }
        require(entryPoint.isNotBlank()) { "ShaderDesc entryPoint must not be blank." }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ShaderDesc) return false
        return stage == other.stage &&
            format == other.format &&
            entryPoint == other.entryPoint &&
            debugName == other.debugName &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = stage.hashCode()
        result = 31 * result + format.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + entryPoint.hashCode()
        result = 31 * result + (debugName?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String =
        "ShaderDesc(stage=$stage, format=$format, entryPoint='$entryPoint', bytes=${bytes.size}, debugName=$debugName)"

    public companion object {
        /**
         * Creates a [ShaderDesc] from UTF-8 shader source text.
         */
        public fun source(
            stage: ShaderStage,
            format: ShaderFormat,
            source: String,
            entryPoint: String = "main",
            debugName: String? = null,
        ): ShaderDesc = ShaderDesc(
            stage = stage,
            format = format,
            bytes = source.toByteArray(Charsets.UTF_8),
            entryPoint = entryPoint,
            debugName = debugName,
        )
    }
}

/**
 * Backend-provided shader loader and cross-compiler.
 *
 * Mods can load shaders by resource id (for example `"slate:ui"` or `"slate:draw"`)
 * without coupling to a specific shading language or backend translator.
 */
public interface ShaderCompiler {
    /**
     * Resolves and compiles a shader identified by [id] for the active backend.
     *
     * @throws ShaderCompilationException if the shader resource cannot be found or fails to compile.
     */
    public fun compile(
        id: String,
        stage: ShaderStage,
        entryPoint: String = defaultEntryPoint(stage),
        classLoader: ClassLoader = Thread.currentThread().contextClassLoader ?: ShaderCompiler::class.java.classLoader,
    ): ShaderDesc

    /**
     * Compiles inline shader source text for the active backend.
     *
     * @throws ShaderCompilationException if compilation or translation fails.
     */
    public fun compileSource(
        source: String,
        format: ShaderFormat,
        stage: ShaderStage,
        entryPoint: String = defaultEntryPoint(stage),
        debugName: String? = null,
    ): ShaderDesc

    public companion object {
        public fun defaultEntryPoint(stage: ShaderStage): String = when (stage) {
            ShaderStage.Vertex -> "vertexMain"
            ShaderStage.Fragment -> "fragmentMain"
            ShaderStage.Compute -> "computeMain"
        }
    }
}
