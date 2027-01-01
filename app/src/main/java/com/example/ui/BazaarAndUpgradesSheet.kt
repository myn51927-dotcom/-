package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.game.GameViewModel
import com.example.game.UiState
import com.example.game.WorldData
import com.example.model.RooftopTheme

@Composable
fun BazaarSheet(
    state: UiState,
    vm: GameViewModel,
    initialTab: Int = 0,
    onClose: () -> Unit,
) {
    val snap = state.snapshot
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_bazaar_banner_1798666672685) else null

    val sheetTitle = when (tab) {
        2 -> "فروشگاه لوازم کبوتر • ${snap.coins} سکه"
        3 -> "کارگاه ساخت‌وساز و ارتقا • ${snap.coins} سکه"
        else -> "بازار بزرگ کبوتر • ${snap.coins} سکه"
    }
    SheetShell(title = sheetTitle, onClose = onClose) {
        // Bazaar Banner Header
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 5.5f)) {
            AsyncImage(
                model = R.drawable.img_bazaar_banner_1798666672685,
                contentDescription = stringResource(R.string.cd_bazaar_banner),
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 5.5f),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD0F2536)))),
                contentAlignment = Alignment.BottomStart,
            ) {
                val trendPct = ((snap.marketTrendMultiplier - 1.0) * 100).toInt()
                val trendStr = if (trendPct >= 0) "قیمت بازار: +$trendPct٪ (پرتقاضا)" else "قیمت بازار: $trendPct٪ (ارزان)"
                Text(
                    trendStr,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (trendPct >= 0) MaterialTheme.colorScheme.secondary else Color(0xFF4ADE80),
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        TabRow(selectedTabIndex = tab, containerColor = Color(0xFF132C40)) {
            listOf("خرید کبوتر", "فروش کبوتر", "لوازم", "ساخت‌وساز").forEachIndexed { i, title ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title, maxLines = 1) })
            }
        }

        when (tab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        OutlinedButton(
                            onClick = { vm.refreshMarketStock() },
                            modifier = Modifier.fillMaxWidth().testTag("refresh_market_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تازه‌سازی فروشندگان بازار (۸۰ سکه)")
                        }
                    }
                    items(snap.marketStock, key = { it.id }) { p ->
                        val price = (p.marketValue * snap.marketTrendMultiplier).toInt()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF173248))
                                .border(1.dp, p.rarity.composeColor().copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PigeonAvatar(p, size = 76.dp, animTime = state.animTime)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    RarityBadge(p.rarity)
                                }
                                Text("${p.breedName} • ${p.gender.labelFa} • ${p.ageDays} روزه", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
                                Text("پرواز ${p.flightPower} | سرعت ${p.speed} | زیبایی ${p.beauty}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD))
                                Text("ژن حامل: ${p.genetics.carriersSummaryFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Button(
                                onClick = { vm.buyMarketPigeon(p.id) },
                                enabled = snap.coins >= price,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("$price\nسکه", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(snap.pigeons, key = { it.id }) { p ->
                        val sellPrice = (p.marketValue * snap.marketTrendMultiplier).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PigeonAvatar(p, size = 64.dp, animTime = state.animTime)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("${p.breedName} • ${p.rarity.labelFa}", style = MaterialTheme.typography.labelSmall, color = p.rarity.composeColor())
                            }
                            Button(
                                onClick = { vm.sellPigeon(p.id) },
                                enabled = snap.pigeons.size > 1,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE05252)),
                            ) {
                                Text("فروش ($sellPrice)")
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(WorldData.shopCatalog, key = { it.type.name }) { item ->
                        val qty = snap.inventory[item.type.name] ?: 0
                        val alreadyOwned = !item.isConsumable && (
                            snap.rooftop.ownedDecor.contains(item.type) ||
                                (item.type == com.example.model.ShopItemType.WATERER && snap.rooftop.hasAutoWaterer) ||
                                (item.type == com.example.model.ShopItemType.FEEDER && snap.rooftop.hasAutoFeeder)
                            )
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.nameFa, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(item.descriptionFa, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
                                if (item.isConsumable) {
                                    Text("موجودی شما: $qty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Button(
                                onClick = { vm.buyShopItem(item) },
                                enabled = !alreadyOwned && snap.coins >= item.price,
                            ) {
                                Text(if (alreadyOwned) "خریداری‌شده" else "${item.price} سکه")
                            }
                        }
                    }
                }
            }

            3 -> {
                val r = snap.rooftop
                val nextCoopCost = when (r.coopLevel) { 1 -> 550; 2 -> 1250; 3 -> 2600; else -> 0 }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        UpgradeCard(
                            title = "ارتقای لانه (سطح فعلی: ${r.coopLevel}/4)",
                            desc = "افزایش ظرفیت نگهداری کبوترها و زیبایی چوبی لانه در نقشه سه‌بعدی",
                            actionLabel = if (r.coopLevel >= 4) "حداکثر سطح" else "ارتقا ($nextCoopCost سکه)",
                            enabled = r.coopLevel < 4 && snap.coins >= nextCoopCost,
                            onAction = { vm.upgradeCoop() },
                        )
                    }
                    item {
                        UpgradeCard(
                            title = "اتاق مخصوص جوجه‌ها",
                            desc = "افزایش ظرفیت (+۶) و جوجه‌کشی بسیار سریع‌تر تخم‌ها روی پشت‌بام",
                            actionLabel = if (r.hasChickNursery) "ساخته‌شده" else "ساخت (۷۸۰ سکه)",
                            enabled = !r.hasChickNursery && snap.coins >= 780,
                            onAction = { vm.buyChickNursery() },
                        )
                    }
                    item {
                        UpgradeCard(
                            title = "بخش جداگانه نرها و ماده‌ها",
                            desc = "مدیریت حرفه‌ای جفت‌گیری و افزودن +۸ ظرفیت به پشت‌بام",
                            actionLabel = if (r.hasSeparatedWings) "ساخته‌شده" else "ساخت (۹۸۰ سکه)",
                            enabled = !r.hasSeparatedWings && snap.coins >= 980,
                            onAction = { vm.buySeparatedWings() },
                        )
                    }
                    item { Text("طراحی و ظاهر پشت‌بام", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary) }
                    items(RooftopTheme.entries) { theme ->
                        val active = r.theme == theme
                        UpgradeCard(
                            title = theme.labelFa,
                            desc = "تغییر رنگ و بافت سه‌بعدی پشت‌بام خانه شما در شهر",
                            actionLabel = if (active) "فعال" else if (theme.price == 0) "انتخاب" else "خرید (${theme.price} سکه)",
                            enabled = !active && snap.coins >= theme.price,
                            onAction = { vm.setRooftopTheme(theme) },
                        )
                    }
                    item {
                        Text(
                            "جابه‌جایی تجهیزات روی پشت‌بام سه‌بعدی",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            var coopIdx by remember { mutableIntStateOf(0) }
                            var carpetIdx by remember { mutableIntStateOf(1) }
                            var waterIdx by remember { mutableIntStateOf(2) }
                            var feedIdx by remember { mutableIntStateOf(3) }
                            Button(onClick = { coopIdx++; vm.moveRooftopEquipment("coop", coopIdx) }, modifier = Modifier.weight(1f)) {
                                Text("لانه", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(onClick = { carpetIdx++; vm.moveRooftopEquipment("carpet", carpetIdx) }, modifier = Modifier.weight(1f)) {
                                Text("قالیچه", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(onClick = { waterIdx++; vm.moveRooftopEquipment("waterer", waterIdx) }, modifier = Modifier.weight(1f)) {
                                Text("آبخوری", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(onClick = { feedIdx++; vm.moveRooftopEquipment("feeder", feedIdx) }, modifier = Modifier.weight(1f)) {
                                Text("دان‌خوری", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(title: String, desc: String, actionLabel: String, enabled: Boolean, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF173248)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
        }
        Button(onClick = onAction, enabled = enabled, shape = RoundedCornerShape(10.dp)) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}
