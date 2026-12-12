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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fireplace
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.game.model.CharacterStats
import com.example.game.model.WorldRegion
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import com.example.ui.theme.StaminaGreen

enum class BonfireTab {
    MENU,
    LEVEL_UP,
    TRAVEL
}

@Composable
fun BonfireDialog(
    stats: CharacterStats,
    currentRegion: WorldRegion,
    onRest: () -> Unit,
    onLevelUpStat: (statName: String) -> Unit,
    onOpenProgression: () -> Unit,
    onTravel: (WorldRegion) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(BonfireTab.MENU) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF140F1A))
                .border(2.dp, EmberGold, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with Bonfire icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fireplace,
                            contentDescription = "Bonfire",
                            tint = EmberGlow,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "BONFIRE REST",
                            color = EmberGlow,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.LightGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (activeTab) {
                    BonfireTab.MENU -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onRest()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2238)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rest_bonfire_button")
                            ) {
                                Text("Rest & Kindle Flames (Refills Flasks & HP)", color = Color.White)
                            }

                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenProgression()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2238)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("level_up_tab_button")
                            ) {
                                Text("Level Up Attributes (${stats.souls} Souls)", color = EmberGold)
                            }

                            Button(
                                onClick = { activeTab = BonfireTab.TRAVEL },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2238)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fast_travel_tab_button")
                            ) {
                                Text("Travel to Another Hearth", color = Color(0xFF7DD3FC))
                            }
                        }
                    }

                    BonfireTab.LEVEL_UP -> {
                        val neededSouls = stats.soulsForNextLevel()
                        val canAfford = stats.souls >= neededSouls

                        Text(
                            text = "Current Level: ${stats.level} | Available Souls: ${stats.souls}",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Souls required for next level: $neededSouls",
                            color = if (canAfford) EmberGold else Color(0xFFFF6666),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        StatUpgradeRow("Vigor (Max HP: ${stats.maxHealth.toInt()})", stats.vigor, canAfford) {
                            onLevelUpStat("vigor")
                        }
                        StatUpgradeRow("Endurance (Max Stamina: ${stats.maxStamina.toInt()})", stats.endurance, canAfford) {
                            onLevelUpStat("endurance")
                        }
                        StatUpgradeRow("Strength (Heavy Scaling)", stats.strength, canAfford) {
                            onLevelUpStat("strength")
                        }
                        StatUpgradeRow("Dexterity (Fast Scaling)", stats.dexterity, canAfford) {
                            onLevelUpStat("dexterity")
                        }
                        StatUpgradeRow("Arcane (Item Discovery)", stats.arcane, canAfford) {
                            onLevelUpStat("arcane")
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { activeTab = BonfireTab.MENU },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF221A2C))
                        ) {
                            Text("Back to Bonfire", color = Color.White)
                        }
                    }

                    BonfireTab.TRAVEL -> {
                        Text(
                            text = "Select Destination",
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        for (r in WorldRegion.values()) {
                            val isCurrent = r == currentRegion
                            Button(
                                onClick = {
                                    if (!isCurrent) {
                                        onTravel(r)
                                        onDismiss()
                                    }
                                },
                                enabled = !isCurrent,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrent) Color(0xFF1E1726) else Color(0xFF2A2038)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isCurrent) "${r.displayName} (Current)" else r.displayName,
                                    color = if (isCurrent) Color.Gray else Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { activeTab = BonfireTab.MENU },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF221A2C))
                        ) {
                            Text("Back to Bonfire", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatUpgradeRow(
    label: String,
    currentValue: Int,
    canAfford: Boolean,
    onUpgrade: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1E1726))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(text = "Value: $currentValue", color = Color(0xFFA59FB0), fontSize = 11.sp)
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (canAfford) EmberGold else Color(0xFF383244))
                .clickable(enabled = canAfford) { onUpgrade() }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Upgrade",
                    tint = if (canAfford) Color(0xFF140F1A) else Color.Gray,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "+1",
                    color = if (canAfford) Color(0xFF140F1A) else Color.Gray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
