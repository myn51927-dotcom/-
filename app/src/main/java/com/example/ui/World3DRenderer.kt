package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.game.UiState
import com.example.game.WorldData
import com.example.model.CameraMode
import com.example.model.GraphicsQuality
import com.example.model.LandmarkKind
import com.example.model.ShopItemType
import com.example.model.Weather
import com.example.model.WorldLandmark
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class TownNpcDef(
    val startX: Float,
    val startZ: Float,
    val endX: Float,
    val endZ: Float,
    val speed: Float,
    val phase: Float,
    val vestHex: Long,
    val pantsHex: Long,
    val hasCap: Boolean,
)

private val strollingNpcs = listOf(
    TownNpcDef(460f, 742f, 920f, 742f, 0.14f, 0.2f, 0xFFB45309, 0xFF1F2937, true),
    TownNpcDef(560f, 1052f, 1060f, 1052f, 0.12f, 1.7f, 0xFF15803D, 0xFF334155, false),
    TownNpcDef(658f, 440f, 658f, 960f, 0.11f, 0.9f, 0xFF7C2D12, 0xFF1E293B, true),
    TownNpcDef(995f, 490f, 995f, 980f, 0.13f, 2.4f, 0xFF4338CA, 0xFF1E293B, false),
    TownNpcDef(740f, 1210f, 865f, 1320f, 0.10f, 3.1f, 0xFF0E7490, 0xFF374151, false),
    TownNpcDef(360f, 695f, 520f, 695f, 0.16f, 4.0f, 0xFF9F1239, 0xFF1E293B, true),
)

private val streetLampSpots = listOf(
    615f to 702f, 708f to 702f, 956f to 702f, 1036f to 702f,
    615f to 1018f, 708f to 1018f, 956f to 1018f, 1036f to 1018f,
    420f to 702f, 520f to 702f, 1140f to 702f, 1240f to 702f,
    730f to 1175f, 870f to 1175f, 730f to 1345f, 870f to 1345f,
    615f to 520f, 1036f to 520f,
)

private val gardenWalls = listOf(
    floatArrayOf(530f, 790f, 610f, 790f),
    floatArrayOf(530f, 960f, 610f, 960f),
    floatArrayOf(1042f, 790f, 1120f, 790f),
    floatArrayOf(1042f, 945f, 1120f, 945f),
    floatArrayOf(270f, 790f, 380f, 790f),
    floatArrayOf(712f, 1096f, 888f, 1096f),
)

