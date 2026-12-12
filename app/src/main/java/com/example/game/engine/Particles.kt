package com.example.game.engine

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleType {
    EMBER,
    SPARK,
    BLOOD,
    DUST,
    FIRE_TRAIL,
    GOLD_AURA
}

data class Particle(
    var pos: Vector3,
    var vel: Vector3,
    val color: Color,
    val size: Float,
    val maxLife: Float,
    var life: Float = 0f,
    val type: ParticleType = ParticleType.EMBER
) {
    val progress: Float get() = (life / maxLife).coerceIn(0f, 1f)
    val alpha: Float get() = 1f - progress
    val isDead: Boolean get() = life >= maxLife
}

data class FloatingDamageNumber(
    val id: Long,
    var pos: Vector3,
    val text: String,
    val color: Color,
    val isCritical: Boolean,
    val maxLife: Float = 1.0f,
    var life: Float = 0f
) {
    val alpha: Float get() = (1f - (life / maxLife)).coerceIn(0f, 1f)
    val isDead: Boolean get() = life >= maxLife
}

class ParticleSystem {
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingDamageNumber>()
    private var textIdCounter = 0L

    fun spawnEmbers(origin: Vector3, count: Int = 3, color: Color = Color(0xFFFF9500)) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 6.283f
            val speed = Random.nextFloat() * 20f + 10f
            val vz = Random.nextFloat() * 40f + 30f
            particles.add(
                Particle(
                    pos = Vector3(origin.x + (Random.nextFloat() * 16f - 8f), origin.y + (Random.nextFloat() * 16f - 8f), origin.z),
                    vel = Vector3(cos(angle) * speed, sin(angle) * speed, vz),
                    color = color,
                    size = Random.nextFloat() * 4f + 2f,
                    maxLife = Random.nextFloat() * 0.8f + 0.6f,
                    type = ParticleType.EMBER
                )
            )
        }
    }

    fun spawnBlood(origin: Vector3, dirAngle: Float, count: Int = 12) {
        for (i in 0 until count) {
            val spread = (Random.nextFloat() - 0.5f) * 1.6f
            val speed = Random.nextFloat() * 120f + 50f
            val angle = dirAngle + spread
            particles.add(
                Particle(
                    pos = Vector3(origin.x, origin.y, origin.z + 20f),
                    vel = Vector3(cos(angle) * speed, sin(angle) * speed, Random.nextFloat() * 30f + 10f),
                    color = Color(0xFF990000),
                    size = Random.nextFloat() * 5f + 3f,
                    maxLife = 0.45f,
                    type = ParticleType.BLOOD
                )
            )
        }
    }

    fun spawnParrySparks(origin: Vector3, count: Int = 18) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 6.283f
            val speed = Random.nextFloat() * 220f + 80f
            particles.add(
                Particle(
                    pos = Vector3(origin.x, origin.y, origin.z + 25f),
                    vel = Vector3(cos(angle) * speed, sin(angle) * speed, Random.nextFloat() * 80f - 20f),
                    color = if (Random.nextBoolean()) Color(0xFFFFE066) else Color(0xFFFFFFFF),
                    size = Random.nextFloat() * 4.5f + 2f,
                    maxLife = 0.35f,
                    type = ParticleType.SPARK
                )
            )
        }
    }

    fun spawnDodgeDust(origin: Vector3, count: Int = 6) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 6.283f
            val speed = Random.nextFloat() * 30f + 10f
            particles.add(
                Particle(
                    pos = Vector3(origin.x + Random.nextFloat() * 10f - 5f, origin.y + Random.nextFloat() * 10f - 5f, 2f),
                    vel = Vector3(cos(angle) * speed, sin(angle) * speed, 10f),
                    color = Color(0x66888077),
                    size = Random.nextFloat() * 8f + 5f,
                    maxLife = 0.4f,
                    type = ParticleType.DUST
                )
            )
        }
    }

    fun spawnDamageNumber(pos: Vector3, amount: Int, color: Color, isCritical: Boolean = false) {
        val text = if (isCritical) "$amount CRIT!" else "$amount"
        floatingTexts.add(
            FloatingDamageNumber(
                id = ++textIdCounter,
                pos = Vector3(pos.x + Random.nextFloat() * 12f - 6f, pos.y, pos.z + 35f),
                text = text,
                color = color,
                isCritical = isCritical
            )
        )
    }

    fun update(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life += dt
            if (p.isDead) {
                pIter.remove()
            } else {
                p.pos.x += p.vel.x * dt
                p.pos.y += p.vel.y * dt
                p.pos.z += p.vel.z * dt
                if (p.type == ParticleType.BLOOD || p.type == ParticleType.DUST) {
                    p.vel.z -= 180f * dt // gravity
                }
            }
        }

        val tIter = floatingTexts.iterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            t.life += dt
            if (t.isDead) {
                tIter.remove()
            } else {
                t.pos.z += 40f * dt // float upward
            }
        }
    }
}
