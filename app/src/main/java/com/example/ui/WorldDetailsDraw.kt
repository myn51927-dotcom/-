package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class Projected(val sx: Float, val sy: Float, val depth: Float, val scale: Float)

internal class Camera3D(
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
    val yaw: Float,
    val pitch: Float,
    val zoom: Float,
    val camDist: Float,
    val horizonOffset: Float,
    val w: Float,
    val h: Float,
) {
    private val cy = cos(yaw)
    private val sy = sin(yaw)
    private val cp = cos(pitch)
    private val sp = sin(pitch)
    private val fov = 560f * zoom

    fun project(wx: Float, wy: Float, wz: Float): Projected? {
        val dx = wx - targetX
        val dz = wz - targetZ
        val rx = dx * cy - dz * sy
        val rz = dx * sy + dz * cy
        val ry = wy - targetY

        val pY = ry * cp - rz * sp
        val pZ = ry * sp + rz * cp + camDist
        if (pZ < 40f) return null
        val scale = fov / pZ
        return Projected(
            sx = w * 0.5f + rx * scale,
            sy = h * horizonOffset - pY * scale,
            depth = pZ,
            scale = scale,
        )
    }
}

internal fun blendColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k,
    )
}

internal fun DrawScope.drawDetailedHuman3D(
    p: Projected,
    walkPhase: Float,
    moving: Boolean,
    nearInteract: Boolean,
    facingAngleFromCam: Float, // 0 = facing straight at camera, PI = facing away
    vestColor: Color,
    pantsColor: Color,
    shirtColor: Color = Color(0xFFF4ECDE),
    skinColor: Color = Color(0xFFE0B18A),
    hairColor: Color = Color(0xFF1F2329),
    hasPouch: Boolean = false,
    hasBeard: Boolean = true,
    hasCap: Boolean = false,
    capColor: Color = Color(0xFF334155),
    isPlayer: Boolean = false,
) {
    val s = p.scale.coerceIn(0.48f, 2.35f)
    val swing = if (moving) sin(walkPhase) * 9.5f * s else 0f
    val bob = if (moving) abs(sin(walkPhase)) * 3.8f * s else sin(walkPhase * 0.35f) * 0.8f * s
    val facingFront = cos(facingAngleFromCam) > -0.15f
    val sideShift = sin(facingAngleFromCam).coerceIn(-1f, 1f) * 2.6f * s

    if (nearInteract && isPlayer) {
        drawOval(
            Color(0x66FACC15),
            topLeft = Offset(p.sx - 26f * s, p.sy - 12f * s),
            size = Size(52f * s, 24f * s),
            style = Stroke(width = 3.2f),
        )
    }

    // Contact shadow right under shoes
    drawOval(
        Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(p.sx - 12f * s, p.sy - 4.5f * s),
        size = Size(24f * s, 9f * s),
    )

    // Back arm (drawn behind torso when moving)
    val leftFootX = p.sx - 5.2f * s + swing * 0.55f
    val rightFootX = p.sx + 5.2f * s - swing * 0.55f
    val leftFootY = p.sy - (if (moving && swing < 0f) -swing * 0.25f else 0f)
    val rightFootY = p.sy - (if (moving && swing > 0f) swing * 0.25f else 0f)

    // Shoes (dark leather Persian loafers)
    drawOval(Color(0xFF1F1612), topLeft = Offset(leftFootX - 4.2f * s, leftFootY - 3.2f * s), size = Size(8.4f * s, 4.8f * s))
    drawOval(Color(0xFF1F1612), topLeft = Offset(rightFootX - 4.2f * s, rightFootY - 3.2f * s), size = Size(8.4f * s, 4.8f * s))

    // Legs (trousers with subtle side shade)
    val hipY = p.sy - 21f * s - bob
    drawLine(pantsColor, Offset(p.sx - 4.8f * s, hipY), Offset(leftFootX, leftFootY - 2f * s), strokeWidth = 6.8f * s, cap = StrokeCap.Round)
    drawLine(pantsColor.copy(red = pantsColor.red * 0.85f, green = pantsColor.green * 0.85f, blue = pantsColor.blue * 0.85f), Offset(p.sx + 4.8f * s, hipY), Offset(rightFootX, rightFootY - 2f * s), strokeWidth = 6.8f * s, cap = StrokeCap.Round)

    // Waistband / leather belt with gold buckle
    drawRoundRect(
        Color(0xFF3E2723),
        topLeft = Offset(p.sx - 10.5f * s, hipY - 3.2f * s),
        size = Size(21f * s, 4.5f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s),
    )
    if (facingFront) {
        drawRect(Color(0xFFF5B041), topLeft = Offset(p.sx - 2f * s + sideShift * 0.4f, hipY - 2.6f * s), size = Size(4f * s, 3.2f * s))
    }

    // Shoulders & shirt base
    val shoulderY = p.sy - 43f * s - bob
    drawRoundRect(
        shirtColor,
        topLeft = Offset(p.sx - 11.5f * s, shoulderY),
        size = Size(23f * s, 22f * s),
        cornerRadius = CornerRadius(6.5f * s, 6.5f * s),
    )

    // Traditional patterned Persian waistcoat / vest
    drawRoundRect(
        vestColor,
        topLeft = Offset(p.sx - 10.2f * s, shoulderY + 1.5f * s),
        size = Size(20.4f * s, 20f * s),
        cornerRadius = CornerRadius(5f * s, 5f * s),
    )
    // Open center V-neck shirt strip + gold buttons
    if (facingFront) {
        val vPath = Path().apply {
            moveTo(p.sx - 4f * s + sideShift * 0.4f, shoulderY + 1f * s)
            lineTo(p.sx + 4f * s + sideShift * 0.4f, shoulderY + 1f * s)
            lineTo(p.sx + 0.6f * s + sideShift * 0.4f, shoulderY + 11f * s)
            close()
        }
        drawPath(vPath, shirtColor)
        for (i in 0..2) {
            drawCircle(
                Color(0xFFF5B041),
                radius = 1.1f * s,
                center = Offset(p.sx + sideShift * 0.35f, shoulderY + (12.5f + i * 3.1f) * s),
            )
        }
        // Subtle stitched vest pockets
        drawLine(Color(0x55F5B041), Offset(p.sx - 7.8f * s, shoulderY + 15f * s), Offset(p.sx - 3.6f * s, shoulderY + 15f * s), strokeWidth = 1.4f * s)
        drawLine(Color(0x55F5B041), Offset(p.sx + 3.6f * s, shoulderY + 15f * s), Offset(p.sx + 7.8f * s, shoulderY + 15f * s), strokeWidth = 1.4f * s)
    } else {
        // Back vest seam
        drawLine(Color.Black.copy(alpha = 0.22f), Offset(p.sx, shoulderY + 2f * s), Offset(p.sx, hipY - 2f * s), strokeWidth = 1.6f * s)
    }

    // Cross-body leather seed pouch for player
    if (hasPouch) {
        drawLine(Color(0xFF5C3A21), Offset(p.sx - 8f * s, shoulderY + 1.5f * s), Offset(p.sx + 9.5f * s, hipY - 2f * s), strokeWidth = 2.4f * s)
        drawRoundRect(
            Color(0xFF8B5A2B),
            topLeft = Offset(p.sx + 5.5f * s, hipY - 6.5f * s),
            size = Size(8f * s, 9f * s),
            cornerRadius = CornerRadius(2.5f * s, 2.5f * s),
        )
        drawRect(Color(0xFFF5B041), topLeft = Offset(p.sx + 8.6f * s, hipY - 3.5f * s), size = Size(2f * s, 2f * s))
    }

    // Arms with rolled shirt sleeves + skin forearms & hands
    val lHandX = p.sx - 14.5f * s - swing * 0.65f
    val lHandY = p.sy - 21f * s - bob + abs(swing) * 0.12f
    val rHandX = p.sx + 14.5f * s + swing * 0.65f
    val rHandY = p.sy - 21f * s - bob + abs(swing) * 0.12f

    // Upper sleeves
    drawLine(shirtColor, Offset(p.sx - 11f * s, shoulderY + 4f * s), Offset(p.sx - 13.5f * s - swing * 0.3f, shoulderY + 13f * s), strokeWidth = 5.4f * s, cap = StrokeCap.Round)
    drawLine(shirtColor, Offset(p.sx + 11f * s, shoulderY + 4f * s), Offset(p.sx + 13.5f * s + swing * 0.3f, shoulderY + 13f * s), strokeWidth = 5.4f * s, cap = StrokeCap.Round)
    // Forearms
    drawLine(skinColor, Offset(p.sx - 13.5f * s - swing * 0.3f, shoulderY + 13f * s), Offset(lHandX, lHandY), strokeWidth = 4.0f * s, cap = StrokeCap.Round)
    drawLine(skinColor, Offset(p.sx + 13.5f * s + swing * 0.3f, shoulderY + 13f * s), Offset(rHandX, rHandY), strokeWidth = 4.0f * s, cap = StrokeCap.Round)
    // Hands
    drawCircle(skinColor, radius = 2.6f * s, center = Offset(lHandX, lHandY))
    drawCircle(skinColor, radius = 2.6f * s, center = Offset(rHandX, rHandY))

    // Neck + Collar
    drawRect(skinColor.copy(red = skinColor.red * 0.92f), topLeft = Offset(p.sx - 3.2f * s, shoulderY - 4.2f * s), size = Size(6.4f * s, 6f * s))

    // Head with ears, sculpted jawline, hair & expressive facial features
    val headCenter = Offset(p.sx, shoulderY - 10.5f * s)
    val headR = 9.2f * s
    // Ears
    drawCircle(skinColor.copy(red = skinColor.red * 0.92f), radius = 2.2f * s, center = Offset(headCenter.x - headR * 0.92f, headCenter.y + 0.6f * s))
    drawCircle(skinColor.copy(red = skinColor.red * 0.92f), radius = 2.2f * s, center = Offset(headCenter.x + headR * 0.92f, headCenter.y + 0.6f * s))
    // Head sphere
    drawCircle(skinColor, radius = headR, center = headCenter)
    // Subtle cheek shade
    drawCircle(Color(0x16B45309), radius = headR * 0.96f, center = Offset(headCenter.x + 1.5f * s, headCenter.y + 2f * s))

    if (facingFront) {
        val fx = headCenter.x + sideShift * 0.65f
        // Eyebrows
        drawLine(hairColor, Offset(fx - 4.8f * s, headCenter.y - 2.6f * s), Offset(fx - 1.4f * s, headCenter.y - 2.9f * s), strokeWidth = 1.4f * s, cap = StrokeCap.Round)
        drawLine(hairColor, Offset(fx + 1.4f * s, headCenter.y - 2.9f * s), Offset(fx + 4.8f * s, headCenter.y - 2.6f * s), strokeWidth = 1.4f * s, cap = StrokeCap.Round)
        // Eyes
        drawCircle(Color(0xFF18181B), radius = 1.35f * s, center = Offset(fx - 3.1f * s, headCenter.y - 0.8f * s))
        drawCircle(Color(0xFF18181B), radius = 1.35f * s, center = Offset(fx + 3.1f * s, headCenter.y - 0.8f * s))
        drawCircle(Color.White.copy(alpha = 0.8f), radius = 0.45f * s, center = Offset(fx - 3.4f * s, headCenter.y - 1.1f * s))
        drawCircle(Color.White.copy(alpha = 0.8f), radius = 0.45f * s, center = Offset(fx + 2.8f * s, headCenter.y - 1.1f * s))
        // Nose bridge
        drawLine(Color(0xFFBA8763), Offset(fx, headCenter.y - 0.5f * s), Offset(fx + 0.5f * s, headCenter.y + 2.2f * s), strokeWidth = 1.3f * s, cap = StrokeCap.Round)
        // Persian stubble / mustache
        if (hasBeard) {
            drawArc(
                hairColor.copy(alpha = 0.35f),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(headCenter.x - headR * 0.78f, headCenter.y - headR * 0.1f),
                size = Size(headR * 1.56f, headR * 1.12f),
                style = Stroke(width = 2.6f * s),
            )
            // Classic neat mustache
            drawLine(hairColor, Offset(fx - 3.6f * s, headCenter.y + 3.6f * s), Offset(fx + 3.6f * s, headCenter.y + 3.6f * s), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
        }
        // Smile
        drawArc(
            Color(0xFF8C4A3A),
            startAngle = 18f,
            sweepAngle = 144f,
            useCenter = false,
            topLeft = Offset(fx - 2.6f * s, headCenter.y + 3.4f * s),
            size = Size(5.2f * s, 3.0f * s),
            style = Stroke(width = 1.1f * s),
        )
    }

    // Hair OR Traditional Cap (کلاه پشمی / شب‌کلاه ایرانی)
    if (hasCap) {
        drawArc(
            capColor,
            startAngle = 175f,
            sweepAngle = 190f,
            useCenter = true,
            topLeft = Offset(headCenter.x - headR * 1.06f, headCenter.y - headR * 1.12f),
            size = Size(headR * 2.12f, headR * 1.3f),
        )
        drawLine(Color(0xFFF5B041), Offset(headCenter.x - headR, headCenter.y - headR * 0.42f), Offset(headCenter.x + headR, headCenter.y - headR * 0.42f), strokeWidth = 1.5f * s)
    } else {
        drawArc(
            hairColor,
            startAngle = if (facingFront) 172f else 0f,
            sweepAngle = if (facingFront) 196f else 360f,
            useCenter = true,
            topLeft = Offset(headCenter.x - headR * 1.04f, headCenter.y - headR * 1.12f),
            size = Size(headR * 2.08f, headR * (if (facingFront) 1.35f else 1.85f)),
        )
        // Subtle glossy hair highlight
        drawArc(
            Color.White.copy(alpha = 0.22f),
            startAngle = 210f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(headCenter.x - headR * 0.72f, headCenter.y - headR * 0.94f),
            size = Size(headR * 1.44f, headR * 0.8f),
            style = Stroke(width = 1.4f * s),
        )
    }
}

internal fun DrawScope.drawDetailedPigeon3D(
    sx: Float,
    sy: Float,
    scale: Float,
    bodyColor: Color,
    accentColor: Color,
    flapPhase: Float,
    isWild: Boolean,
    isLegendary: Boolean,
) {
    val s = scale.coerceIn(0.45f, 1.75f)
    val flap = sin(flapPhase)
    val wingY = flap * 14f * s
    val tipY = sin(flapPhase - 0.65f) * 19f * s

    if (isWild || isLegendary) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(if (isLegendary) Color(0x88FACC15) else accentColor.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(sx, sy),
                radius = 22f * s,
            ),
            radius = 22f * s,
            center = Offset(sx, sy),
        )
    }

    // Left & Right double-segment curved wings
    val leftWing = Path().apply {
        moveTo(sx - 2f * s, sy)
        lineTo(sx - 12f * s, sy - 4f * s + wingY * 0.7f)
        lineTo(sx - 22f * s, sy - 7f * s + tipY)
        lineTo(sx - 14f * s, sy + 3f * s + wingY * 0.55f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(sx + 2f * s, sy)
        lineTo(sx + 12f * s, sy - 4f * s + wingY * 0.7f)
        lineTo(sx + 22f * s, sy - 7f * s + tipY)
        lineTo(sx + 14f * s, sy + 3f * s + wingY * 0.55f)
        close()
    }
    drawPath(leftWing, bodyColor)
    drawPath(rightWing, bodyColor)
    // Wingtip darker bars
    drawLine(accentColor, Offset(sx - 13f * s, sy - 2f * s + wingY * 0.65f), Offset(sx - 22f * s, sy - 7f * s + tipY), strokeWidth = 2.6f * s, cap = StrokeCap.Round)
    drawLine(accentColor, Offset(sx + 13f * s, sy - 2f * s + wingY * 0.65f), Offset(sx + 22f * s, sy - 7f * s + tipY), strokeWidth = 2.6f * s, cap = StrokeCap.Round)

    // Fanned tail feathers
    val tail = Path().apply {
        moveTo(sx - 4f * s, sy + 2f * s)
        lineTo(sx - 6f * s, sy + 11f * s)
        lineTo(sx + 6f * s, sy + 11f * s)
        lineTo(sx + 4f * s, sy + 2f * s)
        close()
    }
    drawPath(tail, accentColor)

    // Body + chest + tiny head & beak
    drawOval(bodyColor, topLeft = Offset(sx - 6.5f * s, sy - 5.5f * s), size = Size(13f * s, 11f * s))
    drawCircle(bodyColor, radius = 3.8f * s, center = Offset(sx, sy - 6.2f * s))
    drawCircle(Color(0xFF334155), radius = 1.4f * s, center = Offset(sx, sy - 9.8f * s))

    if (isWild) {
        drawCircle(Color(0xFFFDE047), radius = 3.6f * s, center = Offset(sx, sy - 16f * s))
        drawCircle(Color.White, radius = 1.7f * s, center = Offset(sx, sy - 16f * s))
    }
}

