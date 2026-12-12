package com.example.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.GameAudioEngine
import com.example.game.combat.EnemyEntity
import com.example.game.combat.EnemyManager
import com.example.game.combat.PlayerAction
import com.example.game.combat.PlayerCombat
import com.example.game.engine.GameWorld
import com.example.game.engine.ParticleSystem
import com.example.game.engine.PropType
import com.example.game.engine.Vector3
import com.example.game.model.ArmorItem
import com.example.game.model.CharacterStats
import com.example.game.model.GameDatabase
import com.example.game.model.PlayerEquipment
import com.example.game.model.ShieldItem
import com.example.game.model.TalismanItem
import com.example.game.model.WeaponItem
import com.example.game.model.WorldRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2

class GameViewModel(application: Application) : AndroidViewModel(application) {
    val audio = GameAudioEngine(application)
    val particles = ParticleSystem()
    val enemyManager = EnemyManager(audio, particles)

    var currentRegion by mutableStateOf(WorldRegion.ASHEN_COURTYARD)
        private set

    var stats by mutableStateOf(CharacterStats())
        private set

    var equipment by mutableStateOf(
        PlayerEquipment(
            weapon = GameDatabase.STARTER_WEAPONS.first(),
            shield = GameDatabase.STARTER_SHIELDS.first(),
            armor = GameDatabase.STARTER_ARMORS[1] // Crested Knight Mail
        )
    )
        private set

    val player = PlayerCombat(stats, equipment)
    var world = GameWorld(currentRegion)
        private set

    var cameraPos by mutableStateOf(Vector3(0f, 0f, 0f))
        private set

    var gameTime by mutableFloatStateOf(0f)
        private set

    var interactPrompt by mutableStateOf<String?>(null)
        private set

    var currentNearbyProp by mutableStateOf<com.example.game.engine.WorldProp?>(null)
        private set

    // UI Dialog States
    var showBonfireDialog by mutableStateOf(false)
    var showInventoryDialog by mutableStateOf(false)
    var showProgressionScreen by mutableStateOf(false)
    var showNpcDialog by mutableStateOf(false)
    var showVictoryScreen by mutableStateOf(false)
    var isDead by mutableStateOf(false)
    var lostSoulsOnDeath by mutableIntStateOf(0)

    private var joystickInput = Vector3(0f, 0f, 0f)

    init {
        player.pos = Vector3(world.spawnPoint.x, world.spawnPoint.y, world.spawnPoint.z)
        cameraPos = Vector3(player.pos.x, player.pos.y, player.pos.z)
        enemyManager.spawnEnemiesForRegion(currentRegion)

        enemyManager.onBossDefeatedCallback = {
            showVictoryScreen = true
            stats = stats.copy(souls = stats.souls + 3200)
            player.stats = stats
        }

        startGameLoop()
    }

