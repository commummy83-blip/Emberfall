package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Fireplace
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.combat.EnemyEntity
import com.example.game.combat.PlayerCombat
import com.example.game.model.WorldRegion
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import com.example.ui.theme.HealthRedDark
import com.example.ui.theme.PoiseYellow
import com.example.ui.theme.StaminaGreen
import com.example.ui.theme.StaminaGreenDark

@Composable
fun StatBar(
    current: Float,
    max: Float,
    fillColor: Color,
    bgColor: Color,
    label: String? = null,
    heightDp: Int = 14,
    modifier: Modifier = Modifier
) {
    val progress = (current / max.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "stat_bar")

    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(bgColor)
            .border(1.dp, Color(0x66000000), RoundedCornerShape(3.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(heightDp.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(fillColor.copy(alpha = 0.85f), fillColor)
                    )
                )
        )
        if (label != null) {
            Text(
                text = label,
                color = Color(0xFFF1EEF7),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
            )
        }
    }
}

@Composable
fun GameHud(
    player: PlayerCombat,
    currentRegion: WorldRegion,
    activeBoss: EnemyEntity?,
    onOpenInventory: () -> Unit,
    onOpenProgression: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Top Header Row: Player Vitals (Left) & Souls + Region + Menu (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Vitals Cluster (Health, Stamina, Poise)
            Column(
                modifier = Modifier.width(190.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Health Bar with numerical readout
                StatBar(
                    current = player.currentHp,
                    max = player.stats.maxHealth,
                    fillColor = HealthRed,
                    bgColor = HealthRedDark,
                    label = "HP ${player.currentHp.toInt()} / ${player.stats.maxHealth.toInt()}",
                    heightDp = 16,
                    modifier = Modifier.fillMaxWidth()
                )

                // Stamina Bar with numerical readout
                StatBar(
                    current = player.currentStamina,
                    max = player.stats.maxStamina,
                    fillColor = StaminaGreen,
                    bgColor = StaminaGreenDark,
                    label = "STAM ${player.currentStamina.toInt()} / ${player.stats.maxStamina.toInt()}",
                    heightDp = 13,
                    modifier = Modifier.fillMaxWidth(0.92f)
                )

                // Poise Bar
                StatBar(
                    current = player.currentPoise,
                    max = player.stats.maxPoise,
                    fillColor = PoiseYellow,
                    bgColor = Color(0xFF3E3314),
                    label = "POISE ${player.currentPoise.toInt()}",
                    heightDp = 9,
                    modifier = Modifier.fillMaxWidth(0.78f)
                )

                // Quick Item Status Indicators (Flasks & Buffs)
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Crimson Flask count badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xAA18121E))
                            .border(1.dp, HealthRed, RoundedCornerShape(12.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalPharmacy,
                            contentDescription = "Flasks",
                            tint = HealthRed,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${player.equipment.crimsonFlasks}/${player.equipment.maxCrimsonFlasks}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Fire buff indicator if active
                    if (player.fireBuffTimer > 0f) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xAA2B1100))
                                .border(1.dp, Color(0xFFFF6600), RoundedCornerShape(12.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fireplace,
                                contentDescription = "Fire Buff",
                                tint = Color(0xFFFF8800),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${player.fireBuffTimer.toInt()}s",
                                color = Color(0xFFFFB300),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Right: Gathered Souls, Progression / Stats Button, Inventory Button
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Souls Counter (Clickable to open Stats / Level-up!)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xEE191422))
                            .border(1.dp, EmberGold, RoundedCornerShape(16.dp))
                            .clickable { onOpenProgression() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "Souls",
                            tint = EmberGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${player.stats.souls}",
                            color = EmberGlow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // Dedicated Stats & Level Up Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xDD191422))
                            .border(1.5.dp, Color(0xFFF59E0B), CircleShape)
                            .testTag("progression_button")
                            .clickable { onOpenProgression() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Character Progression",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Inventory & Equipment Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xDD191422))
                            .border(1.5.dp, EmberGold, CircleShape)
                            .testTag("inventory_button")
                            .clickable { onOpenInventory() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backpack,
                            contentDescription = "Inventory",
                            tint = EmberGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Region Name Label
                Text(
                    text = currentRegion.displayName,
                    color = Color(0xFFD4CEE2),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Top-Center: Cinematic Boss Health Bar (Visible when fighting Boss)
        AnimatedVisibility(
            visible = activeBoss != null && activeBoss.isAlive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (activeBoss != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = activeBoss.type.displayName.uppercase(),
                        color = Color(0xFFFFEEEE),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = if (activeBoss.bossPhase == 2) "— LORD OF THE ASHEN HEARTH (PHASE II) —" else "— TYRANT OF CINDERS —",
                        color = if (activeBoss.bossPhase == 2) Color(0xFFFF6622) else Color(0xFFC7B89E),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Boss Health Bar with numerical text
                    StatBar(
                        current = activeBoss.currentHp,
                        max = activeBoss.type.maxHp,
                        fillColor = if (activeBoss.bossPhase == 2) Color(0xFFFF2200) else HealthRed,
                        bgColor = Color(0xFF2E0909),
                        label = "${activeBoss.currentHp.toInt()} / ${activeBoss.type.maxHp.toInt()}",
                        heightDp = 15,
                        modifier = Modifier
                            .fillMaxWidth(0.94f)
                            .border(1.dp, EmberGold, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}