@Composable
fun World3DRenderer(
    state: UiState,
    onOrbit: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snap = state.snapshot
    val landmarks = remember(snap.rivals) { WorldData.allLandmarks(snap.rivals) }
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(7f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onOrbit(-dragAmount.x * 0.0055f, dragAmount.y * 0.0025f)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val t = snap.timeOfDay
        val nightFactor = when {
            t < 5.5f -> 1f
            t < 7.5f -> 1f - (t - 5.5f) / 2f
            t < 17f -> 0f
            t < 19.5f -> (t - 17f) / 2.5f
            else -> 1f
        }
        val sunsetFactor = when {
            t in 5.8f..7.8f -> 1f - kotlin.math.abs(t - 6.8f)
            t in 16.0f..18.8f -> 1f - kotlin.math.abs(t - 17.4f) / 1.4f
            else -> 0f
        }.coerceIn(0f, 1f)

        val isFirstPerson = state.cameraMode == CameraMode.FIRST_PERSON
        val quality = snap.settings.graphicsQuality
        val effectiveYaw = state.cameraYaw
        val horizonOffset = if (isFirstPerson) {
            (0.50f + state.cameraPitch * 0.42f).coerceIn(0.24f, 0.78f)
        } else {
            0.56f
        }

        val cam = Camera3D(
            targetX = snap.playerX,
            targetY = state.cameraTargetHeight,
            targetZ = snap.playerZ,
            yaw = effectiveYaw,
            pitch = if (isFirstPerson) state.cameraPitch * 0.55f else state.cameraPitch,
            zoom = state.cameraZoom,
            camDist = if (isFirstPerson) 12f else state.cameraDist,
            horizonOffset = horizonOffset,
            w = w,
            h = h,
        )

        // 1. Dynamic Sky, Clouds, Alborz Mountains & Mosque Silhouette
        drawSkyAndHorizon(w, h, t, nightFactor, sunsetFactor, effectiveYaw, snap.weather, state.animTime, quality)

        // 2. Ground, Curbed Sidewalks, Cobblestone Streets, Cross-Alleys & Park Fountain
        drawRichGroundAndAlleys(cam, nightFactor, snap.season.ordinal, state.animTime)

        // 3. Collect depth-sorted 3D drawables
        data class DrawEntry(val depth: Float, val draw: DrawScope.() -> Unit)
        val queue = ArrayList<DrawEntry>(110)

        // Buildings & Landmarks
        for (lm in landmarks) {
            val center = cam.project(lm.x, 0f, lm.z) ?: continue
            val isNearby = state.nearbyLandmark?.id == lm.id
            queue.add(DrawEntry(center.depth) {
                drawDetailedLandmark3D(cam, lm, nightFactor, isNearby, snap, state.animTime, labelPaint)
            })
        }

        // Traditional brick garden walls along alleys
        for (wall in gardenWalls) {
            val mid = cam.project((wall[0] + wall[2]) * 0.5f, 0f, (wall[1] + wall[3]) * 0.5f) ?: continue
            queue.add(DrawEntry(mid.depth) {
                drawGardenWall3D(cam, wall[0], wall[1], wall[2], wall[3], 24f, nightFactor)
            })
        }

        // Persian Sabat archway bridges across alleys!
        listOf(
            Triple(620f, 700f, 600f),
            Triple(960f, 1030f, 920f),
            Triple(495f, 560f, 738f),
        ).forEach { (x1, x2, z) ->
            val p = cam.project((x1 + x2) * 0.5f, 0f, z) ?: return@forEach
            queue.add(DrawEntry(p.depth) {
                drawSabatArch3D(cam, x1, z, x2, 58f, nightFactor)
            })
        }

        // Wrought-iron Streetlamps
        for ((lx, lz) in streetLampSpots) {
            val p = cam.project(lx, 0f, lz) ?: continue
            queue.add(DrawEntry(p.depth) {
                drawStreetLamp3D(cam, lx, lz, nightFactor)
            })
        }

        // Park wooden benches
        listOf(740f to 1245f, 860f to 1245f, 740f to 1295f, 860f to 1295f).forEach { (bx, bz) ->
            val p = cam.project(bx, 0f, bz) ?: return@forEach
            queue.add(DrawEntry(p.depth) { drawParkBench3D(cam, bx, bz, nightFactor) })
        }

        // Detailed Multi-Layer Trees
        for (tree in WorldData.trees) {
            val p = cam.project(tree.x, 0f, tree.z) ?: continue
            queue.add(DrawEntry(p.depth) {
                drawTree3D(cam, tree.x, tree.z, tree.scale, snap.season.ordinal, nightFactor)
            })
        }

        // Rival Keepers visibly standing outside each rival house!
        for (rival in snap.rivals) {
            val rx = rival.houseX
            val rz = rival.houseZ + 66f
            val rp = cam.project(rx, 0f, rz) ?: continue
            queue.add(DrawEntry(rp.depth) {
                drawDetailedHuman3D(
                    p = rp,
                    walkPhase = state.animTime * 2.1f + rival.skillLevel,
                    moving = false,
                    nearInteract = false,
                    facingAngleFromCam = effectiveYaw,
                    vestColor = Color(rival.roofColorHex),
                    pantsColor = Color(0xFF1E293B),
                    hasBeard = true,
                    hasCap = rival.skillLevel % 2 == 0,
                    capColor = Color(0xFF475569),
                )
            })
        }

        // Strolling Town NPCs in streets, bazaar & park
        for (npc in strollingNpcs) {
            val wave = 0.5f + 0.5f * sin(state.animTime * npc.speed + npc.phase)
            val nx = npc.startX + (npc.endX - npc.startX) * wave
            val nz = npc.startZ + (npc.endZ - npc.startZ) * wave
            val heading = atan2(npc.endX - npc.startX, npc.endZ - npc.startZ) +
                (if (cos(state.animTime * npc.speed + npc.phase) < 0f) PI.toFloat() else 0f)
            val np = cam.project(nx, 0f, nz) ?: continue
            queue.add(DrawEntry(np.depth) {
                drawDetailedHuman3D(
                    p = np,
                    walkPhase = state.animTime * 8.5f + npc.phase,
                    moving = true,
                    nearInteract = false,
                    facingAngleFromCam = heading - effectiveYaw,
                    vestColor = Color(npc.vestHex),
                    pantsColor = Color(npc.pantsHex),
                    hasCap = npc.hasCap,
                    hasBeard = true,
                )
            })
        }

        // Wild Pigeons roaming in city
        for (wp in snap.wildPigeons) {
            val bob = sin(state.animTime * 3.5f + wp.x * 0.05f) * 6f
            val p = cam.project(wp.x, wp.flyHeight + bob, wp.z) ?: continue
            queue.add(DrawEntry(p.depth) {
                drawShadowDot(cam, wp.x, wp.z, 9f, 0.25f)
                drawDetailedPigeon3D(
                    p.sx,
                    p.sy,
                    p.scale,
                    Color(wp.pigeon.genetics.expressedColor.primaryHex),
                    Color(wp.pigeon.rarity.colorHex),
                    state.animTime * 11f + wp.z,
                    isWild = true,
                    isLegendary = wp.pigeon.rarity.tier == 5,
                )
            })
        }

        // Player Male Character (visible in Third-Person with real jump height; hidden in First-Person)
        if (!isFirstPerson) {
            val playerProj = cam.project(snap.playerX, state.playerY, snap.playerZ)
            if (playerProj != null) {
                queue.add(DrawEntry(playerProj.depth) {
                    if (state.playerY > 2f) drawShadowDot(cam, snap.playerX, snap.playerZ, (18f - state.playerY * 0.08f).coerceAtLeast(8f), 0.25f)
                    drawDetailedHuman3D(
                        p = playerProj,
                        walkPhase = state.walkPhase,
                        moving = state.isMoving,
                        nearInteract = state.nearbyLandmark != null || state.nearbyWildPigeon != null,
                        facingAngleFromCam = state.playerFacingRad - effectiveYaw,
                        vestColor = Color(0xFF0E7490),
                        pantsColor = Color(0xFF1E3A5F),
                        hasPouch = true,
                        hasBeard = true,
                        hasCap = false,
                        isPlayer = true,
                    )
                })
            }
        }

        // Painter's Algorithm sort
        queue.sortByDescending { it.depth }
        for (entry in queue) entry.draw(this)

        // 4. Player's Rooftop Flock soaring around home (capped by graphics quality)
        val flockCap = when (quality) {
            GraphicsQuality.LOW -> 6
            GraphicsQuality.MEDIUM -> 10
            GraphicsQuality.HIGH -> 16
        }
        val flockCount = snap.pigeons.size.coerceAtMost(flockCap)
        for (i in 0 until flockCount) {
            val pgn = snap.pigeons[i]
            val ang = state.animTime * (if (pgn.isFlying) 1.05f else 0.45f) + i * (2f * PI.toFloat() / flockCount.coerceAtLeast(1))
            val radius = if (pgn.isFlying) 130f + (i % 3) * 45f else 48f + (i % 3) * 18f
            val px = WorldData.HOME_X + cos(ang) * radius
            val pz = WorldData.HOME_Z + sin(ang) * radius * 0.85f
            val py = if (pgn.isFlying) 130f + sin(state.animTime * 2.2f + i) * 26f else 88f + if (i % 2 == 0) 6f else 0f
            val proj = cam.project(px, py, pz) ?: continue
            drawShadowDot(cam, px, pz, 7f, 0.16f)
            drawDetailedPigeon3D(
                proj.sx,
                proj.sy,
                proj.scale * (if (pgn.isFlying) 1.15f else 0.95f),
                Color(pgn.genetics.expressedColor.primaryHex),
                Color(pgn.genetics.expressedColor.accentHex),
                state.animTime * 15f + i * 1.4f,
                isWild = false,
                isLegendary = pgn.rarity.tier == 5,
            )
        }

        // 5. Waypoint Guidance Marker
        val targetLm = landmarks.firstOrNull { it.id == state.waypointTargetId }
        if (targetLm != null && hypot(targetLm.x - snap.playerX, targetLm.z - snap.playerZ) > 110f) {
            val angleWorld = atan2(targetLm.x - snap.playerX, targetLm.z - snap.playerZ)
            val ap = cam.project(snap.playerX + sin(angleWorld) * 48f, 24f, snap.playerZ + cos(angleWorld) * 48f)
            if (ap != null) {
                drawCircle(Color(0x55F5B041), radius = 14f * ap.scale, center = Offset(ap.sx, ap.sy))
                drawCircle(Color(0xFFF5B041), radius = 7f * ap.scale, center = Offset(ap.sx, ap.sy))
            }
        }

        // 6. Dynamic Weather Particles (scaled by graphics quality)
        if (quality != GraphicsQuality.LOW || snap.weather != Weather.CLOUDY) {
            drawWeatherOverlay(w, h, snap.weather, state.animTime)
        }

        // 7. First-Person Hands Overlay (idle sway, feed seeds, water cup, petting!)
        if (isFirstPerson) {
            drawFirstPersonHands(w, h, state.walkPhase, state.isMoving, state.animTime, state.handAction, state.handActionTimer)
            // Subtle center crosshair dot for first-person aiming/interaction
            drawCircle(Color.White.copy(alpha = 0.65f), radius = 3.5f, center = Offset(w * 0.5f, h * 0.5f))
        }
    }
}