internal fun DrawScope.drawStreetLamp3D(cam: Camera3D, x: Float, z: Float, nightFactor: Float) {
    val base = cam.project(x, 0f, z) ?: return
    val top = cam.project(x, 62f, z) ?: return
    val arm = cam.project(x + 8f, 65f, z) ?: return
    val s = base.scale.coerceIn(0.45f, 1.5f)
    if (nightFactor > 0.25f) {
        val g = cam.project(x + 8f, 0.5f, z)
        if (g != null) {
            drawOval(
                Color(0x44FDE047).copy(alpha = (nightFactor - 0.2f) * 0.45f),
                topLeft = Offset(g.sx - 38f * s, g.sy - 18f * s),
                size = Size(76f * s, 36f * s),
            )
        }
    }
    drawLine(Color(0xFF1E293B), Offset(base.sx, base.sy), Offset(top.sx, top.sy), strokeWidth = 3.6f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFF1E293B), Offset(top.sx, top.sy), Offset(arm.sx, arm.sy), strokeWidth = 2.6f * s, cap = StrokeCap.Round)
    if (nightFactor > 0.2f) {
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xAAFDE68A), Color(0x22F59E0B), Color.Transparent),
                center = Offset(arm.sx, arm.sy + 3f * s),
                radius = 28f * s,
            ),
            radius = 28f * s,
            center = Offset(arm.sx, arm.sy + 3f * s),
        )
    }
    drawCircle(
        if (nightFactor > 0.2f) Color(0xFFFEF08A) else Color(0xFFE2E8F0),
        radius = 4.2f * s,
        center = Offset(arm.sx, arm.sy + 3f * s),
    )
}

