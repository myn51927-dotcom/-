package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.GameViewModel
import com.example.game.UiState
import com.example.game.WorldData
import com.example.model.CompetitionType
import com.example.model.LandmarkKind
import kotlin.math.abs

@Composable
fun RivalsSheet(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    val snap = state.snapshot
    val sortedRivals = remember(snap.rivals) { snap.rivals.sortedByDescending { it.reputation } }
    SheetShell(title = "رقبای شهر (${snap.rivals.size} کفترباز هوش مصنوعی)", onClose = onClose) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(sortedRivals, key = { it.id }) { rival ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF173248))
                        .border(1.dp, Color(rival.roofColorHex).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .clickable { vm.openRival(rival.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(rival.roofColorHex)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${rival.skillLevel}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rival.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${rival.title} • تخصص: ${rival.specialtyFa}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
                        Text("اعتبار: ${rival.reputation} • تعداد کبوتر: ${rival.flock.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(onClick = { vm.openRival(rival.id) }, shape = RoundedCornerShape(10.dp)) { Text("بازدید و معامله") }
                }
            }
        }
    }
}

@Composable
fun RivalDetailSheet(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    val rival = state.snapshot.rivals.firstOrNull { it.id == state.selectedRivalId } ?: return
    SheetShell(title = "بام ${rival.name} (${rival.title})", onClose = onClose) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("سطح مهارت: ${rival.skillLevel}/10", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        Text("دارایی: ${rival.coins} سکه • اعتبار: ${rival.reputation}", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { vm.setWaypoint("landmark_${rival.id}") }) {
                        Text("مسیریابی روی نقشه")
                    }
                }
            }
            items(rival.flock, key = { it.id }) { p ->
                val price = (p.marketValue * 1.15).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PigeonAvatar(p, size = 70.dp, animTime = state.animTime)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(p.name, color = Color.White, fontWeight = FontWeight.Bold)
                            RarityBadge(p.rarity)
                        }
                        Text("${p.breedName} • ${p.gender.labelFa}", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                        Text("پرواز ${p.flightPower} | زیبایی ${p.beauty}", color = Color(0xFF93C5FD), style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { vm.buyPigeonFromRival(rival.id, p.id) },
                        enabled = rival.flock.size > 1 && state.snapshot.coins >= price,
                    ) { Text("خرید\n$price") }
                }
            }
        }
    }
}

