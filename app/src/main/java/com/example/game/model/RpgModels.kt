package com.example.game.model

/**
 * Core RPG Attributes, Equipment, and Lore Definitions for Emberfall.
 */

data class CharacterStats(
    val level: Int = 1,
    val souls: Int = 250,
    val vigor: Int = 10,
    val endurance: Int = 10,
    val strength: Int = 12,
    val dexterity: Int = 11,
    val arcane: Int = 8
) {
    val maxHealth: Float get() = 120f + (vigor - 10) * 24f
    val maxStamina: Float get() = 90f + (endurance - 10) * 12f
    val maxPoise: Float get() = 40f + (endurance - 10) * 3f
    val equipLoadMax: Float get() = 45f + (endurance - 10) * 3.5f

    fun soulsForNextLevel(): Int {
        return (level * level * 28 + level * 65 + 120)
    }
}

enum class WeaponType {
    STRAIGHT_SWORD,
    GREATSWORD,
    RAPIER,
    HALBERD,
    GREATAXE
}

data class WeaponItem(
    val id: String,
    val name: String,
    val description: String,
    val type: WeaponType,
    val baseDamage: Float,
    val staminaCostLight: Float,
    val staminaCostHeavy: Float,
    val poiseDamage: Float,
    val weight: Float,
    val upgradeLevel: Int = 0,
    val strengthScaling: Float = 0.5f,
    val dexterityScaling: Float = 0.5f
) {
    fun calculateDamage(strength: Int, dexterity: Int, isFireBuffed: Boolean = false): Float {
        val upgradeMultiplier = 1f + upgradeLevel * 0.15f
        val statBonus = (strength * strengthScaling + dexterity * dexterityScaling) * 1.35f
        val base = (baseDamage + statBonus) * upgradeMultiplier
        return if (isFireBuffed) base + 24f else base
    }
}

data class ShieldItem(
    val id: String,
    val name: String,
    val description: String,
    val physicalAbsorption: Float, // 0.0 to 1.0 (e.g. 0.85 = 85%)
    val stability: Float, // Stamina damage reduction when blocking
    val canParry: Boolean,
    val weight: Float
)

data class ArmorItem(
    val id: String,
    val name: String,
    val description: String,
    val defense: Float,
    val poiseBonus: Float,
    val weight: Float
)

enum class TalismanEffect {
    STAMINA_REGEN,
    DAMAGE_BOOST,
    POISE_BOOST,
    HEALTH_BOOST
}

data class TalismanItem(
    val id: String,
    val name: String,
    val description: String,
    val effect: TalismanEffect,
    val value: Float
)

data class InventoryItem(
    val id: String,
    val name: String,
    val description: String,
    val count: Int,
    val iconName: String
)

data class PlayerEquipment(
    val weapon: WeaponItem,
    val shield: ShieldItem,
    val armor: ArmorItem,
    val talisman: TalismanItem? = null,
    val crimsonFlasks: Int = 4,
    val maxCrimsonFlasks: Int = 4,
    val titaniteShards: Int = 2,
    val fireResins: Int = 2,
    val throwingKnives: Int = 5
) {
    val totalWeight: Float get() = weapon.weight + shield.weight + armor.weight

    fun getRollTier(maxLoad: Float): RollTier {
        val ratio = totalWeight / maxLoad.coerceAtLeast(1f)
        return when {
            ratio <= 0.5f -> RollTier.FAST
            ratio <= 0.85f -> RollTier.MEDIUM
            else -> RollTier.HEAVY_FAT
        }
    }
}

enum class RollTier(val iFramesSeconds: Float, val staminaCost: Float, val durationSeconds: Float) {
    FAST(0.35f, 18f, 0.38f),
    MEDIUM(0.28f, 24f, 0.44f),
    HEAVY_FAT(0.18f, 34f, 0.58f)
}

enum class WorldRegion(
    val displayName: String,
    val subtitle: String,
    val ambientColorHex: Long
) {
    ASHEN_COURTYARD("The Ashen Courtyard", "Crumbling Seat of the Forgotten Guard", 0xFF2B2220),
    SUNKEN_CRYPTS("The Sunken Crypts", "Tombs of the Nameless Champions", 0xFF141F28),
    THRONE_OF_CINDERS("Throne of Cinders", "Cathedral of the Ashbound Tyrant", 0xFF351717)
}

data class Quest(
    val id: String,
    val title: String,
    val description: String,
    val isCompleted: Boolean = false,
    val rewardSouls: Int = 500,
    val rewardItem: String = "Titanite Shard x3"
)

data class DialogueLine(
    val speaker: String,
    val text: String,
    val responseOptions: List<String> = emptyList()
)