internal fun DrawScope.drawSabatArch3D(cam: Camera3D, x1: Float, z: Float, x2: Float, h: Float, nightFactor: Float) {
    val wallColor = blendColor(Color(0xFFBD875D), Color(0xFF283440), nightFactor * 0.6f)
    val darkArch = blendColor(Color(0xFF5A3924), Color(0xFF121A24), nightFactor * 0.7f)
    val p1 = cam.project(x1, 0f, z) ?: return
    val p2 = cam.project(x2, 0f, z) ?: return
    val t1 = cam.project(x1, h, z) ?: return
    val t2 = cam.project(x2, h, z) ?: return
    // Two side brick piers
    drawRect(wallColor, topLeft = Offset(p1.sx - 6f * p1.scale, t1.sy), size = Size(12f * p1.scale, p1.sy - t1.sy))
    drawRect(wallColor, topLeft = Offset(p2.sx - 6f * p2.scale, t2.sy), size = Size(12f * p2.scale, p2.sy - t2.sy))
    // Top brick span bridging the alley
    val beam = Path().apply {
        moveTo(t1.sx, t1.sy + 26f * t1.scale)
        lineTo(t1.sx, t1.sy)
        lineTo(t2.sx, t2.sy)
        lineTo(t2.sx, t2.sy + 26f * t2.scale)
        quadraticTo((t1.sx + t2.sx) * 0.5f, (t1.sy + t2.sy) * 0.5f + 4f * t1.scale, t1.sx, t1.sy + 26f * t1.scale)
        close()
    }
    drawPath(beam, wallColor)
    drawPath(beam, darkArch, style = Stroke(width = 2.2f))
}

