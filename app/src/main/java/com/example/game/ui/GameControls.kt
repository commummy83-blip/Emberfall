package com.example.game.ui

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Fireplace
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.TouchApp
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
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGoldDark
import com.example.ui.theme.HealthRed
import com.example.ui.theme.StaminaGreen
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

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
            .background(Color(0x33000000))
            .border(2.dp, Color(0x66FFFFFF), CircleShape)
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
    sizeDp: Int = 60,
    testTag: String,
    onTap: () -> Unit,
    onLongPressStart: (() -> Unit)? = null,
    onLongPressEnd: (() -> Unit)? = null
) {
    var isPressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                if (isPressed) primaryColor.copy(alpha = 0.5f)
                else Color(0x881E1926)
            )
            .border(
                width = 2.dp,
                color = if (isPressed) primaryColor else primaryColor.copy(alpha = 0.65f),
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
                tint = if (isPressed) Color.White else primaryColor,
                modifier = Modifier.size((sizeDp * 0.44f).dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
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
    interactPrompt: String?,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Left Side: Movement Joystick
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 28.dp)
        ) {
            VirtualJoystick(onMove = onMove)
        }

        // Center Bottom: Interaction Prompt (Touch Bonfire, Open Chest, Talk)
        if (interactPrompt != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 90.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xDD1B1522))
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

        // Right Side: Combat Action Cluster (Attack, Heavy, Roll, Block/Parry, Flask)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 24.dp)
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
                    ActionButton(
                        icon = Icons.Default.Security,
                        label = "SHIELD",
                        primaryColor = Color(0xFF818CF8),
                        sizeDp = 54,
                        testTag = "block_shield_button",
                        onTap = onParry,
                        onLongPressStart = onBlockStart,
                        onLongPressEnd = onBlockEnd
                    )
                    ActionButton(
                        icon = Icons.Default.FlashOn,
                        label = "HEAVY",
                        primaryColor = Color(0xFFF97316),
                        sizeDp = 54,
                        testTag = "heavy_attack_button",
                        onTap = onHeavyAttack
                    )
                    ActionButton(
                        icon = Icons.Default.NearMe,
                        label = "ROLL",
                        primaryColor = StaminaGreen,
                        sizeDp = 58,
                        testTag = "dodge_roll_button",
                        onTap = onDodge
                    )
                    ActionButton(
                        icon = Icons.Default.SportsKabaddi,
                        label = "ATTACK",
                        primaryColor = EmberGold,
                        sizeDp = 68,
                        testTag = "light_attack_button",
                        onTap = onLightAttack
                    )
                }
            }
        }
    }
}
