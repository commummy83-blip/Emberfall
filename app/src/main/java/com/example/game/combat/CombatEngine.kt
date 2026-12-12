package com.example.game.combat

import androidx.compose.ui.graphics.Color
import com.example.game.audio.GameAudioEngine
import com.example.game.engine.ParticleSystem
import com.example.game.engine.Vector3
import com.example.game.model.CharacterStats
import com.example.game.model.PlayerEquipment
import com.example.game.model.RollTier
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class PlayerAction {
    IDLE,
    RUNNING,
    ATTACK_LIGHT_1,
    ATTACK_LIGHT_2,
    ATTACK_LIGHT_3,
    ATTACK_HEAVY_WINDUP,
    ATTACK_HEAVY_STRIKE,
    DODGE_ROLL,
    BLOCKING,
    PARRY_START,
    PARRY_ACTIVE,
    STAGGERED,
    DRINK_FLASK,
    DEAD
}

data class AttackHitbox(
    val center: Vector3,
    val radius: Float,
    val damage: Float,
    val poiseDamage: Float,
    val isCritical: Boolean = false,
    val isHeavy: Boolean = false
)

enum class EnemyType(
    val displayName: String,
    val maxHp: Float,
    val speed: Float,
    val soulsReward: Int,
    val isBoss: Boolean = false
) {
    HOLLOW_SOLDIER("Hollow Footman", 95f, 48f, 65),
    CRYPT_STALKER("Crypt Stalker", 130f, 65f, 120),
    IRON_WARDEN("Ironbound Warden", 320f, 34f, 380),
    BOSS_MALAKOR("Malakor, The Ashbound Tyrant", 1350f, 42f, 3200, isBoss = true)
}

enum class EnemyState {
    IDLE,
    PATROL,
    CHASE,
    ATTACK_WINDUP,
    ATTACK_ACTIVE,
    ATTACK_RECOVERY,
    STAGGERED,
    DYING,
    DEAD
}

data class EnemyEntity(
    val id: String,
    val type: EnemyType,
    var pos: Vector3,
    var facingAngle: Float = 0f,
    var currentHp: Float = type.maxHp,
    var poise: Float = if (type.isBoss) 120f else 40f,
    val maxPoise: Float = if (type.isBoss) 120f else 40f,
    var state: EnemyState = EnemyState.IDLE,
    var stateTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var isBlocking: Boolean = false,
    var bossPhase: Int = 1,
    var telegraphedAttackName: String = "",
    var telegraphProgress: Float = 0f, // 0 to 1 for danger indicator
    val spawnOrigin: Vector3 = Vector3(pos.x, pos.y, pos.z)
) {
    val isAlive: Boolean get() = currentHp > 0f && state != EnemyState.DEAD
    val isStaggered: Boolean get() = state == EnemyState.STAGGERED
}

