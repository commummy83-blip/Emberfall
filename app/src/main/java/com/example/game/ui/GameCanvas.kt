package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.combat.EnemyEntity
import com.example.game.combat.EnemyState
import com.example.game.combat.EnemyType
import com.example.game.combat.PlayerAction
import com.example.game.combat.PlayerCombat
import com.example.game.combat.Bloodstain
import com.example.game.engine.GameWorld
import com.example.game.engine.ParticleSystem
import com.example.game.engine.ProjectionHelper
import com.example.game.engine.PropType
import com.example.game.engine.ScreenPoint
import com.example.game.engine.Vector3
import com.example.game.model.WorldRegion
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameCanvas(
    player: PlayerCombat,
    world: GameWorld,
    enemies: List<EnemyEntity>,
    bloodstain: Bloodstain?,
    particles: ParticleSystem,
    cameraPos: Vector3,
    lockedTargetId: String?,
    gameTime: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val screenW = size.width
        val screenH = size.height

        // 1. Draw Ground & Floor Tiles
        drawWorldFloor(world.region, cameraPos, screenW, screenH, gameTime)

        // 2. Draw Bloodstain if present in current region
        if (bloodstain != null && bloodstain.region == world.region) {
            val sp = ProjectionHelper.worldToScreen(bloodstain.pos, cameraPos, screenW, screenH)
            val pulse = 1f + sin(gameTime * 4f) * 0.15f
            drawCircle(
                color = Color(0x66FFB703),
                radius = 28f * pulse,
                center = Offset(sp.x, sp.y)
            )
            drawCircle(
                color = EmberGlow,
                radius = 16f * pulse,
                center = Offset(sp.x, sp.y),
                style = Stroke(width = 3f)
            )
        }

        // 3. Collect and Depth-Sort All Renderable World Objects
        data class RenderableItem(val depth: Float, val draw: DrawScope.() -> Unit)
        val renderables = mutableListOf<RenderableItem>()

        // Walls
        for (wall in world.walls) {
            val depth = (wall.rect.bottom + wall.rect.top) * 0.5f
            renderables.add(RenderableItem(depth) {
                draw3DWall(wall.rect, wall.zHeight, cameraPos, screenW, screenH, world.region)
            })
        }

        // Props (Bonfires, Chests, Torches, Portals)
        for (prop in world.props) {
            renderables.add(RenderableItem(prop.pos.y) {
                drawProp(prop, cameraPos, screenW, screenH, gameTime)
            })
        }

        // Enemies
        for (enemy in enemies) {
            if (enemy.state == EnemyState.DEAD) continue
            val isLocked = enemy.id == lockedTargetId
            renderables.add(RenderableItem(enemy.pos.y) {
                drawEnemy(enemy, cameraPos, screenW, screenH, isLocked, gameTime)
            })
        }

        // Player
        renderables.add(RenderableItem(player.pos.y) {
            drawPlayer(player, cameraPos, screenW, screenH, gameTime)
        })

        // Sort by Y position for proper 3D isometric occlusion (Back to Front)
        renderables.sortBy { it.depth }
        for (item in renderables) {
            item.draw(this)
        }

        // 4. Draw Particles (Embers, Blood, Sparks, Dust)
        drawParticles(particles, cameraPos, screenW, screenH)

        // 5. Atmospheric Vignette & Dungeon Darkness
        drawAtmosphericLighting(player.pos, world.props, cameraPos, screenW, screenH, world.region, gameTime)

        // 6. Floating Damage Numbers
        drawDamageNumbers(particles, cameraPos, screenW, screenH)
    }
}

