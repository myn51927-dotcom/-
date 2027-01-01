package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.game.GameViewModel
import com.example.game.GeneticsEngine
import com.example.game.UiState
import com.example.model.Gender
import com.example.model.Pigeon
import com.example.model.Rarity
import com.example.model.ShopItemType
import com.example.ui.theme.StatClean
import com.example.ui.theme.StatHappy
import com.example.ui.theme.StatHealth
import com.example.ui.theme.StatHunger
import com.example.ui.theme.StatThirst

@Composable
fun PigeonLoftSheet(
    state: UiState,
    vm: GameViewModel,
    onClose: () -> Unit,
) {
    val snap = state.snapshot
    var tabIndex by remember { mutableIntStateOf(0) }
    var renameTarget by remember { mutableStateOf<Pigeon?>(null) }
    var rarityFilter by remember { mutableStateOf<Rarity?>(null) }

    val selected = snap.pigeons.firstOrNull { it.id == state.selectedPigeonId } ?: snap.pigeons.firstOrNull()

    SheetShell(title = "پشت‌بام و لانه کبوترها (${snap.pigeons.size}/${snap.rooftop.maxCapacity})", onClose = onClose) {
        TabRow(selectedTabIndex = tabIndex, containerColor = Color(0xFF132C40)) {
            listOf("گله من", "جفت‌گیری و تخم", "شجره‌نامه", "مقایسه ژن").forEachIndexed { idx, label ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                )
            }
        }

        when (tabIndex) {
            0 -> {
                // Feed selector + Feed All
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(ShopItemType.SEED_BASIC, ShopItemType.SEED_PREMIUM, ShopItemType.SEED_GOLDEN).forEach { seed ->
                            val qty = snap.inventory[seed.name] ?: 0
                            FilterChip(
                                selected = state.selectedSeedType == seed,
                                onClick = { vm.selectSeedType(seed) },
                                label = { Text("${seed.labelFa} ($qty)") },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(selected = rarityFilter == null, onClick = { rarityFilter = null }, label = { Text("همه") })
                            Rarity.entries.forEach { r ->
                                FilterChip(
                                    selected = rarityFilter == r,
                                    onClick = { rarityFilter = r },
                                    label = { Text(r.labelFa) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { vm.feedAllPigeons() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("feed_all_button"),
                        ) { Text("تغذیه همه", style = MaterialTheme.typography.labelMedium) }
                    }
                }

                val filtered = if (rarityFilter == null) snap.pigeons else snap.pigeons.filter { it.rarity == rarityFilter }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { p ->
                        PigeonDetailCard(
                            pigeon = p,
                            animTime = state.animTime,
                            marketMult = snap.marketTrendMultiplier,
                            onSelect = { vm.selectPigeon(p.id) },
                            onFeed = { vm.feedPigeon(p.id) },
                            onWater = { vm.waterPigeon(p.id) },
                            onPet = { vm.petPigeon(p.id) },
                            onClean = { vm.cleanPigeon(p.id) },
                            onFly = { vm.toggleFlyPigeon(p.id) },
                            onRename = { renameTarget = p },
                            onSell = { vm.sellPigeon(p.id) },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(14.dp)) }
                }
            }

            1 -> BreedingAndEggsTab(state, vm, modifier = Modifier.weight(1f))

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            snap.pigeons.forEach { p ->
                                FilterChip(
                                    selected = selected?.id == p.id,
                                    onClick = { vm.selectPigeon(p.id) },
                                    label = { Text("${p.name} (${p.gender.labelFa})") },
                                )
                            }
                        }
                    }
                    if (selected != null) {
                        item { PigeonCertificateCard(selected, state.animTime) }
                        item { PedigreeTreeView(selected, snap.pigeons) }
                    }
                }
            }

            3 -> GeneticCompareTab(snap.pigeons, state.animTime, modifier = Modifier.weight(1f))
        }
    }

    renameTarget?.let { target ->
        var text by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("نام‌گذاری کبوتر") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نام جدید") },
                    singleLine = true,
                    modifier = Modifier.testTag("rename_pigeon_input"),
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.renamePigeon(target.id, text)
                    renameTarget = null
                }) { Text("ثبت نام") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("انصراف") } },
        )
    }
}

