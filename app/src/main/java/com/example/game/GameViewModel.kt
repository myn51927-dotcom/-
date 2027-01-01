package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppGameDatabase
import com.example.data.GameRepository
import com.example.model.ActiveSheet
import com.example.model.AppScreen
import com.example.model.CameraMode
import com.example.model.CompetitionResult
import com.example.model.CompetitionType
import com.example.model.Egg
import com.example.model.GameSettings
import com.example.model.GameSnapshot
import com.example.model.Gender
import com.example.model.HandActionKind
import com.example.model.LandmarkKind
import com.example.model.LeaderboardEntry
import com.example.model.MissionType
import com.example.model.Pigeon
import com.example.model.Rarity
import com.example.model.Rival
import com.example.model.RooftopTheme
import com.example.model.Season
import com.example.model.ShopItem
import com.example.model.ShopItemType
import com.example.model.Weather
import com.example.model.WildPigeon
import com.example.model.WorldLandmark
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class FlyingRaceState(
    val active: Boolean = false,
    val pigeon: Pigeon? = null,
    val elapsed: Float = 0f,
    val duration: Float = 12f,
    val playerAltitude: Float = 10f,
    val playerStamina: Float = 100f,
    val windZoneActive: Boolean = false,
    val rivalAltitudes: List<Pair<String, Float>> = emptyList(),
    val boostCooldown: Float = 0f,
)

