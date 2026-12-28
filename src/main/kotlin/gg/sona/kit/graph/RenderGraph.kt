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

package gg.sona.kit.graph

import gg.sona.kit.BufferDesc
import gg.sona.kit.BufferHandle
import gg.sona.kit.CommandList
import gg.sona.kit.ResourceState
import gg.sona.kit.TextureDesc
import gg.sona.kit.TextureHandle

/**
 * Virtual handle to a texture tracked by a [RenderGraph].
 *
 * Resolved to a concrete [TextureHandle] during pass execution via [PassContext.resolve].
 */
@JvmInline
public value class GraphTexture(public val id: Int) {
    public val isValid: Boolean
        get() = id >= 0

    public companion object {
        public val INVALID: GraphTexture = GraphTexture(-1)
    }
}

/**
 * Virtual handle to a buffer tracked by a [RenderGraph].
 *
 * Resolved to a concrete [BufferHandle] during pass execution via [PassContext.resolve].
 */
@JvmInline
public value class GraphBuffer(public val id: Int) {
    public val isValid: Boolean
        get() = id >= 0

    public companion object {
        public val INVALID: GraphBuffer = GraphBuffer(-1)
    }
}

/**
 * Declares resource reads, writes, and transient allocations for a render graph pass.
 */
public interface PassBuilder {
    /**
     * Marks this pass as having external side effects so dead-pass culling will not remove it.
     */
    public fun sideEffect()

    /**
     * Declares that this pass reads [texture] in [state].
     */
    public fun read(texture: GraphTexture, state: ResourceState = ResourceState.ShaderResource)

    /**
     * Declares that this pass writes [texture] in [state].
     */
    public fun write(texture: GraphTexture, state: ResourceState = ResourceState.RenderTarget)

    /**
     * Declares that this pass reads [buffer] in [state].
     */
    public fun read(buffer: GraphBuffer, state: ResourceState = ResourceState.ShaderResource)

    /**
     * Declares that this pass writes [buffer] in [state].
     */
    public fun write(buffer: GraphBuffer, state: ResourceState = ResourceState.UnorderedAccess)

    /**
     * Allocates a frame-transient texture managed and aliased by the render graph.
     */
    public fun createTexture(name: String, desc: TextureDesc): GraphTexture

    /**
     * Allocates a frame-transient buffer managed and aliased by the render graph.
     */
    public fun createBuffer(name: String, desc: BufferDesc): GraphBuffer
}

/**
 * Execution context passed to a render graph pass callback.
 */
public interface PassContext {
    /**
     * Command list used to record GPU commands for this pass.
     */
    public val commands: CommandList

    /**
     * Resolves a graph-managed [GraphTexture] to its concrete [TextureHandle].
     */
    public fun resolve(texture: GraphTexture): TextureHandle

    /**
     * Resolves a graph-managed [GraphBuffer] to its concrete [BufferHandle].
     */
    public fun resolve(buffer: GraphBuffer): BufferHandle
}

/**
 * Frame-scoped render graph for scheduling passes and automating resource barriers.
 */
public interface RenderGraph {
    /**
     * Imports an externally owned texture into the current frame graph.
     */
    public fun importTexture(
        name: String,
        handle: TextureHandle,
        desc: TextureDesc,
        initialState: ResourceState,
        finalState: ResourceState = initialState,
    ): GraphTexture

    /**
     * Imports an externally owned buffer into the current frame graph.
     */
    public fun importBuffer(
        name: String,
        handle: BufferHandle,
        desc: BufferDesc,
        initialState: ResourceState,
        finalState: ResourceState = initialState,
    ): GraphBuffer

    /**
     * Adds a pass to the graph. [setup] runs immediately to declare dependencies;
     * [execute] runs when the compiled graph records GPU commands.
     */
    public fun addPass(
        name: String,
        setup: (PassBuilder) -> Unit,
        execute: (PassContext) -> Unit,
    )
}