private fun DrawScope.drawWorldFloor(
    region: WorldRegion,
    camera: Vector3,
    screenW: Float,
    screenH: Float,
    time: Float
) {
    val (baseColor, gridColor) = when (region) {
        WorldRegion.ASHEN_COURTYARD -> Pair(Color(0xFF1E1A22), Color(0xFF28232F))
        WorldRegion.SUNKEN_CRYPTS -> Pair(Color(0xFF121920), Color(0xFF18222C))
        WorldRegion.THRONE_OF_CINDERS -> Pair(Color(0xFF1F0E0E), Color(0xFF321414))
    }

    drawRect(color = baseColor)

    // Isometric Paver Grid
    val tileSize = 70f
    val startX = ((camera.x - screenW / 2f) / tileSize).toInt() - 2
    val endX = ((camera.x + screenW / 2f) / tileSize).toInt() + 2
    val startY = ((camera.y - screenH / 2f) / tileSize).toInt() - 2
    val endY = ((camera.y + screenH / 2f) / tileSize).toInt() + 2

    for (gx in startX..endX) {
        for (gy in startY..endY) {
            val worldP = Vector3(gx * tileSize, gy * tileSize, 0f)
            val sp = ProjectionHelper.worldToScreen(worldP, camera, screenW, screenH)
            drawRect(
                color = gridColor,
                topLeft = Offset(sp.x, sp.y),
                size = Size(tileSize * 0.94f, tileSize * ProjectionHelper.TILT_FACTOR * 0.94f)
            )

            // Molten cracks in Throne of Cinders
            if (region == WorldRegion.THRONE_OF_CINDERS && (gx + gy) % 4 == 0) {
                val crackGlow = 0.4f + sin(time * 3f + gx) * 0.25f
                drawLine(
                    color = Color(0xFFFF5500).copy(alpha = crackGlow.coerceIn(0.1f, 0.8f)),
                    start = Offset(sp.x + 10f, sp.y + 8f),
                    end = Offset(sp.x + 35f, sp.y + 22f),
                    strokeWidth = 2f
                )
            }
        }
    }
}

private fun DrawScope.draw3DWall(
    rect: androidx.compose.ui.geometry.Rect,
    zHeight: Float,
    camera: Vector3,
    screenW: Float,
    screenH: Float,
    region: WorldRegion
) {
    val (wallFrontColor, wallTopColor) = when (region) {
        WorldRegion.ASHEN_COURTYARD -> Pair(Color(0xFF383242), Color(0xFF4C4459))
        WorldRegion.SUNKEN_CRYPTS -> Pair(Color(0xFF1E2833), Color(0xFF283645))
        WorldRegion.THRONE_OF_CINDERS -> Pair(Color(0xFF3D1A1A), Color(0xFF542525))
    }

    val p1 = ProjectionHelper.worldToScreen(Vector3(rect.left, rect.top, 0f), camera, screenW, screenH)
    val p2 = ProjectionHelper.worldToScreen(Vector3(rect.right, rect.top, 0f), camera, screenW, screenH)
    val p3 = ProjectionHelper.worldToScreen(Vector3(rect.right, rect.bottom, 0f), camera, screenW, screenH)
    val p4 = ProjectionHelper.worldToScreen(Vector3(rect.left, rect.bottom, 0f), camera, screenW, screenH)

    val h = zHeight

    // Front/Side extrusion
    val frontPath = Path().apply {
        moveTo(p4.x, p4.y)
        lineTo(p3.x, p3.y)
        lineTo(p3.x, p3.y - h)
        lineTo(p4.x, p4.y - h)
        close()
    }
    drawPath(frontPath, color = wallFrontColor)

    // Top face
    val topPath = Path().apply {
        moveTo(p1.x, p1.y - h)
        lineTo(p2.x, p2.y - h)
        lineTo(p3.x, p3.y - h)
        lineTo(p4.x, p4.y - h)
        close()
    }
    drawPath(topPath, color = wallTopColor)
    drawPath(topPath, color = Color(0x33000000), style = Stroke(width = 1.5f))
}

