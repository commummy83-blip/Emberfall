package com.example.game.combat

import androidx.compose.ui.graphics.Color
import com.example.game.audio.GameAudioEngine
import com.example.game.engine.GameWorld
import com.example.game.engine.ParticleSystem
import com.example.game.engine.Vector3
import com.example.game.model.WorldRegion
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Bloodstain(
    val pos: Vector3,
    val soulsAmount: Int,
    val region: WorldRegion
)

class EnemyManager(
    private val audio: GameAudioEngine,
    private val particles: ParticleSystem
) {
    val enemies = mutableListOf<EnemyEntity>()
    var currentBloodstain: Bloodstain? = null
    var bossDefeated: Boolean = false
    var onBossDefeatedCallback: (() -> Unit)? = null

    fun spawnEnemiesForRegion(region: WorldRegion) {
        enemies.clear()
        when (region) {
            WorldRegion.ASHEN_COURTYARD -> {
                enemies.add(
                    EnemyEntity(
                        id = "hollow_1",
                        type = EnemyType.HOLLOW_SOLDIER,
                        pos = Vector3(-180f, -280f, 0f)
                    )
                )
                enemies.add(
                    EnemyEntity(
                        id = "hollow_2",
                        type = EnemyType.HOLLOW_SOLDIER,
                        pos = Vector3(220f, -260f, 0f)
                    )
                )
                enemies.add(
                    EnemyEntity(
                        id = "stalker_courtyard",
                        type = EnemyType.CRYPT_STALKER,
                        pos = Vector3(0f, -420f, 0f)
                    )
                )
            }

            WorldRegion.SUNKEN_CRYPTS -> {
                enemies.add(
                    EnemyEntity(
                        id = "stalker_crypt_1",
                        type = EnemyType.CRYPT_STALKER,
                        pos = Vector3(-200f, 20f, 0f)
                    )
                )
                enemies.add(
                    EnemyEntity(
                        id = "stalker_crypt_2",
                        type = EnemyType.CRYPT_STALKER,
                        pos = Vector3(200f, -60f, 0f)
                    )
                )
                enemies.add(
                    EnemyEntity(
                        id = "iron_warden_crypt",
                        type = EnemyType.IRON_WARDEN,
                        pos = Vector3(0f, -280f, 0f)
                    )
                )
            }

            WorldRegion.THRONE_OF_CINDERS -> {
                if (!bossDefeated) {
                    enemies.add(
                        EnemyEntity(
                            id = "boss_malakor",
                            type = EnemyType.BOSS_MALAKOR,
                            pos = Vector3(0f, -120f, 0f)
                        )
                    )
                }
            }
        }
    }

    fun update(
        dt: Float,
        player: PlayerCombat,
        world: GameWorld,
        onSoulsEarned: (Int) -> Unit
    ) {
        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val enemy = iter.next()
            if (enemy.state == EnemyState.DEAD) {
                iter.remove()
                continue
            }

            enemy.stateTimer += dt
            if (enemy.attackCooldown > 0f) {
                enemy.attackCooldown -= dt
            }

            val distToPlayer = enemy.pos.distanceTo2D(player.pos)
            val angleToPlayer = atan2(player.pos.y - enemy.pos.y, player.pos.x - enemy.pos.x)

            // Boss phase 2 transition check
            if (enemy.type.isBoss && enemy.bossPhase == 1 && enemy.currentHp < enemy.type.maxHp * 0.5f) {
                enemy.bossPhase = 2
                audio.playBossRoar()
                particles.spawnEmbers(enemy.pos, count = 35, color = Color(0xFFFF3300))
            }

            when (enemy.state) {
                EnemyState.IDLE, EnemyState.PATROL -> {
                    val aggroRadius = if (enemy.type.isBoss) 600f else 240f
                    if (player.isAlive && distToPlayer <= aggroRadius) {
                        enemy.state = EnemyState.CHASE
                        enemy.stateTimer = 0f
                        if (enemy.type.isBoss) audio.playBossRoar()
                    }
                }

                EnemyState.CHASE -> {
                    if (!player.isAlive) {
                        enemy.state = EnemyState.IDLE
                    } else {
                        enemy.facingAngle = angleToPlayer
                        val attackRange = when (enemy.type) {
                            EnemyType.BOSS_MALAKOR -> 90f
                            EnemyType.IRON_WARDEN -> 64f
                            else -> 48f
                        }

                        if (distToPlayer <= attackRange && enemy.attackCooldown <= 0f) {
                            // Begin attack windup
                            enemy.state = EnemyState.ATTACK_WINDUP
                            enemy.stateTimer = 0f
                            chooseAttack(enemy)
                        } else {
                            // Move toward player
                            val speed = if (enemy.bossPhase == 2) enemy.type.speed * 1.35f else enemy.type.speed
                            val moveDir = Vector3(cos(angleToPlayer) * speed * dt, sin(angleToPlayer) * speed * dt, 0f)
                            enemy.pos = world.resolveCollision(enemy.pos + moveDir, 22f)
                        }
                    }
                }

                EnemyState.ATTACK_WINDUP -> {
                    val windupDuration = when (enemy.type) {
                        EnemyType.BOSS_MALAKOR -> if (enemy.bossPhase == 2) 0.55f else 0.75f
                        EnemyType.IRON_WARDEN -> 0.85f
                        EnemyType.CRYPT_STALKER -> 0.42f
                        EnemyType.HOLLOW_SOLDIER -> 0.52f
                    }
                    enemy.telegraphProgress = (enemy.stateTimer / windupDuration).coerceIn(0f, 1f)

                    if (enemy.stateTimer >= windupDuration) {
                        enemy.state = EnemyState.ATTACK_ACTIVE
                        enemy.stateTimer = 0f
                        executeAttackSound(enemy)
                    }
                }

                EnemyState.ATTACK_ACTIVE -> {
                    val activeDuration = 0.22f
                    if (enemy.stateTimer <= 0.08f) {
                        checkHitOnPlayer(enemy, player, world)
                    }

                    if (enemy.stateTimer >= activeDuration) {
                        enemy.state = EnemyState.ATTACK_RECOVERY
                        enemy.stateTimer = 0f
                        enemy.telegraphProgress = 0f
                    }
                }

                EnemyState.ATTACK_RECOVERY -> {
                    val recoveryDuration = when (enemy.type) {
                        EnemyType.BOSS_MALAKOR -> if (enemy.bossPhase == 2) 0.5f else 0.8f
                        EnemyType.IRON_WARDEN -> 0.9f
                        EnemyType.CRYPT_STALKER -> 0.4f
                        EnemyType.HOLLOW_SOLDIER -> 0.6f
                    }

                    if (enemy.stateTimer >= recoveryDuration) {
                        enemy.state = EnemyState.CHASE
                        enemy.stateTimer = 0f
                        enemy.attackCooldown = Random.nextFloat() * 0.6f + 0.3f
                    }
                }

                EnemyState.STAGGERED -> {
                    if (enemy.stateTimer >= 1.6f) {
                        enemy.state = EnemyState.CHASE
                        enemy.stateTimer = 0f
                        enemy.poise = enemy.maxPoise
                    }
                }

                EnemyState.DYING -> {
                    if (enemy.stateTimer >= 1.0f) {
                        enemy.state = EnemyState.DEAD
                    }
                }

                EnemyState.DEAD -> {}
            }

            // Boss atmospheric aura particles
            if (enemy.type.isBoss && enemy.isAlive && Math.random() < 0.4) {
                val color = if (enemy.bossPhase == 2) Color(0xFFFF2200) else Color(0xFFFF7700)
                particles.spawnEmbers(enemy.pos, count = 2, color = color)
            }
        }

        // Process Player Attack Hitbox against enemies
        val playerHitbox = player.getActiveAttackHitbox()
        if (playerHitbox != null) {
            for (enemy in enemies) {
                if (!enemy.isAlive) continue
                val dist = enemy.pos.distanceTo2D(playerHitbox.center)
                if (dist <= playerHitbox.radius) {
                    // Deal damage to enemy
                    val isCrit = enemy.isStaggered || playerHitbox.isCritical
                    val finalDamage = if (isCrit) playerHitbox.damage * 1.8f else playerHitbox.damage
                    enemy.currentHp = (enemy.currentHp - finalDamage).coerceAtLeast(0f)
                    enemy.poise -= playerHitbox.poiseDamage

                    audio.playHitImpact()
                    particles.spawnBlood(enemy.pos, player.facingAngle)
                    particles.spawnDamageNumber(
                        enemy.pos,
                        finalDamage.toInt(),
                        if (isCrit) Color(0xFFFFD700) else Color.White,
                        isCritical = isCrit
                    )

                    if (enemy.currentHp <= 0f) {
                        enemy.state = EnemyState.DYING
                        enemy.stateTimer = 0f
                        onSoulsEarned(enemy.type.soulsReward)
                        particles.spawnDamageNumber(
                            enemy.pos,
                            enemy.type.soulsReward,
                            Color(0xFFFFB703)
                        )
                        if (enemy.type.isBoss) {
                            bossDefeated = true
                            audio.playVictory()
                            onBossDefeatedCallback?.invoke()
                        }
                    } else if (enemy.poise <= 0f && enemy.state != EnemyState.STAGGERED) {
                        enemy.state = EnemyState.STAGGERED
                        enemy.stateTimer = 0f
                        audio.playParrySuccess()
                        particles.spawnParrySparks(enemy.pos)
                    }
                }
            }
        }
    }

    private fun chooseAttack(enemy: EnemyEntity) {
        if (enemy.type.isBoss) {
            val attacks = if (enemy.bossPhase == 2) {
                listOf("Flame Cleave", "Ash Nova", "Infernal Leap", "Fury Storm")
            } else {
                listOf("Ashen Cleave", "Cinder Slam", "Molten Thrust")
            }
            enemy.telegraphedAttackName = attacks.random()
        } else if (enemy.type == EnemyType.IRON_WARDEN) {
            enemy.telegraphedAttackName = "Overhead Smash"
        } else {
            enemy.telegraphedAttackName = "Strike"
        }
    }

    private fun executeAttackSound(enemy: EnemyEntity) {
        if (enemy.type.isBoss) {
            audio.playHeavyAttack()
        } else if (enemy.type == EnemyType.IRON_WARDEN) {
            audio.playHeavyAttack()
        } else {
            audio.playLightAttack()
        }
    }

    private fun checkHitOnPlayer(enemy: EnemyEntity, player: PlayerCombat, world: GameWorld) {
        val reach = when (enemy.type) {
            EnemyType.BOSS_MALAKOR -> 110f
            EnemyType.IRON_WARDEN -> 75f
            else -> 55f
        }
        val dist = enemy.pos.distanceTo2D(player.pos)
        if (dist <= reach) {
            val (dmg, poiseDmg) = when (enemy.type) {
                EnemyType.BOSS_MALAKOR -> if (enemy.bossPhase == 2) Pair(58f, 50f) else Pair(44f, 40f)
                EnemyType.IRON_WARDEN -> Pair(38f, 35f)
                EnemyType.CRYPT_STALKER -> Pair(26f, 18f)
                EnemyType.HOLLOW_SOLDIER -> Pair(20f, 16f)
            }

            val wasDamageDealt = player.takeDamage(
                rawDamage = dmg,
                rawPoiseDamage = poiseDmg,
                attackerPos = enemy.pos,
                audio = audio,
                particles = particles
            )

            // If player was in parry window, enemy gets staggered!
            if (player.action == PlayerAction.PARRY_ACTIVE) {
                enemy.state = EnemyState.STAGGERED
                enemy.stateTimer = 0f
                enemy.poise = 0f
            }
        }
    }

    fun onPlayerDied(playerPos: Vector3, currentSouls: Int, region: WorldRegion) {
        if (currentSouls > 0) {
            currentBloodstain = Bloodstain(
                pos = Vector3(playerPos.x, playerPos.y, playerPos.z),
                soulsAmount = currentSouls,
                region = region
            )
        }
    }

    fun reclaimBloodstain(playerPos: Vector3, region: WorldRegion): Int? {
        val bs = currentBloodstain ?: return null
        if (bs.region == region && bs.pos.distanceTo2D(playerPos) <= 50f) {
            val souls = bs.soulsAmount
            currentBloodstain = null
            audio.playLevelUp()
            particles.spawnEmbers(playerPos, count = 25, color = Color(0xFFFFD700))
            return souls
        }
        return null
    }
}