private fun DrawScope.drawSkyAndHorizon(
    w: Float,
    h: Float,
    timeOfDay: Float,
    nightFactor: Float,
    sunsetFactor: Float,
    yaw: Float,
    weather: Weather,
    animTime: Float,
    quality: GraphicsQuality,
) {
    val horizonY = h * 0.34f
    val dayTop = Color(0xFF1A6FA8)
    val dayBottom = Color(0xFF9ADBF2)
    val sunsetTop = Color(0xFF3E3B6E)
    val sunsetBottom = Color(0xFFF2915A)
    val nightTop = Color(0xFF06111F)
    val nightBottom = Color(0xFF183652)

    var top = blendColor(dayTop, nightTop, nightFactor)
    var bot = blendColor(dayBottom, nightBottom, nightFactor)
    top = blendColor(top, sunsetTop, sunsetFactor * 0.72f)
    bot = blendColor(bot, sunsetBottom, sunsetFactor * 0.86f)
    if (weather == Weather.CLOUDY || weather == Weather.RAINY || weather == Weather.SNOWY) {
        top = blendColor(top, Color(0xFF4B5E6D), 0.45f)
        bot = blendColor(bot, Color(0xFF7D909E), 0.42f)
    }

    drawRect(Brush.verticalGradient(listOf(top, bot), startY = 0f, endY = horizonY + 130f))
    if (quality != GraphicsQuality.LOW) {
        drawClouds(w, horizonY, yaw, nightFactor, animTime)
    }

    if (nightFactor > 0.2f) {
        val starAlpha = (nightFactor - 0.2f) / 0.8f
        for (i in 0 until 28) {
            val sx = ((i * 173f + yaw * 120f) % w + w) % w
            val sy = (i * 59f) % (horizonY * 0.86f)
            val twinkle = 0.5f + 0.5f * sin(animTime * 2.5f + i)
            drawCircle(Color.White.copy(alpha = starAlpha * twinkle * 0.85f), radius = 1.6f + (i % 2), center = Offset(sx, sy))
        }
    }

    val celestialX = w * (0.2f + ((timeOfDay % 24f) / 24f) * 0.6f)
    val celestialY = horizonY * (0.35f + 0.35f * sin(timeOfDay * 0.26f))
    if (nightFactor > 0.55f) {
        drawCircle(Color(0x28F1F5F9), radius = 34f, center = Offset(celestialX, celestialY))
        drawCircle(Color(0xFFF5F3E7), radius = 20f, center = Offset(celestialX, celestialY))
        drawCircle(top, radius = 16f, center = Offset(celestialX + 7f, celestialY - 4f))
    } else {
        drawCircle(Color(0x44FDE68A), radius = 52f, center = Offset(celestialX, celestialY))
        drawCircle(Color(0xFFFCE588), radius = 22f, center = Offset(celestialX, celestialY))
    }

    // Distant Alborz mountain ridges (two atmospheric layers!)
    val parallax = -yaw * 110f
    val backMtn = Path().apply {
        moveTo(-40f, horizonY + 90f); lineTo(-40f, horizonY - 12f)
        for (i in 0..8) {
            lineTo(i * (w / 8f) + ((parallax % 180f) * 0.14f), horizonY - (48f + ((i * 61) % 48)))
        }
        lineTo(w + 40f, horizonY + 90f); close()
    }
    drawPath(backMtn, blendColor(Color(0xFF547694), Color(0xFF102030), nightFactor).copy(alpha = 0.58f))

    val mountain = Path().apply {
        moveTo(-40f, horizonY + 90f); lineTo(-40f, horizonY)
        for (i in 0..8) {
            lineTo(i * (w / 8f) + ((parallax % 180f) * 0.24f), horizonY - (30f + ((i * 53) % 36)))
        }
        lineTo(w + 40f, horizonY + 90f); close()
    }
    drawPath(mountain, blendColor(Color(0xFF3A5C78), Color(0xFF0C1A28), nightFactor).copy(alpha = 0.78f))

    val domeX = ((w * 0.26f + parallax * 0.35f) % w + w) % w
    drawCircle(blendColor(Color(0xFF14B8A6), Color(0xFF0F4C5C), nightFactor), radius = 26f, center = Offset(domeX, horizonY + 6f))
    drawRect(blendColor(Color(0xFFD6A876), Color(0xFF334155), nightFactor), topLeft = Offset(domeX + 34f, horizonY - 34f), size = Size(8f, 44f))
    drawRect(blendColor(Color(0xFFD6A876), Color(0xFF334155), nightFactor), topLeft = Offset(domeX - 42f, horizonY - 30f), size = Size(8f, 40f))
}

