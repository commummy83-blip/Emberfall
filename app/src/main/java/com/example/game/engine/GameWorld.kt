package com.example.game.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.game.model.WorldRegion
import kotlin.math.max
import kotlin.math.min

enum class PropType {
    BONFIRE,
    CHEST,
    TORCH_PILLAR,
    SARCOPHAGUS,
    RUINED_ARCH,
    GATE_PORTAL,
    NPC_KAELEN
}

data class WorldProp(
    val id: String,
    val type: PropType,
    val pos: Vector3,
    val width: Float,
    val height: Float,
    val zHeight: Float = 40f,
    var isActivated: Boolean = false,
    var isOpened: Boolean = false,
    val label: String = "",
    val targetRegion: WorldRegion? = null
) {
    val bounds: Rect get() = Rect(
        pos.x - width / 2f,
        pos.y - height / 2f,
        pos.x + width / 2f,
        pos.y + height / 2f
    )
}

data class WallObstacle(
    val rect: Rect,
    val zHeight: Float = 70f
)

class GameWorld(val region: WorldRegion) {
    val walls = mutableListOf<WallObstacle>()
    val props = mutableListOf<WorldProp>()
    var spawnPoint = Vector3(0f, 0f, 0f)

    init {
        buildRegionMap(region)
    }

