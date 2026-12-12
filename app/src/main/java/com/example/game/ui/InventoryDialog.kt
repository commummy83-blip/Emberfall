package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.model.ArmorItem
import com.example.game.model.CharacterStats
import com.example.game.model.GameDatabase
import com.example.game.model.PlayerEquipment
import com.example.game.model.ShieldItem
import com.example.game.model.TalismanItem
import com.example.game.model.WeaponItem
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import com.example.ui.theme.StaminaGreen

@Composable
fun InventoryDialog(
    stats: CharacterStats,
    equipment: PlayerEquipment,
    onEquipWeapon: (WeaponItem) -> Unit,
    onEquipShield: (ShieldItem) -> Unit,
    onEquipArmor: (ArmorItem) -> Unit,
    onEquipTalisman: (TalismanItem?) -> Unit,
    onUpgradeWeapon: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Equipment", "Reinforce", "Status")

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 580.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF14101A))
                .border(2.dp, EmberGold, RoundedCornerShape(16.dp))
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EQUIPMENT & LORE",
                        color = EmberGlow,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1F1A28),
                    contentColor = EmberGold,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = EmberGold
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> EquipmentTabContent(equipment, onEquipWeapon, onEquipShield, onEquipArmor, onEquipTalisman)
                    1 -> ReinforceTabContent(equipment, stats, onUpgradeWeapon)
                    2 -> StatusTabContent(stats, equipment)
                }
            }
        }
    }
}