data class UiState(
    val screen: AppScreen = AppScreen.MENU,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val snapshot: GameSnapshot = WorldData.createInitialSnapshot(),
    val hasSavedGame: Boolean = false,
    val joystickX: Float = 0f,
    val joystickY: Float = 0f,
    val playerFacingRad: Float = 0f,
    val playerY: Float = 0f,
    val playerVelY: Float = 0f,
    val walkPhase: Float = 0f,
    val isMoving: Boolean = false,
    val isRunning: Boolean = false,
    val cameraYaw: Float = -0.35f,
    val cameraPitch: Float = 0.56f,
    val cameraZoom: Float = 1.0f,
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val cameraDist: Float = 440f,
    val cameraTargetHeight: Float = 22f,
    val handAction: HandActionKind = HandActionKind.IDLE,
    val handActionTimer: Float = 0f,
    val nearbyLandmark: WorldLandmark? = null,
    val nearbyWildPigeon: WildPigeon? = null,
    val waypointTargetId: String? = null,
    val selectedRivalId: String? = null,
    val selectedPigeonId: String? = null,
    val selectedSeedType: ShopItemType = ShopItemType.SEED_BASIC,
    val toastMessage: String? = null,
    val lastCompetitionResult: CompetitionResult? = null,
    val activeCatchTarget: WildPigeon? = null,
    val flyingRace: FlyingRaceState = FlyingRaceState(),
    val animTime: Float = 0f,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(AppGameDatabase.getInstance(application).saveDao())
    val sound = SoundManager()

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var saveJob: Job? = null
    private var simAccumulator = 0f

    init {
        viewModelScope.launch {
            val saved = repository.load()
            if (saved != null) {
                sound.enabled = saved.settings.soundEnabled
                val mode = if (saved.settings.defaultCameraMode == "FIRST_PERSON") CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON
                _ui.update {
                    it.copy(
                        snapshot = saved,
                        hasSavedGame = true,
                        cameraMode = mode,
                        cameraDist = saved.settings.thirdPersonDistance,
                    )
                }
            }
        }
        viewModelScope.launch {
            var lastTick = System.nanoTime()
            while (true) {
                delay(33L) // Smooth ~30 FPS simulation loop
                val now = System.nanoTime()
                val dt = ((now - lastTick) / 1_000_000_000f).coerceIn(0.005f, 0.1f)
                lastTick = now
                tickSimulation(dt)
            }
        }
    }

    fun startNewGame() {
        sound.playSuccessFanfare()
        val fresh = WorldData.createInitialSnapshot()
        _ui.update {
            it.copy(
                screen = AppScreen.PLAYING,
                activeSheet = ActiveSheet.NONE,
                snapshot = fresh,
                hasSavedGame = true,
                selectedPigeonId = fresh.pigeons.firstOrNull()?.id,
                toastMessage = "به دنیای کفتر‌بازی خوش آمدید! به بازار یا پشت‌بام سر بزنید.",
            )
        }
        persistNow()
    }

    fun continueGame() {
        sound.playTap()
        viewModelScope.launch {
            val saved = repository.load() ?: _ui.value.snapshot
            sound.enabled = saved.settings.soundEnabled
            _ui.update {
                it.copy(
                    screen = AppScreen.PLAYING,
                    activeSheet = ActiveSheet.NONE,
                    snapshot = saved,
                    selectedPigeonId = saved.pigeons.firstOrNull()?.id,
                    toastMessage = "روز ${saved.day} • ادامه بازی از آخرین ذخیره",
                )
            }
        }
    }

    fun returnToMenu() {
        sound.playTap()
        persistNow()
        _ui.update { it.copy(screen = AppScreen.MENU, activeSheet = ActiveSheet.NONE) }
    }

    fun openSheet(sheet: ActiveSheet) {
        sound.playTap()
        _ui.update { it.copy(activeSheet = sheet) }
    }

    fun closeSheet() {
        sound.playTap()
        _ui.update {
            it.copy(
                activeSheet = ActiveSheet.NONE,
                lastCompetitionResult = if (it.activeSheet == ActiveSheet.ARENA) null else it.lastCompetitionResult,
            )
        }
    }

    fun clearToast() {
        _ui.update { it.copy(toastMessage = null) }
    }

    fun setJoystick(x: Float, y: Float) {
        _ui.update { it.copy(joystickX = x.coerceIn(-1f, 1f), joystickY = y.coerceIn(-1f, 1f)) }
    }

    fun orbitCamera(deltaYaw: Float, deltaPitch: Float = 0f) {
        val sens = _ui.value.snapshot.settings.cameraSensitivity
        _ui.update { cur ->
            val minPitch = if (cur.cameraMode == CameraMode.FIRST_PERSON) -0.58f else 0.20f
            val maxPitch = if (cur.cameraMode == CameraMode.FIRST_PERSON) 0.72f else 1.05f
            cur.copy(
                cameraYaw = cur.cameraYaw + deltaYaw * sens,
                cameraPitch = (cur.cameraPitch + deltaPitch * sens).coerceIn(minPitch, maxPitch),
            )
        }
    }

    fun adjustZoom(delta: Float) {
        val s = _ui.value.snapshot.settings
        val nextDist = (s.thirdPersonDistance - delta * 260f).coerceIn(220f, 700f)
        _ui.update {
            it.copy(
                cameraZoom = (it.cameraZoom + delta).coerceIn(0.75f, 1.45f),
                snapshot = it.snapshot.copy(settings = s.copy(thirdPersonDistance = nextDist)),
            )
        }
    }

    fun setRunning(running: Boolean) {
        _ui.update { it.copy(isRunning = running) }
    }

    fun jump() {
        val cur = _ui.value
        if (cur.playerY <= 0.5f && cur.activeSheet == ActiveSheet.NONE) {
            sound.playTap()
            _ui.update { it.copy(playerVelY = 185f) }
        }
    }

    fun quickFeedNearest() {
        val snap = _ui.value.snapshot
        val hungry = snap.pigeons.minByOrNull { it.hunger } ?: return
        _ui.update { it.copy(handAction = HandActionKind.FEED, handActionTimer = 1.05f) }
        feedPigeon(hungry.id)
    }

    fun quickWaterNearest() {
        val snap = _ui.value.snapshot
        val thirsty = snap.pigeons.minByOrNull { it.thirst } ?: return
        _ui.update { it.copy(handAction = HandActionKind.WATER, handActionTimer = 1.05f) }
        waterPigeon(thirsty.id)
    }

    fun toggleCameraMode() {
        sound.playTap()
        _ui.update { cur ->
            val next = if (cur.cameraMode == CameraMode.THIRD_PERSON) CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON
            val msg = if (next == CameraMode.FIRST_PERSON) {
                "دوربین اول‌شخص (نمای چشم شخصیت و دست‌ها)"
            } else {
                "دوربین سوم‌شخص (پشت شخصیت و ضدعبور از دیوار)"
            }
            cur.copy(
                cameraMode = next,
                cameraPitch = if (next == CameraMode.FIRST_PERSON) 0.04f else 0.52f,
                snapshot = cur.snapshot.copy(settings = cur.snapshot.settings.copy(defaultCameraMode = next.name)),
                toastMessage = msg,
            )
        }
        scheduleSave()
    }

    fun setWaypoint(landmarkId: String?) {
        sound.playTap()
        _ui.update { it.copy(waypointTargetId = landmarkId, activeSheet = ActiveSheet.NONE) }
    }

    fun teleportHome() {
        sound.playWingFlap()
        _ui.update {
            it.copy(
                snapshot = it.snapshot.copy(playerX = WorldData.HOME_X, playerZ = WorldData.HOME_Z + 110f),
                waypointTargetId = null,
                toastMessage = "برگشتید به خانه و پشت‌بام",
            )
        }
        scheduleSave()
    }

    fun teleportToLandmark(landmark: WorldLandmark) {
        sound.playTap()
        _ui.update {
            it.copy(
                snapshot = it.snapshot.copy(
                    playerX = landmark.x,
                    playerZ = (landmark.z + landmark.depth * 0.55f + 35f).coerceIn(60f, WorldData.WORLD_SIZE - 60f),
                ),
                activeSheet = ActiveSheet.NONE,
                waypointTargetId = landmark.id,
                toastMessage = "رسیدید به ${landmark.nameFa}",
            )
        }
        scheduleSave()
    }

    fun interactWithNearby() {
        val state = _ui.value
        state.nearbyWildPigeon?.let { wild ->
            sound.playPigeonCoo()
            _ui.update { it.copy(activeCatchTarget = wild, activeSheet = ActiveSheet.CATCH_MINIGAME) }
            return
        }
        val landmark = state.nearbyLandmark ?: return
        when (landmark.kind) {
            LandmarkKind.HOME_ROOFTOP -> openSheet(ActiveSheet.LOFT)
            LandmarkKind.BAZAAR_PIGEON -> openSheet(ActiveSheet.BAZAAR)
            LandmarkKind.SHOP_SUPPLIES -> openSheet(ActiveSheet.SUPPLIES)
            LandmarkKind.SHOP_CONSTRUCTION -> openSheet(ActiveSheet.CONSTRUCTION)
            LandmarkKind.ARENA -> openSheet(ActiveSheet.ARENA)
            LandmarkKind.PARK_SQUARE -> {
                sound.playPigeonCoo()
                showToast("در پارک بگردید و کبوترهای آزاد را بگیرید!")
            }
            LandmarkKind.RIVAL_HOUSE -> {
                _ui.update { it.copy(selectedRivalId = landmark.rivalId, activeSheet = ActiveSheet.RIVAL_DETAIL) }
            }
        }
    }

    fun selectSeedType(type: ShopItemType) {
        _ui.update { it.copy(selectedSeedType = type) }
    }

    fun selectPigeon(id: String) {
        _ui.update { it.copy(selectedPigeonId = id) }
    }

    fun openRival(rivalId: String) {
        sound.playTap()
        _ui.update { it.copy(selectedRivalId = rivalId, activeSheet = ActiveSheet.RIVAL_DETAIL) }
    }

    // ---- Pigeon Care Actions ----
    fun feedPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        val seedType = _ui.value.selectedSeedType
        val count = snap.inventory[seedType.name] ?: 0
        if (count <= 0) {
            showToast("${seedType.labelFa} تمام شده! از فروشگاه لوازم بخرید.")
            return
        }
        val bonus = when (seedType) {
            ShopItemType.SEED_GOLDEN -> 45f
            ShopItemType.SEED_PREMIUM -> 34f
            else -> 24f
        }
        val feederMult = if (snap.rooftop.hasAutoFeeder) 1.25f else 1f
        val newInv = snap.inventory.toMutableMap().apply { put(seedType.name, (count - 1).coerceAtLeast(0)) }
        val newPigeons = snap.pigeons.map { p ->
            if (p.id != pigeonId) p else p.copy(
                hunger = (p.hunger + bonus * feederMult).coerceAtMost(100f),
                health = (p.health + (if (seedType != ShopItemType.SEED_BASIC) 10f else 4f)).coerceAtMost(100f),
                happiness = (p.happiness + 8f).coerceAtMost(100f),
                flightPower = if (seedType == ShopItemType.SEED_GOLDEN) (p.flightPower + 2).coerceAtMost(100) else if (seedType == ShopItemType.SEED_PREMIUM) (p.flightPower + 1).coerceAtMost(100) else p.flightPower,
                speed = if (seedType == ShopItemType.SEED_GOLDEN) (p.speed + 2).coerceAtMost(100) else p.speed,
            )
        }
        sound.playPigeonCoo()
        val updated = advanceMission(snap.copy(inventory = newInv, pigeons = newPigeons), MissionType.FEED, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "با ${seedType.labelFa} غذا داده شد") }
        scheduleSave()
    }

    fun waterPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        val boost = if (snap.rooftop.hasAutoWaterer) 42f else 28f
        val newPigeons = snap.pigeons.map { p ->
            if (p.id != pigeonId) p else p.copy(
                thirst = (p.thirst + boost).coerceAtMost(100f),
                health = (p.health + 5f).coerceAtMost(100f),
                happiness = (p.happiness + 6f).coerceAtMost(100f),
            )
        }
        sound.playTap()
        val updated = advanceMission(snap.copy(pigeons = newPigeons), MissionType.FEED, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "آب تازه داده شد") }
        scheduleSave()
    }

    fun petPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        val newPigeons = snap.pigeons.map { p ->
            if (p.id != pigeonId) p else p.copy(
                happiness = (p.happiness + 18f).coerceAtMost(100f),
                beauty = (p.beauty + if (Random.nextFloat() < 0.25f) 1 else 0).coerceAtMost(100),
            )
        }
        sound.playPigeonCoo()
        _ui.update { it.copy(snapshot = advanceMission(snap.copy(pigeons = newPigeons), MissionType.PET, 1), toastMessage = "کبوتر ناز شد و بق‌بقو کرد!") }
        scheduleSave()
    }

    fun cleanPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        val count = snap.inventory[ShopItemType.CLEANING_KIT.name] ?: 0
        if (count <= 0) {
            showToast("لوازم نظافت ندارید! از فروشگاه تهیه کنید.")
            return
        }
        val newInv = snap.inventory.toMutableMap().apply { put(ShopItemType.CLEANING_KIT.name, count - 1) }
        val newPigeons = snap.pigeons.map { p ->
            if (p.id != pigeonId) p else p.copy(
                cleanliness = 100f,
                health = (p.health + 8f).coerceAtMost(100f),
                beauty = (p.beauty + 1).coerceAtMost(100),
            )
        }
        sound.playTap()
        _ui.update { it.copy(snapshot = snap.copy(inventory = newInv, pigeons = newPigeons), toastMessage = "پرها و لانه کاملاً تمیز شد!") }
        scheduleSave()
    }

    fun toggleFlyPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        val newPigeons = snap.pigeons.map { p ->
            if (p.id != pigeonId) p else p.copy(
                isFlying = !p.isFlying,
                flightPower = if (!p.isFlying) (p.flightPower + 1).coerceAtMost(100) else p.flightPower,
                happiness = (p.happiness + if (!p.isFlying) 10f else 2f).coerceAtMost(100f),
            )
        }
        sound.playWingFlap()
        _ui.update { it.copy(snapshot = snap.copy(pigeons = newPigeons)) }
        scheduleSave()
    }

    fun feedAllPigeons() {
        val snap = _ui.value.snapshot
        val count = snap.inventory[ShopItemType.SEED_BASIC.name] ?: 0
        if (count < snap.pigeons.size) {
            showToast("دان معمولی کافی نیست! از فروشگاه لوازم دان بخرید.")
            return
        }
        val newInv = snap.inventory.toMutableMap().apply {
            put(ShopItemType.SEED_BASIC.name, (count - snap.pigeons.size).coerceAtLeast(0))
        }
        val newPigeons = snap.pigeons.map { p ->
            p.copy(
                hunger = (p.hunger + 30f).coerceAtMost(100f),
                thirst = (p.thirst + 30f).coerceAtMost(100f),
                happiness = (p.happiness + 10f).coerceAtMost(100f),
            )
        }
        sound.playPigeonCoo()
        val updated = advanceMission(snap.copy(inventory = newInv, pigeons = newPigeons), MissionType.FEED, snap.pigeons.size)
        _ui.update { it.copy(snapshot = updated, toastMessage = "همه کبوترهای پشت‌بام سیر و سیراب شدند!") }
        scheduleSave()
    }

    fun renamePigeon(pigeonId: String, newName: String) {
        val clean = newName.trim().take(20)
        if (clean.isEmpty()) return
        val snap = _ui.value.snapshot
        val newPigeons = snap.pigeons.map { if (it.id == pigeonId) it.copy(name = clean) else it }
        sound.playTap()
        _ui.update { it.copy(snapshot = snap.copy(pigeons = newPigeons), toastMessage = "نام کبوتر به «$clean» تغییر کرد") }
        scheduleSave()
    }

    fun sellPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        if (snap.pigeons.size <= 1) {
            showToast("حداقل یک کبوتر باید در لانه بماند!")
            return
        }
        val target = snap.pigeons.firstOrNull { it.id == pigeonId } ?: return
        val price = (target.marketValue * snap.marketTrendMultiplier).toInt()
        sound.playCoin()
        val remaining = snap.pigeons.filterNot { it.id == pigeonId }
        _ui.update {
            it.copy(
                snapshot = snap.copy(coins = snap.coins + price, pigeons = remaining),
                selectedPigeonId = remaining.firstOrNull()?.id,
                toastMessage = "«${target.name}» به مبلغ $price سکه فروخته شد!",
            )
        }
        scheduleSave()
    }

    // ---- Breeding & Hatching ----
    fun breedPair(fatherId: String, motherId: String) {
        val snap = _ui.value.snapshot
        if (snap.pigeons.size + snap.eggs.size >= snap.rooftop.maxCapacity) {
            showToast("ظرفیت لانه پر است! از کارگاه ساخت‌وساز لانه را بزرگ کنید.")
            return
        }
        val father = snap.pigeons.firstOrNull { it.id == fatherId && it.gender == Gender.MALE } ?: return
        val mother = snap.pigeons.firstOrNull { it.id == motherId && it.gender == Gender.FEMALE } ?: return
        if (!father.canBreed || !mother.canBreed) {
            showToast("هر دو کبوتر باید بالغ، سالم و آماده جفت‌گیری باشند.")
            return
        }
        val child = GeneticsEngine.breed(father, mother, breederName = snap.playerName)
        val totalIncubate = if (snap.rooftop.hasChickNursery) 22f else 36f
        val egg = Egg(
            id = "egg_${System.nanoTime()}",
            fatherId = father.id,
            motherId = mother.id,
            fatherName = father.name,
            motherName = mother.name,
            childPigeon = child,
            remainingSeconds = totalIncubate,
            totalSeconds = totalIncubate,
        )
        val updatedPigeons = snap.pigeons.map { p ->
            if (p.id == father.id || p.id == mother.id) p.copy(breedCooldownDays = 2, happiness = (p.happiness + 12f).coerceAtMost(100f))
            else p
        }
        sound.playPigeonCoo()
        var updated = snap.copy(
            pigeons = updatedPigeons,
            eggs = snap.eggs + egg,
            totalBredCount = snap.totalBredCount + 1,
            xp = snap.xp + 30,
        )
        updated = advanceMission(updated, MissionType.BREED, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "تخم‌گذاری موفق! جوجه تا ${totalIncubate.toInt()} ثانیه دیگر سر از تخم درمی‌آورد.") }
        scheduleSave()
    }

    fun hatchEggNow(eggId: String) {
        val snap = _ui.value.snapshot
        val egg = snap.eggs.firstOrNull { it.id == eggId } ?: return
        if (egg.remainingSeconds > 0f) {
            if (snap.coins < 50) {
                showToast("برای گرم‌کردن سریع تخم به ۵۰ سکه نیاز است.")
                return
            }
            completeEggHatch(snap.copy(coins = snap.coins - 50), egg)
        } else {
            completeEggHatch(snap, egg)
        }
    }

    private fun completeEggHatch(snap: GameSnapshot, egg: Egg) {
        sound.playHatchChirp()
        val child = egg.childPigeon
        var updated = snap.copy(
            pigeons = snap.pigeons + child,
            eggs = snap.eggs.filterNot { it.id == egg.id },
            xp = snap.xp + 45,
            reputation = snap.reputation + child.rarity.tier * 8,
        )
        updated = advanceMission(updated, MissionType.HATCH, 1)
        if (child.rarity.tier >= Rarity.RARE.tier) {
            updated = advanceMission(updated, MissionType.OWN_RARE, 1)
        }
        _ui.update {
            it.copy(
                snapshot = updated,
                selectedPigeonId = child.id,
                toastMessage = "مبارک است! جوجه «${child.name}» (${child.rarity.labelFa} - ${child.genetics.expressedColor.labelFa}) متولد شد!",
            )
        }
        scheduleSave()
    }

    // ---- Shops & Rooftop Upgrades ----
    fun buyMarketPigeon(pigeonId: String) {
        val snap = _ui.value.snapshot
        if (snap.pigeons.size + snap.eggs.size >= snap.rooftop.maxCapacity) {
            showToast("ظرفیت لانه پر است! لانه را بزرگ‌تر کنید.")
            return
        }
        val target = snap.marketStock.firstOrNull { it.id == pigeonId } ?: return
        val price = (target.marketValue * snap.marketTrendMultiplier).toInt()
        if (snap.coins < price) {
            showToast("سکه کافی ندارید! ($price سکه لازم است)")
            return
        }
        sound.playCoin()
        var updated = snap.copy(
            coins = snap.coins - price,
            pigeons = snap.pigeons + target,
            marketStock = snap.marketStock.filterNot { it.id == pigeonId },
            reputation = snap.reputation + target.rarity.tier * 5,
            xp = snap.xp + 25,
        )
        if (target.rarity.tier >= Rarity.RARE.tier) {
            updated = advanceMission(updated, MissionType.OWN_RARE, 1)
        }
        _ui.update {
            it.copy(
                snapshot = updated,
                selectedPigeonId = target.id,
                toastMessage = "«${target.name}» (${target.breedName}) خریداری شد!",
            )
        }
        scheduleSave()
    }

    fun refreshMarketStock() {
        val snap = _ui.value.snapshot
        if (snap.coins < 80) {
            showToast("برای دعوت فروشندگان جدید به ۸۰ سکه نیاز است.")
            return
        }
        sound.playTap()
        _ui.update {
            it.copy(
                snapshot = snap.copy(
                    coins = snap.coins - 80,
                    marketStock = WorldData.createMarketStock(),
                    marketTrendMultiplier = Random.nextDouble(0.85, 1.25),
                ),
                toastMessage = "کبوترهای تازه وارد بازار شدند!",
            )
        }
        scheduleSave()
    }

    fun buyShopItem(item: ShopItem) {
        val snap = _ui.value.snapshot
        if (snap.coins < item.price) {
            showToast("سکه کافی ندارید!")
            return
        }
        val inv = snap.inventory.toMutableMap()
        var rooftop = snap.rooftop
        when (item.type) {
            ShopItemType.SEED_BASIC -> inv[item.type.name] = (inv[item.type.name] ?: 0) + 10
            ShopItemType.SEED_PREMIUM -> inv[item.type.name] = (inv[item.type.name] ?: 0) + 5
            ShopItemType.SEED_GOLDEN -> inv[item.type.name] = (inv[item.type.name] ?: 0) + 3
            ShopItemType.CLEANING_KIT -> inv[item.type.name] = (inv[item.type.name] ?: 0) + 5
            ShopItemType.CHICK_FORMULA -> inv[item.type.name] = (inv[item.type.name] ?: 0) + 4
            ShopItemType.CAPTURE_NET -> inv[item.type.name] = (inv[item.type.name] ?: 0) + 3
            ShopItemType.WATERER -> rooftop = rooftop.copy(hasAutoWaterer = true)
            ShopItemType.FEEDER -> rooftop = rooftop.copy(hasAutoFeeder = true)
            ShopItemType.DECOR_CARPET, ShopItemType.DECOR_LANTERN,
            ShopItemType.DECOR_PLANTS, ShopItemType.DECOR_FLAG -> {
                if (rooftop.ownedDecor.contains(item.type)) {
                    showToast("قبلاً این مورد را خریده‌اید!")
                    return
                }
                rooftop = rooftop.copy(ownedDecor = rooftop.ownedDecor + item.type)
            }
        }
        sound.playCoin()
        val updated = snap.copy(
            coins = snap.coins - item.price,
            inventory = inv,
            rooftop = rooftop,
            reputation = snap.reputation + (if (!item.isConsumable) 25 else 5),
        )
        _ui.update { it.copy(snapshot = updated, toastMessage = "${item.nameFa} خریداری شد!") }
        scheduleSave()
    }

    fun upgradeCoop() {
        val snap = _ui.value.snapshot
        val level = snap.rooftop.coopLevel
        if (level >= 4) return
        val cost = when (level) {
            1 -> 550
            2 -> 1250
            else -> 2600
        }
        if (snap.coins < cost) {
            showToast("سکه کافی نیست! ($cost سکه لازم است)")
            return
        }
        sound.playSuccessFanfare()
        var updated = snap.copy(
            coins = snap.coins - cost,
            rooftop = snap.rooftop.copy(coopLevel = level + 1),
            reputation = snap.reputation + 60,
            xp = snap.xp + 90,
        )
        updated = advanceMission(updated, MissionType.BUY_UPGRADE, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "لانه به سطح ${level + 1} ارتقا یافت! ظرفیت جدید: ${updated.rooftop.maxCapacity}") }
        scheduleSave()
    }

    fun buyChickNursery() {
        val snap = _ui.value.snapshot
        val cost = 780
        if (snap.rooftop.hasChickNursery || snap.coins < cost) {
            showToast(if (snap.rooftop.hasChickNursery) "اتاق جوجه قبلاً ساخته شده!" else "سکه کافی نیست!")
            return
        }
        sound.playSuccessFanfare()
        var updated = snap.copy(
            coins = snap.coins - cost,
            rooftop = snap.rooftop.copy(hasChickNursery = true),
            reputation = snap.reputation + 45,
        )
        updated = advanceMission(updated, MissionType.BUY_UPGRADE, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "اتاق مخصوص جوجه ساخته شد! تخم‌ها سریع‌تر باز می‌شوند.") }
        scheduleSave()
    }

    fun buySeparatedWings() {
        val snap = _ui.value.snapshot
        val cost = 980
        if (snap.rooftop.hasSeparatedWings || snap.coins < cost) {
            showToast(if (snap.rooftop.hasSeparatedWings) "بخش جداگانه نر و ماده قبلاً ساخته شده!" else "سکه کافی نیست!")
            return
        }
        sound.playSuccessFanfare()
        var updated = snap.copy(
            coins = snap.coins - cost,
            rooftop = snap.rooftop.copy(hasSeparatedWings = true),
            reputation = snap.reputation + 55,
        )
        updated = advanceMission(updated, MissionType.BUY_UPGRADE, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "محل جداگانه نرها و ماده‌ها اضافه شد! (+۸ ظرفیت)") }
        scheduleSave()
    }

    fun setRooftopTheme(theme: RooftopTheme) {
        val snap = _ui.value.snapshot
        if (snap.rooftop.theme == theme) return
        if (theme.price > 0 && snap.coins < theme.price) {
            showToast("سکه کافی نیست! (${theme.price} سکه لازم است)")
            return
        }
        sound.playCoin()
        var updated = snap.copy(
            coins = snap.coins - theme.price,
            rooftop = snap.rooftop.copy(theme = theme),
            reputation = snap.reputation + 40,
        )
        updated = advanceMission(updated, MissionType.BUY_UPGRADE, 1)
        _ui.update { it.copy(snapshot = updated, toastMessage = "ظاهر پشت‌بام به «${theme.labelFa}» تغییر کرد!") }
        scheduleSave()
    }

    fun moveRooftopEquipment(slot: String, presetIndex: Int) {
        val snap = _ui.value.snapshot
        val r = snap.rooftop
        val presets = listOf(
            -42f to -28f,
            18f to -28f,
            -40f to 26f,
            24f to 28f,
            0f to 0f,
        )
        val (ox, oz) = presets[presetIndex.mod(presets.size)]
        val next = when (slot) {
            "coop" -> r.copy(coopOffsetX = ox, coopOffsetZ = oz)
            "carpet" -> r.copy(carpetOffsetX = ox, carpetOffsetZ = oz)
            "waterer" -> r.copy(watererOffsetX = ox, watererOffsetZ = oz)
            "feeder" -> r.copy(feederOffsetX = ox, feederOffsetZ = oz)
            else -> r
        }
        sound.playTap()
        _ui.update { it.copy(snapshot = snap.copy(rooftop = next), toastMessage = "محل تجهیزات پشت‌بام جابه‌جا شد!") }
        scheduleSave()
    }

    // ---- Wild Pigeon Catch Mini-game ----
    fun resolveCatchAttempt(successQuality: Float) {
        val snap = _ui.value.snapshot
        val target = _ui.value.activeCatchTarget ?: return
        val netCount = snap.inventory[ShopItemType.CAPTURE_NET.name] ?: 0
        val newInv = snap.inventory.toMutableMap().apply {
            if (netCount > 0) put(ShopItemType.CAPTURE_NET.name, netCount - 1)
        }
        val catchThreshold = when (target.pigeon.rarity) {
            Rarity.COMMON -> 0.42f
            Rarity.UNCOMMON -> 0.52f
            Rarity.RARE -> 0.62f
            Rarity.ULTRA_RARE -> 0.72f
            Rarity.LEGENDARY -> 0.80f
        } - (if (netCount > 0) 0.14f else 0f)

        val caught = successQuality >= catchThreshold
        if (caught) {
            if (snap.pigeons.size + snap.eggs.size >= snap.rooftop.maxCapacity) {
                sound.playTap()
                _ui.update {
                    it.copy(
                        activeSheet = ActiveSheet.NONE,
                        activeCatchTarget = null,
                        toastMessage = "لانه پر است! کبوتر آزاد پرواز کرد و رفت.",
                    )
                }
                return
            }
            sound.playSuccessFanfare()
            var updated = snap.copy(
                inventory = newInv,
                pigeons = snap.pigeons + target.pigeon,
                wildPigeons = snap.wildPigeons.filterNot { it.id == target.id },
                totalWildCaught = snap.totalWildCaught + 1,
                reputation = snap.reputation + target.pigeon.rarity.tier * 12,
                xp = snap.xp + 55,
            )
            updated = advanceMission(updated, MissionType.CATCH_WILD, 1)
            if (target.pigeon.rarity.tier >= Rarity.RARE.tier) {
                updated = advanceMission(updated, MissionType.OWN_RARE, 1)
            }
            _ui.update {
                it.copy(
                    snapshot = updated,
                    activeSheet = ActiveSheet.NONE,
                    activeCatchTarget = null,
                    nearbyWildPigeon = null,
                    selectedPigeonId = target.pigeon.id,
                    toastMessage = "آفرین! کبوتر آزاد «${target.pigeon.name}» (${target.pigeon.rarity.labelFa}) را گرفتید!",
                )
            }
        } else {
            sound.playWingFlap()
            _ui.update {
                it.copy(
                    snapshot = snap.copy(inventory = newInv),
                    activeSheet = ActiveSheet.NONE,
                    activeCatchTarget = null,
                    toastMessage = "کبوتر پرید و فرار کرد! دوباره نزدیک شوید و زمان‌بندی دقیق‌تر بگیرید.",
                )
            }
        }
        scheduleSave()
    }

    // ---- Rivals Trading ----
    fun buyPigeonFromRival(rivalId: String, pigeonId: String) {
        val snap = _ui.value.snapshot
        if (snap.pigeons.size + snap.eggs.size >= snap.rooftop.maxCapacity) {
            showToast("ظرفیت لانه پر است!")
            return
        }
        val rival = snap.rivals.firstOrNull { it.id == rivalId } ?: return
        val p = rival.flock.firstOrNull { it.id == pigeonId } ?: return
        if (rival.flock.size <= 1) {
            showToast("${rival.name} آخرین کبوتر خود را نمی‌فروشد.")
            return
        }
        val price = (p.marketValue * 1.15).toInt()
        if (snap.coins < price) {
            showToast("سکه کافی ندارید! ($price سکه لازم است)")
            return
        }
        val newRivals = snap.rivals.map { r ->
            if (r.id != rivalId) r else r.copy(
                coins = r.coins + price,
                flock = r.flock.filterNot { it.id == pigeonId },
            )
        }
        sound.playCoin()
        var updated = snap.copy(
            coins = snap.coins - price,
            pigeons = snap.pigeons + p.copy(breederName = rival.name),
            rivals = newRivals,
            reputation = snap.reputation + 15,
        )
        if (p.rarity.tier >= Rarity.RARE.tier) {
            updated = advanceMission(updated, MissionType.OWN_RARE, 1)
        }
        _ui.update { it.copy(snapshot = updated, toastMessage = "«${p.name}» از ${rival.name} معامله شد!") }
        scheduleSave()
    }

    // ---- Competitions ----
    fun startCompetition(type: CompetitionType, pigeonId: String) {
        val snap = _ui.value.snapshot
        val p = snap.pigeons.firstOrNull { it.id == pigeonId } ?: return
        if (snap.coins < type.entryFee) {
            showToast("ورودی مسابقه ${type.entryFee} سکه است!")
            return
        }
        if (type == CompetitionType.FLYING) {
            sound.playWingFlap()
            val rivalAlts = snap.rivals.shuffled().take(4).map { it.name to 10f }
            _ui.update {
                it.copy(
                    snapshot = snap.copy(coins = snap.coins - type.entryFee),
                    activeSheet = ActiveSheet.FLYING_RACE,
                    flyingRace = FlyingRaceState(
                        active = true,
                        pigeon = p,
                        elapsed = 0f,
                        duration = 12f,
                        playerAltitude = 12f,
                        playerStamina = 100f,
                        rivalAltitudes = rivalAlts,
                    ),
                )
            }
            return
        }
        val decorBonus = snap.rooftop.ownedDecor.size * 5
        val playerScore = when (type) {
            CompetitionType.LINEAGE -> (p.rarity.tier * 22 + p.generation * 14 +
                (if (p.genetics.hasCrest) 10 else 0) +
                (if (p.genetics.hasFeatheredFeet) 10 else 0) +
                (if (p.genetics.hasFanTail) 12 else 0) +
                (if (p.genetics.iridescentMutation) 18 else 0) + (p.health * 0.2f).toInt())
            CompetitionType.BEAUTY -> (p.beauty + (p.cleanliness * 0.35f).toInt() +
                (p.happiness * 0.25f).toInt() +
                (if (p.genetics.hasCrest) 12 else 0) +
                (if (p.genetics.hasFanTail) 14 else 0) + decorBonus)
            else -> p.flightPower
        }
        finalizeCompetition(snap.copy(coins = snap.coins - type.entryFee), type, p, playerScore)
    }

    fun boostFlyingRace() {
        val r = _ui.value.flyingRace
        if (!r.active || r.boostCooldown > 0f || r.playerStamina < 8f) return
        sound.playWingFlap()
        val gain = if (r.windZoneActive) 16f else 8f
        _ui.update {
            it.copy(
                flyingRace = r.copy(
                    playerAltitude = (r.playerAltitude + gain).coerceAtMost(140f),
                    playerStamina = (r.playerStamina - (if (r.windZoneActive) 7f else 12f)).coerceAtLeast(0f),
                    boostCooldown = 0.28f,
                ),
            )
        }
    }

    private fun finalizeCompetition(snap: GameSnapshot, type: CompetitionType, p: Pigeon, playerScore: Int) {
        val entries = mutableListOf(
            LeaderboardEntry("شما (${p.name})", true, playerScore, p.rarity.labelFa),
        )
        snap.rivals.shuffled().take(5).forEach { r ->
            val top = r.flock.maxByOrNull { it.rarity.tier * 20 + it.flightPower }
            val rScore = when (type) {
                CompetitionType.FLYING -> (45 + r.skillLevel * 8 + Random.nextInt(-10, 16))
                CompetitionType.LINEAGE -> (40 + r.skillLevel * 9 + (top?.rarity?.tier ?: 1) * 10 + Random.nextInt(-10, 14))
                CompetitionType.BEAUTY -> (42 + r.skillLevel * 7 + (top?.beauty ?: 40) / 2 + Random.nextInt(-8, 16))
            }
            entries.add(LeaderboardEntry(r.name, false, rScore, r.title))
        }
        val sorted = entries.sortedByDescending { it.score }
        val rank = sorted.indexOfFirst { it.isPlayer } + 1
        val prize = when (rank) {
            1 -> type.prizeFirst
            2 -> (type.prizeFirst * 0.55).toInt()
            3 -> (type.prizeFirst * 0.30).toInt()
            else -> 0
        }
        if (rank == 1) sound.playSuccessFanfare() else sound.playCoin()
        val updatedPigeons = snap.pigeons.map {
            if (it.id == p.id && rank == 1) it.copy(winsCount = it.winsCount + 1, happiness = 100f) else it
        }
        var updated = snap.copy(
            coins = snap.coins + prize,
            reputation = snap.reputation + (if (rank == 1) 75 else if (rank <= 3) 35 else 10),
            xp = snap.xp + (if (rank == 1) 120 else 45),
            totalRacesWon = snap.totalRacesWon + (if (rank == 1) 1 else 0),
            pigeons = updatedPigeons,
        )
        if (rank == 1) {
            updated = advanceMission(updated, MissionType.WIN_COMPETITION, 1)
        }
        _ui.update {
            it.copy(
                snapshot = updated,
                activeSheet = ActiveSheet.ARENA,
                flyingRace = FlyingRaceState(),
                lastCompetitionResult = CompetitionResult(type, p.name, rank, prize, sorted),
                toastMessage = if (rank == 1) "قهرمان شدید! $prize سکه جایزه گرفتید!" else "رتبه $rank در مسابقه ${type.labelFa}",
            )
        }
        scheduleSave()
    }

    // ---- Missions & Settings ----
    fun claimMissionReward(missionId: String) {
        val snap = _ui.value.snapshot
        val m = snap.missions.firstOrNull { it.id == missionId && it.completed && !it.claimed } ?: return
        sound.playSuccessFanfare()
        val updated = snap.copy(
            coins = snap.coins + m.rewardCoins,
            xp = snap.xp + m.rewardXp,
            reputation = snap.reputation + 25,
            missions = snap.missions.map { if (it.id == missionId) it.copy(claimed = true) else it },
        )
        _ui.update { it.copy(snapshot = updated, toastMessage = "جایزه «${m.titleFa}» دریافت شد: +${m.rewardCoins} سکه") }
        scheduleSave()
    }

    fun updateSettings(newSettings: GameSettings) {
        sound.enabled = newSettings.soundEnabled
        val mode = if (newSettings.defaultCameraMode == "FIRST_PERSON") CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON
        _ui.update { cur ->
            val modeChanged = mode != cur.cameraMode
            cur.copy(
                snapshot = cur.snapshot.copy(settings = newSettings),
                cameraMode = mode,
                cameraPitch = if (modeChanged) (if (mode == CameraMode.FIRST_PERSON) 0.04f else 0.52f) else cur.cameraPitch,
            )
        }
        scheduleSave()
    }

    fun advanceToNextDay() {
        val snap = _ui.value.snapshot
        sound.playPigeonCoo()
        val nextDay = snap.day + 1
        val nextSeason = Season.entries[((nextDay - 1) / 5) % 4]
        val nextWeather = if (!snap.settings.weatherEnabled) Weather.SUNNY else rollWeather(nextSeason)
        val grownPigeons = snap.pigeons.map { p ->
            p.copy(
                ageDays = p.ageDays + 1,
                breedCooldownDays = (p.breedCooldownDays - 1).coerceAtLeast(0),
                hunger = (p.hunger - 10f).coerceAtLeast(15f),
                thirst = (p.thirst - 12f).coerceAtLeast(15f),
                cleanliness = (p.cleanliness - 8f).coerceAtLeast(20f),
            )
        }
        val evolvedRivals = snap.rivals.map { r ->
            val grow = Random.nextFloat() < 0.45f
            r.copy(
                reputation = r.reputation + Random.nextInt(8, 28),
                coins = r.coins + Random.nextInt(60, 220),
                skillLevel = (r.skillLevel + if (grow && r.skillLevel < 10 && Random.nextFloat() < 0.18f) 1 else 0),
                flock = if (grow && r.flock.size < 8) {
                    r.flock + GeneticsEngine.generateRandomPigeon(breederName = r.name)
                } else r.flock,
            )
        }
        val newWild = if (snap.wildPigeons.size < 5) WorldData.createWildPigeons() else snap.wildPigeons
        val readyEggs = snap.eggs.map { it.copy(remainingSeconds = 0f) }
        val updated = snap.copy(
            day = nextDay,
            timeOfDay = 7.5f,
            season = nextSeason,
            weather = nextWeather,
            marketTrendMultiplier = Random.nextDouble(0.82, 1.32),
            pigeons = grownPigeons,
            eggs = readyEggs,
            marketStock = WorldData.createMarketStock(),
            rivals = evolvedRivals,
            wildPigeons = newWild,
        )
        _ui.update { it.copy(snapshot = updated, toastMessage = "روز $nextDay • ${nextSeason.labelFa} • هوای ${nextWeather.labelFa} • بازار تازه‌سازی شد!") }
        persistNow()
    }

    private fun rollWeather(season: Season): Weather = when (season) {
        Season.SPRING -> listOf(Weather.SUNNY, Weather.SUNNY, Weather.CLOUDY, Weather.RAINY, Weather.WINDY).random()
        Season.SUMMER -> listOf(Weather.SUNNY, Weather.SUNNY, Weather.SUNNY, Weather.WINDY).random()
        Season.AUTUMN -> listOf(Weather.CLOUDY, Weather.WINDY, Weather.RAINY, Weather.SUNNY).random()
        Season.WINTER -> listOf(Weather.CLOUDY, Weather.SNOWY, Weather.SNOWY, Weather.SUNNY).random()
    }

    private fun advanceMission(snap: GameSnapshot, type: MissionType, amount: Int): GameSnapshot {
        val next = snap.missions.map { m ->
            if (m.type == type && !m.completed) {
                val p = (m.progress + amount).coerceAtMost(m.target)
                m.copy(progress = p, completed = p >= m.target)
            } else m
        }
        return snap.copy(missions = next)
    }

    private fun tickSimulation(dt: Float) {
        val cur = _ui.value
        val newAnim = cur.animTime + dt

        if (cur.screen != AppScreen.PLAYING) {
            _ui.update { it.copy(animTime = newAnim) }
            return
        }

        // Update interactive flying race if active
        if (cur.flyingRace.active && cur.flyingRace.pigeon != null) {
            val r = cur.flyingRace
            val p = r.pigeon
            val elapsed = r.elapsed + dt
            val windActive = ((elapsed * 0.65f).toInt() % 3 == 1)
            val passiveClimb = ((p.flightPower + p.speed) / 200f) * (if (windActive) 7f else 3f) * dt
            val newRivals = r.rivalAltitudes.map { (name, alt) ->
                name to (alt + (Random.nextFloat() * 7.8f + (if (windActive) 2.8f else 0.8f)) * dt).coerceAtMost(140f)
            }
            if (elapsed >= r.duration) {
                val score = r.playerAltitude.toInt() + p.flightPower / 3
                finalizeCompetition(cur.snapshot, CompetitionType.FLYING, p, score)
            } else {
                _ui.update {
                    it.copy(
                        animTime = newAnim,
                        flyingRace = r.copy(
                            elapsed = elapsed,
                            windZoneActive = windActive,
                            playerAltitude = (r.playerAltitude + passiveClimb).coerceAtMost(140f),
                            playerStamina = (r.playerStamina + (if (windActive) 4f else 2f) * dt).coerceAtMost(100f),
                            rivalAltitudes = newRivals,
                            boostCooldown = (r.boostCooldown - dt).coerceAtLeast(0f),
                        ),
                    )
                }
            }
            return
        }

        var snap = cur.snapshot
        val allowMove = cur.activeSheet == ActiveSheet.NONE
        val jx = if (allowMove) cur.joystickX else 0f
        val jy = if (allowMove) cur.joystickY else 0f
        val moving = hypot(jx, jy) > 0.08f
        var px = snap.playerX
        var pz = snap.playerZ
        var facing = cur.playerFacingRad
        var walkPhase = cur.walkPhase

        if (moving) {
            // Move relative to camera yaw so forward is always where the player looks
            val c = cos(cur.cameraYaw)
            val s = sin(cur.cameraYaw)
            val worldDx = jx * c - jy * s
            val worldDz = jx * s + jy * c
            val speed = if (cur.isRunning) 270f else 168f
            val candX = (px + worldDx * speed * dt).coerceIn(55f, WorldData.WORLD_SIZE - 55f)
            val candZ = (pz + worldDz * speed * dt).coerceIn(55f, WorldData.WORLD_SIZE - 55f)
            val landmarks = WorldData.allLandmarks(snap.rivals)
            if (!collidesWithSolid(candX, pz, landmarks)) px = candX
            if (!collidesWithSolid(px, candZ, landmarks)) pz = candZ
            facing = if (cur.cameraMode == CameraMode.FIRST_PERSON) cur.cameraYaw else atan2(worldDx, worldDz)
            walkPhase += dt * (if (cur.isRunning) 16.5f else 10.5f)
        } else if (cur.cameraMode == CameraMode.FIRST_PERSON) {
            facing = cur.cameraYaw
        }

        // Real jump vertical physics
        var py = cur.playerY
        var vy = cur.playerVelY
        if (py > 0f || vy > 0f) {
            py += vy * dt
            vy -= 520f * dt
            if (py <= 0f) {
                py = 0f
                vy = 0f
            }
        }

        // First-person hand interaction animation decay
        val nextHandTimer = (cur.handActionTimer - dt).coerceAtLeast(0f)
        val nextHandAction = if (nextHandTimer <= 0f) HandActionKind.IDLE else cur.handAction

        // Day/night clock & egg hatching
        val timeSpeed = if (snap.settings.fastTime) 0.45f else 0.09f
        var timeOfDay = snap.timeOfDay + dt * timeSpeed
        var day = snap.day
        var season = snap.season
        var weather = snap.weather
        if (timeOfDay >= 24f) {
            timeOfDay -= 24f
            day += 1
            season = Season.entries[((day - 1) / 5) % 4]
            weather = if (!snap.settings.weatherEnabled) Weather.SUNNY else rollWeather(season)
        }

        val updatedEggs = snap.eggs.map { egg ->
            egg.copy(remainingSeconds = (egg.remainingSeconds - dt).coerceAtLeast(0f))
        }

        simAccumulator += dt
        val updatedPigeons = if (simAccumulator >= 3f) {
            simAccumulator = 0f
            snap.pigeons.map { p ->
                val decay = if (p.isFlying) 1.0f else 0.45f
                p.copy(
                    hunger = (p.hunger - decay).coerceAtLeast(0f),
                    thirst = (p.thirst - decay * 1.1f).coerceAtLeast(0f),
                    cleanliness = (p.cleanliness - 0.25f).coerceAtLeast(0f),
                    health = if (p.hunger < 20f || p.thirst < 20f) (p.health - 0.6f).coerceAtLeast(10f) else p.health,
                )
            }
        } else snap.pigeons

        snap = snap.copy(
            playerX = px,
            playerZ = pz,
            day = day,
            timeOfDay = timeOfDay,
            season = season,
            weather = weather,
            eggs = updatedEggs,
            pigeons = updatedPigeons,
        )

        val nearbyLandmark = WorldData.allLandmarks(snap.rivals)
            .map { lm -> lm to hypot(px - lm.x, pz - lm.z) }
            .filter { (lm, dist) -> dist <= lm.interactRadius }
            .minByOrNull { it.second }?.first

        val nearbyWild = snap.wildPigeons
            .map { wp -> wp to hypot(px - wp.x, pz - wp.z) }
            .filter { (_, dist) -> dist <= 88f }
            .minByOrNull { it.second }?.first

        val desiredDist = if (cur.cameraMode == CameraMode.FIRST_PERSON) 10f else snap.settings.thirdPersonDistance.coerceIn(220f, 700f)
        val safeDist = if (cur.cameraMode == CameraMode.THIRD_PERSON) {
            resolveCameraWallSafeDist(px, pz, cur.cameraYaw, desiredDist, WorldData.allLandmarks(snap.rivals))
        } else desiredDist
        val targetH = if (cur.cameraMode == CameraMode.FIRST_PERSON) 50f + py else 22f + py * 0.5f
        val lerpT = (dt * 6.5f).coerceIn(0f, 1f)
        val nextDist = cur.cameraDist + (safeDist - cur.cameraDist) * lerpT
        val nextH = cur.cameraTargetHeight + (targetH - cur.cameraTargetHeight) * lerpT

        _ui.update {
            it.copy(
                snapshot = snap,
                playerFacingRad = facing,
                playerY = py,
                playerVelY = vy,
                walkPhase = walkPhase,
                isMoving = moving,
                nearbyLandmark = nearbyLandmark,
                nearbyWildPigeon = nearbyWild,
                animTime = newAnim,
                cameraDist = nextDist,
                cameraTargetHeight = nextH,
                handAction = nextHandAction,
                handActionTimer = nextHandTimer,
            )
        }
    }

    private fun resolveCameraWallSafeDist(
        px: Float,
        pz: Float,
        yaw: Float,
        desiredDist: Float,
        landmarks: List<WorldLandmark>,
    ): Float {
        // Raycast backwards along camera view direction to prevent clipping inside buildings
        val backX = -sin(yaw)
        val backZ = -cos(yaw)
        var d = 60f
        while (d <= desiredDist) {
            val sx = px + backX * d
            val sz = pz + backZ * d
            if (collidesWithSolid(sx, sz, landmarks)) {
                return (d - 22f).coerceAtLeast(110f)
            }
            d += 24f
        }
        return desiredDist
    }

    private fun collidesWithSolid(x: Float, z: Float, landmarks: List<WorldLandmark>): Boolean {
        return landmarks.any { lm ->
            if (lm.kind == LandmarkKind.PARK_SQUARE) return@any false
            val halfW = lm.width * 0.42f
            val halfD = lm.depth * 0.42f
            x in (lm.x - halfW)..(lm.x + halfW) && z in (lm.z - halfD)..(lm.z + halfD)
        }
    }

    private fun showToast(msg: String) {
        _ui.update { it.copy(toastMessage = msg) }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(650L)
            repository.save(_ui.value.snapshot)
        }
    }

    fun persistNow() {
        viewModelScope.launch {
            repository.save(_ui.value.snapshot)
        }
    }
}
