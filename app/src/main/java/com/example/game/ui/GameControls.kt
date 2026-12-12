package com.example.game.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Fireplace
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.Vector3
import com.example.game.model.RollTier
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.HealthRed
import com.example.ui.theme.StaminaGreen
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Vector3) -> Unit
) {
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 55f

    Box(
        modifier = modifier
            .size(140.dp)
            .clip(CircleShape)
            .background(Color(0x38000000))
            .border(2.dp, Color(0x66D4CEE2), CircleShape)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val drag = offset - center
                        val dist = drag.getDistance()
                        val clampedDist = min(dist, maxRadius)
                        val angle = atan2(drag.y, drag.x)
                        val clamped = Offset(cos(angle) * clampedDist, sin(angle) * clampedDist)
                        thumbOffset = clamped
                        onMove(Vector3(clamped.x / maxRadius, clamped.y / maxRadius, 0f))
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val newOffset = thumbOffset + dragAmount
                        val dist = newOffset.getDistance()
                        val angle = atan2(newOffset.y, newOffset.x)
                        val clampedDist = min(dist, maxRadius)
                        val clamped = Offset(cos(angle) * clampedDist, sin(angle) * clampedDist)
                        thumbOffset = clamped
                        onMove(Vector3(clamped.x / maxRadius, clamped.y / maxRadius, 0f))
                    },
                    onDragEnd = {
                        thumbOffset = Offset.Zero
                        onMove(Vector3(0f, 0f, 0f))
                    },
                    onDragCancel = {
                        thumbOffset = Offset.Zero
                        onMove(Vector3(0f, 0f, 0f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Center Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.x.toInt(), thumbOffset.y.toInt()) }
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xEEF5A623), Color(0xAA995500))
                    )
                )
                .border(1.5.dp, Color(0xFFFFD166), CircleShape)
        )
    }
}

