package com.example.game.engine

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 3D math and vector helpers for isometric/2.5D game physics and rendering.
 */
data class Vector3(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f
) {
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun length2D(): Float = sqrt(x * x + y * y)

    fun distanceTo2D(other: Vector3): Float {
        val dx = x - other.x
        val dy = y - other.y
        return sqrt(dx * dx + dy * dy)
    }

    fun normalized2D(): Vector3 {
        val len = length2D()
        return if (len > 0.0001f) Vector3(x / len, y / len, z) else Vector3(0f, 0f, z)
    }

    fun angleTo(other: Vector3): Float {
        return atan2(other.y - y, other.x - x)
    }

    operator fun plus(other: Vector3) = Vector3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vector3) = Vector3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vector3(x * scalar, y * scalar, z * scalar)
}

data class ScreenPoint(val x: Float, val y: Float)

object ProjectionHelper {
    const val TILT_FACTOR = 0.72f // 3D tilt compression on Y axis

    fun worldToScreen(
        worldPos: Vector3,
        cameraPos: Vector3,
        screenWidth: Float,
        screenHeight: Float,
        zoom: Float = 1.0f
    ): ScreenPoint {
        val relX = worldPos.x - cameraPos.x
        val relY = worldPos.y - cameraPos.y
        val relZ = worldPos.z - cameraPos.z

        val screenX = screenWidth / 2f + relX * zoom
        val screenY = screenHeight / 2f + (relY * TILT_FACTOR - relZ) * zoom
        return ScreenPoint(screenX, screenY)
    }
}
