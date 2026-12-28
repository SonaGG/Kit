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
 * Base exception for errors reported by Kit or the active rendering backend.
 */
public open class KitException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/**
 * Thrown when a shader fails to load, translate, or compile for the active backend.
 */
public class ShaderCompilationException(
    public val shaderName: String,
    public val stage: ShaderStage,
    message: String,
    cause: Throwable? = null,
) : KitException("Failed to compile $stage shader '$shaderName': $message", cause)

/**
 * Thrown when the backend cannot allocate or initialize a GPU resource.
 */
public class ResourceCreationException(
    message: String,
    cause: Throwable? = null,
) : KitException(message, cause)

/**
 * Thrown when the active GPU device has been lost or reset.
 */
public class DeviceLostException(
    message: String = "The active render device was lost.",
    cause: Throwable? = null,
) : KitException(message, cause)

/**
 * Thrown when a caller supplies invalid descriptors, handles, or pass state.
 */
public class ValidationException(
    message: String,
    cause: Throwable? = null,
) : KitException(message, cause)