object GameDatabase {
    val STARTER_WEAPONS = listOf(
        WeaponItem(
            id = "rusted_sword",
            name = "Rusted Longsword",
            description = "A weather-beaten straight sword of an old kingdom soldier. Reliable and versatile.",
            type = WeaponType.STRAIGHT_SWORD,
            baseDamage = 34f,
            staminaCostLight = 16f,
            staminaCostHeavy = 30f,
            poiseDamage = 18f,
            weight = 4.0f,
            strengthScaling = 0.5f,
            dexterityScaling = 0.5f
        ),
        WeaponItem(
            id = "claymore_cinder",
            name = "Claymore of Cinders",
            description = "A massive two-handed greatsword forged in blazing kilns. Smashes through guard with crushing poise damage.",
            type = WeaponType.GREATSWORD,
            baseDamage = 58f,
            staminaCostLight = 28f,
            staminaCostHeavy = 46f,
            poiseDamage = 45f,
            weight = 8.5f,
            strengthScaling = 0.85f,
            dexterityScaling = 0.2f
        ),
        WeaponItem(
            id = "moonlight_rapier",
            name = "Moonlight Stiletto",
            description = "A quick, razor-sharp thrusting stiletto favored by royal assassins. Swift strikes and lethal parry ripostes.",
            type = WeaponType.RAPIER,
            baseDamage = 38f,
            staminaCostLight = 12f,
            staminaCostHeavy = 22f,
            poiseDamage = 14f,
            weight = 2.5f,
            strengthScaling = 0.15f,
            dexterityScaling = 0.95f
        ),
        WeaponItem(
            id = "silver_halberd",
            name = "Silver Halberd",
            description = "A long-reaching polearm combining spear thrusts with sweeping blade cuts. Keeps foes at a distance.",
            type = WeaponType.HALBERD,
            baseDamage = 46f,
            staminaCostLight = 22f,
            staminaCostHeavy = 38f,
            poiseDamage = 28f,
            weight = 6.0f,
            strengthScaling = 0.6f,
            dexterityScaling = 0.6f
        )
    )

    val STARTER_SHIELDS = listOf(
        ShieldItem(
            id = "iron_round",
            name = "Iron Round Shield",
            description = "A sturdy steel-rimmed buckler. Balanced defense with swift parry deflect timing.",
            physicalAbsorption = 0.80f,
            stability = 58f,
            canParry = true,
            weight = 3.0f
        ),
        ShieldItem(
            id = "tower_bulwark",
            name = "Tower Bulwark",
            description = "A towering slab of fortified iron. Unshakable defense that absorbs nearly all physical force.",
            physicalAbsorption = 0.95f,
            stability = 82f,
            canParry = false,
            weight = 8.0f
        )
    )

    val STARTER_ARMORS = listOf(
        ArmorItem(
            id = "wanderer_garb",
            name = "Wanderer's Leathers",
            description = "Lightweight boiled leather allowing nimble evasions and fast stamina recovery.",
            defense = 14f,
            poiseBonus = 10f,
            weight = 6.0f
        ),
        ArmorItem(
            id = "knight_mail",
            name = "Crested Knight Mail",
            description = "Polished chainmail and steel plate. Solid protection against fierce slashing attacks.",
            defense = 28f,
            poiseBonus = 24f,
            weight = 14.0f
        ),
        ArmorItem(
            id = "titan_plate",
            name = "Titan's Heavy Plate",
            description = "Impenetrable black iron armor. Grants immense poise resistance at the cost of heavy weight.",
            defense = 42f,
            poiseBonus = 45f,
            weight = 26.0f
        )
    )

    val TALISMANS = listOf(
        TalismanItem(
            id = "talisman_ember",
            name = "Ring of the Ember",
            description = "Restores vitality energy swiftly. Increases stamina regeneration by 25%.",
            effect = TalismanEffect.STAMINA_REGEN,
            value = 0.25f
        ),
        TalismanItem(
            id = "talisman_blood_ruby",
            name = "Blood Ruby Eye",
            description = "An ancient gem thirsting for battle. Increases all weapon damage by 18%.",
            effect = TalismanEffect.DAMAGE_BOOST,
            value = 0.18f
        ),
        TalismanItem(
            id = "talisman_gargoyle",
            name = "Gargoyle's Stone Heart",
            description = "Hardens the bearer's flesh like stone. Increases poise threshold by 30.",
            effect = TalismanEffect.POISE_BOOST,
            value = 30f
        )
    )

    val INITIAL_QUESTS = listOf(
        Quest(
            id = "quest_ashes",
            title = "Cinders of the Fallen",
            description = "Venture into the Throne of Cinders and defeat Malakor, the Ashbound Tyrant, to claim his Great Soul.",
            rewardSouls = 3000,
            rewardItem = "Executioner's Greataxe"
        ),
        Quest(
            id = "quest_crypts",
            title = "Whispers in the Crypt",
            description = "Clear the Crypt Wardens guarding the lower catacombs and find the Sunken Relic.",
            rewardSouls = 1200,
            rewardItem = "Titanite Shard x5"
        )
    )
}