@Composable
fun ArenaSheet(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    val snap = state.snapshot
    var selectedId by remember(snap.pigeons) { mutableStateOf(state.selectedPigeonId ?: snap.pigeons.firstOrNull()?.id) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_arena_banner_1798666673945) else null

    SheetShell(title = "میدان مسابقات و جدول امتیازات", onClose = onClose) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                AsyncImage(
                    model = R.drawable.img_arena_banner_1798666673945,
                    contentDescription = stringResource(R.string.cd_arena_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 6f).clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            state.lastCompetitionResult?.let { res ->
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1A3C54))
                            .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "نتیجه مسابقه ${res.type.labelFa}: رتبه ${res.playerRank}!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (res.prizeEarned > 0) {
                            Text("جایزه دریافتی: +${res.prizeEarned} سکه", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                        }
                        res.standings.forEachIndexed { idx, e ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${idx + 1}. ${e.name}", color = if (e.isPlayer) MaterialTheme.colorScheme.secondary else Color.White)
                                Text("${e.score} امتیاز", color = Color(0xFFCBD5E1))
                            }
                        }
                    }
                }
            }

            item {
                Text("کبوتر شرکت‌کننده را انتخاب کنید:", style = MaterialTheme.typography.labelLarge, color = Color.White)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    snap.pigeons.forEach { p ->
                        FilterChip(
                            selected = selectedId == p.id,
                            onClick = { selectedId = p.id },
                            label = { Text("${p.name} (${p.rarity.labelFa})") },
                        )
                    }
                }
            }

            items(CompetitionType.entries) { type ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF173248)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(type.labelFa, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text(type.descFa, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("ورودی: ${type.entryFee} • جایزه اول: ${type.prizeFirst} سکه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Button(
                            onClick = { selectedId?.let { vm.startCompetition(type, it) } },
                            enabled = selectedId != null && snap.coins >= type.entryFee,
                            modifier = Modifier.testTag("start_comp_${type.name.lowercase()}"),
                        ) { Text("شروع رقابت") }
                    }
                }
            }

            item {
                Text("جدول برترین کفتربازهای شهر", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                val topList = (snap.rivals.map { it.name to it.reputation } + (snap.playerName + " (شما)" to snap.reputation))
                    .sortedByDescending { it.second }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    topList.take(11).forEachIndexed { idx, (name, rep) ->
                        val isMe = name.contains("(شما)")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isMe) Color(0xFF1F4E68) else Color(0xFF142B3D))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${idx + 1}. $name", color = if (isMe) MaterialTheme.colorScheme.secondary else Color.White)
                            Text("$rep اعتبار", color = Color(0xFFCBD5E1))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FlyingRaceOverlay(state: UiState, vm: GameViewModel) {
    val r = state.flyingRace
    val p = r.pigeon ?: return
    val progress = (r.elapsed / r.duration).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A2444), Color(0xFF1C5F8C), Color(0xFF7CC4E0))))
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 24.dp)) {
                Text("مسابقه کبوترپرانی زنده!", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    if (r.windZoneActive) "موج باد طلایی فعال است! ضربه بزنید!" else "انرژی را حفظ کنید و اوج بگیرید",
                    color = if (r.windZoneActive) Color(0xFFFDE047) else Color(0xFFE0F2FE),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = Color(0xFFF5B041))
            }

            // Live Altitude Visual Sky Arena
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp)) {
                val maxH = 140f
                val laneW = size.width / (r.rivalAltitudes.size + 1)
                // Wind band visual
                if (r.windZoneActive) {
                    drawRect(Color(0x28FDE047))
                }
                // Player pigeon marker
                val py = size.height * (1f - (r.playerAltitude / maxH).coerceIn(0.05f, 0.95f))
                drawCircle(Color(0xFF14B8A6), radius = 26f, center = Offset(laneW * 0.5f, py))
                drawCircle(Color.White, radius = 14f, center = Offset(laneW * 0.5f, py))
                // Rival markers
                r.rivalAltitudes.forEachIndexed { idx, (_, alt) ->
                    val ry = size.height * (1f - (alt / maxH).coerceIn(0.05f, 0.95f))
                    val cx = laneW * (idx + 1.5f)
                    drawCircle(Color(0xFFF472B6), radius = 18f, center = Offset(cx, ry))
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ارتفاع ${p.name}: ${r.playerAltitude.toInt()} متر • نفس: ${r.playerStamina.toInt()}٪", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = { vm.boostFlyingRace() },
                    modifier = Modifier.fillMaxWidth().height(64.dp).testTag("flying_boost_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (r.windZoneActive) Color(0xFFFACC15) else MaterialTheme.colorScheme.primary, contentColor = Color(0xFF061B26)),
                ) {
                    Icon(Icons.Rounded.Air, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("بال‌زدن و اوج‌گیری!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun WildCatchMiniGame(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    val target = state.activeCatchTarget ?: return
    val ring by rememberInfiniteTransition(label = "catch_ring").animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Reverse),
        label = "ring_scale",
    )
    val quality = (1f - abs(ring - 0.58f) * 2f).coerceIn(0f, 1f)

    SheetShell(title = "صید کبوتر آزاد در ${target.locationName}", onClose = onClose) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PigeonAvatar(target.pigeon, size = 104.dp, animTime = state.animTime)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(target.pigeon.breedName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                RarityBadge(target.pigeon.rarity)
            }
            Text("وقتی دایره طلایی روی حلقه فیروزه‌ای افتاد دکمه صید را بزنید!", color = Color(0xFFCBD5E1), textAlign = TextAlign.Center)

            Canvas(modifier = Modifier.size(160.dp)) {
                val c = center
                drawCircle(Color(0xFF14B8A6), radius = size.minDimension * 0.29f, center = c, style = Stroke(width = 10f))
                drawCircle(Color(0xFFFACC15), radius = size.minDimension * 0.48f * ring, center = c, style = Stroke(width = 8f))
            }

            Button(
                onClick = { vm.resolveCatchAttempt(quality) },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("catch_attempt_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("پرتاب تور و گرفتن کبوتر!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CityMapSheet(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    val snap = state.snapshot
    val landmarks = remember(snap.rivals) { WorldData.allLandmarks(snap.rivals) }
    SheetShell(title = "نقشه کامل شهر دنیای کفتر‌بازی", onClose = onClose) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text("مکان‌های اصلی شهر (لمس برای انتقال سریع)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
            items(landmarks.filter { it.kind != LandmarkKind.RIVAL_HOUSE }, key = { it.id }) { lm ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF173248))
                        .clickable { vm.teleportToLandmark(lm) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lm.nameFa, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(lm.subtitleFa, color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(onClick = { vm.teleportToLandmark(lm) }) { Text("رفتن") }
                }
            }
            item { Text("کبوترهای آزاد دیده‌شده (${snap.wildPigeons.size})", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFDE047)) }
            items(snap.wildPigeons, key = { it.id }) { wp ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF173248)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("${wp.locationName} • ${wp.pigeon.breedName}", color = Color.White)
                        RarityBadge(wp.pigeon.rarity)
                    }
                    Button(onClick = {
                        vm.teleportToLandmark(
                            com.example.model.WorldLandmark(
                                wp.id, wp.locationName, "", LandmarkKind.PARK_SQUARE, wp.x, wp.z, 20f, 20f, 0f, 0, 0
                            )
                        )
                    }) { Text("رفتن") }
                }
            }
        }
    }
}