internal fun DrawScope.drawGardenWall3D(cam: Camera3D, x1: Float, z1: Float, x2: Float, z2: Float, h: Float, nightFactor: Float) {
    val wallCol = blendColor(Color(0xFFC3966D), Color(0xFF283440), nightFactor * 0.62f)
    val capCol = blendColor(Color(0xFF9C6644), Color(0xFF1D2935), nightFactor * 0.65f)
    val p1 = cam.project(x1, 0f, z1) ?: return
    val p2 = cam.project(x2, 0f, z2) ?: return
    val p3 = cam.project(x2, h, z2) ?: return
    val p4 = cam.project(x1, h, z1) ?: return
    val path = Path().apply {
        moveTo(p1.sx, p1.sy); lineTo(p2.sx, p2.sy); lineTo(p3.sx, p3.sy); lineTo(p4.sx, p4.sy); close()
    }
    drawPath(path, wallCol)
    // Brick coping rim on top of alley wall
    drawLine(capCol, Offset(p4.sx, p4.sy), Offset(p3.sx, p3.sy), strokeWidth = 4f * p3.scale.coerceIn(0.6f, 1.5f))
}

internal fun DrawScope.drawParkBench3D(cam: Camera3D, x: Float, z: Float, nightFactor: Float) {
    val p = cam.project(x, 0f, z) ?: return
    val s = p.scale.coerceIn(0.45f, 1.6f)
    val wood = blendColor(Color(0xFF8B5A2B), Color(0xFF2B1E12), nightFactor * 0.6f)
    drawLine(Color(0xFF1E293B), Offset(p.sx - 13f * s, p.sy), Offset(p.sx - 13f * s, p.sy - 11f * s), strokeWidth = 2.6f * s)
    drawLine(Color(0xFF1E293B), Offset(p.sx + 13f * s, p.sy), Offset(p.sx + 13f * s, p.sy - 11f * s), strokeWidth = 2.6f * s)
    drawRoundRect(wood, topLeft = Offset(p.sx - 16f * s, p.sy - 13f * s), size = Size(32f * s, 5f * s), cornerRadius = CornerRadius(1.5f * s, 1.5f * s))
    drawRoundRect(wood, topLeft = Offset(p.sx - 16f * s, p.sy - 20f * s), size = Size(32f * s, 4.2f * s), cornerRadius = CornerRadius(1.5f * s, 1.5f * s))
}