@Composable
fun ActionButton(
    icon: ImageVector,
    label: String,
    primaryColor: Color,
    staminaCost: Int? = null,
    hasEnoughStamina: Boolean = true,
    sizeDp: Int = 60,
    testTag: String,
    onTap: () -> Unit,
    onLongPressStart: (() -> Unit)? = null,
    onLongPressEnd: (() -> Unit)? = null
) {
    var isPressed by remember { mutableStateOf(false) }

    val effectiveColor = if (hasEnoughStamina) primaryColor else primaryColor.copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                if (isPressed) effectiveColor.copy(alpha = 0.5f)
                else Color(0x881E1926)
            )
            .border(
                width = 2.dp,
                color = if (isPressed) effectiveColor else effectiveColor.copy(alpha = 0.65f),
                shape = CircleShape
            )
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        onLongPressStart?.invoke()
                        val released = tryAwaitRelease()
                        isPressed = false
                        onLongPressEnd?.invoke()
                        if (released && onLongPressStart == null) {
                            onTap()
                        }
                    },
                    onTap = {
                        onTap()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isPressed) Color.White else effectiveColor,
                modifier = Modifier.size((sizeDp * 0.40f).dp)
            )
            Text(
                text = label,
                color = if (hasEnoughStamina) Color.White else Color(0xFF888295),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            if (staminaCost != null) {
                Text(
                    text = "-$staminaCost",
                    color = if (hasEnoughStamina) StaminaGreen else HealthRed,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun CombatControlsLayout(
    onMove: (Vector3) -> Unit,
    onLightAttack: () -> Unit,
    onHeavyAttack: () -> Unit,
    onDodge: () -> Unit,
    onBlockStart: () -> Unit,
    onBlockEnd: () -> Unit,
    onParry: () -> Unit,
    onFlask: () -> Unit,
    onFireResin: () -> Unit,
    onLockOn: () -> Unit,
    currentStamina: Float,
    maxStamina: Float,
    lightAttackCost: Float,
    heavyAttackCost: Float,
    dodgeCost: Float,
    rollTier: RollTier,
    comboStep: Int,
    isInvulnerable: Boolean,
    interactPrompt: String?,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canAffordLight = currentStamina >= lightAttackCost * 0.7f
    val canAffordHeavy = currentStamina >= heavyAttackCost
    val canAffordDodge = currentStamina >= dodgeCost

    val isStaminaExhausted = currentStamina < 15f
    val infiniteTransition = rememberInfiniteTransition(label = "stamina_pulse")
    val staminaPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stamina_pulse_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Left Side: Movement Joystick + Low Stamina Warning
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 26.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isStaminaExhausted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HealthRed.copy(alpha = staminaPulseAlpha * 0.4f))
                            .border(1.dp, HealthRed, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Exhausted",
                            tint = HealthRed,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "STAMINA EXHAUSTED",
                            color = Color(0xFFFFB3B3),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                VirtualJoystick(onMove = onMove)
            }
        }

        // Center Bottom: Interaction Prompt (Touch Bonfire, Open Chest, Talk)
        if (interactPrompt != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 90.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xEE1B1522))
                    .border(1.5.dp, EmberGold, RoundedCornerShape(24.dp))
                    .testTag("interact_button")
                    .pointerInput(Unit) {
                        detectTapGestures { onInteract() }
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = "Interact",
                        tint = EmberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = interactPrompt,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Center-Right: Active Dodge i-Frames indicator badge
        if (isInvulnerable) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCC005577))
                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "INVULNERABLE (i-Frames)",
                    color = Color(0xFFBAE6FD),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        // Right Side: Combat Action Cluster (Attack, Heavy, Roll, Block/Parry, Flask)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Secondary row: Quick Consumable & Lock-On
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionButton(
                        icon = Icons.Default.Fireplace,
                        label = "RESIN",
                        primaryColor = Color(0xFFFF7700),
                        sizeDp = 46,
                        testTag = "fire_resin_button",
                        onTap = onFireResin
                    )
                    ActionButton(
                        icon = Icons.Default.LocalPharmacy,
                        label = "ESTUS",
                        primaryColor = HealthRed,
                        sizeDp = 50,
                        testTag = "flask_button",
                        onTap = onFlask
                    )
                    ActionButton(
                        icon = Icons.Default.CenterFocusStrong,
                        label = "LOCK",
                        primaryColor = Color(0xFF38BDF8),
                        sizeDp = 46,
                        testTag = "lock_on_button",
                        onTap = onLockOn
                    )
                }

                // Main Combat Diamond: Light Attack, Heavy Attack, Dodge, Block/Parry
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shield Block / Parry
                    ActionButton(
                        icon = Icons.Default.Security,
                        label = "PARRY",
                        primaryColor = Color(0xFF818CF8),
                        staminaCost = 20,
                        hasEnoughStamina = currentStamina >= 20f,
                        sizeDp = 54,
                        testTag = "block_shield_button",
                        onTap = onParry,
                        onLongPressStart = onBlockStart,
                        onLongPressEnd = onBlockEnd
                    )

                    // Heavy Attack
                    ActionButton(
                        icon = Icons.Default.FlashOn,
                        label = "HEAVY",
                        primaryColor = Color(0xFFF97316),
                        staminaCost = heavyAttackCost.toInt(),
                        hasEnoughStamina = canAffordHeavy,
                        sizeDp = 54,
                        testTag = "heavy_attack_button",
                        onTap = onHeavyAttack
                    )

                    // Dodge Roll
                    ActionButton(
                        icon = Icons.Default.NearMe,
                        label = "ROLL",
                        primaryColor = StaminaGreen,
                        staminaCost = dodgeCost.toInt(),
                        hasEnoughStamina = canAffordDodge,
                        sizeDp = 58,
                        testTag = "dodge_roll_button",
                        onTap = onDodge
                    )

                    // Light Attack (With Combo Step Indicator)
                    val attackLabel = if (comboStep > 0) "ATK $comboStep" else "ATTACK"
                    ActionButton(
                        icon = Icons.Default.SportsKabaddi,
                        label = attackLabel,
                        primaryColor = EmberGold,
                        staminaCost = lightAttackCost.toInt(),
                        hasEnoughStamina = canAffordLight,
                        sizeDp = 68,
                        testTag = "light_attack_button",
                        onTap = onLightAttack
                    )
                }
            }
        }
    }
}