    fun buildRegionMap(newRegion: WorldRegion) {
        walls.clear()
        props.clear()

        when (newRegion) {
            WorldRegion.ASHEN_COURTYARD -> {
                spawnPoint = Vector3(0f, 220f, 0f)

                // Perimeter Walls (Courtyard boundary ~1400x1400)
                walls.add(WallObstacle(Rect(-650f, -650f, 650f, -620f))) // Top wall
                walls.add(WallObstacle(Rect(-650f, 620f, 650f, 650f)))   // Bottom wall
                walls.add(WallObstacle(Rect(-650f, -650f, -620f, 650f))) // Left wall
                walls.add(WallObstacle(Rect(620f, -650f, 650f, 650f)))   // Right wall

                // Inner courtyard pillars and ruins
                walls.add(WallObstacle(Rect(-240f, -180f, -180f, -120f)))
                walls.add(WallObstacle(Rect(180f, -180f, 240f, -120f)))
                walls.add(WallObstacle(Rect(-240f, 120f, -180f, 180f)))
                walls.add(WallObstacle(Rect(180f, 120f, 240f, 180f)))

                // Central Bonfire
                props.add(
                    WorldProp(
                        id = "bonfire_courtyard",
                        type = PropType.BONFIRE,
                        pos = Vector3(0f, 120f, 0f),
                        width = 44f,
                        height = 44f,
                        label = "Rest at Bonfire"
                    )
                )

                // NPC Kaelen near ruins
                props.add(
                    WorldProp(
                        id = "npc_kaelen",
                        type = PropType.NPC_KAELEN,
                        pos = Vector3(-120f, 140f, 0f),
                        width = 40f,
                        height = 40f,
                        label = "Talk to Kaelen"
                    )
                )

                // Torches on pillars
                props.add(WorldProp("torch_1", PropType.TORCH_PILLAR, Vector3(-210f, -150f, 0f), 30f, 30f, 60f))
                props.add(WorldProp("torch_2", PropType.TORCH_PILLAR, Vector3(210f, -150f, 0f), 30f, 30f, 60f))
                props.add(WorldProp("torch_3", PropType.TORCH_PILLAR, Vector3(-210f, 150f, 0f), 30f, 30f, 60f))
                props.add(WorldProp("torch_4", PropType.TORCH_PILLAR, Vector3(210f, 150f, 0f), 30f, 30f, 60f))

                // Chest with Claymore
                props.add(
                    WorldProp(
                        id = "chest_courtyard",
                        type = PropType.CHEST,
                        pos = Vector3(380f, -380f, 0f),
                        width = 48f,
                        height = 36f,
                        label = "Open Iron Chest"
                    )
                )

                // Gateway to Sunken Crypts (North exit)
                props.add(
                    WorldProp(
                        id = "gate_to_crypts",
                        type = PropType.GATE_PORTAL,
                        pos = Vector3(0f, -590f, 0f),
                        width = 90f,
                        height = 40f,
                        label = "Descend to Sunken Crypts",
                        targetRegion = WorldRegion.SUNKEN_CRYPTS
                    )
                )
            }

            WorldRegion.SUNKEN_CRYPTS -> {
                spawnPoint = Vector3(0f, 480f, 0f)

                // Crypt Boundaries
                walls.add(WallObstacle(Rect(-550f, -600f, 550f, -570f)))
                walls.add(WallObstacle(Rect(-550f, 570f, 550f, 600f)))
                walls.add(WallObstacle(Rect(-550f, -600f, -520f, 600f)))
                walls.add(WallObstacle(Rect(520f, -600f, 550f, 600f)))

                // Crypt Sarcophagi & Tombs
                walls.add(WallObstacle(Rect(-260f, -220f, -160f, -140f), 35f))
                walls.add(WallObstacle(Rect(160f, -220f, 260f, -140f), 35f))
                walls.add(WallObstacle(Rect(-260f, 80f, -160f, 160f), 35f))
                walls.add(WallObstacle(Rect(160f, 80f, 260f, 160f), 35f))

                // Crypt Bonfire
                props.add(
                    WorldProp(
                        id = "bonfire_crypt",
                        type = PropType.BONFIRE,
                        pos = Vector3(0f, 360f, 0f),
                        width = 44f,
                        height = 44f,
                        label = "Rest at Crypt Bonfire"
                    )
                )

                // Crypt Chest
                props.add(
                    WorldProp(
                        id = "chest_crypt",
                        type = PropType.CHEST,
                        pos = Vector3(-380f, -420f, 0f),
                        width = 48f,
                        height = 36f,
                        label = "Open Ancient Reliquary"
                    )
                )

                // Gate to Boss Arena
                props.add(
                    WorldProp(
                        id = "gate_to_boss",
                        type = PropType.GATE_PORTAL,
                        pos = Vector3(0f, -540f, 0f),
                        width = 100f,
                        height = 40f,
                        label = "Enter Throne of Cinders [BOSS]",
                        targetRegion = WorldRegion.THRONE_OF_CINDERS
                    )
                )

                // Return gate to Courtyard
                props.add(
                    WorldProp(
                        id = "gate_to_courtyard",
                        type = PropType.GATE_PORTAL,
                        pos = Vector3(0f, 540f, 0f),
                        width = 90f,
                        height = 40f,
                        label = "Return to Ashen Courtyard",
                        targetRegion = WorldRegion.ASHEN_COURTYARD
                    )
                )
            }

            WorldRegion.THRONE_OF_CINDERS -> {
                spawnPoint = Vector3(0f, 380f, 0f)

                // Grand Cathedral Arena Boundaries (circular/hexagonal feeling with walls)
                walls.add(WallObstacle(Rect(-500f, -500f, 500f, -470f)))
                walls.add(WallObstacle(Rect(-500f, 470f, 500f, 500f)))
                walls.add(WallObstacle(Rect(-500f, -500f, -470f, 500f)))
                walls.add(WallObstacle(Rect(470f, -500f, 500f, 500f)))

                // Four Great Molten Fire Pillars
                walls.add(WallObstacle(Rect(-240f, -240f, -180f, -180f), 80f))
                walls.add(WallObstacle(Rect(180f, -240f, 240f, -180f), 80f))
                walls.add(WallObstacle(Rect(-240f, 180f, -180f, 240f), 80f))
                walls.add(WallObstacle(Rect(180f, 180f, 240f, 240f), 80f))

                props.add(WorldProp("fire_pillar_1", PropType.TORCH_PILLAR, Vector3(-210f, -210f, 0f), 50f, 50f, 80f))
                props.add(WorldProp("fire_pillar_2", PropType.TORCH_PILLAR, Vector3(210f, -210f, 0f), 50f, 50f, 80f))
                props.add(WorldProp("fire_pillar_3", PropType.TORCH_PILLAR, Vector3(-210f, 210f, 0f), 50f, 50f, 80f))
                props.add(WorldProp("fire_pillar_4", PropType.TORCH_PILLAR, Vector3(210f, 210f, 0f), 50f, 50f, 80f))

                // Arena Bonfire (Spawns after boss defeat)
                props.add(
                    WorldProp(
                        id = "bonfire_throne",
                        type = PropType.BONFIRE,
                        pos = Vector3(0f, -260f, 0f),
                        width = 44f,
                        height = 44f,
                        label = "Rest at Cinder Hearth"
                    )
                )

                // Return gate
                props.add(
                    WorldProp(
                        id = "gate_to_crypts_return",
                        type = PropType.GATE_PORTAL,
                        pos = Vector3(0f, 440f, 0f),
                        width = 90f,
                        height = 40f,
                        label = "Leave Arena",
                        targetRegion = WorldRegion.SUNKEN_CRYPTS
                    )
                )
            }
        }
    }

    /**
     * Resolves circular radius collision against all rectangular walls and solid props.
     */
    fun resolveCollision(pos: Vector3, radius: Float): Vector3 {
        var resolvedX = pos.x
        var resolvedY = pos.y

        for (wall in walls) {
            val r = wall.rect
            val closestX = resolvedX.coerceIn(r.left, r.right)
            val closestY = resolvedY.coerceIn(r.top, r.bottom)

            val dx = resolvedX - closestX
            val dy = resolvedY - closestY
            val distSq = dx * dx + dy * dy

            if (distSq < radius * radius && distSq > 0.0001f) {
                val dist = kotlin.math.sqrt(distSq)
                val overlap = radius - dist
                resolvedX += (dx / dist) * overlap
                resolvedY += (dy / dist) * overlap
            }
        }

        return Vector3(resolvedX, resolvedY, pos.z)
    }

    fun getNearestInteractable(playerPos: Vector3, maxDist: Float = 60f): WorldProp? {
        return props.filter { it.label.isNotEmpty() }
            .minByOrNull { it.pos.distanceTo2D(playerPos) }
            ?.takeIf { it.pos.distanceTo2D(playerPos) <= maxDist }
    }
}
