package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberGlow

@Composable
fun NpcDialogueDialog(
    onDismiss: () -> Unit
) {
    var dialogueStep by remember { mutableStateOf(0) }

    val dialogueLines = listOf(
        "Ah... another wanderer drawn to the fading embers. Tell me, do you also hear the bell toll beneath the stone?",
        "Past these arches lie the Sunken Crypts. The dead do not rest easily down there. Watch your stamina, stranger—many a warrior met their end swinging recklessly.",
        "Beyond the crypts waits the Throne of Cinders, where Lord Malakor watches over the molten hearth. If you dare challenge him, time your rolls through his shockwaves and deflect his thrusts.",
        "Take heart. So long as the bonfire burns, your ashes can rise anew. May the embers guide your blade."
    )

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF140F1A))
                .border(2.dp, EmberGold, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                            imageVector = Icons.Default.Face,
                            contentDescription = "NPC",
                            tint = EmberGlow,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "KAELEN, THE CRESTFALLEN",
                            color = EmberGlow,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1F1726))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "\"${dialogueLines[dialogueStep]}\"",
                        color = Color(0xFFE2DCEB),
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 20.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (dialogueStep < dialogueLines.size - 1) {
                        Button(
                            onClick = { dialogueStep++ },
                            colors = ButtonDefaults.buttonColors(containerColor = EmberGold)
                        ) {
                            Text("Next...", color = Color(0xFF140F1A), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = EmberGold)
                        ) {
                            Text("Farewell", color = Color(0xFF140F1A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
