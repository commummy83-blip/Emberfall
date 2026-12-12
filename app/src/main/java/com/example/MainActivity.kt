package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameViewModel
import com.example.game.ui.BonfireDialog
import com.example.game.ui.CombatControlsLayout
import com.example.game.ui.DeathScreen
import com.example.game.ui.GameCanvas
import com.example.game.ui.GameHud
import com.example.game.ui.InventoryDialog
import com.example.game.ui.NpcDialogueDialog
import com.example.game.ui.VictoryScreen
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.StaminaGreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                EmberfallGameScreen()
            }
        }
    }
}

@Composable
fun EmberfallGameScreen(viewModel: GameViewModel = viewModel()) {
    var showGuideDialog by remember { mutableStateOf(false) }

    val activeBoss = viewModel.enemyManager.enemies.find { it.type.isBoss && it.isAlive }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-Screen 3D Isometric Game Canvas
        GameCanvas(
            player = viewModel.player,
            world = viewModel.world,
            enemies = viewModel.enemyManager.enemies,
            bloodstain = viewModel.enemyManager.currentBloodstain,
            particles = viewModel.particles,
            cameraPos = viewModel.cameraPos,
            lockedTargetId = viewModel.player.lockedTargetId,
            gameTime = viewModel.gameTime,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Heads-Up Display (Top Bar with Health, Stamina, Poise, Souls, Region, Boss bar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                GameHud(
                    player = viewModel.player,
                    currentRegion = viewModel.currentRegion,
                    activeBoss = activeBoss,
                    onOpenInventory = { viewModel.showInventoryDialog = true },
                    onOpenProgression = { viewModel.showProgressionScreen = true },
                    modifier = Modifier.weight(1f)
                )

                // Guide / Help Button
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, end = 12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xDD191422))
                        .border(1.5.dp, EmberGold, CircleShape)
                        .testTag("guide_button")
                        .clickable { showGuideDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Combat Guide",
                        tint = EmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 3. Combat Touch Controls (Movement Joystick + Action Cluster)
        val rollTier = viewModel.equipment.getRollTier(viewModel.stats.equipLoadMax)
        CombatControlsLayout(
            onMove = { viewModel.onJoystickMove(it) },
            onLightAttack = { viewModel.onLightAttack() },
            onHeavyAttack = { viewModel.onHeavyAttack() },
            onDodge = { viewModel.onDodge() },
            onBlockStart = { viewModel.onBlockStart() },
            onBlockEnd = { viewModel.onBlockEnd() },
            onParry = { viewModel.onParry() },
            onFlask = { viewModel.onFlask() },
            onFireResin = { viewModel.onFireResin() },
            onLockOn = { viewModel.onLockOnToggle() },
            currentStamina = viewModel.player.currentStamina,
            maxStamina = viewModel.stats.maxStamina,
            lightAttackCost = viewModel.equipment.weapon.staminaCostLight,
            heavyAttackCost = viewModel.equipment.weapon.staminaCostHeavy,
            dodgeCost = rollTier.staminaCost,
            rollTier = rollTier,
            comboStep = viewModel.player.comboStep,
            isInvulnerable = viewModel.player.isInvulnerable,
            interactPrompt = viewModel.interactPrompt,
            onInteract = { viewModel.onInteract() },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        )

        // 4. Death Screen Overlay
        AnimatedVisibility(
            visible = viewModel.isDead,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DeathScreen(
                lostSouls = viewModel.lostSoulsOnDeath,
                onRespawn = { viewModel.onRespawnAfterDeath() }
            )
        }

        // 5. Victory Screen Overlay
        AnimatedVisibility(
            visible = viewModel.showVictoryScreen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            VictoryScreen(
                onContinue = { viewModel.showVictoryScreen = false }
            )
        }

        // 6. Character Progression & Attributes Screen
        if (viewModel.showProgressionScreen) {
            com.example.game.ui.CharacterProgressionScreen(
                currentStats = viewModel.stats,
                equipment = viewModel.equipment,
                onConfirmAllocation = { v, e, s, d, cost ->
                    viewModel.onConfirmStatAllocation(v, e, s, d, cost)
                },
                onDismiss = { viewModel.showProgressionScreen = false }
            )
        }

        // 7. Bonfire Rest & Level-Up Modal
        if (viewModel.showBonfireDialog) {
            BonfireDialog(
                stats = viewModel.stats,
                currentRegion = viewModel.currentRegion,
                onRest = { viewModel.onRestAtBonfire() },
                onLevelUpStat = { viewModel.onLevelUpStat(it) },
                onOpenProgression = { viewModel.showProgressionScreen = true },
                onTravel = { viewModel.travelToRegion(it) },
                onDismiss = { viewModel.showBonfireDialog = false }
            )
        }

        // 8. Inventory & Blacksmith Modal
        if (viewModel.showInventoryDialog) {
            InventoryDialog(
                stats = viewModel.stats,
                equipment = viewModel.equipment,
                onEquipWeapon = { viewModel.onEquipWeapon(it) },
                onEquipShield = { viewModel.onEquipShield(it) },
                onEquipArmor = { viewModel.onEquipArmor(it) },
                onEquipTalisman = { viewModel.onEquipTalisman(it) },
                onUpgradeWeapon = { viewModel.onUpgradeWeapon() },
                onDismiss = { viewModel.showInventoryDialog = false }
            )
        }

        // 9. NPC Dialogue Modal
        if (viewModel.showNpcDialog) {
            NpcDialogueDialog(
                onDismiss = { viewModel.showNpcDialog = false }
            )
        }

        // 10. Lore & Combat Guide Dialog
        if (showGuideDialog) {
            CombatGuideDialog(
                onDismiss = { showGuideDialog = false }
            )
        }
    }
}

@Composable
fun CombatGuideDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF140F1A))
                .border(2.dp, EmberGold, RoundedCornerShape(16.dp))
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Cathedral Hero Image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, EmberGold, RoundedCornerShape(10.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dark_cathedral_1797088848630),
                        contentDescription = "Cathedral Ruins",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xDD140F1A))
                                )
                            )
                    )
                    Text(
                        text = "EMBERFALL GUIDE",
                        color = EmberGlow,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                GuideSection(
                    title = "Soulslike Combat Fundamentals",
                    body = "• Attack (Gold): Quick 3-hit combo. Low stamina cost.\n• Heavy (Orange): Smashes guard and deals devastating poise damage.\n• Roll (Green): Grants invulnerability frames (i-frames) through enemy swings and boss shockwaves.\n• Shield (Purple): Hold to block (consumes stamina on impact). Tap right before an enemy strike to Parry for an instant riposte counterattack!\n• Estus Flask (Red): Restores health. Refills when resting at bonfires."
                )

                Spacer(modifier = Modifier.height(10.dp))

                GuideSection(
                    title = "Boss Battles & Progression",
                    body = "• Malakor, The Ashbound Tyrant guards the Throne of Cinders. In Phase 2, he ignites into a fiery fury!\n• Watch for red danger indicators on the ground before devastating AoE attacks.\n• Defeating enemies grants Souls. Spend them at Bonfires to level up Vigor, Endurance, Strength, and Dexterity."
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Return to the Fray", color = Color(0xFF140F1A), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GuideSection(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1E1726))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = title, color = EmberGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(text = body, color = Color(0xFFDDD8E8), fontSize = 11.5.sp, lineHeight = 16.sp)
    }
}