    private fun startGameLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            var lastTime = System.nanoTime()

            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastTime) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
                lastTime = now

                updateGame(dt)
                delay(16) // ~60fps target
            }
        }
    }

    private fun updateGame(dt: Float) {
        gameTime += dt

        if (!player.isAlive && !isDead) {
            isDead = true
            lostSoulsOnDeath = stats.souls
            enemyManager.onPlayerDied(player.pos, stats.souls, currentRegion)
            stats = stats.copy(souls = 0)
            player.stats = stats
        }

        if (player.isAlive) {
            // Apply Joystick Movement
            if (joystickInput.length2D() > 0.05f && !player.isRolling && !player.isAttacking && player.action != PlayerAction.STAGGERED) {
                val speed = if (player.isBlocking) 60f else 115f
                val inputAngle = atan2(joystickInput.y, joystickInput.x)

                // If not locked onto target, face movement direction
                if (player.lockedTargetId == null) {
                    player.facingAngle = inputAngle
                } else {
                    // Face locked target
                    val target = enemyManager.enemies.find { it.id == player.lockedTargetId && it.isAlive }
                    if (target != null) {
                        player.facingAngle = atan2(target.pos.y - player.pos.y, target.pos.x - player.pos.x)
                    } else {
                        player.lockedTargetId = null
                        player.facingAngle = inputAngle
                    }
                }

                val moveStep = Vector3(joystickInput.x * speed * dt, joystickInput.y * speed * dt, 0f)
                player.pos = world.resolveCollision(player.pos + moveStep, 18f)
            }
        }

        // Update Player Combat FSM
        player.update(dt, particles, audio)

        // Update Enemies AI
        enemyManager.update(dt, player, world) { earnedSouls ->
            stats = stats.copy(souls = stats.souls + earnedSouls)
            player.stats = stats
        }

        // Update Particles & Damage Numbers
        particles.update(dt)

        // Camera Smooth Follow
        val targetCamX = player.pos.x
        val targetCamY = player.pos.y
        cameraPos = Vector3(
            cameraPos.x + (targetCamX - cameraPos.x) * 0.12f,
            cameraPos.y + (targetCamY - cameraPos.y) * 0.12f,
            0f
        )

        // Check Interactions
        val bs = enemyManager.currentBloodstain
        if (bs != null && bs.region == currentRegion && bs.pos.distanceTo2D(player.pos) <= 50f) {
            interactPrompt = "Reclaim Lost Souls (+${bs.soulsAmount} Souls)"
            currentNearbyProp = null
        } else {
            val prop = world.getNearestInteractable(player.pos)
            currentNearbyProp = prop
            interactPrompt = prop?.label
        }
    }

    // --- User Input & Actions ---

    fun onJoystickMove(vec: Vector3) {
        joystickInput = vec
    }

    fun onLightAttack() {
        player.performLightAttack(audio)
    }

    fun onHeavyAttack() {
        player.performHeavyAttack(audio)
    }

    fun onDodge() {
        player.performDodge(joystickInput, audio)
    }

    fun onBlockStart() {
        player.startBlock()
    }

    fun onBlockEnd() {
        player.stopBlock()
    }

    fun onParry() {
        player.performParry(audio)
    }

    fun onFlask() {
        if (player.drinkFlask(audio)) {
            equipment = player.equipment
        }
    }

    fun onFireResin() {
        if (player.applyFireResin()) {
            equipment = player.equipment
            audio.playLightAttack()
        }
    }

    fun onLockOnToggle() {
        if (player.lockedTargetId != null) {
            player.lockedTargetId = null
        } else {
            val nearest = enemyManager.enemies.filter { it.isAlive }
                .minByOrNull { it.pos.distanceTo2D(player.pos) }
            if (nearest != null && nearest.pos.distanceTo2D(player.pos) <= 450f) {
                player.lockedTargetId = nearest.id
            }
        }
    }

    fun onInteract() {
        val bs = enemyManager.currentBloodstain
        if (bs != null && bs.region == currentRegion && bs.pos.distanceTo2D(player.pos) <= 50f) {
            val reclaimed = enemyManager.reclaimBloodstain(player.pos, currentRegion)
            if (reclaimed != null) {
                stats = stats.copy(souls = stats.souls + reclaimed)
                player.stats = stats
            }
            return
        }

        val prop = currentNearbyProp ?: return
        when (prop.type) {
            PropType.BONFIRE -> {
                showBonfireDialog = true
            }
            PropType.CHEST -> {
                if (!prop.isOpened) {
                    prop.isOpened = true
                    audio.playVictory()
                    if (prop.id == "chest_courtyard") {
                        equipment = equipment.copy(
                            titaniteShards = equipment.titaniteShards + 2
                        )
                        stats = stats.copy(souls = stats.souls + 400)
                        particles.spawnDamageNumber(player.pos, 400, com.example.ui.theme.EmberGold)
                    } else if (prop.id == "chest_crypt") {
                        equipment = equipment.copy(
                            titaniteShards = equipment.titaniteShards + 3
                        )
                        stats = stats.copy(souls = stats.souls + 800)
                        particles.spawnDamageNumber(player.pos, 800, com.example.ui.theme.EmberGold)
                    }
                    player.stats = stats
                    player.equipment = equipment
                }
            }
            PropType.NPC_KAELEN -> {
                showNpcDialog = true
            }
            PropType.GATE_PORTAL -> {
                prop.targetRegion?.let { travelToRegion(it) }
            }
            else -> {}
        }
    }

    fun onRestAtBonfire() {
        player.currentHp = stats.maxHealth
        player.currentStamina = stats.maxStamina
        player.currentPoise = stats.maxPoise
        equipment = equipment.copy(crimsonFlasks = equipment.maxCrimsonFlasks)
        player.equipment = equipment
        enemyManager.spawnEnemiesForRegion(currentRegion)
        audio.playBonfireLit()
        particles.spawnEmbers(player.pos, count = 25, color = com.example.ui.theme.EmberGlow)
    }

    fun onLevelUpStat(statName: String) {
        val cost = stats.soulsForNextLevel()
        if (stats.souls < cost) return

        val newSouls = stats.souls - cost
        stats = when (statName) {
            "vigor" -> stats.copy(level = stats.level + 1, souls = newSouls, vigor = stats.vigor + 1)
            "endurance" -> stats.copy(level = stats.level + 1, souls = newSouls, endurance = stats.endurance + 1)
            "strength" -> stats.copy(level = stats.level + 1, souls = newSouls, strength = stats.strength + 1)
            "dexterity" -> stats.copy(level = stats.level + 1, souls = newSouls, dexterity = stats.dexterity + 1)
            "arcane" -> stats.copy(level = stats.level + 1, souls = newSouls, arcane = stats.arcane + 1)
            else -> stats
        }
        player.stats = stats
        player.currentHp = stats.maxHealth
        player.currentStamina = stats.maxStamina
        audio.playLevelUp()
    }

    fun onConfirmStatAllocation(
        newVigor: Int,
        newEndurance: Int,
        newStrength: Int,
        newDexterity: Int,
        totalCost: Int
    ) {
        val totalLevelsGained = (newVigor - stats.vigor) +
                (newEndurance - stats.endurance) +
                (newStrength - stats.strength) +
                (newDexterity - stats.dexterity)

        if (stats.souls >= totalCost && totalLevelsGained > 0) {
            stats = stats.copy(
                level = stats.level + totalLevelsGained,
                souls = stats.souls - totalCost,
                vigor = newVigor,
                endurance = newEndurance,
                strength = newStrength,
                dexterity = newDexterity
            )
            player.stats = stats
            player.currentHp = stats.maxHealth
            player.currentStamina = stats.maxStamina
            player.currentPoise = stats.maxPoise
            audio.playLevelUp()
            particles.spawnEmbers(player.pos, count = 30, color = com.example.ui.theme.EmberGlow)
        }
    }

    fun travelToRegion(newRegion: WorldRegion) {
        currentRegion = newRegion
        world = GameWorld(newRegion)
        player.pos = Vector3(world.spawnPoint.x, world.spawnPoint.y, world.spawnPoint.z)
        cameraPos = Vector3(player.pos.x, player.pos.y, player.pos.z)
        enemyManager.spawnEnemiesForRegion(newRegion)
    }

    fun onEquipWeapon(weapon: WeaponItem) {
        equipment = equipment.copy(weapon = weapon)
        player.equipment = equipment
    }

    fun onEquipShield(shield: ShieldItem) {
        equipment = equipment.copy(shield = shield)
        player.equipment = equipment
    }

    fun onEquipArmor(armor: ArmorItem) {
        equipment = equipment.copy(armor = armor)
        player.equipment = equipment
    }

    fun onEquipTalisman(talisman: TalismanItem?) {
        equipment = equipment.copy(talisman = talisman)
        player.equipment = equipment
    }

    fun onUpgradeWeapon() {
        val weapon = equipment.weapon
        val costSouls = 300 * (weapon.upgradeLevel + 1)
        val costShards = 1 + weapon.upgradeLevel
        if (stats.souls >= costSouls && equipment.titaniteShards >= costShards) {
            stats = stats.copy(souls = stats.souls - costSouls)
            equipment = equipment.copy(
                weapon = weapon.copy(
                    upgradeLevel = weapon.upgradeLevel + 1,
                    baseDamage = weapon.baseDamage * 1.15f
                ),
                titaniteShards = equipment.titaniteShards - costShards
            )
            player.stats = stats
            player.equipment = equipment
            audio.playLevelUp()
        }
    }

    fun onRespawnAfterDeath() {
        isDead = false
        player.currentHp = stats.maxHealth
        player.currentStamina = stats.maxStamina
        player.currentPoise = stats.maxPoise
        player.action = PlayerAction.IDLE
        player.pos = Vector3(world.spawnPoint.x, world.spawnPoint.y, world.spawnPoint.z)
        cameraPos = Vector3(player.pos.x, player.pos.y, player.pos.z)
        equipment = equipment.copy(crimsonFlasks = equipment.maxCrimsonFlasks)
        player.equipment = equipment
        enemyManager.spawnEnemiesForRegion(currentRegion)
    }
}
