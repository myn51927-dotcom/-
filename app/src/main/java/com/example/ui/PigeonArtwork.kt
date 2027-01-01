package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LifeStage
import com.example.model.Pigeon
import com.example.model.PlumageColor
import com.example.model.Rarity
import com.example.model.WingPattern
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PigeonAvatar(
    pigeon: Pigeon,
    size: Dp = 84.dp,
    animTime: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val g = pigeon.genetics
    val primary = Color(g.expressedColor.primaryHex)
    val accent = Color(g.expressedColor.accentHex)
    val eyeColor = Color(g.expressedEye.colorHex)
    val rarityColor = pigeon.rarity.composeColor()
    val isLegendary = pigeon.rarity == Rarity.LEGENDARY || g.iridescentMutation
    val isChick = pigeon.lifeStage == LifeStage.CHICK

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.radialGradient(
                    colors = if (isLegendary) {
                        listOf(Color(0xFF4A3A12), Color(0xFF163044))
                    } else {
                        listOf(rarityColor.copy(alpha = 0.24f), Color(0xFF132A3C))
                    }
                )
            )
            .border(
                width = if (isLegendary) 2.dp else 1.2.dp,
                color = rarityColor.copy(alpha = if (isLegendary) 0.9f else 0.55f),
                shape = RoundedCornerShape(16.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.92f)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.54f
            val bob = sin(animTime * 3.0f + pigeon.hashCode() * 0.01f) * h * 0.018f

            // Legendary golden halo & shimmer sparkles
            if (isLegendary) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x66FACC15), Color(0x11FACC15), Color.Transparent),
                        center = Offset(cx, cy + bob),
                        radius = w * 0.46f,
                    ),
                    radius = w * 0.46f,
                    center = Offset(cx, cy + bob),
                )
                for (i in 0 until 6) {
                    val ang = animTime * 1.1f + i * (Math.PI.toFloat() * 2f / 6f)
                    val sx = cx + cos(ang) * w * 0.36f
                    val sy = cy + sin(ang) * h * 0.32f + bob
                    drawCircle(Color(0xFFFDE68A), radius = w * 0.022f, center = Offset(sx, sy))
                }
            }

            // Tail (Fan Tail or Normal)
            val tailPath = Path().apply {
                if (g.hasFanTail) {
                    moveTo(cx - w * 0.08f, cy + h * 0.06f + bob)
                    lineTo(cx - w * 0.42f, cy - h * 0.12f + bob)
                    lineTo(cx - w * 0.44f, cy + h * 0.08f + bob)
                    lineTo(cx - w * 0.36f, cy + h * 0.24f + bob)
                    close()
                } else {
                    moveTo(cx - w * 0.06f, cy + h * 0.05f + bob)
                    lineTo(cx - w * 0.39f, cy + h * 0.15f + bob)
                    lineTo(cx - w * 0.34f, cy + h * 0.24f + bob)
                    lineTo(cx - w * 0.02f, cy + h * 0.12f + bob)
                    close()
                }
            }
            drawPath(tailPath, color = accent)
            if (g.hasFanTail) {
                for (k in 0..3) {
                    drawLine(
                        color = primary.copy(alpha = 0.7f),
                        start = Offset(cx - w * 0.14f, cy + h * 0.08f + bob),
                        end = Offset(cx - w * 0.41f, cy + h * (-0.08f + k * 0.09f) + bob),
                        strokeWidth = 2f,
                    )
                }
            }

            // Legs + optional Feathered Feet (پاپر)
            val legColor = Color(0xFFD96B6B)
            drawLine(legColor, Offset(cx - w * 0.03f, cy + h * 0.19f + bob), Offset(cx - w * 0.05f, cy + h * 0.34f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
            drawLine(legColor, Offset(cx + w * 0.06f, cy + h * 0.19f + bob), Offset(cx + w * 0.09f, cy + h * 0.34f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
            if (g.hasFeatheredFeet) {
                drawOval(primary, topLeft = Offset(cx - w * 0.15f, cy + h * 0.24f), size = Size(w * 0.16f, h * 0.12f))
                drawOval(accent, topLeft = Offset(cx + w * 0.01f, cy + h * 0.24f), size = Size(w * 0.16f, h * 0.12f))
            }

            // Body
            val bodyScale = if (isChick) 0.78f else 1f
            drawOval(
                color = if (isChick) primary.copy(alpha = 0.92f) else primary,
                topLeft = Offset(cx - w * 0.20f * bodyScale, cy - h * 0.09f * bodyScale + bob),
                size = Size(w * 0.44f * bodyScale, h * 0.31f * bodyScale),
            )

            // Pied / Collared / Saddled markings on body
            if (g.expressedColor == PlumageColor.PIED || g.expressedPattern == WingPattern.PIED) {
                drawOval(accent, topLeft = Offset(cx - w * 0.13f, cy - h * 0.05f + bob), size = Size(w * 0.18f, h * 0.14f))
            }

            // Neck & Collar iridescent sheen
            val neckPath = Path().apply {
                moveTo(cx + w * 0.04f, cy - h * 0.02f + bob)
                quadraticTo(cx + w * 0.13f, cy - h * 0.26f + bob, cx + w * 0.22f, cy - h * 0.22f + bob)
                lineTo(cx + w * 0.25f, cy + h * 0.02f + bob)
                close()
            }
            drawPath(neckPath, color = if (g.expressedPattern == WingPattern.COLLARED) Color(0xFF14B8A6) else primary)
            drawPath(
                neckPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0x5514B8A6), Color(0x33A855F7), Color.Transparent),
                    startY = cy - h * 0.24f + bob,
                    endY = cy + h * 0.04f + bob,
                ),
            )

            // Wing with genetic pattern
            val wingLeft = cx - w * 0.17f
            val wingTop = cy - h * 0.03f + bob
            val wingW = w * 0.32f
            val wingH = h * 0.21f
            drawOval(
                color = if (g.expressedPattern == WingPattern.SADDLED) Color(0xFF8B5E3C) else accent,
                topLeft = Offset(wingLeft, wingTop),
                size = Size(wingW, wingH),
            )
            when (g.expressedPattern) {
                WingPattern.BARRED -> {
                    drawLine(Color(0xFF111827).copy(alpha = 0.65f), Offset(wingLeft + wingW * 0.28f, wingTop + wingH * 0.22f), Offset(wingLeft + wingW * 0.45f, wingTop + wingH * 0.85f), strokeWidth = w * 0.03f)
                    drawLine(Color(0xFF111827).copy(alpha = 0.65f), Offset(wingLeft + wingW * 0.56f, wingTop + wingH * 0.22f), Offset(wingLeft + wingW * 0.72f, wingTop + wingH * 0.85f), strokeWidth = w * 0.03f)
                }
                WingPattern.CHECKER -> {
                    for (r in 0..1) {
                        for (c in 0..2) {
                            drawRoundRect(
                                Color(0xFF111827).copy(alpha = 0.48f),
                                topLeft = Offset(wingLeft + wingW * (0.18f + c * 0.24f), wingTop + wingH * (0.28f + r * 0.28f)),
                                size = Size(wingW * 0.14f, wingH * 0.18f),
                                cornerRadius = CornerRadius(3f, 3f),
                            )
                        }
                    }
                }
                WingPattern.PIED -> {
                    drawCircle(primary, radius = w * 0.055f, center = Offset(wingLeft + wingW * 0.42f, wingTop + wingH * 0.52f))
                }
                else -> Unit
            }

            // Head
            val headCenter = Offset(cx + w * 0.19f, cy - h * 0.22f + bob)
            val headR = w * (if (isChick) 0.135f else 0.115f)
            drawCircle(color = primary, radius = headR, center = headCenter)

            // Crest (کاکل)
            if (g.hasCrest) {
                val crest = Path().apply {
                    moveTo(headCenter.x - headR * 0.5f, headCenter.y - headR * 0.7f)
                    lineTo(headCenter.x - headR * 1.15f, headCenter.y - headR * 1.55f)
                    lineTo(headCenter.x + headR * 0.1f, headCenter.y - headR * 0.9f)
                    close()
                }
                drawPath(crest, color = if (isLegendary) Color(0xFFFACC15) else accent)
            }

            // Beak
            val beak = Path().apply {
                moveTo(headCenter.x + headR * 0.85f, headCenter.y - headR * 0.15f)
                lineTo(headCenter.x + headR * 1.65f, headCenter.y + headR * 0.12f)
                lineTo(headCenter.x + headR * 0.82f, headCenter.y + headR * 0.32f)
                close()
            }
            drawPath(beak, color = Color(0xFF4B5563))
            // Cere (whitish nose bump)
            drawCircle(Color(0xFFF8FAFC), radius = headR * 0.22f, center = Offset(headCenter.x + headR * 0.8f, headCenter.y - headR * 0.14f))

            // Eye
            drawCircle(eyeColor, radius = headR * 0.30f, center = Offset(headCenter.x + headR * 0.28f, headCenter.y - headR * 0.12f))
            drawCircle(Color.Black, radius = headR * 0.14f, center = Offset(headCenter.x + headR * 0.32f, headCenter.y - headR * 0.12f))
            drawCircle(Color.White, radius = headR * 0.08f, center = Offset(headCenter.x + headR * 0.22f, headCenter.y - headR * 0.20f))

            // Subtle outline polish
            drawCircle(Color.White.copy(alpha = 0.14f), radius = headR, center = headCenter, style = Stroke(width = 1.2f))
        }
    }
}