@Composable
private fun PigeonDetailCard(
    pigeon: Pigeon,
    animTime: Float,
    marketMult: Double,
    onSelect: () -> Unit,
    onFeed: () -> Unit,
    onWater: () -> Unit,
    onPet: () -> Unit,
    onClean: () -> Unit,
    onFly: () -> Unit,
    onRename: () -> Unit,
    onSell: () -> Unit,
) {
    val g = pigeon.genetics
    val rarityColor = pigeon.rarity.composeColor()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF173248))
            .border(1.dp, rarityColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PigeonAvatar(pigeon, size = 76.dp, animTime = animTime)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pigeon.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    RarityBadge(pigeon.rarity)
                }
                Text(
                    "${pigeon.breedName} • ${pigeon.gender.labelFa} • ${pigeon.lifeStage.labelFa} (${pigeon.ageDays} روز)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                )
                Text(
                    "رنگ: ${g.expressedColor.labelFa} | طرح: ${g.expressedPattern.labelFa} | چشم: ${g.expressedEye.labelFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF93C5FD),
                )
                val traits = buildList {
                    if (g.hasCrest) add("کاکل‌دار")
                    if (g.hasFeatheredFeet) add("پاپر")
                    if (g.hasFanTail) add("دم‌چتری")
                    if (g.iridescentMutation) add("جهش درخشان")
                }
                if (traits.isNotEmpty()) {
                    Text(traits.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
            IconButton(onClick = onRename) {
                Icon(Icons.Rounded.Edit, contentDescription = "تغییر نام", tint = Color(0xFFCBD5E1))
            }
        }

        // Needs bars
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStatBar("گرسنگی", pigeon.hunger / 100f, StatHunger, Modifier.weight(1f))
            MiniStatBar("تشنگی", pigeon.thirst / 100f, StatThirst, Modifier.weight(1f))
            MiniStatBar("سلامتی", pigeon.health / 100f, StatHealth, Modifier.weight(1f))
            MiniStatBar("شادابی", pigeon.happiness / 100f, StatHappy, Modifier.weight(1f))
            MiniStatBar("نظافت", pigeon.cleanliness / 100f, StatClean, Modifier.weight(1f))
        }

        // Performance + Market price
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("پرواز: ${pigeon.flightPower}  سرعت: ${pigeon.speed}  زیبایی: ${pigeon.beauty}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2E8F0))
            Text("ارزش: ${(pigeon.marketValue * marketMult).toInt()} سکه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        }

        // Action row (accessible touch targets)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MiniActionBtn("غذا", Icons.Rounded.Restaurant, Color(0xFFF59E0B), onFeed)
            MiniActionBtn("آب", Icons.Rounded.WaterDrop, Color(0xFF38BDF8), onWater)
            MiniActionBtn("نوازش", Icons.Rounded.Favorite, Color(0xFFF472B6), onPet)
            MiniActionBtn("نظافت", Icons.Rounded.CleaningServices, Color(0xFF2DD4BF), onClean)
            MiniActionBtn(if (pigeon.isFlying) "فرود" else "پرواز", Icons.Rounded.Air, Color(0xFFA78BFA), onFly)
            MiniActionBtn("فروش", Icons.Rounded.Sell, Color(0xFFEF4444), onSell)
        }
    }
}

@Composable
private fun MiniActionBtn(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
private fun MiniStatBar(label: String, value: Float, color: Color, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1), maxLines = 1)
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color(0xFF0D2030),
        )
    }
}

@Composable
private fun BreedingAndEggsTab(state: UiState, vm: GameViewModel, modifier: Modifier) {
    val snap = state.snapshot
    val males = snap.pigeons.filter { it.gender == Gender.MALE }
    val females = snap.pigeons.filter { it.gender == Gender.FEMALE }
    var maleId by remember(males) { mutableStateOf(males.firstOrNull { it.canBreed }?.id ?: males.firstOrNull()?.id) }
    var femaleId by remember(females) { mutableStateOf(females.firstOrNull { it.canBreed }?.id ?: females.firstOrNull()?.id) }
    val male = males.firstOrNull { it.id == maleId }
    val female = females.firstOrNull { it.id == femaleId }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF173248)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("انتخاب جفت نر و ماده", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Text("کبوتر نر ♂:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF93C5FD))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    males.forEach { m ->
                        FilterChip(
                            selected = maleId == m.id,
                            onClick = { maleId = m.id },
                            label = { Text("${m.name} (${m.genetics.expressedColor.labelFa})") },
                        )
                    }
                }
                Text("کبوتر ماده ♀:", style = MaterialTheme.typography.labelMedium, color = Color(0xFFF9A8D4))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    females.forEach { f ->
                        FilterChip(
                            selected = femaleId == f.id,
                            onClick = { femaleId = f.id },
                            label = { Text("${f.name} (${f.genetics.expressedColor.labelFa})") },
                        )
                    }
                }

                if (male != null && female != null) {
                    val pred = remember(male.id, female.id) { GeneticsEngine.predictOffspring(male, female) }
                    Text(
                        "پیش‌بینی رنگ جوجه: " + pred.colorProbabilities.joinToString(" • ") { "${it.first.labelFa} ${it.second}٪" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0),
                    )
                    Text(
                        "شانس صفات ویژه: کاکل ${pred.crestChance}٪ | پاپر ${pred.featheredFeetChance}٪ | دم‌چتری ${pred.fanTailChance}٪ | جهش کمیاب ${pred.rareUpgradeChance}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Button(
                        onClick = { vm.breedPair(male.id, female.id) },
                        enabled = male.canBreed && female.canBreed,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("breed_pair_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Egg, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (male.canBreed && female.canBreed) "شروع جفت‌گیری و تخم‌گذاری" else "یکی از کبوترها در حال استراحت است")
                    }
                }
            }
        }

        item { Text("تخم‌های در حال جوجه‌کشی (${snap.eggs.size})", style = MaterialTheme.typography.titleMedium, color = Color.White) }
        if (snap.eggs.isEmpty()) {
            item { Text("هنوز تخمی در لانه نیست. یک جفت نر و ماده بالغ انتخاب کنید.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF94A3B8)) }
        } else {
            items(snap.eggs, key = { it.id }) { egg ->
                val ready = egg.remainingSeconds <= 0f
                val progress = 1f - (egg.remainingSeconds / egg.totalSeconds).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Egg, contentDescription = null, tint = if (ready) Color(0xFFFACC15) else Color(0xFFE2E8F0), modifier = Modifier.size(34.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("فرزند ${egg.fatherName} × ${egg.motherName}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)))
                        Text(
                            if (ready) "آماده خروج از تخم!" else "زمان باقی‌مانده: ${egg.remainingSeconds.toInt()} ثانیه",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ready) MaterialTheme.colorScheme.secondary else Color(0xFFCBD5E1),
                        )
                    }
                    Button(
                        onClick = { vm.hatchEggNow(egg.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (ready) Color(0xFF22C55E) else MaterialTheme.colorScheme.secondary),
                    ) {
                        Text(if (ready) "باز کردن!" else "سریع (۵۰)")
                    }
                }
            }
        }
    }
}