class PlayerCombat(
    var stats: CharacterStats,
    var equipment: PlayerEquipment
) {
    var pos = Vector3(0f, 0f, 0f)
    var vel = Vector3(0f, 0f, 0f)
    var facingAngle: Float = -PI.toFloat() / 2f
    var action: PlayerAction = PlayerAction.IDLE
    var actionTimer: Float = 0f

    var currentHp: Float = stats.maxHealth
    var currentStamina: Float = stats.maxStamina
    var currentPoise: Float = stats.maxPoise

    var staminaRegenDelay: Float = 0f
    var isInvulnerable: Boolean = false
    var fireBuffTimer: Float = 0f

    var lockedTargetId: String? = null
    var comboStep: Int = 0
    var comboWindowTimer: Float = 0f

    val isAlive: Boolean get() = currentHp > 0f && action != PlayerAction.DEAD
    val isAttacking: Boolean get() = action in listOf(
        PlayerAction.ATTACK_LIGHT_1,
        PlayerAction.ATTACK_LIGHT_2,
        PlayerAction.ATTACK_LIGHT_3,
        PlayerAction.ATTACK_HEAVY_WINDUP,
        PlayerAction.ATTACK_HEAVY_STRIKE
    )
    val isRolling: Boolean get() = action == PlayerAction.DODGE_ROLL
    val isBlocking: Boolean get() = action == PlayerAction.BLOCKING

    fun performLightAttack(audio: GameAudioEngine): Boolean {
        if (!isAlive || isRolling || isAttacking && actionTimer < 0.16f || action == PlayerAction.STAGGERED) return false
        val cost = equipment.weapon.staminaCostLight
        if (currentStamina < cost * 0.7f) return false

        currentStamina = (currentStamina - cost).coerceAtLeast(0f)
        staminaRegenDelay = 0.55f

        comboStep = if (comboWindowTimer > 0f) (comboStep % 3) + 1 else 1
        action = when (comboStep) {
            1 -> PlayerAction.ATTACK_LIGHT_1
            2 -> PlayerAction.ATTACK_LIGHT_2
            else -> PlayerAction.ATTACK_LIGHT_3
        }
        actionTimer = 0f
        audio.playLightAttack()
        return true
    }

    fun performHeavyAttack(audio: GameAudioEngine): Boolean {
        if (!isAlive || isRolling || isAttacking || action == PlayerAction.STAGGERED) return false
        val cost = equipment.weapon.staminaCostHeavy
        if (currentStamina < cost) return false

        currentStamina = (currentStamina - cost).coerceAtLeast(0f)
        staminaRegenDelay = 0.75f
        action = PlayerAction.ATTACK_HEAVY_WINDUP
        actionTimer = 0f
        return true
    }

    fun performDodge(inputDir: Vector3?, audio: GameAudioEngine): Boolean {
        if (!isAlive || isRolling || action == PlayerAction.STAGGERED) return false
        val rollTier = equipment.getRollTier(stats.equipLoadMax)
        if (currentStamina < rollTier.staminaCost) return false

        currentStamina = (currentStamina - rollTier.staminaCost).coerceAtLeast(0f)
        staminaRegenDelay = 0.65f
        action = PlayerAction.DODGE_ROLL
        actionTimer = 0f
        isInvulnerable = true

        val rollAngle = if (inputDir != null && inputDir.length2D() > 0.1f) {
            atan2(inputDir.y, inputDir.x)
        } else {
            facingAngle
        }
        facingAngle = rollAngle
        val rollSpeed = when (rollTier) {
            RollTier.FAST -> 220f
            RollTier.MEDIUM -> 180f
            RollTier.HEAVY_FAT -> 130f
        }
        vel = Vector3(cos(rollAngle) * rollSpeed, sin(rollAngle) * rollSpeed, 0f)
        audio.playDodge()
        return true
    }

    fun startBlock(): Boolean {
        if (!isAlive || isRolling || isAttacking || action == PlayerAction.STAGGERED) return false
        action = PlayerAction.BLOCKING
        return true
    }

    fun stopBlock() {
        if (action == PlayerAction.BLOCKING) {
            action = PlayerAction.IDLE
        }
    }

    fun performParry(audio: GameAudioEngine): Boolean {
        if (!isAlive || isRolling || isAttacking || !equipment.shield.canParry || action == PlayerAction.STAGGERED) return false
        if (currentStamina < 20f) return false
        currentStamina -= 20f
        action = PlayerAction.PARRY_START
        actionTimer = 0f
        return true
    }

    fun drinkFlask(audio: GameAudioEngine): Boolean {
        if (!isAlive || isRolling || isAttacking || action == PlayerAction.STAGGERED) return false
        if (equipment.crimsonFlasks <= 0 || currentHp >= stats.maxHealth) return false

        equipment = equipment.copy(crimsonFlasks = equipment.crimsonFlasks - 1)
        action = PlayerAction.DRINK_FLASK
        actionTimer = 0f
        audio.playFlaskDrink()
        return true
    }

    fun applyFireResin(): Boolean {
        if (!isAlive || equipment.fireResins <= 0) return false
        equipment = equipment.copy(fireResins = equipment.fireResins - 1)
        fireBuffTimer = 25f
        return true
    }

    fun takeDamage(
        rawDamage: Float,
        rawPoiseDamage: Float,
        attackerPos: Vector3,
        audio: GameAudioEngine,
        particles: ParticleSystem
    ): Boolean {
        if (!isAlive || isInvulnerable) return false

        // Check if blocking from front
        val angleToAttacker = atan2(attackerPos.y - pos.y, attackerPos.x - pos.x)
        val angleDiff = abs(angleToAttacker - facingAngle).let { if (it > PI) (2 * PI - it).toFloat() else it }
        val isFacingAttacker = angleDiff < 1.4f // ~80 degrees

        if (action == PlayerAction.PARRY_ACTIVE && isFacingAttacker) {
            // Deflected by parry!
            audio.playParrySuccess()
            particles.spawnParrySparks(pos)
            return false // No damage taken, caller staggers attacker
        }

        if (action == PlayerAction.BLOCKING && isFacingAttacker) {
            val shield = equipment.shield
            val staminaCost = rawPoiseDamage * (1f - shield.stability / 100f) * 1.5f
            if (currentStamina >= staminaCost) {
                currentStamina -= staminaCost
                staminaRegenDelay = 0.8f
                val mitigatedDamage = rawDamage * (1f - shield.physicalAbsorption)
                currentHp = (currentHp - mitigatedDamage).coerceAtLeast(0f)
                audio.playBlock()
                particles.spawnParrySparks(pos, count = 8)
                particles.spawnDamageNumber(pos, mitigatedDamage.toInt(), Color.LightGray)
                if (currentHp <= 0f) die(audio)
                return true
            } else {
                // Guard broken! Staggered!
                currentStamina = 0f
                action = PlayerAction.STAGGERED
                actionTimer = 0f
                audio.playHitImpact()
                particles.spawnDamageNumber(pos, (rawDamage * 0.8f).toInt(), Color.Yellow)
                currentHp = (currentHp - rawDamage * 0.8f).coerceAtLeast(0f)
                if (currentHp <= 0f) die(audio)
                return true
            }
        }

        // Direct hit
        val armorDefense = equipment.armor.defense
        val damage = (rawDamage - armorDefense * 0.35f).coerceAtLeast(8f)
        currentHp = (currentHp - damage).coerceAtLeast(0f)
        currentPoise -= rawPoiseDamage
        audio.playHitImpact()
        particles.spawnBlood(pos, angleToAttacker)
        particles.spawnDamageNumber(pos, damage.toInt(), Color(0xFFFF4444))

        if (currentHp <= 0f) {
            die(audio)
        } else if (currentPoise <= 0f) {
            action = PlayerAction.STAGGERED
            actionTimer = 0f
            currentPoise = stats.maxPoise
        }
        return true
    }

    private fun die(audio: GameAudioEngine) {
        action = PlayerAction.DEAD
        actionTimer = 0f
        audio.playDeath()
    }

    fun update(dt: Float, particles: ParticleSystem, audio: GameAudioEngine) {
        if (fireBuffTimer > 0f) {
            fireBuffTimer -= dt
            if (fireBuffTimer > 0f && Math.random() < 0.25) {
                particles.spawnEmbers(pos, count = 1, color = Color(0xFFFF6600))
            }
        }

        // Stamina regeneration
        if (staminaRegenDelay > 0f) {
            staminaRegenDelay -= dt
        } else if (action != PlayerAction.DEAD) {
            val talismanBonus = if (equipment.talisman?.effect == com.example.game.model.TalismanEffect.STAMINA_REGEN) 1.25f else 1.0f
            val regenRate = if (isBlocking) 15f else 42f
            currentStamina = (currentStamina + regenRate * talismanBonus * dt).coerceAtMost(stats.maxStamina)
        }

        // Poise recovery
        if (currentPoise < stats.maxPoise && action != PlayerAction.STAGGERED) {
            currentPoise = (currentPoise + 18f * dt).coerceAtMost(stats.maxPoise)
        }

        // Combo timer
        if (comboWindowTimer > 0f) {
            comboWindowTimer -= dt
            if (comboWindowTimer <= 0f) comboStep = 0
        }

        actionTimer += dt

        // Action State Machine Updates
        when (action) {
            PlayerAction.DODGE_ROLL -> {
                val rollTier = equipment.getRollTier(stats.equipLoadMax)
                isInvulnerable = actionTimer <= rollTier.iFramesSeconds
                if (actionTimer < rollTier.durationSeconds) {
                    pos.x += vel.x * dt
                    pos.y += vel.y * dt
                    if (Math.random() < 0.3) particles.spawnDodgeDust(pos, count = 2)
                } else {
                    isInvulnerable = false
                    action = PlayerAction.IDLE
                    vel = Vector3(0f, 0f, 0f)
                }
            }

            PlayerAction.ATTACK_LIGHT_1, PlayerAction.ATTACK_LIGHT_2, PlayerAction.ATTACK_LIGHT_3 -> {
                if (actionTimer > 0.32f) {
                    action = PlayerAction.IDLE
                    comboWindowTimer = 0.45f
                }
            }

            PlayerAction.ATTACK_HEAVY_WINDUP -> {
                if (actionTimer > 0.38f) {
                    action = PlayerAction.ATTACK_HEAVY_STRIKE
                    actionTimer = 0f
                    audio.playHeavyAttack()
                }
            }

            PlayerAction.ATTACK_HEAVY_STRIKE -> {
                if (actionTimer > 0.36f) {
                    action = PlayerAction.IDLE
                }
            }

            PlayerAction.PARRY_START -> {
                if (actionTimer > 0.08f) {
                    action = PlayerAction.PARRY_ACTIVE
                    actionTimer = 0f
                }
            }

            PlayerAction.PARRY_ACTIVE -> {
                if (actionTimer > 0.22f) {
                    action = PlayerAction.IDLE
                }
            }

            PlayerAction.DRINK_FLASK -> {
                if (actionTimer >= 0.55f) {
                    val healAmount = stats.maxHealth * 0.52f
                    currentHp = (currentHp + healAmount).coerceAtMost(stats.maxHealth)
                    particles.spawnDamageNumber(pos, healAmount.toInt(), Color(0xFF22C55E))
                    particles.spawnEmbers(pos, count = 10, color = Color(0xFF10B981))
                    action = PlayerAction.IDLE
                }
            }

            PlayerAction.STAGGERED -> {
                if (actionTimer > 0.95f) {
                    action = PlayerAction.IDLE
                }
            }

            else -> {}
        }
    }

    fun getActiveAttackHitbox(): AttackHitbox? {
        if (!isAttacking) return null
        val weapon = equipment.weapon
        val isFire = fireBuffTimer > 0f
        val isCrit = equipment.talisman?.effect == com.example.game.model.TalismanEffect.DAMAGE_BOOST

        val reach = when (weapon.type) {
            com.example.game.model.WeaponType.GREATSWORD -> 58f
            com.example.game.model.WeaponType.HALBERD -> 66f
            com.example.game.model.WeaponType.RAPIER -> 46f
            else -> 48f
        }

        val hitCenter = Vector3(
            pos.x + cos(facingAngle) * (reach * 0.7f),
            pos.y + sin(facingAngle) * (reach * 0.7f),
            pos.z
        )

        return when (action) {
            PlayerAction.ATTACK_LIGHT_1, PlayerAction.ATTACK_LIGHT_2, PlayerAction.ATTACK_LIGHT_3 -> {
                if (actionTimer in 0.08f..0.24f) {
                    val dmg = weapon.calculateDamage(stats.strength, stats.dexterity, isFire)
                    AttackHitbox(hitCenter, reach, dmg, weapon.poiseDamage, isCrit, isHeavy = false)
                } else null
            }
            PlayerAction.ATTACK_HEAVY_STRIKE -> {
                if (actionTimer in 0.04f..0.22f) {
                    val dmg = weapon.calculateDamage(stats.strength, stats.dexterity, isFire) * 1.65f
                    AttackHitbox(hitCenter, reach * 1.15f, dmg, weapon.poiseDamage * 2.2f, isCrit, isHeavy = true)
                } else null
            }
            else -> null
        }
    }
}
