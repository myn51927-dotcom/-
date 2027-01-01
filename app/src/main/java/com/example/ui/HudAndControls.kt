package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game.UiState
import com.example.game.WorldData
import com.example.model.ActiveSheet
import com.example.model.CameraMode
import com.example.model.LandmarkKind
import kotlin.math.hypot

@Composable
fun GameHudOverlay(
    state: UiState,
    onJoystick: (Float, Float) -> Unit,
    onOrbit: (Float, Float) -> Unit,
    onZoom: (Float) -> Unit,
    onInteract: () -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit,
    onHome: () -> Unit,
    onMenu: () -> Unit,
    onDismissToast: () -> Unit,
    onNextDay: () -> Unit,
    onToggleCameraMode: () -> Unit,
    onRunToggle: (Boolean) -> Unit,
    onJump: () -> Unit,
    onQuickFeed: () -> Unit,
    onQuickWater: () -> Unit,
) {
    val snap = state.snapshot
    val ctrlScale = snap.settings.controlScale.coerceIn(0.8f, 1.25f)
    val hourInt = snap.timeOfDay.toInt() % 24
    val minInt = ((snap.timeOfDay - hourInt) * 60).toInt().coerceIn(0, 59)
    val clockStr = "%02d:%02d".format(hourInt, minInt)
    val unclaimedMissions = snap.missions.count { it.completed && !it.claimed }

    Box(modifier = Modifier.fillMaxSize()) {
        // Right-side transparent camera-look drag pad (allows simultaneous left joystick + right camera look!)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onOrbit(-dragAmount.x * 0.0055f, dragAmount.y * 0.0032f)
                        }
                    },
            )
        }

        // ---- COMPACT LANDSCAPE TOP BAR ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Stats pills
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HudPill("${snap.coins} سکه", MaterialTheme.colorScheme.secondary, "hud_coins")
                    HudPill("${snap.pigeons.size}/${snap.rooftop.maxCapacity} پرنده", MaterialTheme.colorScheme.primary, "hud_flock")
                    HudPill("اعتبار ${snap.reputation}", Color(0xFF38BDF8), "hud_rep")
                }
                Surface(
                    onClick = onNextDay,
                    color = Color(0xB80E2233),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .testTag("hud_time_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                        Text(
                            "روز ${snap.day} • $clockStr • ${snap.season.labelFa} • ${snap.weather.labelFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            // Center compact toast banner
            AnimatedVisibility(visible = state.toastMessage != null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                state.toastMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xDD102C40))
                            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .clickable { onDismissToast() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(msg, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Minimap + Settings + Menu
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                MiniMapWidget(state = state, onClick = { onOpenSheet(ActiveSheet.MAP) })
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { onOpenSheet(ActiveSheet.SETTINGS) },
                        modifier = Modifier.clip(CircleShape).background(Color(0xB80E2233)).testTag("hud_settings_button"),
                    ) { Icon(Icons.Rounded.Settings, contentDescription = "تنظیمات", tint = Color.White, modifier = Modifier.size(20.dp)) }
                    IconButton(
                        onClick = onMenu,
                        modifier = Modifier.clip(CircleShape).background(Color(0xB80E2233)).testTag("hud_menu_button"),
                    ) { Icon(Icons.Rounded.Menu, contentDescription = "منوی بازی", tint = Color.White, modifier = Modifier.size(20.dp)) }
                }
            }
        }

        // ---- PHYSICAL LEFT / RIGHT LANDSCAPE DUAL-HAND CONTROLS ----
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                // LEFT: Virtual Movement Joystick + Run + Home
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoundActionChip(
                            icon = Icons.Rounded.DirectionsRun,
                            label = if (state.isRunning) "دویدن روشن" else "دویدن",
                            bg = if (state.isRunning) Color(0xDDF5B041) else Color(0xBB0E2233),
                            tint = if (state.isRunning) Color(0xFF0A1D2B) else Color.White,
                            tag = "run_button",
                            onClick = { onRunToggle(!state.isRunning) },
                        )
                        RoundActionChip(
                            icon = Icons.Rounded.Home,
                            label = "خانه",
                            bg = Color(0xCC0E7490),
                            tint = Color.White,
                            tag = "quick_home_btn",
                            onClick = onHome,
                        )
                    }
                    VirtualJoystick(sizeDp = (108 * ctrlScale).dp, onMove = onJoystick)
                }

                // CENTER: Compact Quick Navigation Dock + Contextual Interact prompt
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedVisibility(visible = state.nearbyWildPigeon != null || state.nearbyLandmark != null) {
                        val label = state.nearbyWildPigeon?.let { "گرفتن کبوتر آزاد (${it.pigeon.rarity.labelFa})" }
                            ?: state.nearbyLandmark?.let { "ورود به ${it.nameFa}" } ?: ""
                        Button(
                            onClick = onInteract,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.nearbyWildPigeon != null) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                                contentColor = Color(0xFF061923),
                            ),
                            modifier = Modifier.height(48.dp).testTag("interact_button"),
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xD60E2233))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DockActionButton("لانه", Icons.Rounded.Pets, "dock_loft") { onOpenSheet(ActiveSheet.LOFT) }
                            DockActionButton("بازار", Icons.Rounded.Storefront, "dock_bazaar") { onOpenSheet(ActiveSheet.BAZAAR) }
                            DockActionButton("مسابقه", Icons.Rounded.EmojiEvents, "dock_arena") { onOpenSheet(ActiveSheet.ARENA) }
                            DockActionButton("رقبا", Icons.Rounded.Groups, "dock_rivals") { onOpenSheet(ActiveSheet.RIVALS) }
                            DockActionButton(
                                if (unclaimedMissions > 0) "مأموریت ($unclaimedMissions)" else "مأموریت",
                                Icons.Rounded.TaskAlt,
                                "dock_missions",
                                highlight = unclaimedMissions > 0,
                            ) { onOpenSheet(ActiveSheet.MISSIONS) }
                            DockActionButton("نقشه", Icons.Rounded.Map, "dock_map") { onOpenSheet(ActiveSheet.MAP) }
                        }
                    }
                }

                // RIGHT: Camera Mode (1st / 3rd), Zoom, Jump, Quick Feed, Quick Water, Interact!
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.cameraMode == CameraMode.THIRD_PERSON) {
                            IconButton(
                                onClick = { onZoom(-0.14f) },
                                modifier = Modifier.clip(CircleShape).background(Color(0xB80E2233)).testTag("zoom_out_btn"),
                            ) { Icon(Icons.Rounded.Remove, contentDescription = "دورتر", tint = Color.White, modifier = Modifier.size(18.dp)) }
                            IconButton(
                                onClick = { onZoom(0.14f) },
                                modifier = Modifier.clip(CircleShape).background(Color(0xB80E2233)).testTag("zoom_in_btn"),
                            ) { Icon(Icons.Rounded.Add, contentDescription = "نزدیک‌تر", tint = Color.White, modifier = Modifier.size(18.dp)) }
                        }
                        Surface(
                            onClick = onToggleCameraMode,
                            color = if (state.cameraMode == CameraMode.FIRST_PERSON) Color(0xE0F5B041) else Color(0xCC0E2233),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                .testTag("camera_mode_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Videocam,
                                    contentDescription = "تغییر دوربین",
                                    tint = if (state.cameraMode == CameraMode.FIRST_PERSON) Color(0xFF0A1D2B) else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    state.cameraMode.labelFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.cameraMode == CameraMode.FIRST_PERSON) Color(0xFF0A1D2B) else Color.White,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundActionChip(Icons.Rounded.Restaurant, "غذا", Color(0xCCF59E0B), Color(0xFF1F1200), "quick_feed_btn", onQuickFeed)
                        RoundActionChip(Icons.Rounded.WaterDrop, "آب", Color(0xCC38BDF8), Color(0xFF042030), "quick_water_btn", onQuickWater)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundActionChip(Icons.Rounded.ArrowUpward, "پرش", Color(0xCC14B8A6), Color(0xFF042228), "jump_button", onJump)
                        RoundActionChip(Icons.Rounded.TouchApp, "تعامل", Color(0xCCD97706), Color.White, "right_interact_btn", onInteract)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundActionChip(
    icon: ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun HudPill(label: String, accent: Color, testTag: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xC20D2030))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag(testTag),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DockActionButton(
    label: String,
    icon: ImageVector,
    tag: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) MaterialTheme.colorScheme.secondary else Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun VirtualJoystick(sizeDp: Dp = 108.dp, onMove: (Float, Float) -> Unit) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 42f

    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color(0x660B1D2C))
            .border(2.dp, Color.White.copy(alpha = 0.30f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val cand = knob + dragAmount
                        val d = hypot(cand.x, cand.y)
                        knob = if (d > maxRadius) Offset(cand.x / d * maxRadius, cand.y / d * maxRadius) else cand
                        onMove(knob.x / maxRadius, -knob.y / maxRadius)
                    },
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(sizeDp * 0.88f)) {
            val c = center
            drawCircle(Color.White.copy(alpha = 0.14f), radius = maxRadius * 0.56f, center = c)
            drawCircle(Color(0xDD14B8A6), radius = 20f, center = Offset(c.x + knob.x, c.y + knob.y))
            drawCircle(Color.White.copy(alpha = 0.72f), radius = 7f, center = Offset(c.x + knob.x, c.y + knob.y))
        }
    }
}

