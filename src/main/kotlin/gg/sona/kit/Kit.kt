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
import gg.sona.kit.frame.FrameHookRegistry
import gg.sona.kit.interop.HostMatrixStack
import gg.sona.kit.spi.KitBackend
import java.util.ServiceLoader

/**
 * Entry point for mods and rendering backends using Kit.
 *
 * Mods query [isAvailable], obtain the active [device], register frame hooks on [hooks],
 * and submit anchors via [anchors]. Backends plug in through [register] or via
 * [ServiceLoader] for [KitBackend].
 */
public object Kit {
    @Volatile
    private var activeBackend: KitBackend? = null

    @Volatile
    private var discovered: Boolean = false

    /**
     * Global registry of anchored frame hooks.
     *
     * Hooks may be registered before a backend finishes initializing; they will begin
     * firing as soon as the backend dispatches matching anchors.
     */
    public val hooks: FrameHookRegistry = FrameHookRegistry()

    /**
     * Currently active backend, or null if none is registered or discovered.
     */
    public val backend: KitBackend?
        get() {
            val current = activeBackend
            if (current != null) return current
            if (!discovered) {
                discoverBackend()
            }
            return activeBackend
        }

    /**
     * Active [RenderDevice], or null when no backend is ready.
     */
    public val device: RenderDevice?
        get() = backend?.device

    /**
     * True when a backend is registered and has an initialized [RenderDevice].
     */
    public val isAvailable: Boolean
        get() = device != null

    /**
     * Anchor sink for the active backend, or a silent no-op sink when unavailable.
     */
    public val anchors: AnchorSink
        get() = backend?.anchors ?: NoOpAnchorSink

    /**
     * Optional host matrix stack bridge, or null if the active backend does not expose one.
     */
    public val matrices: HostMatrixStack?
        get() = backend?.matrices

    /**
     * Returns the active [RenderDevice] or throws [KitException] if Kit is not initialized.
     */
    public fun requireDevice(): RenderDevice =
        device ?: throw KitException("No active Kit RenderDevice is available.")

    /**
     * Registers [backend] as the active Kit backend.
     */
    @Synchronized
    public fun register(backend: KitBackend) {
        activeBackend = backend
        discovered = true
    }

    /**
     * Unregisters [backend] if it is currently active.
     */
    @Synchronized
    public fun unregister(backend: KitBackend) {
        if (activeBackend === backend) {
            activeBackend = null
        }
    }

    /**
     * Clears the active backend and all registered hooks. Intended for tests and teardown.
     */
    @Synchronized
    public fun reset() {
        activeBackend = null
        discovered = false
        hooks.clear()
    }

    @Synchronized
    private fun discoverBackend() {
        if (discovered) return
        discovered = true
        val best = ServiceLoader.load(KitBackend::class.java)
            .maxByOrNull { it.priority }
        if (best != null) {
            activeBackend = best
        }
    }

    private object NoOpAnchorSink : AnchorSink {
        override val isCapturing: Boolean = false
        override fun submit(anchor: AnchorId, payload: Any?) = Unit
    }
}