@Composable
fun PedigreeTreeView(
    target: Pigeon,
    allPigeons: List<Pigeon>,
    modifier: Modifier = Modifier,
) {
    val father = allPigeons.firstOrNull { it.id == target.fatherId }
    val mother = allPigeons.firstOrNull { it.id == target.motherId }
    val children = allPigeons.filter { it.fatherId == target.id || it.motherId == target.id }
    val pGrandfather = father?.let { f -> allPigeons.firstOrNull { it.id == f.fatherId } }
    val pGrandmother = father?.let { f -> allPigeons.firstOrNull { it.id == f.motherId } }
    val mGrandfather = mother?.let { m -> allPigeons.firstOrNull { it.id == m.fatherId } }
    val mGrandmother = mother?.let { m -> allPigeons.firstOrNull { it.id == m.motherId } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF112636))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "درخت شجره‌نامه (نسل ${target.generation})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )

        // Grandparents row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TreeNodeChip("جد پدری", pGrandfather?.name ?: "نامشخص", pGrandfather?.rarity?.composeColor() ?: Color.Gray)
            TreeNodeChip("جده پدری", pGrandmother?.name ?: "نامشخص", pGrandmother?.rarity?.composeColor() ?: Color.Gray)
            TreeNodeChip("جد مادری", mGrandfather?.name ?: "نامشخص", mGrandfather?.rarity?.composeColor() ?: Color.Gray)
            TreeNodeChip("جده مادری", mGrandmother?.name ?: "نامشخص", mGrandmother?.rarity?.composeColor() ?: Color.Gray)
        }

        // Connector lines
        Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val lineCol = Color(0xFF38BDF8).copy(alpha = 0.55f)
            drawLine(lineCol, Offset(size.width * 0.25f, 0f), Offset(size.width * 0.32f, size.height), strokeWidth = 2.5f)
            drawLine(lineCol, Offset(size.width * 0.75f, 0f), Offset(size.width * 0.68f, size.height), strokeWidth = 2.5f)
        }

        // Parents row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TreeNodeChip("پدر ♂", father?.name ?: target.fatherName, father?.rarity?.composeColor() ?: Color(0xFF60A5FA))
            TreeNodeChip("مادر ♀", mother?.name ?: target.motherName, mother?.rarity?.composeColor() ?: Color(0xFFF472B6))
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val lineCol = Color(0xFFF5B041).copy(alpha = 0.75f)
            drawLine(lineCol, Offset(size.width * 0.32f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 3f)
            drawLine(lineCol, Offset(size.width * 0.68f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 3f)
        }

        // Target node
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(target.rarity.composeColor().copy(alpha = 0.22f))
                .border(1.5.dp, target.rarity.composeColor(), RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(target.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Text("${target.genetics.expressedColor.labelFa} • ${target.rarity.labelFa}", style = MaterialTheme.typography.labelSmall, color = target.rarity.composeColor())
            }
        }

        if (children.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                drawLine(Color(0xFF2DD4BF), Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 2.5f)
            }
            Text("فرزندان (${children.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                children.take(3).forEach { c ->
                    TreeNodeChip(c.lifeStage.labelFa, c.name, c.rarity.composeColor())
                }
            }
        }
    }
}

@Composable
private fun TreeNodeChip(role: String, name: String, accent: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1A354B))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(role, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        Text(name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