@Composable
private fun MiniMapWidget(state: UiState, onClick: () -> Unit) {
    val snap = state.snapshot
    val landmarks = remember(snap.rivals) { WorldData.allLandmarks(snap.rivals) }
    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC0D2234))
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("minimap_button"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val sx = size.width / WorldData.WORLD_SIZE
            val sy = size.height / WorldData.WORLD_SIZE
            for (lm in landmarks) {
                val col = when (lm.kind) {
                    LandmarkKind.HOME_ROOFTOP -> Color(0xFF4ADE80)
                    LandmarkKind.BAZAAR_PIGEON -> Color(0xFFF5B041)
                    LandmarkKind.SHOP_SUPPLIES -> Color(0xFFFB923C)
                    LandmarkKind.SHOP_CONSTRUCTION -> Color(0xFF94A3B8)
                    LandmarkKind.ARENA -> Color(0xFF38BDF8)
                    LandmarkKind.PARK_SQUARE -> Color(0xFF22C55E)
                    LandmarkKind.RIVAL_HOUSE -> Color(0xFFF472B6)
                }
                drawCircle(col, radius = if (lm.kind == LandmarkKind.RIVAL_HOUSE) 2.2f else 3.5f, center = Offset(lm.x * sx, lm.z * sy))
            }
            for (wp in snap.wildPigeons) {
                drawCircle(Color(0xFFFDE047), radius = 2.4f, center = Offset(wp.x * sx, wp.z * sy))
            }
            drawCircle(Color.White, radius = 4.2f, center = Offset(snap.playerX * sx, snap.playerZ * sy))
            drawCircle(Color(0xFF14B8A6), radius = 2.5f, center = Offset(snap.playerX * sx, snap.playerZ * sy))
        }
    }
}