private fun DrawScope.drawRichGroundAndAlleys(cam: Camera3D, nightFactor: Float, seasonIdx: Int, animTime: Float) {
    val baseGround = when (seasonIdx) {
        2 -> Color(0xFF836A4E)
        3 -> Color(0xFF96A7B2)
        else -> Color(0xFF6B5843)
    }
    drawRect(blendColor(baseGround, Color(0xFF1A2835), nightFactor * 0.72f), topLeft = Offset(0f, size.height * 0.33f), size = Size(size.width, size.height * 0.67f))

    val sidewalkCol = blendColor(Color(0xFFB59F82), Color(0xFF2B3A48), nightFactor * 0.68f)
    val roadColor = blendColor(Color(0xFF515459), Color(0xFF18222C), nightFactor * 0.66f)
    val brickAlley = blendColor(Color(0xFF9C7250), Color(0xFF263340), nightFactor * 0.65f)
    val stripeCol = blendColor(Color(0xFFD8C9B0), Color(0xFF475569), nightFactor * 0.6f).copy(alpha = 0.45f)

    // Wide raised sidewalks flanking main avenues
    drawQuad(cam, 0f, 686f, WorldData.WORLD_SIZE, 686f, WorldData.WORLD_SIZE, 794f, 0f, 794f, sidewalkCol)
    drawQuad(cam, 0f, 1008f, WorldData.WORLD_SIZE, 1008f, WorldData.WORLD_SIZE, 1098f, 0f, 1098f, sidewalkCol)
    drawQuad(cam, 606f, 0f, 714f, 0f, 714f, WorldData.WORLD_SIZE, 606f, WorldData.WORLD_SIZE, sidewalkCol)
    drawQuad(cam, 946f, 0f, 1044f, 0f, 1044f, WorldData.WORLD_SIZE, 946f, WorldData.WORLD_SIZE, sidewalkCol)

    // Main asphalt / cobblestone avenues
    drawQuad(cam, 0f, 704f, WorldData.WORLD_SIZE, 704f, WorldData.WORLD_SIZE, 776f, 0f, 776f, roadColor)
    drawQuad(cam, 0f, 1022f, WorldData.WORLD_SIZE, 1022f, WorldData.WORLD_SIZE, 1084f, 0f, 1084f, roadColor)
    drawQuad(cam, 622f, 0f, 698f, 0f, 698f, WorldData.WORLD_SIZE, 622f, WorldData.WORLD_SIZE, roadColor)
    drawQuad(cam, 962f, 0f, 1028f, 0f, 1028f, WorldData.WORLD_SIZE, 962f, WorldData.WORLD_SIZE, roadColor)

    // Narrow Persian brick cross-alleys (کوچه‌های فرعی)
    drawQuad(cam, 495f, 440f, 545f, 440f, 545f, 1180f, 495f, 1180f, brickAlley)
    drawQuad(cam, 1060f, 440f, 1110f, 440f, 1110f, 1180f, 1060f, 1180f, brickAlley)

    // Cobblestone lane dashes along main avenues
    var d = 120f
    while (d < WorldData.WORLD_SIZE - 80f) {
        val a = cam.project(d, 0.5f, 740f); val b = cam.project(d + 36f, 0.5f, 740f)
        if (a != null && b != null) drawLine(stripeCol, Offset(a.sx, a.sy), Offset(b.sx, b.sy), strokeWidth = 2.6f)
        val c = cam.project(d, 0.5f, 1053f); val e = cam.project(d + 36f, 0.5f, 1053f)
        if (c != null && e != null) drawLine(stripeCol, Offset(c.sx, c.sy), Offset(e.sx, e.sy), strokeWidth = 2.6f)
        val v1 = cam.project(660f, 0.5f, d); val v2 = cam.project(660f, 0.5f, d + 36f)
        if (v1 != null && v2 != null) drawLine(stripeCol, Offset(v1.sx, v1.sy), Offset(v2.sx, v2.sy), strokeWidth = 2.6f)
        d += 85f
    }

    // Tile diamond apron + animated turquoise fountain in Central Park
    drawQuad(cam, 735f, 1205f, 865f, 1205f, 865f, 1315f, 735f, 1315f, blendColor(Color(0xFFCBBBA0), Color(0xFF284357), nightFactor * 0.6f))
    val fp = cam.project(800f, 4f, 1260f)
    if (fp != null) {
        val r = 46f * fp.scale
        drawOval(Color(0xFFD6CEBE), topLeft = Offset(fp.sx - r * 1.15f, fp.sy - r * 0.65f), size = Size(r * 2.3f, r * 1.3f))
        drawOval(Color(0xFF0E7490), topLeft = Offset(fp.sx - r, fp.sy - r * 0.55f), size = Size(r * 2f, r * 1.1f))
        val ripple = (0.35f + 0.65f * ((animTime * 0.9f) % 1f)) * r
        drawOval(Color(0x9967E8F9), topLeft = Offset(fp.sx - ripple, fp.sy - ripple * 0.55f), size = Size(ripple * 2f, ripple * 1.1f), style = Stroke(2.2f))
        drawLine(Color(0xFFE0F2FE), Offset(fp.sx, fp.sy), Offset(fp.sx, fp.sy - (28f + sin(animTime * 6f) * 6f) * fp.scale), strokeWidth = 3.2f)
    }
}