@Composable
private fun PigeonCertificateCard(p: Pigeon, animTime: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF173248))
            .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PigeonAvatar(p, size = 86.dp, animTime = animTime)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("شناسنامه رسمی کبوتر", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Text(p.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Text("شماره ثبت: ${p.serialNumber}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                Text("نژاد: ${p.breedName} • ${p.rarity.labelFa}", style = MaterialTheme.typography.bodyMedium, color = p.rarity.composeColor())
                Text("پرورش‌دهنده: ${p.breederName} • قهرمانی‌ها: ${p.winsCount}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
            }
        }
        Text("ژن‌های نهفته و حامل: ${p.genetics.carriersSummaryFa}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF93C5FD))
    }
}

@Composable
private fun GeneticCompareTab(pigeons: List<Pigeon>, animTime: Float, modifier: Modifier) {
    if (pigeons.size < 2) {
        Box(modifier = modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("برای مقایسه ژنتیکی به حداقل ۲ کبوتر نیاز دارید.", color = Color(0xFFCBD5E1))
        }
        return
    }
    var id1 by remember { mutableStateOf(pigeons[0].id) }
    var id2 by remember { mutableStateOf(pigeons[1].id) }
    val p1 = pigeons.firstOrNull { it.id == id1 } ?: pigeons[0]
    val p2 = pigeons.firstOrNull { it.id == id2 } ?: pigeons[1]
    val pred = remember(p1.id, p2.id) { GeneticsEngine.predictOffspring(p1, p2) }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("کبوتر اول:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pigeons.forEach { FilterChip(selected = id1 == it.id, onClick = { id1 = it.id }, label = { Text(it.name) }) }
            }
            Text("کبوتر دوم:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pigeons.forEach { FilterChip(selected = id2 == it.id, onClick = { id2 = it.id }, label = { Text(it.name) }) }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF173248)).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PigeonAvatar(p1, size = 76.dp, animTime = animTime)
                    Text(p1.name, color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Text(p1.genetics.expressedColor.labelFa, color = p1.rarity.composeColor(), style = MaterialTheme.typography.labelSmall)
                }
                Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PigeonAvatar(p2, size = 76.dp, animTime = animTime)
                    Text(p2.name, color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Text(p2.genetics.expressedColor.labelFa, color = p2.rarity.composeColor(), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF173248)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("نتیجه پیش‌بینی ژنتیکی جوجه", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                pred.colorProbabilities.forEach { (col, pct) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("رنگ ${col.labelFa}", color = Color.White)
                        Text("$pct٪", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("شانس طرح بال: " + pred.patternProbabilities.joinToString(" • ") { "${it.first.labelFa} ${it.second}٪" }, color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                Text("کاکل: ${pred.crestChance}٪ | پاپر: ${pred.featheredFeetChance}٪ | دم‌چتری: ${pred.fanTailChance}٪", color = Color(0xFF93C5FD), style = MaterialTheme.typography.bodyMedium)
                Text("احتمال تولد جوجه کمیاب یا بالاتر: ${pred.rareUpgradeChance}٪", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun RarityBadge(rarity: Rarity) {
    val c = rarity.composeColor()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.copy(alpha = 0.2f))
            .border(1.dp, c.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(rarity.labelFa, style = MaterialTheme.typography.labelSmall, color = c, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SheetShell(
    title: String,
    onClose: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(Color(0xAA040E17))
            .padding(horizontal = 10.dp, vertical = 26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0F2536))
                .border(1.5.dp, Color(0xFF285575), RoundedCornerShape(24.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF153248))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_sheet_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                }
            }
            content()
        }
    }
}
