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

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Stable identifier for a mod-defined render hook point (for example `"slate:ui"` or `"slate:draw"`).
 */
@JvmInline
public value class AnchorId(public val value: String) {
    init {
        require(value.isNotBlank()) { "AnchorId must not be blank." }
    }

    override fun toString(): String = value
}

/**
 * Callback invoked while the active backend builds a frame's render graph.
 */
public fun interface FrameHook {
    public fun contribute(context: FrameContext)
}

/**
 * Interface used by mods during the game's render loop to drop anchors into the active frame stream.
 */
public interface AnchorSink {
    /**
     * True when the active backend is currently recording a frame and will accept anchors.
     */
    public val isCapturing: Boolean

    /**
     * Records an anchor at the current point in the frame with an optional [payload].
     *
     * When the backend compiles the frame, any [FrameHook] registered for [anchor]
     * is invoked with [payload] attached to its [FrameContext].
     */
    public fun submit(anchor: AnchorId, payload: Any? = null)
}

/**
 * Thread-safe registry mapping [AnchorId]s to [FrameHook] callbacks.
 */
public class FrameHookRegistry {
    private val hooks = ConcurrentHashMap<AnchorId, CopyOnWriteArrayList<FrameHook>>()

    /**
     * Registers [hook] for [anchor] and returns a handle that unregisters it when closed.
     */
    public fun register(anchor: AnchorId, hook: FrameHook): AutoCloseable {
        val list = hooks.computeIfAbsent(anchor) { CopyOnWriteArrayList() }
        list.addIfAbsent(hook)
        return AutoCloseable { unregister(anchor, hook) }
    }

    /**
     * Removes [hook] from [anchor] if it is currently registered.
     */
    public fun unregister(anchor: AnchorId, hook: FrameHook) {
        val list = hooks[anchor] ?: return
        list.remove(hook)
        if (list.isEmpty()) {
            hooks.remove(anchor, list)
        }
    }

    /**
     * Returns an immutable snapshot of hooks currently registered for [anchor].
     */
    public fun hooksFor(anchor: AnchorId): List<FrameHook> = hooks[anchor]?.toList() ?: emptyList()

    /**
     * Invokes all hooks registered for [anchor] in registration order.
     */
    public fun dispatch(anchor: AnchorId, context: FrameContext) {
        val list = hooks[anchor] ?: return
        for (hook in list) {
            hook.contribute(context)
        }
    }

    /**
     * Removes all registered hooks across all anchors.
     */
    public fun clear() {
        hooks.clear()
    }
}
