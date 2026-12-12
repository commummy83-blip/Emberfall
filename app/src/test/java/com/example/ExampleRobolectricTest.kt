package com.example

import com.example.game.combat.EnemyType
import com.example.game.model.WorldRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExampleRobolectricTest {

  @Test
  fun testBossAttributes() {
    val boss = EnemyType.BOSS_MALAKOR
    assertEquals(1350f, boss.maxHp, 0.01f)
    assertEquals(true, boss.isBoss)
  }

  @Test
  fun testWorldRegions() {
    val regions = WorldRegion.values()
    assertEquals(3, regions.size)
    assertNotNull(WorldRegion.ASHEN_COURTYARD)
  }
}