private fun DrawScope.drawProp(
    prop: com.example.game.engine.WorldProp,
    camera: Vector3,
    screenW: Float,
    screenH: Float,
    time: Float
) {
    val sp = ProjectionHelper.worldToScreen(prop.pos, camera, screenW, screenH)

    when (prop.type) {
        PropType.BONFIRE -> {
            // Bonfire base ashes
            drawCircle(
                color = Color(0xFF252028),
                radius = 24f,
                center = Offset(sp.x, sp.y)
            )
            // Glowing embers
            val flamePulse = 14f + sin(time * 12f) * 3f
            drawCircle(
                color = Color(0xFFFF5500),
                radius = flamePulse,
                center = Offset(sp.x, sp.y - 12f)
            )
            drawCircle(
                color = EmberGlow,
                radius = flamePulse * 0.6f,
                center = Offset(sp.x, sp.y - 14f)
            )

            // Coiled Bonfire Sword
            drawLine(
                color = Color(0xFFCCCCCC),
                start = Offset(sp.x, sp.y + 6f),
                end = Offset(sp.x + 8f, sp.y - 36f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            // Sword crossguard
            drawLine(
                color = Color(0xFFAAAAAA),
                start = Offset(sp.x + 2f, sp.y - 24f),
                end = Offset(sp.x + 14f, sp.y - 20f),
                strokeWidth = 3f
            )
        }

        PropType.CHEST -> {
            val chestColor = if (prop.isOpened) Color(0xFF6B5848) else Color(0xFF8B6B48)
            drawRect(
                color = chestColor,
                topLeft = Offset(sp.x - 18f, sp.y - 22f),
                size = Size(36f, 22f)
            )
            // Metal banding & lock
            drawRect(
                color = EmberGold,
                topLeft = Offset(sp.x - 3f, sp.y - 14f),
                size = Size(6f, 8f)
            )
        }

        PropType.TORCH_PILLAR -> {
            // Stone pillar shaft
            drawRect(
                color = Color(0xFF3A3544),
                topLeft = Offset(sp.x - 12f, sp.y - 48f),
                size = Size(24f, 48f)
            )
            // Flaming sconce
            val flicker = sin(time * 10f + prop.pos.x) * 2f
            drawCircle(
                color = Color(0xFFFF7700),
                radius = 8f + flicker,
                center = Offset(sp.x, sp.y - 54f)
            )
            drawCircle(
                color = EmberGlow,
                radius = 4f,
                center = Offset(sp.x, sp.y - 54f)
            )
        }

        PropType.NPC_KAELEN -> {
            // NPC Kaelen sitting resting
            drawCircle(
                color = Color(0xFF4A4E69),
                radius = 16f,
                center = Offset(sp.x, sp.y - 10f)
            )
            // Helmet with crest
            drawCircle(
                color = Color(0xFF8E8D9F),
                radius = 10f,
                center = Offset(sp.x, sp.y - 22f)
            )
        }

        PropType.GATE_PORTAL -> {
            // Gate Archway
            drawRect(
                color = Color(0xFF2A2433),
                topLeft = Offset(sp.x - 35f, sp.y - 55f),
                size = Size(70f, 55f)
            )
            // Glowing portal mist
            drawCircle(
                color = Color(0x9938BDF8),
                radius = 22f + sin(time * 4f) * 3f,
                center = Offset(sp.x, sp.y - 24f)
            )
        }

        else -> {}
    }
}

private fun DrawScope.drawEnemy(
    enemy: EnemyEntity,
    camera: Vector3,
    screenW: Float,
    screenH: Float,
    isLocked: Boolean,
    time: Float
) {
    val sp = ProjectionHelper.worldToScreen(enemy.pos, camera, screenW, screenH)

    // Telegraph danger indicator on ground
    if (enemy.state == EnemyState.ATTACK_WINDUP && enemy.telegraphProgress > 0f) {
        val dangerRadius = if (enemy.type.isBoss) 80f else 45f
        drawCircle(
            color = Color(0x44FF2200),
            radius = dangerRadius * enemy.telegraphProgress,
            center = Offset(sp.x, sp.y)
        )
        drawCircle(
            color = Color(0xFFFF2200),
            radius = dangerRadius,
            center = Offset(sp.x, sp.y),
            style = Stroke(width = 2f)
        )
    }

    // Shadow on ground
    val shadowRadius = if (enemy.type.isBoss) 34f else 18f
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(sp.x - shadowRadius, sp.y - shadowRadius * 0.45f),
        size = Size(shadowRadius * 2f, shadowRadius * 0.9f)
    )

    // Body rendering
    val scale = if (enemy.type.isBoss) 1.9f else if (enemy.type == EnemyType.IRON_WARDEN) 1.4f else 1.0f
    val bodyRadius = 15f * scale
    val enemyBaseColor = when (enemy.type) {
        EnemyType.BOSS_MALAKOR -> if (enemy.bossPhase == 2) Color(0xFF2E0909) else Color(0xFF1E1418)
        EnemyType.IRON_WARDEN -> Color(0xFF2B2E38)
        EnemyType.CRYPT_STALKER -> Color(0xFF1B2C33)
        EnemyType.HOLLOW_SOLDIER -> Color(0xFF38312B)
    }

    // Main Torso
    drawCircle(
        color = enemyBaseColor,
        radius = bodyRadius,
        center = Offset(sp.x, sp.y - bodyRadius)
    )

    // Head / Helm
    val headRadius = 8f * scale
    val helmColor = when (enemy.type) {
        EnemyType.BOSS_MALAKOR -> Color(0xFF4A1010)
        EnemyType.IRON_WARDEN -> Color(0xFF5A6075)
        else -> Color(0xFF554D45)
    }
    drawCircle(
        color = helmColor,
        radius = headRadius,
        center = Offset(sp.x, sp.y - bodyRadius * 2.1f)
    )

    // Boss Glowing Horns & Eyes
    if (enemy.type.isBoss) {
        val eyeColor = if (enemy.bossPhase == 2) Color(0xFFFF1100) else Color(0xFFFF7700)
        drawCircle(color = eyeColor, radius = 3.5f, center = Offset(sp.x - 4f, sp.y - bodyRadius * 2.2f))
        drawCircle(color = eyeColor, radius = 3.5f, center = Offset(sp.x + 4f, sp.y - bodyRadius * 2.2f))

        // Boss Flaming Greatsword
        val swordAngle = enemy.facingAngle + (if (enemy.state == EnemyState.ATTACK_ACTIVE) 1.2f else -0.3f)
        val swordLen = 55f
        val sx = sp.x + cos(swordAngle) * swordLen
        val sy = sp.y - bodyRadius + sin(swordAngle) * swordLen
        drawLine(
            color = Color(0xFFFF4400),
            start = Offset(sp.x + 12f, sp.y - bodyRadius),
            end = Offset(sx, sy),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    } else {
        // Weapon for normal mobs
        val wx = sp.x + cos(enemy.facingAngle) * (20f * scale)
        val wy = sp.y - bodyRadius + sin(enemy.facingAngle) * (20f * scale)
        drawLine(
            color = Color(0xFFAAAAAA),
            start = Offset(sp.x, sp.y - bodyRadius),
            end = Offset(wx, wy),
            strokeWidth = 3f
        )
    }

    // Overhead Health & Poise Bar for all non-boss mobs
    if (!enemy.type.isBoss) {
        val barW = 54f
        val hpRatio = (enemy.currentHp / enemy.type.maxHp).coerceIn(0f, 1f)
        val poiseRatio = (enemy.poise / enemy.maxPoise).coerceIn(0f, 1f)
        val barY = sp.y - bodyRadius * 2.7f

        // Enemy Name
        drawContext.canvas.nativeCanvas.apply {
            val namePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 18f
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
                setShadowLayer(3f, 1f, 1f, android.graphics.Color.BLACK)
            }
            drawText(enemy.type.displayName, sp.x, barY - 7f, namePaint)
        }

        // Health Bar Background
        drawRect(
            color = Color(0xCC1A0808),
            topLeft = Offset(sp.x - barW / 2f, barY),
            size = Size(barW, 6f)
        )
        // Health Bar Fill
        drawRect(
            color = HealthRed,
            topLeft = Offset(sp.x - barW / 2f, barY),
            size = Size(barW * hpRatio, 6f)
        )
        // Health Bar Border
        drawRect(
            color = Color(0xAA000000),
            topLeft = Offset(sp.x - barW / 2f, barY),
            size = Size(barW, 6f),
            style = Stroke(width = 1f)
        )

        // Poise Bar underneath
        drawRect(
            color = Color(0xCC2A2412),
            topLeft = Offset(sp.x - barW / 2f, barY + 7f),
            size = Size(barW, 3f)
        )
        drawRect(
            color = Color(0xFFFBBF24),
            topLeft = Offset(sp.x - barW / 2f, barY + 7f),
            size = Size(barW * poiseRatio, 3f)
        )
    }

    // Stagger / Stun indicator stars & Riposte Prompt
    if (enemy.isStaggered) {
        val starAngle = time * 8f
        drawCircle(
            color = EmberGlow,
            radius = 5f,
            center = Offset(sp.x + cos(starAngle) * 18f, sp.y - bodyRadius * 3.2f + sin(starAngle) * 6f)
        )
        drawContext.canvas.nativeCanvas.apply {
            val critPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.YELLOW
                textSize = 20f
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
                setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
            }
            drawText("STAGGERED! [CRITICAL]", sp.x, sp.y - bodyRadius * 3.4f, critPaint)
        }
    }

    // Lock-on Target Reticle
    if (isLocked) {
        val reticleY = sp.y - bodyRadius * 3.1f
        val rot = time * 3f
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = 9f,
            center = Offset(sp.x, reticleY),
            style = Stroke(width = 2f)
        )
        drawLine(
            color = Color(0xFF38BDF8),
            start = Offset(sp.x + cos(rot) * 12f, reticleY + sin(rot) * 12f),
            end = Offset(sp.x - cos(rot) * 12f, reticleY - sin(rot) * 12f),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawPlayer(
    player: PlayerCombat,
    camera: Vector3,
    screenW: Float,
    screenH: Float,
    time: Float
) {
    val sp = ProjectionHelper.worldToScreen(player.pos, camera, screenW, screenH)

    // Shadow
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(sp.x - 18f, sp.y - 8f),
        size = Size(36f, 16f)
    )

    // Rolling animation (compressed / rotating with ethereal i-frames aura)
    if (player.isRolling) {
        if (player.isInvulnerable) {
            drawCircle(
                color = Color(0x6638BDF8),
                radius = 22f,
                center = Offset(sp.x, sp.y - 8f)
            )
            drawCircle(
                color = Color(0xFF7DD3FC),
                radius = 18f,
                center = Offset(sp.x, sp.y - 8f),
                style = Stroke(width = 2.5f)
            )
        }
        drawCircle(
            color = Color(0xFF6B6675),
            radius = 14f,
            center = Offset(sp.x, sp.y - 8f)
        )
        return
    }

    // Torso / Knight Mail
    drawCircle(
        color = Color(0xFF4C4757),
        radius = 16f,
        center = Offset(sp.x, sp.y - 16f)
    )

    // Knight Helmet & Visor
    drawCircle(
        color = Color(0xFF8B8599),
        radius = 9f,
        center = Offset(sp.x, sp.y - 34f)
    )
    // Blue visor slit
    drawRect(
        color = Color(0xFF7DD3FC),
        topLeft = Offset(sp.x - 3f, sp.y - 34f),
        size = Size(6f, 2f)
    )

    // Left Arm Shield (Raised high when blocking)
    val shieldDist = if (player.isBlocking) 18f else 12f
    val shieldAngle = player.facingAngle - 0.7f
    val sx = sp.x + cos(shieldAngle) * shieldDist
    val sy = sp.y - 16f + sin(shieldAngle) * shieldDist
    drawCircle(
        color = Color(0xFF383848),
        radius = if (player.isBlocking) 12f else 9f,
        center = Offset(sx, sy)
    )
    drawCircle(
        color = EmberGold,
        radius = if (player.isBlocking) 12f else 9f,
        center = Offset(sx, sy),
        style = Stroke(width = 2f)
    )

    // Right Arm Weapon
    val swordAngle = if (player.isAttacking) {
        player.facingAngle + (player.actionTimer * 8f - 1.2f)
    } else {
        player.facingAngle + 0.6f
    }
    val swordLen = 32f
    val wx = sp.x + cos(swordAngle) * swordLen
    val wy = sp.y - 16f + sin(swordAngle) * swordLen
    val bladeColor = if (player.fireBuffTimer > 0f) Color(0xFFFF5500) else Color(0xFFE2E0EB)
    drawLine(
        color = bladeColor,
        start = Offset(sp.x, sp.y - 16f),
        end = Offset(wx, wy),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )

    // Attack Sweeping Slash Arc
    if (player.isAttacking && player.actionTimer in 0.06f..0.24f) {
        val arcRadius = 45f
        val arcPath = Path().apply {
            moveTo(
                sp.x + cos(player.facingAngle - 1.0f) * arcRadius,
                sp.y - 16f + sin(player.facingAngle - 1.0f) * arcRadius
            )
            quadraticTo(
                sp.x + cos(player.facingAngle) * (arcRadius * 1.25f),
                sp.y - 16f + sin(player.facingAngle) * (arcRadius * 1.25f),
                sp.x + cos(player.facingAngle + 1.0f) * arcRadius,
                sp.y - 16f + sin(player.facingAngle + 1.0f) * arcRadius
            )
        }
        drawPath(
            arcPath,
            color = if (player.fireBuffTimer > 0f) Color(0xFFFF7700) else Color(0xCCFFFFFF),
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawParticles(
    particles: ParticleSystem,
    camera: Vector3,
    screenW: Float,
    screenH: Float
) {
    for (p in particles.particles) {
        val sp = ProjectionHelper.worldToScreen(p.pos, camera, screenW, screenH)
        drawCircle(
            color = p.color.copy(alpha = p.alpha),
            radius = p.size,
            center = Offset(sp.x, sp.y)
        )
    }
}

private fun DrawScope.drawAtmosphericLighting(
    playerPos: Vector3,
    props: List<com.example.game.engine.WorldProp>,
    camera: Vector3,
    screenW: Float,
    screenH: Float,
    region: WorldRegion,
    time: Float
) {
    val playerSp = ProjectionHelper.worldToScreen(playerPos, camera, screenW, screenH)

    // Dark Vignette perimeter
    val vignetteBrush = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color(0x66000000), Color(0xDD000000)),
        center = Offset(screenW / 2f, screenH / 2f),
        radius = screenW * 0.85f
    )
    drawRect(brush = vignetteBrush)

    // Lantern Glow around player
    val lanternGlow = Brush.radialGradient(
        colors = listOf(Color(0x33FFD166), Color(0x11FF9500), Color.Transparent),
        center = Offset(playerSp.x, playerSp.y - 20f),
        radius = 150f
    )
    drawCircle(
        brush = lanternGlow,
        radius = 150f,
        center = Offset(playerSp.x, playerSp.y - 20f)
    )
}

private fun DrawScope.drawDamageNumbers(
    particles: ParticleSystem,
    camera: Vector3,
    screenW: Float,
    screenH: Float
) {
    for (t in particles.floatingTexts) {
        val sp = ProjectionHelper.worldToScreen(t.pos, camera, screenW, screenH)
        drawContext.canvas.nativeCanvas.apply {
            val paint = android.graphics.Paint().apply {
                color = t.color.copy(alpha = t.alpha).let {
                    android.graphics.Color.argb(
                        (it.alpha * 255).toInt(),
                        (it.red * 255).toInt(),
                        (it.green * 255).toInt(),
                        (it.blue * 255).toInt()
                    )
                }
                textSize = if (t.isCritical) 32f else 22f
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
                setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
            }
            drawText(t.text, sp.x, sp.y, paint)
        }
    }
}
