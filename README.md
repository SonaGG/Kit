# Kit

Kit is a high-performance, RHI-style rendering interface. It provides a unified API for mods to record GPU work, manage resources, and hook into a host renderer without coupling to a specific graphics backend.

## Installation

```kotlin
repositories {
    maven("https://maven.cloverclient.com/releases")
    maven("https://maven.cloverclient.com/snapshots")
}

dependencies {
    compileOnly("gg.sona:kit:0.1.0-SNAPSHOT")
}
```

## Quick Start

### 1. Define a vertex layout and pipeline

```kotlin
import gg.sona.kit.*

val layout = vertexLayout {
    buffer {
        float4(0, "POSITION")
        unorm8x4(1, "COLOR")
    }
}

val device = Kit.requireDevice()
val vertexShader = device.loadShader("mymod:overlay", ShaderStage.Vertex, "vertexMain")
val fragmentShader = device.loadShader("mymod:overlay", ShaderStage.Fragment, "pixelMain")

val pipeline = device.createGraphicsPipelineAsync(
    GraphicsPipelineDesc(
        vertexShader = vertexShader,
        fragmentShader = fragmentShader,
        colorFormats = listOf(TextureFormat.RGBA8Unorm),
        vertexLayout = layout,
        rasterizer = RasterizerState.NO_CULL,
        blend = BlendState.ALPHA,
        debugName = "mymod-overlay",
    ),
).get()
```

### 2. Register an anchored frame hook

```kotlin
import gg.sona.kit.*
import gg.sona.kit.frame.AnchorId
import gg.sona.kit.frame.payloadAs

val overlayAnchor = AnchorId("mymod:overlay")

val registration = Kit.hooks.register(overlayAnchor) { ctx ->
    val vertices = ctx.payloadAs<ByteArray>() ?: return@register
    val target = ctx.target ?: return@register
    val vertexSlice = ctx.uploads.allocate(vertices, alignment = 16)

    ctx.graph.addPass(
        name = "mymod/overlay",
        setup = { builder ->
            builder.sideEffect()
            builder.write(target.color, ResourceState.RenderTarget)
        },
    ) { pass ->
        val renderPass = RenderPassDesc(
            colorAttachments = listOf(
                ColorAttachmentDesc(pass.resolve(target.color), loadOp = LoadOp.Load),
            ),
            width = target.desc.width,
            height = target.desc.height,
            debugName = "mymod-overlay",
        )
        pass.commands.renderPass(renderPass) { encoder ->
            encoder.setViewport(0f, 0f, target.desc.width.toFloat(), target.desc.height.toFloat())
            encoder.setVertexBuffer(vertexSlice.buffer, strideBytes = 20, offsetBytes = vertexSlice.offsetBytes)
            encoder.setPipeline(pipeline)
            encoder.draw(vertices.size / 20)
        }
    }
}
```

During the game's render loop, submit the anchor payload:

```kotlin
if (Kit.anchors.isCapturing) {
    Kit.anchors.submit(overlayAnchor, packedVertices)
}
```

## Implementing a Backend

Backends implement `gg.sona.kit.spi.KitBackend` and either call `Kit.register(backend)` at startup or publish a `META-INF/services/gg.sona.kit.spi.KitBackend` service file.

## Building

```bash
./gradlew build
./gradlew publishToMavenLocal
```

## License

Apache-2.0. Copyright 2026 Sona Interactive, Inc.
