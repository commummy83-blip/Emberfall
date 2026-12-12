package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.model.CharacterStats
import com.example.game.model.PlayerEquipment
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import com.example.ui.theme.StaminaGreen

@Composable
fun CharacterProgressionScreen(
    currentStats: CharacterStats,
    equipment: PlayerEquipment,
    onConfirmAllocation: (newVigor: Int, newEndurance: Int, newStrength: Int, newDexterity: Int, totalSoulsCost: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var addedVigor by remember { mutableIntStateOf(0) }
    var addedEndurance by remember { mutableIntStateOf(0) }
    var addedStrength by remember { mutableIntStateOf(0) }
    var addedDexterity by remember { mutableIntStateOf(0) }

    val totalPointsAdded = addedVigor + addedEndurance + addedStrength + addedDexterity

    // Calculate total cost incrementally based on the formula for each consecutive level
    val totalCost = remember(addedVigor, addedEndurance, addedStrength, addedDexterity, currentStats.level) {
        var cost = 0
        var simLevel = currentStats.level
        for (i in 0 until totalPointsAdded) {
            cost += (simLevel * simLevel * 28 + simLevel * 65 + 120)
            simLevel++
        }
        cost
    }

    val canAfford = currentStats.souls >= totalCost
    val remainingSouls = currentStats.souls - totalCost

    // Projected stats based on draft allocation
    val projectedVigor = currentStats.vigor + addedVigor
    val projectedEndurance = currentStats.endurance + addedEndurance
    val projectedStrength = currentStats.strength + addedStrength
    val projectedDexterity = currentStats.dexterity + addedDexterity
    val projectedLevel = currentStats.level + totalPointsAdded

    val currentMaxHp = currentStats.maxHealth
    val projectedMaxHp = 120f + (projectedVigor - 10) * 24f

    val currentMaxStam = currentStats.maxStamina
    val projectedMaxStam = 90f + (projectedEndurance - 10) * 12f

    val currentMaxLoad = currentStats.equipLoadMax
    val projectedMaxLoad = 45f + (projectedEndurance - 10) * 3.5f

    val currentAR = equipment.weapon.calculateDamage(currentStats.strength, currentStats.dexterity)
    val projectedAR = equipment.weapon.calculateDamage(projectedStrength, projectedDexterity)

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF130E1A))
                .border(2.dp, EmberGold, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Header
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
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Progression",
                            tint = EmberGlow,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "ATTRIBUTES & SOULS",
                                color = EmberGlow,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp,
                                fontFamily = FontFamily.Serif
                            )
                            Text(
                                text = "Channel essence into core abilities",
                                color = Color(0xFFA59FB0),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.LightGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Souls and Level Status Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1F1726))
                        .border(1.dp, Color(0xFF332740), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Level: ${currentStats.level}" + if (totalPointsAdded > 0) " ➔ $projectedLevel (+$totalPointsAdded)" else "",
                                color = if (totalPointsAdded > 0) EmberGold else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Held Souls: ${currentStats.souls}",
                                color = Color(0xFFDDD8E8),
                                fontSize = 12.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (totalPointsAdded > 0) "Cost: $totalCost Souls" else "Next Level: ${currentStats.soulsForNextLevel()} Souls",
                                color = if (totalPointsAdded > 0 && canAfford) StaminaGreen else if (totalPointsAdded > 0) HealthRed else EmberGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (totalPointsAdded > 0) {
                                Text(
                                    text = "Remaining: $remainingSouls",
                                    color = if (canAfford) Color(0xFFA59FB0) else HealthRed,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Core Combat Attributes",
                    color = EmberGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 1. Vigor
                StatAllocationCard(
                    icon = Icons.Default.Healing,
                    iconTint = HealthRed,
                    statName = "Vigor",
                    currentValue = currentStats.vigor,
                    draftAdded = addedVigor,
                    derivedText = "Max HP: ${currentMaxHp.toInt()} ➔ ${projectedMaxHp.toInt()} (+${(projectedMaxHp - currentMaxHp).toInt()})",
                    description = "Governs maximum vitality and physical damage resistance.",
                    canAddMore = canAfford,
                    onAdd = { addedVigor++ },
                    onSubtract = { if (addedVigor > 0) addedVigor-- }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 2. Endurance
                StatAllocationCard(
                    icon = Icons.Default.Speed,
                    iconTint = StaminaGreen,
                    statName = "Endurance",
                    currentValue = currentStats.endurance,
                    draftAdded = addedEndurance,
                    derivedText = "Stamina: ${currentMaxStam.toInt()} ➔ ${projectedMaxStam.toInt()} | Load: ${currentMaxLoad.toInt()} ➔ ${projectedMaxLoad.toInt()}",
                    description = "Governs stamina capacity, stamina recovery rate, and equip load.",
                    canAddMore = canAfford,
                    onAdd = { addedEndurance++ },
                    onSubtract = { if (addedEndurance > 0) addedEndurance-- }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 3. Strength
                StatAllocationCard(
                    icon = Icons.Default.FitnessCenter,
                    iconTint = Color(0xFFF97316),
                    statName = "Strength",
                    currentValue = currentStats.strength,
                    draftAdded = addedStrength,
                    derivedText = "Attack Rating: ${currentAR.toInt()} ➔ ${projectedAR.toInt()} | Poise Dmg Boost",
                    description = "Scales heavy blades and greatswords; increases guard breaking power.",
                    canAddMore = canAfford,
                    onAdd = { addedStrength++ },
                    onSubtract = { if (addedStrength > 0) addedStrength-- }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 4. Dexterity
                StatAllocationCard(
                    icon = Icons.Default.FlashOn,
                    iconTint = Color(0xFF38BDF8),
                    statName = "Dexterity",
                    currentValue = currentStats.dexterity,
                    draftAdded = addedDexterity,
                    derivedText = "Agile Scaling | Attack Stamina Efficiency",
                    description = "Scales thrusting stilettos and halberds; lowers attack recovery delay.",
                    canAddMore = canAfford,
                    onAdd = { addedDexterity++ },
                    onSubtract = { if (addedDexterity > 0) addedDexterity-- }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live Combat Parameter Comparison Summary
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1B1522))
                        .border(1.dp, Color(0xFF2C2238), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "PROJECTED COMBAT RATING",
                            color = EmberGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Max Health:", color = Color.LightGray, fontSize = 11.5.sp)
                            Text("${currentMaxHp.toInt()} ➔ ${projectedMaxHp.toInt()}", color = HealthRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Max Stamina:", color = Color.LightGray, fontSize = 11.5.sp)
                            Text("${currentMaxStam.toInt()} ➔ ${projectedMaxStam.toInt()}", color = StaminaGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Equipped Weapon AR:", color = Color.LightGray, fontSize = 11.5.sp)
                            Text("${currentAR.toInt()} ➔ ${projectedAR.toInt()}", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Max Equip Load:", color = Color.LightGray, fontSize = 11.5.sp)
                            Text("${currentMaxLoad.toInt()} ➔ ${projectedMaxLoad.toInt()}", color = Color(0xFF7DD3FC), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Buttons (Reset Draft & Confirm Allocation)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Reset Button
                    if (totalPointsAdded > 0) {
                        Button(
                            onClick = {
                                addedVigor = 0
                                addedEndurance = 0
                                addedStrength = 0
                                addedDexterity = 0
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2238)),
                            modifier = Modifier
                                .weight(0.35f)
                                .testTag("reset_stats_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset",
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset", color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                    }

                    // Confirm Allocation Button
                    Button(
                        onClick = {
                            if (totalPointsAdded > 0 && canAfford) {
                                onConfirmAllocation(
                                    projectedVigor,
                                    projectedEndurance,
                                    projectedStrength,
                                    projectedDexterity,
                                    totalCost
                                )
                                onDismiss()
                            }
                        },
                        enabled = totalPointsAdded > 0 && canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = EmberGold),
                        modifier = Modifier
                            .weight(if (totalPointsAdded > 0) 0.65f else 1.0f)
                            .testTag("confirm_allocation_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Confirm",
                                tint = Color(0xFF140F1A),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (totalPointsAdded == 0) "Allocate Points"
                                else if (!canAfford) "Insufficient Souls"
                                else "Confirm (+${totalPointsAdded} Lvl)",
                                color = Color(0xFF140F1A),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatAllocationCard(
    icon: ImageVector,
    iconTint: Color,
    statName: String,
    currentValue: Int,
    draftAdded: Int,
    derivedText: String,
    description: String,
    canAddMore: Boolean,
    onAdd: () -> Unit,
    onSubtract: () -> Unit
) {
    val totalValue = currentValue + draftAdded

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (draftAdded > 0) Color(0xFF271C33) else Color(0xFF1A1422))
            .border(
                width = 1.2.dp,
                color = if (draftAdded > 0) EmberGold else Color(0xFF2C2438),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        imageVector = icon,
                        contentDescription = statName,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = statName,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Value Display & Plus / Minus Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$currentValue" + if (draftAdded > 0) " ➔ $totalValue" else "",
                        color = if (draftAdded > 0) EmberGlow else Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    // Minus Button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (draftAdded > 0) Color(0xFF38294A) else Color(0xFF221B2C))
                            .border(1.dp, if (draftAdded > 0) Color.LightGray else Color(0xFF383044), CircleShape)
                            .clickable(enabled = draftAdded > 0) { onSubtract() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("-", color = if (draftAdded > 0) Color.White else Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    // Plus Button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (canAddMore) EmberGold else Color(0xFF2A2335))
                            .clickable(enabled = canAddMore) { onAdd() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase $statName",
                            tint = if (canAddMore) Color(0xFF140F1A) else Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Live Derived Benefit
            Text(
                text = derivedText,
                color = if (draftAdded > 0) StaminaGreen else Color(0xFF9E98AA),
                fontSize = 11.5.sp,
                fontWeight = if (draftAdded > 0) FontWeight.SemiBold else FontWeight.Normal
            )

            // Lore / Description
            Text(
                text = description,
                color = Color(0xFF7E798A),
                fontSize = 10.5.sp,
                lineHeight = 14.sp
            )
        }
    }
}
