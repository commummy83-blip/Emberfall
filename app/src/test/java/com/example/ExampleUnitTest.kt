package com.example

import com.example.game.model.CharacterStats
import com.example.game.model.GameDatabase
import com.example.game.model.PlayerEquipment
import com.example.game.model.RollTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testCharacterStatsScaling() {
        val stats = CharacterStats(vigor = 15, endurance = 12)
        assertEquals(240f, stats.maxHealth, 0.01f)
        assertEquals(114f, stats.maxStamina, 0.01f)
        assertTrue(stats.soulsForNextLevel() > 0)
    }

    @Test
    fun testWeaponDamageCalculation() {
        val weapon = GameDatabase.STARTER_WEAPONS.first()
        val dmg = weapon.calculateDamage(strength = 15, dexterity = 15, isFireBuffed = false)
        assertTrue(dmg > weapon.baseDamage)

        val fireDmg = weapon.calculateDamage(strength = 15, dexterity = 15, isFireBuffed = true)
        assertTrue(fireDmg > dmg)
    }

    @Test
    fun testRollTierWeightRatio() {
        val weapon = GameDatabase.STARTER_WEAPONS.first()
        val shield = GameDatabase.STARTER_SHIELDS.first()
        val armor = GameDatabase.STARTER_ARMORS[0] // Wanderer light

        val equip = PlayerEquipment(weapon = weapon, shield = shield, armor = armor)
        val rollTier = equip.getRollTier(45f)
        assertEquals(RollTier.FAST, rollTier)
    }

    @Test
    fun testStatAllocationProgression() {
        val baseStats = CharacterStats(level = 1, souls = 1000, vigor = 10, endurance = 10, strength = 12, dexterity = 11)
        val upgradedStats = baseStats.copy(
            level = baseStats.level + 3,
            souls = baseStats.souls - 450,
            vigor = baseStats.vigor + 1,
            endurance = baseStats.endurance + 1,
            strength = baseStats.strength + 1
        )
        assertEquals(4, upgradedStats.level)
        assertTrue(upgradedStats.maxHealth > baseStats.maxHealth)
        assertTrue(upgradedStats.maxStamina > baseStats.maxStamina)
        assertEquals(550, upgradedStats.souls)
    }
}
