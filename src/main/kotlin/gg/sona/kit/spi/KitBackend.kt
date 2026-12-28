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

package gg.sona.kit.spi

import gg.sona.kit.RenderDevice
import gg.sona.kit.frame.AnchorSink
import gg.sona.kit.interop.HostMatrixStack

/**
 * Service provider interface implemented by a rendering backend (such as Vulkan, Metal,
 * Direct3D 12, or OpenGL) to expose itself through [gg.sona.kit.Kit].
 *
 * Backends may register imperatively via [gg.sona.kit.Kit.register] or declare a
 * `META-INF/services/gg.sona.kit.spi.KitBackend` entry for automatic discovery.
 */
public interface KitBackend {
    /**
     * Short identifier for this backend (for example `"vulkan"`, `"metal"`, or `"opengl"`)
     */
    public val name: String

    /**
     * Selection priority when multiple backends are discovered via [java.util.ServiceLoader].
     *
     *  Higher values are preferred.
     */
    public val priority: Int
        get() = 0

    /**
     * Active [RenderDevice], or null if the backend has not initialized a device yet.
     */
    public val device: RenderDevice?

    /**
     * Anchor sink connected to the backend's active frame capture stream.
     */
    public val anchors: AnchorSink

    /**
     * Optional matrix stack bridge for host games with a fixed-function matrix stack.
     */
    public val matrices: HostMatrixStack?
        get() = null
}