private fun DrawScope.drawDetailedLandmark3D(
    cam: Camera3D,
    lm: WorldLandmark,
    nightFactor: Float,
    isNearby: Boolean,
    snap: com.example.model.GameSnapshot,
    animTime: Float,
    labelPaint: Paint,
) {
    val hw = lm.width * 0.5f; val hd = lm.depth * 0.5f
    val x1 = lm.x - hw; val x2 = lm.x + hw
    val z1 = lm.z - hd; val z2 = lm.z + hd
    val h = lm.height

    val wallBase = Color(lm.wallColorHex)
    val roofBase = if (lm.kind == LandmarkKind.HOME_ROOFTOP) Color(snap.rooftop.theme.tileHex) else Color(lm.roofColorHex)
    val wallFront = blendColor(wallBase, Color(0xFF1F2D3A), nightFactor * 0.58f)
    val wallSide = blendColor(wallBase.copy(red = wallBase.red * 0.78f, green = wallBase.green * 0.78f, blue = wallBase.blue * 0.78f), Color(0xFF15212D), nightFactor * 0.62f)
    val roofLit = blendColor(roofBase, Color(0xFF182938), nightFactor * 0.5f)
    val parapetCol = blendColor(wallBase.copy(red = wallBase.red * 0.9f, green = wallBase.green * 0.85f, blue = wallBase.blue * 0.8f), Color(0xFF1F3142), nightFactor * 0.55f)

    if (isNearby) {
        val pulse = 1.0f + sin(animTime * 4f) * 0.06f
        cam.project(lm.x, 2f, lm.z)?.let { p ->
            drawOval(
                Color(0x55F5B041),
                topLeft = Offset(p.sx - lm.interactRadius * p.scale * pulse, p.sy - lm.interactRadius * 0.55f * p.scale * pulse),
                size = Size(lm.interactRadius * 2f * p.scale * pulse, lm.interactRadius * 1.1f * p.scale * pulse),
                style = Stroke(width = 4.2f),
            )
        }
    }

    if (lm.kind == LandmarkKind.PARK_SQUARE) {
        drawQuad(cam, x1, z1, x2, z1, x2, z2, x1, z2, blendColor(Color(0xFF2D6A4F), Color(0xFF143528), nightFactor * 0.55f))
        return
    }

    drawWall(cam, x1, z2, x2, z2, h, wallFront)
    drawWall(cam, x2, z1, x2, z2, h, wallSide)
    drawWall(cam, x1, z1, x1, z2, h, wallSide)
    drawWall(cam, x1, z1, x2, z1, h, wallFront)

    // Brick masonry horizontal course lines on front facade
    val mortar = Color.Black.copy(alpha = 0.14f)
    var y = 16f
    while (y < h - 6f) {
        val a = cam.project(x1, y, z2 + 0.6f); val b = cam.project(x2, y, z2 + 0.6f)
        if (a != null && b != null) drawLine(mortar, Offset(a.sx, a.sy), Offset(b.sx, b.sy), strokeWidth = 1.2f)
        y += 18f
    }

    // Roof + raised 3D parapet lip (جان‌پناه پشت‌بام)
    drawQuadElevated(cam, x1, z1, x2, z1, x2, z2, x1, z2, h, roofLit)
    drawWall(cam, x1, z2, x2, z2, h + 9f, parapetCol, baseY = h)
    drawWall(cam, x1, z1, x1, z2, h + 9f, parapetCol, baseY = h)
    drawWall(cam, x2, z1, x2, z2, h + 9f, parapetCol, baseY = h)

    // Double wooden arched door + stone threshold step on front facade
    val doorCol = blendColor(Color(0xFF5D3A21), Color(0xFF24160C), nightFactor * 0.55f)
    drawWindowOnWall(cam, lm.x, z2 + 1f, 0f, 24f, 34f, doorCol)

    // Arched windows with wooden crossbars (پنجره ارسی)
    val winColor = if (nightFactor > 0.35f) Color(0xFFFDE047) else Color(0xFF243B53)
    drawWindowOnWall(cam, lm.x - hw * 0.52f, z2 + 1f, h * 0.42f, 20f, 24f, winColor)
    drawWindowOnWall(cam, lm.x + hw * 0.52f, z2 + 1f, h * 0.42f, 20f, 24f, winColor)

    // Bazaar striped colorful awning & crates!
    if (lm.kind == LandmarkKind.BAZAAR_PIGEON) {
        for (i in 0..5) {
            val sx = x1 + i * (lm.width / 6f)
            val ex = sx + (lm.width / 6f)
            val col = if (i % 2 == 0) Color(0xFF14B8A6) else Color(0xFFE05252)
            drawQuadElevated(cam, sx, z2, ex, z2, ex, z2 + 24f, sx, z2 + 24f, 38f, blendColor(col, Color(0xFF1E293B), nightFactor * 0.4f))
        }
    }

    // Player Rooftop Coop, Chick Nursery, Persian Carpet Medallion, Waterer/Feeder, Lantern & Flag (all movable!)
    if (lm.kind == LandmarkKind.HOME_ROOFTOP) {
        val rt = snap.rooftop
        val coopX = lm.x + rt.coopOffsetX
        val coopZ = lm.z + rt.coopOffsetZ
        val coopH = 26f + rt.coopLevel * 10f
        drawQuadElevated(cam, coopX - 30f, coopZ - 24f, coopX + 30f, coopZ - 24f, coopX + 30f, coopZ + 22f, coopX - 30f, coopZ + 22f, h + coopH, Color(0xFF7B4B2A))
        drawWall(cam, coopX - 30f, coopZ + 22f, coopX + 30f, coopZ + 22f, h + coopH, Color(0xFF9C6644), baseY = h)
        for (k in 0..2) {
            drawWindowOnWall(cam, coopX - 18f + k * 18f, coopZ + 22.8f, h + 10f, 9f, 10f, Color(0xFF1E130B))
        }
        if (rt.hasChickNursery) {
            drawQuadElevated(cam, lm.x + 26f, lm.z - 32f, lm.x + 68f, lm.z - 32f, lm.x + 68f, lm.z + 8f, lm.x + 26f, lm.z + 8f, h + 28f, Color(0xFF14B8A6))
            drawWall(cam, lm.x + 26f, lm.z + 8f, lm.x + 68f, lm.z + 8f, h + 28f, Color(0xFF0E7490), baseY = h)
        }
        if (rt.ownedDecor.contains(ShopItemType.DECOR_CARPET)) {
            val cx = lm.x + rt.carpetOffsetX
            val cz = lm.z + rt.carpetOffsetZ
            drawQuadElevated(cam, cx - 34f, cz - 18f, cx + 34f, cz - 18f, cx + 34f, cz + 18f, cx - 34f, cz + 18f, h + 2f, Color(0xFFB91C1C))
            drawQuadElevated(cam, cx - 20f, cz - 10f, cx + 20f, cz - 10f, cx + 20f, cz + 10f, cx - 20f, cz + 10f, h + 2.4f, Color(0xFFF5B041))
        }
        // Movable Waterer & Feeder props on rooftop
        cam.project(lm.x + rt.watererOffsetX, h + 5f, lm.z + rt.watererOffsetZ)?.let { wp ->
            drawCircle(Color(0xFF38BDF8), radius = 8f * wp.scale, center = Offset(wp.sx, wp.sy))
        }
        cam.project(lm.x + rt.feederOffsetX, h + 5f, lm.z + rt.feederOffsetZ)?.let { fp ->
            drawCircle(Color(0xFFF5B041), radius = 8f * fp.scale, center = Offset(fp.sx, fp.sy))
        }
        if (rt.ownedDecor.contains(ShopItemType.DECOR_LANTERN) && nightFactor > 0.2f) {
            cam.project(lm.x - 48f, h + 16f, lm.z + 52f)?.let { lp ->
                drawCircle(Color(0x88FDE047), radius = 26f * lp.scale, center = Offset(lp.sx, lp.sy))
            }
        }
        if (rt.ownedDecor.contains(ShopItemType.DECOR_FLAG)) {
            val fp1 = cam.project(lm.x + 70f, h, lm.z - 55f)
            val fp2 = cam.project(lm.x + 70f, h + 62f, lm.z - 55f)
            if (fp1 != null && fp2 != null) {
                drawLine(Color(0xFFF5B041), Offset(fp1.sx, fp1.sy), Offset(fp2.sx, fp2.sy), strokeWidth = 3f)
                val flag = Path().apply {
                    moveTo(fp2.sx, fp2.sy)
                    lineTo(fp2.sx + 28f * fp2.scale, fp2.sy + 6f * fp2.scale + sin(animTime * 5f) * 3.5f)
                    lineTo(fp2.sx, fp2.sy + 15f * fp2.scale)
                    close()
                }
                drawPath(flag, Color(0xFF14B8A6))
            }
        }
    }

    // Crisp Persian landmark sign
    cam.project(lm.x, h + (if (lm.kind == LandmarkKind.HOME_ROOFTOP) 76f else 36f), lm.z)?.let { topLabel ->
        if (topLabel.depth < 1450f) {
            labelPaint.color = if (isNearby) android.graphics.Color.rgb(250, 204, 21) else android.graphics.Color.WHITE
            labelPaint.textSize = (22f * topLabel.scale.coerceIn(0.65f, 1.18f))
            drawContext.canvas.nativeCanvas.drawText(lm.nameFa, topLabel.sx, topLabel.sy, labelPaint)
        }
    }
}

