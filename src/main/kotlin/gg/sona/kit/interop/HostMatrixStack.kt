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

package gg.sona.kit.interop

import java.nio.FloatBuffer

/**
 * Optional bridge to a host game's fixed-function matrix stack (for example Minecraft 1.8.9).
 *
 * Mods that render world overlays can read the current modelview and projection matrices
 * or push a transform around external draw calls without coupling to OpenGL or a specific
 * replacement renderer.
 */
public interface HostMatrixStack {
    /**
     * Writes the current 4x4 column-major modelview and projection matrices into
     * [modelview] and [projection], each of which must have at least 16 floats remaining.
     */
    public fun readMatrices(modelview: FloatBuffer, projection: FloatBuffer)

    /**
     * Pushes a copy of the current modelview matrix and multiplies it by [matrix].
     */
    public fun pushMatrix(matrix: FloatBuffer)

    /**
     * Restores the previous modelview matrix.
     */
    public fun popMatrix()
}