@Composable
fun MissionsSheet(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    SheetShell(title = "مأموریت‌های شهر", onClose = onClose) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(state.snapshot.missions, key = { it.id }) { m ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(m.titleFa, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(m.descriptionFa, color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { (m.progress.toFloat() / m.target).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)))
                        Text("${m.progress}/${m.target} • جایزه: ${m.rewardCoins} سکه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(
                        onClick = { vm.claimMissionReward(m.id) },
                        enabled = m.completed && !m.claimed,
                    ) { Text(if (m.claimed) "دریافت شد" else if (m.completed) "جایزه!" else "در حال انجام") }
                }
            }
        }
    }
}

@Composable
fun SettingsSheet(state: UiState, vm: GameViewModel, onClose: () -> Unit) {
    val s = state.snapshot.settings
    SheetShell(title = "تنظیمات بازی", onClose = onClose) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("حالت دوربین پیش‌فرض", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = s.defaultCameraMode != "FIRST_PERSON",
                            onClick = { vm.updateSettings(s.copy(defaultCameraMode = "THIRD_PERSON")) },
                            label = { Text("سوم‌شخص (پشت شخصیت)") },
                        )
                        FilterChip(
                            selected = s.defaultCameraMode == "FIRST_PERSON",
                            onClick = { vm.updateSettings(s.copy(defaultCameraMode = "FIRST_PERSON")) },
                            label = { Text("اول‌شخص (چشم شخصیت)") },
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("کیفیت گرافیک", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.example.model.GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = s.graphicsQuality == q,
                                onClick = { vm.updateSettings(s.copy(graphicsQuality = q)) },
                                label = { Text(q.labelFa) },
                            )
                        }
                    }
                }
            }
            item {
                Column {
                    Text("حساسیت چرخش دوربین: ${"%.1f".format(s.cameraSensitivity)}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = s.cameraSensitivity,
                        onValueChange = { vm.updateSettings(s.copy(cameraSensitivity = it)) },
                        valueRange = 0.5f..2.2f,
                    )
                }
            }
            item {
                Column {
                    Text("فاصله دوربین سوم‌شخص: ${s.thirdPersonDistance.toInt()}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = s.thirdPersonDistance,
                        onValueChange = { vm.updateSettings(s.copy(thirdPersonDistance = it)) },
                        valueRange = 240f..680f,
                    )
                }
            }
            item {
                Column {
                    Text("اندازه کنترل‌ها و جوی‌استیک: ${(s.controlScale * 100).toInt()}٪", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = s.controlScale,
                        onValueChange = { vm.updateSettings(s.copy(controlScale = it)) },
                        valueRange = 0.8f..1.25f,
                    )
                }
            }
            item {
                SettingToggleRow("صدای کبوترها و جلوه‌های صوتی", s.soundEnabled) {
                    vm.updateSettings(s.copy(soundEnabled = it))
                }
            }
            item {
                SettingToggleRow("چرخه سریع شب و روز", s.fastTime) {
                    vm.updateSettings(s.copy(fastTime = it))
                }
            }
            item {
                SettingToggleRow("آب‌وهوای متغیر (باران، برف، باد)", s.weatherEnabled) {
                    vm.updateSettings(s.copy(weatherEnabled = it))
                }
            }
            item {
                Button(
                    onClick = { vm.persistNow(); onClose() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text("ذخیره تنظیمات و بستن") }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF173248)).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