private fun DrawScope.drawTree3D(cam: Camera3D, x: Float, z: Float, scale: Float, seasonIdx: Int, nightFactor: Float) {
    val base = cam.project(x, 0f, z) ?: return
    val top = cam.project(x, 44f * scale, z) ?: return
    drawShadowDot(cam, x, z, 24f * scale, 0.25f)
    drawLine(Color(0xFF5C4033), Offset(base.sx, base.sy), Offset(top.sx, top.sy), strokeWidth = 7.5f * base.scale)
    val leafBase = when (seasonIdx) {
        2 -> Color(0xFFD97706)
        3 -> Color(0xFFCBD5E1)
        else -> Color(0xFF2D8A56)
    }
    val leaf = blendColor(leafBase, Color(0xFF15382B), nightFactor * 0.55f)
    val leafHi = blendColor(leafBase.copy(red = (leafBase.red * 1.15f).coerceAtMost(1f), green = (leafBase.green * 1.15f).coerceAtMost(1f)), Color(0xFF1F4E3A), nightFactor * 0.5f)
    drawCircle(leaf, radius = 26f * top.scale * scale, center = Offset(top.sx, top.sy))
    drawCircle(leafHi, radius = 17f * top.scale * scale, center = Offset(top.sx - 10f * top.scale, top.sy - 11f * top.scale))
    drawCircle(leaf, radius = 14f * top.scale * scale, center = Offset(top.sx + 12f * top.scale, top.sy + 4f * top.scale))
}

