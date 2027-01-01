package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

@Composable
fun MainMenuScreen(
    hasSavedGame: Boolean,
    savedDay: Int,
    savedCoins: Int,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
) {
    val pulse by rememberInfiniteTransition(label = "menu_pulse").animateFloat(
        initialValue = 0.88f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_hero_1798666661515)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_menu_hero_1798666661515,
            contentDescription = stringResource(R.string.cd_menu_hero),
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xEE0B1C2B),
                            Color(0xAA0B1C2B),
                            Color(0x440B1C2B),
                            Color(0x880B1C2B),
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 34.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .background(Color(0x88102A3D), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        "Rooftop Pigeon Master • شبیه‌ساز سه‌بعدی",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "دنیای کفتر‌بازی",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alpha(pulse),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "دوربین اول‌شخص و سوم‌شخص • پرورش، ژنتیک، شجره‌نامه، بازار، رقبا و مسابقات",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFE2D8C7),
                )
            }

            Column(
                modifier = Modifier.widthIn(min = 240.dp, max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (hasSavedGame) {
                    Button(
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("continue_game_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("ادامه بازی (روز $savedDay • $savedCoins)", style = MaterialTheme.typography.titleMedium)
                    }
                }

                Button(
                    onClick = onNewGame,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("new_game_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasSavedGame) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        contentColor = Color(0xFF0A1D2B),
                    ),
                ) {
                    Text(
                        if (hasSavedGame) "شروع بازی جدید" else "شروع بازی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("menu_settings_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("تنظیمات", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }

                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("exit_game_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFFCA5A5))
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("خروج", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFCA5A5))
                }
            }
        }
    }
}