@Composable
private fun EquipmentTabContent(
    equipment: PlayerEquipment,
    onEquipWeapon: (WeaponItem) -> Unit,
    onEquipShield: (ShieldItem) -> Unit,
    onEquipArmor: (ArmorItem) -> Unit,
    onEquipTalisman: (TalismanItem?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Weapons", color = EmberGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        items(GameDatabase.STARTER_WEAPONS) { weapon ->
            val isEquipped = weapon.id == equipment.weapon.id
            SelectableItemCard(
                title = weapon.name + if (weapon.upgradeLevel > 0) " +${weapon.upgradeLevel}" else "",
                subtitle = "Base Dmg: ${weapon.baseDamage.toInt()} | Str: ${weapon.strengthScaling} Dex: ${weapon.dexterityScaling}",
                description = weapon.description,
                isEquipped = isEquipped,
                onSelect = { onEquipWeapon(weapon) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Shields", color = Color(0xFF7DD3FC), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        items(GameDatabase.STARTER_SHIELDS) { shield ->
            val isEquipped = shield.id == equipment.shield.id
            SelectableItemCard(
                title = shield.name,
                subtitle = "Absorption: ${(shield.physicalAbsorption * 100).toInt()}% | Parry: ${if (shield.canParry) "Yes" else "No"}",
                description = shield.description,
                isEquipped = isEquipped,
                onSelect = { onEquipShield(shield) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Armors", color = Color(0xFFA78BFA), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        items(GameDatabase.STARTER_ARMORS) { armor ->
            val isEquipped = armor.id == equipment.armor.id
            SelectableItemCard(
                title = armor.name,
                subtitle = "Defense: ${armor.defense.toInt()} | Poise: +${armor.poiseBonus.toInt()} | Wt: ${armor.weight}",
                description = armor.description,
                isEquipped = isEquipped,
                onSelect = { onEquipArmor(armor) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Talismans", color = Color(0xFFFBBF24), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        items(GameDatabase.TALISMANS) { talisman ->
            val isEquipped = talisman.id == equipment.talisman?.id
            SelectableItemCard(
                title = talisman.name,
                subtitle = talisman.description,
                description = "Equip for passive bonuses in battle.",
                isEquipped = isEquipped,
                onSelect = { onEquipTalisman(if (isEquipped) null else talisman) }
            )
        }
    }
}

@Composable
private fun ReinforceTabContent(
    equipment: PlayerEquipment,
    stats: CharacterStats,
    onUpgradeWeapon: () -> Unit
) {
    val weapon = equipment.weapon
    val costSouls = 300 * (weapon.upgradeLevel + 1)
    val costShards = 1 + weapon.upgradeLevel
    val canUpgrade = stats.souls >= costSouls && equipment.titaniteShards >= costShards

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Shrine Blacksmithing", color = EmberGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "Temper your blade in ancient smithy embers to boost base attack power and attribute scaling.",
            color = Color.LightGray,
            fontSize = 12.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF221A2C))
                .border(1.dp, EmberGold, RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${weapon.name} +${weapon.upgradeLevel}",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Current Base Damage: ${weapon.baseDamage.toInt()}  ➔  Next: ${(weapon.baseDamage * 1.15f).toInt()}",
                    color = StaminaGreen,
                    fontSize = 13.sp
                )
                Text(
                    text = "Cost: $costSouls Souls | Requires: $costShards Titanite Shard(s)",
                    color = if (canUpgrade) EmberGold else Color(0xFFFF6666),
                    fontSize = 12.sp
                )
                Text(
                    text = "Available Shards: ${equipment.titaniteShards} | Available Souls: ${stats.souls}",
                    color = Color(0xFFAAA5B5),
                    fontSize = 11.sp
                )
            }
        }

        Button(
            onClick = onUpgradeWeapon,
            enabled = canUpgrade,
            colors = ButtonDefaults.buttonColors(containerColor = EmberGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reinforce Weapon (+15% Damage)", color = Color(0xFF14101A), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusTabContent(stats: CharacterStats, equipment: PlayerEquipment) {
    val rollTier = equipment.getRollTier(stats.equipLoadMax)
    val rollColor = when (rollTier) {
        com.example.game.model.RollTier.FAST -> StaminaGreen
        com.example.game.model.RollTier.MEDIUM -> Color(0xFF7DD3FC)
        com.example.game.model.RollTier.HEAVY_FAT -> HealthRed
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Character Parameters", color = EmberGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Level: ${stats.level}", color = Color.White, fontSize = 12.sp)
            Text("Souls: ${stats.souls}", color = EmberGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Max HP: ${stats.maxHealth.toInt()}", color = HealthRed, fontSize = 12.sp)
            Text("Max Stamina: ${stats.maxStamina.toInt()}", color = StaminaGreen, fontSize = 12.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Equip Load: ${equipment.totalWeight} / ${stats.equipLoadMax.toInt()}", color = Color.LightGray, fontSize = 12.sp)
            Text("Roll Speed: ${rollTier.name}", color = rollColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Vigor: ${stats.vigor} | End: ${stats.endurance}", color = Color.LightGray, fontSize = 12.sp)
            Text("Str: ${stats.strength} | Dex: ${stats.dexterity} | Arc: ${stats.arcane}", color = Color.LightGray, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text("Equipped Loadout", color = EmberGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text("• Weapon: ${equipment.weapon.name} (+${equipment.weapon.upgradeLevel})", color = Color.White, fontSize = 12.sp)
        Text("• Shield: ${equipment.shield.name}", color = Color.White, fontSize = 12.sp)
        Text("• Armor: ${equipment.armor.name}", color = Color.White, fontSize = 12.sp)
        Text("• Talisman: ${equipment.talisman?.name ?: "None"}", color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun SelectableItemCard(
    title: String,
    subtitle: String,
    description: String,
    isEquipped: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isEquipped) Color(0xFF2E223B) else Color(0xFF1B1624))
            .border(
                1.2.dp,
                if (isEquipped) EmberGold else Color(0xFF332B40),
                RoundedCornerShape(8.dp)
            )
            .clickable { onSelect() }
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title + if (isEquipped) " [EQUIPPED]" else "",
                    color = if (isEquipped) EmberGlow else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(text = subtitle, color = Color(0xFFA59FB0), fontSize = 11.sp)
                Text(text = description, color = Color(0xFF827D8C), fontSize = 10.sp)
            }
        }
    }
}