private fun DrawScope.drawShadowDot(cam: Camera3D, x: Float, z: Float, radius: Float, alpha: Float) {
    val p = cam.project(x, 0.5f, z) ?: return
    val r = radius * p.scale
    drawOval(Color.Black.copy(alpha = alpha), topLeft = Offset(p.sx - r, p.sy - r * 0.45f), size = Size(r * 2f, r * 0.9f))
}

private fun DrawScope.drawWall(cam: Camera3D, x1: Float, z1: Float, x2: Float, z2: Float, topY: Float, color: Color, baseY: Float = 0f) {
    val p1 = cam.project(x1, baseY, z1) ?: return
    val p2 = cam.project(x2, baseY, z2) ?: return
    val p3 = cam.project(x2, topY, z2) ?: return
    val p4 = cam.project(x1, topY, z1) ?: return
    drawPath(Path().apply { moveTo(p1.sx, p1.sy); lineTo(p2.sx, p2.sy); lineTo(p3.sx, p3.sy); lineTo(p4.sx, p4.sy); close() }, color)
}

private fun DrawScope.drawWindowOnWall(cam: Camera3D, x: Float, z: Float, y: Float, w: Float, h: Float, color: Color) {
    val p1 = cam.project(x - w / 2, y, z) ?: return
    val p2 = cam.project(x + w / 2, y, z) ?: return
    val p3 = cam.project(x + w / 2, y + h, z) ?: return
    val p4 = cam.project(x - w / 2, y + h, z) ?: return
    drawPath(Path().apply { moveTo(p1.sx, p1.sy); lineTo(p2.sx, p2.sy); lineTo(p3.sx, p3.sy); lineTo(p4.sx, p4.sy); close() }, color)
    // Crossbars for mullioned Iranian windows
    if (y > 4f) {
        drawLine(Color(0xFF1F2937).copy(alpha = 0.6f), Offset((p1.sx + p2.sx) * 0.5f, p1.sy), Offset((p3.sx + p4.sx) * 0.5f, p3.sy), strokeWidth = 1.6f)
        drawLine(Color(0xFF1F2937).copy(alpha = 0.6f), Offset((p1.sx + p4.sx) * 0.5f, (p1.sy + p4.sy) * 0.5f), Offset((p2.sx + p3.sx) * 0.5f, (p2.sy + p3.sy) * 0.5f), strokeWidth = 1.6f)
    }
}