internal fun DrawScope.drawClouds(w: Float, horizonY: Float, yaw: Float, nightFactor: Float, animTime: Float) {
    val col = blendColor(Color.White.copy(alpha = 0.68f), Color(0xFF334B63).copy(alpha = 0.42f), nightFactor)
    for (i in 0 until 6) {
        val baseX = ((i * 270f + animTime * (7f + (i % 3) * 3f) - yaw * 160f) % (w + 260f) + (w + 260f)) % (w + 260f) - 130f
        val cy = horizonY * (0.18f + (i % 3) * 0.19f)
        val sc = 0.85f + (i % 3) * 0.25f
        drawOval(col, topLeft = Offset(baseX - 48f * sc, cy - 12f * sc), size = Size(96f * sc, 24f * sc))
        drawOval(col, topLeft = Offset(baseX - 24f * sc, cy - 22f * sc), size = Size(52f * sc, 26f * sc))
    }
}

internal fun DrawScope.drawFirstPersonHands(
    w: Float,
    h: Float,
    walkPhase: Float,
    isMoving: Boolean,
    animTime: Float,
    handAction: com.example.model.HandActionKind,
    handTimer: Float,
) {
    val bobY = if (isMoving) abs(sin(walkPhase)) * 18f else sin(animTime * 1.8f) * 5f
    val bobX = if (isMoving) sin(walkPhase * 0.5f) * 14f else 0f
    val actionProgress = (handTimer / 1.05f).coerceIn(0f, 1f)
    val reach = sin(actionProgress * PI.toFloat()) * 90f

    val skin = Color(0xFFE0B18A)
    val skinShade = Color(0xFFC5936E)
    val sleeve = Color(0xFFF4ECDE)
    val vest = Color(0xFF0E7490)

    // Left hand (steadying / slight sway)
    val lBaseX = w * 0.24f + bobX * 0.7f
    val lBaseY = h + 20f + bobY
    val lHandX = w * 0.34f + bobX
    val lHandY = h * 0.78f + bobY * 0.9f
    drawLine(vest, Offset(lBaseX - 30f, lBaseY), Offset(lBaseX, lBaseY - 70f), strokeWidth = 56f, cap = StrokeCap.Round)
    drawLine(sleeve, Offset(lBaseX, lBaseY - 70f), Offset(lHandX - 18f, lHandY + 26f), strokeWidth = 44f, cap = StrokeCap.Round)
    drawLine(skin, Offset(lHandX - 18f, lHandY + 26f), Offset(lHandX, lHandY), strokeWidth = 34f, cap = StrokeCap.Round)
    drawCircle(skin, radius = 24f, center = Offset(lHandX + 4f, lHandY - 4f))

    // Right hand (active interaction hand: idle / feed grains / water cup / pet!)
    val rBaseX = w * 0.76f - bobX * 0.7f
    val rBaseY = h + 20f + bobY
    val rHandX = w * 0.62f - bobX - reach * 0.45f
    val rHandY = h * 0.76f + bobY * 0.9f - reach * 1.15f
    drawLine(vest, Offset(rBaseX + 30f, rBaseY), Offset(rBaseX, rBaseY - 70f), strokeWidth = 56f, cap = StrokeCap.Round)
    drawLine(sleeve, Offset(rBaseX, rBaseY - 70f), Offset(rHandX + 20f, rHandY + 28f), strokeWidth = 44f, cap = StrokeCap.Round)
    drawLine(skin, Offset(rHandX + 20f, rHandY + 28f), Offset(rHandX, rHandY), strokeWidth = 34f, cap = StrokeCap.Round)

    when (handAction) {
        com.example.model.HandActionKind.FEED -> {
            // Holding golden wheat & millet grains scattering forward
            drawCircle(skin, radius = 26f, center = Offset(rHandX - 4f, rHandY - 6f))
            drawCircle(skinShade, radius = 20f, center = Offset(rHandX - 10f, rHandY - 12f))
            for (i in 0 until 9) {
                val gx = rHandX - 24f - i * 11f - sin(animTime * 14f + i) * 14f
                val gy = rHandY - 22f + (i % 3) * 18f + (1f - actionProgress) * 65f
                drawCircle(Color(0xFFFACC15), radius = 4.5f, center = Offset(gx, gy))
            }
        }
        com.example.model.HandActionKind.WATER -> {
            // Holding turquoise clay cup pouring fresh sparkling water drops
            drawRoundRect(
                Color(0xFF0E7490),
                topLeft = Offset(rHandX - 30f, rHandY - 38f),
                size = Size(38f, 44f),
                cornerRadius = CornerRadius(10f, 10f),
            )
            drawOval(Color(0xFF38BDF8), topLeft = Offset(rHandX - 28f, rHandY - 40f), size = Size(34f, 12f))
            drawCircle(skin, radius = 22f, center = Offset(rHandX + 6f, rHandY - 4f))
            for (i in 0 until 7) {
                val wx = rHandX - 26f - i * 7f
                val wy = rHandY - 18f + ((animTime * 140f + i * 22f) % 90f)
                drawCircle(Color(0xFF7DD3FC), radius = 4.8f, center = Offset(wx, wy))
            }
        }
        else -> {
            drawCircle(skin, radius = 24f, center = Offset(rHandX - 4f, rHandY - 4f))
            // Fingers hint
            for (f in 0..2) {
                drawLine(skinShade, Offset(rHandX - 12f, rHandY - 16f + f * 8f), Offset(rHandX - 26f, rHandY - 22f + f * 9f), strokeWidth = 5.5f, cap = StrokeCap.Round)
            }
        }
    }
}