private fun DrawScope.drawQuad(cam: Camera3D, x1: Float, z1: Float, x2: Float, z2: Float, x3: Float, z3: Float, x4: Float, z4: Float, color: Color) {
    drawQuadElevated(cam, x1, z1, x2, z2, x3, z3, x4, z4, 0f, color)
}

private fun DrawScope.drawQuadElevated(cam: Camera3D, x1: Float, z1: Float, x2: Float, z2: Float, x3: Float, z3: Float, x4: Float, z4: Float, y: Float, color: Color) {
    val p1 = cam.project(x1, y, z1) ?: return
    val p2 = cam.project(x2, y, z2) ?: return
    val p3 = cam.project(x3, y, z3) ?: return
    val p4 = cam.project(x4, y, z4) ?: return
    drawPath(Path().apply { moveTo(p1.sx, p1.sy); lineTo(p2.sx, p2.sy); lineTo(p3.sx, p3.sy); lineTo(p4.sx, p4.sy); close() }, color)
}

private fun DrawScope.drawWeatherOverlay(w: Float, h: Float, weather: Weather, animTime: Float) {
    when (weather) {
        Weather.RAINY -> for (i in 0 until 45) {
            val x = ((i * 89f + animTime * 110f) % w)
            val y = ((i * 137f + animTime * 680f) % h)
            drawLine(Color(0x66BAE6FD), Offset(x, y), Offset(x - 10f, y + 26f), strokeWidth = 2f)
        }
        Weather.SNOWY -> for (i in 0 until 35) {
            val x = ((i * 97f + sin(animTime + i) * 35f) % w + w) % w
            val y = ((i * 113f + animTime * 95f) % h)
            drawCircle(Color.White.copy(alpha = 0.78f), radius = 2.8f + (i % 3), center = Offset(x, y))
        }
        Weather.WINDY -> for (i in 0 until 14) {
            val x = ((i * 143f + animTime * 340f) % w)
            val y = ((i * 89f + sin(animTime * 2f + i) * 20f) % h)
            drawLine(Color(0x44FDE68A), Offset(x, y), Offset(x + 48f, y + 4f), strokeWidth = 2f)
        }
        else -> Unit
    }
}
