package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.repository.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

class WanlingViewModel(application: Application) : AndroidViewModel(application) {

    private val database: WanlingDatabase = WanlingDatabase.getDatabase(application)
    private val repository: WanlingRepository = WanlingRepository(database.capturedPetDao())

    val allSpirits: List<SpiritPet> = repository.allSpirits
    val elementalComboSkills: List<ElementalComboSkill> = DefaultSpiritsData.elementalComboSkills
    val battlefieldRealms: List<BattlefieldRealm> = DefaultSpiritsData.battlefieldRealms
    val ancientRelics: List<AncientRelic> = DefaultSpiritsData.ancientRelics
    val worldBosses: List<ShanHaiWorldBoss> = DefaultSpiritsData.worldBosses
    val expeditions: List<ExpeditionQuest> = repository.expeditions
    val firebaseAiNotice: String = repository.aiRepository.requiresFirebaseNotice

    private val _selectedRealmId = MutableStateFlow<String?>(null) // null = 每场随机轮换山海秘境
    val selectedRealmId: StateFlow<String?> = _selectedRealmId.asStateFlow()

    // 1. 「元神附体」手动微操模式状态
    private val _isManualPossessionMode = MutableStateFlow(false)
    val isManualPossessionMode: StateFlow<Boolean> = _isManualPossessionMode.asStateFlow()
    private var manualTargetPoint: Pair<Float, Float>? = null

    // 2. 「山海凶兽劫」四凶世界 Boss 讨伐状态
    private val _bossRaidStage = MutableStateFlow(1)
    val bossRaidStage: StateFlow<Int> = _bossRaidStage.asStateFlow()
    private val _activeWorldBoss = MutableStateFlow<ShanHaiWorldBoss?>(null)
    val activeWorldBoss: StateFlow<ShanHaiWorldBoss?> = _activeWorldBoss.asStateFlow()

    // 3. 「天机论道」气运推演与倍律竞猜状态
    data class DivinationStakeState(
        val betOnBlue: Boolean? = null,
        val stakeAmount: Int = 0,
        val blueOdds: Float = 1.85f,
        val redOdds: Float = 1.95f,
        val lastResultBanner: String = "天机未定 · 投入灵石推演本局胜负，最高享 2.6x 气运赐福"
    )
    private val _divinationState = MutableStateFlow(DivinationStakeState())
    val divinationState: StateFlow<DivinationStakeState> = _divinationState.asStateFlow()

    // 4. 「山海古宝炼制」已炼制等级与灵兽佩戴表
    private val _unlockedRelics = MutableStateFlow<Map<String, Int>>(
        mapOf("relic_xuanyuan" to 1, "relic_donghuang" to 1, "relic_shennong" to 1)
    )
    val unlockedRelics: StateFlow<Map<String, Int>> = _unlockedRelics.asStateFlow()

    private val _equippedRelicBySpirit = MutableStateFlow<Map<String, String>>(
        mapOf("yinglong" to "relic_xuanyuan", "zhuque" to "relic_shennong", "baihu" to "relic_donghuang")
    )
    val equippedRelicBySpirit: StateFlow<Map<String, String>> = _equippedRelicBySpirit.asStateFlow()

    val capturedPets: StateFlow<List<CapturedPetEntity>> = repository.capturedPets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritePets: StateFlow<List<CapturedPetEntity>> = repository.favoritePets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val formationPets: StateFlow<List<CapturedPetEntity>> = repository.formationPets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capturedSpiritIds: StateFlow<Set<String>> = capturedPets.map { list ->
        list.map { it.spiritId }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val agentDoctrines: StateFlow<List<AgentDoctrineEntity>> = repository.allDoctrines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val autonomousLogs: StateFlow<List<AutonomousLogEntity>> = repository.autonomousLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Universal AI Provider Configuration & Periodic Evolution State
    private val _providerConfig = MutableStateFlow(UniversalProviderConfig())
    val providerConfig: StateFlow<UniversalProviderConfig> = _providerConfig.asStateFlow()

    private val _latestPeriodicEvolution = MutableStateFlow<PeriodicEvolutionResult?>(null)
    val latestPeriodicEvolution: StateFlow<PeriodicEvolutionResult?> = _latestPeriodicEvolution.asStateFlow()

    private val _isPeriodicEvolutionRunning = MutableStateFlow(false)
    val isPeriodicEvolutionRunning: StateFlow<Boolean> = _isPeriodicEvolutionRunning.asStateFlow()

    private val recentMatchesBuffer = mutableListOf<MatchTelemetry>()
    private var periodicCycleCounter = 0

    // Navigation & UI States
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedElementFilter = MutableStateFlow<SpiritElement?>(null)
    val selectedElementFilter: StateFlow<SpiritElement?> = _selectedElementFilter.asStateFlow()

    private val _selectedRarityFilter = MutableStateFlow<SpiritRarity?>(null)
    val selectedRarityFilter: StateFlow<SpiritRarity?> = _selectedRarityFilter.asStateFlow()

    private val _showOnlyCaptured = MutableStateFlow(false)
    val showOnlyCaptured: StateFlow<Boolean> = _showOnlyCaptured.asStateFlow()

    private val _selectedSpiritDetail = MutableStateFlow<SpiritPet?>(null)
    val selectedSpiritDetail: StateFlow<SpiritPet?> = _selectedSpiritDetail.asStateFlow()

    // Breeding State
    private val _breedingParentA = MutableStateFlow<SpiritPet?>(null)
    val breedingParentA: StateFlow<SpiritPet?> = _breedingParentA.asStateFlow()

    private val _breedingParentB = MutableStateFlow<SpiritPet?>(null)
    val breedingParentB: StateFlow<SpiritPet?> = _breedingParentB.asStateFlow()

    private val _selectedElixir = MutableStateFlow("帝流浆")
    val selectedElixir: StateFlow<String> = _selectedElixir.asStateFlow()

    private val _breedingOutcome = MutableStateFlow<BreedingOutcome?>(null)
    val breedingOutcome: StateFlow<BreedingOutcome?> = _breedingOutcome.asStateFlow()

    private val _isBreedingInProgress = MutableStateFlow(false)
    val isBreedingInProgress: StateFlow<Boolean> = _isBreedingInProgress.asStateFlow()

    // Formation Slot assignment popup
    private val _activeFormationSlotToAssign = MutableStateFlow<Int?>(null)
    val activeFormationSlotToAssign: StateFlow<Int?> = _activeFormationSlotToAssign.asStateFlow()

    // User Spirit Stones
    private val _spiritStones = MutableStateFlow(2400)
    val spiritStones: StateFlow<Int> = _spiritStones.asStateFlow()

    // Notification Snackbar / Banner message
    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    // Dynamic Celestial Time (天道时辰 & 气候)
    data class CelestialState(
        val shichen: String,
        val elementAffinity: SpiritElement,
        val weather: String,
        val bonusDescription: String
    )

    private val celestialCycles = listOf(
        CelestialState("子夜", SpiritElement.WATER, "玄冥暴雨", "水系灵脉沸腾，水系灵兽捕获率+25%"),
        CelestialState("寅卯破晓", SpiritElement.WOOD, "紫气东来", "苍木逢春，木系灵宠出现率大增"),
        CelestialState("午时", SpiritElement.FIRE, "大日凌空", "纯阳离火充盈，火系灵宠战力飙升"),
        CelestialState("未申", SpiritElement.EARTH, "山岳凝罡", "厚土重铠坚凝，土系灵宠防御翻倍"),
        CelestialState("酉时夕照", SpiritElement.METAL, "太白金芒", "庚金兵伐煞气冲天，金系伤害+30%"),
        CelestialState("戌亥夜幕", SpiritElement.THUNDER, "九天惊雷", "万钧霹雳贯穿幽冥，雷系仙兽现世")
    )
    private var celestialCycleIndex = 0

    private val _celestialState = MutableStateFlow(celestialCycles[0])
    val celestialState: StateFlow<CelestialState> = _celestialState.asStateFlow()

    // Capture Seal & Ink Vortex Ritual State (万象收摄水墨漩涡仪式状态)
    data class CaptureRitualState(
        val spiritId: String,
        val spiritName: String,
        val useMasterGourd: Boolean,
        val isRunning: Boolean,
        val stageLabel: String,
        val progress: Float,
        val isSuccess: Boolean,
        val potentialIV: Int? = null
    )

    private val _captureRitualState = MutableStateFlow<CaptureRitualState?>(null)
    val captureRitualState: StateFlow<CaptureRitualState?> = _captureRitualState.asStateFlow()

    // =========================================================================
    // AGENTANK AUTONOMOUS SYSTEM & 2D SANDBOX ARENA MODELS
    // =========================================================================

    data class AutopilotStats(
        val isEnabled: Boolean = true,
        val speedMultiplier: Int = 1, // 1, 2, 4
        val latestActionTicker: String = "天道自运行引擎已启动 · 正在初始化太虚演武沙盘...",
        val totalAutoCaptures: Int = 0,
        val totalAutoBreeds: Int = 0,
        val totalAutoExpeditions: Int = 0,
        val totalArenaMatches: Int = 0,
        val totalPeriodicEvolutions: Int = 0
    )

    private val _autopilotStats = MutableStateFlow(AutopilotStats())
    val autopilotStats: StateFlow<AutopilotStats> = _autopilotStats.asStateFlow()

    data class ArenaFighter(
        val spirit: SpiritPet,
        val doctrine: AgentDoctrineEntity,
        val isBlueSide: Boolean,
        val x: Float,
        val y: Float,
        val vx: Float = 0f,
        val vy: Float = 0f,
        val hp: Float,
        val maxHp: Float,
        val mana: Float = 40f,
        val maxMana: Float = 100f,
        val shield: Float = 0f,
        val canCastShield: Boolean = true,
        val facingAngleRad: Float = 0f,
        val currentIntent: String = "感知敌情",
        val shotsFired: Int = 0,
        val shotsHit: Int = 0,
        val fireCooldownTicks: Int = 0,
        val domainCooldownTicks: Int = 25,
        val movementCooldownTicks: Int = 18,
        val portalCooldownTicks: Int = 0,
        val equippedRelic: AncientRelic? = null,
        val relicForgeLevel: Int = 1,
        val hasUsedNirvana: Boolean = false,
        val isWorldBoss: Boolean = false,
        val worldBossTitle: String? = null
    )

    data class ArenaProjectile(
        val id: Long,
        val fromBlueSide: Boolean,
        val skillName: String,
        val sealGlyph: String = "道",
        val pattern: SkillTrajectoryPattern = SkillTrajectoryPattern.SINGLE_BOLT,
        val element: SpiritElement,
        val x: Float,
        val y: Float,
        val vx: Float,
        val vy: Float,
        val radius: Float = 14f,
        val damage: Float,
        val isUltimate: Boolean = false,
        val trail: List<Pair<Float, Float>> = emptyList()
    )

    data class ArenaDomainZone(
        val id: Long,
        val fromBlueSide: Boolean,
        val skillName: String,
        val sealGlyph: String,
        val element: SpiritElement,
        val x: Float,
        val y: Float,
        val radius: Float = 135f,
        val dpsPerTick: Float = 5.2f,
        val ticksRemaining: Int = 95,
        val maxTicks: Int = 95
    )

    data class ArenaSealEffect(
        val id: Long,
        val sealGlyph: String,
        val skillName: String,
        val element: SpiritElement,
        val x: Float,
        val y: Float,
        val ticksRemaining: Int = 34,
        val maxTicks: Int = 34
    )

    data class ArenaInkBloom(
        val id: Long,
        val element: SpiritElement,
        val x: Float,
        val y: Float,
        val maxRadius: Float = 88f,
        val ticksRemaining: Int = 24,
        val maxTicks: Int = 24
    )

    data class ArenaAfterimage(
        val id: Long,
        val spirit: SpiritPet,
        val element: SpiritElement,
        val x: Float,
        val y: Float,
        val isMutated: Boolean = false,
        val ticksRemaining: Int = 16,
        val maxTicks: Int = 16
    )

    data class ArenaFloatingText(
        val id: Long,
        val x: Float,
        val y: Float,
        val text: String,
        val isCrit: Boolean = false,
        val isSkill: Boolean = false,
        val ticksRemaining: Int = 22
    )

    data class ArenaObstacle(
        val x: Float,
        val y: Float,
        val radius: Float,
        val label: String
    )

    data class ArenaActiveHazard(
        val id: Long,
        val type: BattlefieldHazardType,
        val label: String,
        val x: Float,
        val y: Float,
        val radius: Float,
        val targetX: Float = 500f,
        val targetY: Float = 310f,
        val pulseTicks: Int = 0
    )

    data class ArenaMatchState(
        val matchNumber: Int = 1,
        val battlefieldRealm: BattlefieldRealm = DefaultSpiritsData.battlefieldRealms.first(),
        val fighterBlue: ArenaFighter,
        val fighterRed: ArenaFighter,
        val projectiles: List<ArenaProjectile> = emptyList(),
        val domainZones: List<ArenaDomainZone> = emptyList(),
        val sealEffects: List<ArenaSealEffect> = emptyList(),
        val inkBlooms: List<ArenaInkBloom> = emptyList(),
        val afterimages: List<ArenaAfterimage> = emptyList(),
        val floatingTexts: List<ArenaFloatingText> = emptyList(),
        val obstacles: List<ArenaObstacle> = listOf(
            ArenaObstacle(310f, 210f, 36f, "乾柱"),
            ArenaObstacle(690f, 410f, 36f, "坤柱"),
            ArenaObstacle(500f, 310f, 42f, "太极阵眼")
        ),
        val hazards: List<ArenaActiveHazard> = emptyList(),
        val gravityInverted: Boolean = false,
        val elapsedTicks: Int = 0,
        val distanceSampleSum: Float = 0f,
        val combatFeed: List<String> = emptyList(),
        val lastEvolutionResult: EvolvedDoctrineResult? = null
    )

    private val _arenaState = MutableStateFlow<ArenaMatchState?>(null)
    val arenaState: StateFlow<ArenaMatchState?> = _arenaState.asStateFlow()

    private var nextEntityId = 1L
    private var requestedChallengerSpiritId: String? = null

    init {
        viewModelScope.launch {
            repository.ensureDoctrinesInitialized()
            seedInitialPetIfEmpty()
            startNewArenaDuel()
            // Perform initial Cycle #1 periodic strategy evolution right at startup so UI has an initial report
            triggerPeriodicStrategyEvolution()
            startArenaSimulationLoop()
            startWorldAutopilotDaemon()
        }
        startCelestialClock()
    }

    private suspend fun seedInitialPetIfEmpty() {
        delay(200)
        if (capturedPets.value.isEmpty()) {
            val yinglong = repository.allSpirits.first()
            repository.attemptCapture(yinglong, celestialTimeBonus = 0.99f, useMasterGourd = true)
            val zhuque = repository.allSpirits.find { it.id == "zhuque" }
            if (zhuque != null) {
                repository.attemptCapture(zhuque, celestialTimeBonus = 0.99f, useMasterGourd = true)
            }
            val baihu = repository.allSpirits.find { it.id == "baihu" }
            if (baihu != null) {
                repository.attemptCapture(baihu, celestialTimeBonus = 0.99f, useMasterGourd = true)
            }
            val qingluan = repository.allSpirits.find { it.id == "qingluan" }
            if (qingluan != null) {
                repository.attemptCapture(qingluan, celestialTimeBonus = 0.99f)
            }
            val chiyanhu = repository.allSpirits.find { it.id == "chiyanhu" }
            if (chiyanhu != null) {
                repository.attemptCapture(chiyanhu, celestialTimeBonus = 0.99f)
            }
            repository.logAutonomousEvent(
                category = "天机收摄",
                title = "初始缔结五尊本命灵宠",
                detail = "天道自运行系统已自动收录【应龙神君】、【焚天朱雀】、【庚金白虎】、【青鸾仙鸟】与【赤焰赤狐】。"
            )
        }
    }

    // =========================================================================
    // UNIVERSAL AI PROVIDER CONFIGURATION & PERIODIC EVOLUTION
    // =========================================================================

    fun selectAiProvider(type: LlmProviderType) {
        _providerConfig.update { it.copy(providerType = type) }
        showToast("已切换策略演化接口至：${type.displayName}")
        triggerPeriodicStrategyEvolution()
    }

    fun updateCustomApiSettings(endpointUrl: String, modelName: String, apiKey: String) {
        _providerConfig.update {
            it.copy(
                customEndpointUrl = endpointUrl.ifBlank { "https://api.openai.com/v1/chat/completions" },
                customModelName = modelName.ifBlank { "gpt-4o-mini" },
                customApiKey = apiKey
            )
        }
        showToast("已保存通用 API 节点配置 (${modelName.ifBlank { "gpt-4o-mini" }})")
    }

    fun triggerPeriodicStrategyEvolution() {
        if (_isPeriodicEvolutionRunning.value) return
        viewModelScope.launch {
            _isPeriodicEvolutionRunning.value = true
            try {
                periodicCycleCounter += 1
                val sampleMatches = if (recentMatchesBuffer.isNotEmpty()) {
                    recentMatchesBuffer.toList()
                } else {
                    listOf(
                        MatchTelemetry(
                            winnerSpirit = allSpirits[0],
                            loserSpirit = allSpirits[1],
                            winnerRemainingHpRatio = 0.52f,
                            winnerShotsFired = 11,
                            winnerShotsHit = 8,
                            loserShotsFired = 10,
                            loserShotsHit = 5,
                            durationSeconds = 21,
                            averageDistance = 265f
                        )
                    )
                }

                val result = repository.executePeriodicStrategyEvolution(
                    cycleNumber = periodicCycleCounter,
                    recentMatches = sampleMatches,
                    capturedEntities = capturedPets.value,
                    doctrinesList = agentDoctrines.value,
                    config = _providerConfig.value
                )
                _latestPeriodicEvolution.value = result
                _autopilotStats.update {
                    it.copy(
                        totalPeriodicEvolutions = it.totalPeriodicEvolutions + 1,
                        latestActionTicker = "[周期策略演化 #$periodicCycleCounter] 激活「${result.synergyTitle}」，已自动重排五极阵并调优技能权重！"
                    )
                }
            } finally {
                _isPeriodicEvolutionRunning.value = false
            }
        }
    }

    // =========================================================================
    // 1. 2D REAL-TIME ARENA SIMULATION LOOP (AGENTANK MODE)
    // =========================================================================

    fun toggleAutopilot() {
        val next = !_autopilotStats.value.isEnabled
        _autopilotStats.update {
            it.copy(
                isEnabled = next,
                latestActionTicker = if (next) "天道自运行已恢复 · 全系统自主演进中" else "天道自运行已暂停 · 等待御灵师检阅"
            )
        }
    }

    fun cycleAutopilotSpeed() {
        val nextSpeed = when (_autopilotStats.value.speedMultiplier) {
            1 -> 2
            2 -> 4
            else -> 1
        }
        _autopilotStats.update {
            it.copy(
                speedMultiplier = nextSpeed,
                latestActionTicker = "天道推演倍速已切换至 ${nextSpeed}x 极速模式"
            )
        }
    }

    fun triggerImmediateDuelWithSpirit(spirit: SpiritPet) {
        requestedChallengerSpiritId = spirit.id
        viewModelScope.launch {
            startNewArenaDuel(preferredBlueSpirit = spirit)
            showToast("已指定【${spirit.name}】登台开启新一轮太虚沙盘对决！")
        }
    }

    fun forceNextArenaDuel() {
        viewModelScope.launch {
            startNewArenaDuel()
        }
    }

    fun selectBattlefieldRealm(realmId: String?) {
        _selectedRealmId.value = realmId
        val current = _arenaState.value ?: return
        val chosenRealm = if (realmId != null) {
            battlefieldRealms.find { it.id == realmId } ?: battlefieldRealms.first()
        } else {
            battlefieldRealms.filter { it.id != current.battlefieldRealm.id }.randomOrNull() ?: battlefieldRealms.first()
        }

        val newObstacles = chosenRealm.obstacles.map {
            ArenaObstacle(it.x, it.y, it.radius, it.label)
        }
        val newHazards = chosenRealm.hazards.mapIndexed { idx, spec ->
            ArenaActiveHazard(
                id = nextEntityId++,
                type = spec.type,
                label = spec.label,
                x = spec.x,
                y = spec.y,
                radius = spec.radius,
                targetX = spec.targetX,
                targetY = spec.targetY,
                pulseTicks = idx * 11
            )
        }
        val newSeals = current.sealEffects.toMutableList().apply {
            add(
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = chosenRealm.sealGlyph,
                    skillName = chosenRealm.name,
                    element = chosenRealm.primaryElement,
                    x = 500f,
                    y = 250f,
                    ticksRemaining = 36,
                    maxTicks = 36
                )
            )
        }
        val newBlooms = current.inkBlooms.toMutableList().apply {
            add(
                ArenaInkBloom(
                    id = nextEntityId++,
                    element = chosenRealm.primaryElement,
                    x = 500f,
                    y = 310f,
                    maxRadius = 140f,
                    ticksRemaining = 26,
                    maxTicks = 26
                )
            )
        }
        val feed = current.combatFeed.toMutableList().apply {
            add(0, "🗺️ 天道演化切换古战场至【${chosenRealm.name}】(${chosenRealm.mechanismTitle})！")
        }

        _arenaState.value = current.copy(
            battlefieldRealm = chosenRealm,
            obstacles = newObstacles,
            hazards = newHazards,
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            gravityInverted = false,
            combatFeed = feed.take(12)
        )
        showToast(if (realmId == null) "已开启每场随机轮换秘境（当前：${chosenRealm.name}）" else "已切换古战场秘境：${chosenRealm.name}")
    }

    // Interactive Player Battlefield God-Powers (御灵师天机战场交互指令)
    fun triggerHeavenlyTribulationHazard() {
        val current = _arenaState.value ?: return
        var blue = current.fighterBlue
        var red = current.fighterRed
        val newSeals = current.sealEffects.toMutableList()
        val newBlooms = current.inkBlooms.toMutableList()
        val newFloating = current.floatingTexts.toMutableList()
        val newFeed = current.combatFeed.toMutableList()

        val strikePoints = listOf(
            Pair(blue.x + Random.nextFloat() * 60f - 30f, blue.y + Random.nextFloat() * 60f - 30f),
            Pair(red.x + Random.nextFloat() * 60f - 30f, red.y + Random.nextFloat() * 60f - 30f),
            Pair(500f, 310f)
        )

        strikePoints.forEachIndexed { idx, (sx, sy) ->
            val elem = if (idx % 2 == 0) SpiritElement.THUNDER else SpiritElement.FIRE
            newSeals.add(
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = "劫",
                    skillName = "九霄天劫",
                    element = elem,
                    x = sx.coerceIn(80f, 920f),
                    y = (sy - 32f).coerceIn(60f, 540f),
                    ticksRemaining = 32,
                    maxTicks = 32
                )
            )
            newBlooms.add(
                ArenaInkBloom(
                    id = nextEntityId++,
                    element = elem,
                    x = sx.coerceIn(80f, 920f),
                    y = sy.coerceIn(70f, 550f),
                    maxRadius = 115f,
                    ticksRemaining = 24,
                    maxTicks = 24
                )
            )
        }

        // Apply environmental shock or elemental absorption
        val blueAbsorbs = blue.spirit.element == SpiritElement.THUNDER || blue.spirit.element == SpiritElement.FIRE
        val redAbsorbs = red.spirit.element == SpiritElement.THUNDER || red.spirit.element == SpiritElement.FIRE

        blue = if (blueAbsorbs) {
            blue.copy(mana = (blue.mana + 38f).coerceAtMost(blue.maxMana), hp = (blue.hp + 160f).coerceAtMost(blue.maxHp))
        } else {
            blue.copy(hp = (blue.hp - 190f).coerceAtLeast(50f), mana = (blue.mana + 22f).coerceAtMost(blue.maxMana))
        }
        red = if (redAbsorbs) {
            red.copy(mana = (red.mana + 38f).coerceAtMost(red.maxMana), hp = (red.hp + 160f).coerceAtMost(red.maxHp))
        } else {
            red.copy(hp = (red.hp - 190f).coerceAtLeast(50f), mana = (red.mana + 22f).coerceAtMost(red.maxMana))
        }

        newFloating.add(
            ArenaFloatingText(
                id = nextEntityId++,
                x = 500f,
                y = 260f,
                text = "⚡天机令·九霄雷火天劫⚡",
                isSkill = true,
                ticksRemaining = 28
            )
        )
        newFeed.add(0, "⚡ 御灵师引动【天机令·九霄天劫】，三道紫霄雷火劈落沙盘，雷火灵兽汲取天威、异系灵兽受震！")

        _arenaState.value = current.copy(
            fighterBlue = blue,
            fighterRed = red,
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            floatingTexts = newFloating,
            combatFeed = newFeed.take(12)
        )
        showToast("已降下九霄雷火天劫！")
    }

    fun toggleGravityVortexInversion() {
        val current = _arenaState.value ?: return
        val nextInverted = !current.gravityInverted
        val newHazards = current.hazards.toMutableList()
        if (newHazards.none { it.type == BattlefieldHazardType.VORTEX_CURRENT }) {
            newHazards.add(
                ArenaActiveHazard(
                    id = nextEntityId++,
                    type = BattlefieldHazardType.VORTEX_CURRENT,
                    label = "乾坤引力核心",
                    x = 500f,
                    y = 310f,
                    radius = 150f
                )
            )
        }
        val newSeals = current.sealEffects.toMutableList().apply {
            add(
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = "渦",
                    skillName = if (nextInverted) "斥力排空" else "引力聚拢",
                    element = SpiritElement.EARTH,
                    x = 500f,
                    y = 270f,
                    ticksRemaining = 32,
                    maxTicks = 32
                )
            )
        }
        val newBlooms = current.inkBlooms.toMutableList().apply {
            add(
                ArenaInkBloom(
                    id = nextEntityId++,
                    element = SpiritElement.EARTH,
                    x = 500f,
                    y = 310f,
                    maxRadius = 135f,
                    ticksRemaining = 24,
                    maxTicks = 24
                )
            )
        }
        val feed = current.combatFeed.toMutableList().apply {
            add(0, if (nextInverted) "🌀 御灵师逆转乾坤涡流为【狂暴斥力场】，震开交战双方与弹道！" else "🌀 御灵师激活【太虚引力深渊】，强行牵引双方灵兽至阵心近身搏杀！")
        }

        _arenaState.value = current.copy(
            hazards = newHazards.takeLast(6),
            gravityInverted = nextInverted,
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            combatFeed = feed.take(12)
        )
        showToast(if (nextInverted) "乾坤涡流已切换为：狂暴斥力推开" else "乾坤涡流已切换为：中心引力牵引")
    }

    fun spawnImmortalSpiritSpring() {
        val current = _arenaState.value ?: return
        val blue = current.fighterBlue
        val red = current.fighterRed
        val midX = ((blue.x + red.x) * 0.5f).coerceIn(220f, 780f)
        val midY = ((blue.y + red.y) * 0.5f).coerceIn(140f, 480f)

        val newHazards = current.hazards.filterNot { it.label == "天赐帝流泉" }.toMutableList()
        newHazards.add(
            ArenaActiveHazard(
                id = nextEntityId++,
                type = BattlefieldHazardType.SPIRIT_SPRING,
                label = "天赐帝流泉",
                x = midX,
                y = midY,
                radius = 88f
            )
        )

        val newSeals = current.sealEffects.toMutableList().apply {
            add(
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = "泉",
                    skillName = "帝流灵泉",
                    element = SpiritElement.WATER,
                    x = midX,
                    y = (midY - 36f).coerceAtLeast(60f),
                    ticksRemaining = 32,
                    maxTicks = 32
                )
            )
        }
        val newBlooms = current.inkBlooms.toMutableList().apply {
            add(
                ArenaInkBloom(
                    id = nextEntityId++,
                    element = SpiritElement.WATER,
                    x = midX,
                    y = midY,
                    maxRadius = 105f,
                    ticksRemaining = 24,
                    maxTicks = 24
                )
            )
        }
        val feed = current.combatFeed.toMutableList().apply {
            add(0, "🌸 御灵师开启【天赐帝流灵泉】，泉眼内气血与真元急速暴涨，引发双方争夺！")
        }

        _arenaState.value = current.copy(
            fighterBlue = blue.copy(mana = (blue.mana + 30f).coerceAtMost(blue.maxMana)),
            fighterRed = red.copy(mana = (red.mana + 30f).coerceAtMost(red.maxMana)),
            hazards = newHazards.takeLast(6),
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            combatFeed = feed.take(12)
        )
        showToast("已在战圈中央开启帝流灵泉！")
    }

    fun shiftSacredPillarsAndPortals() {
        val current = _arenaState.value ?: return
        val formations = listOf(
            listOf(
                ArenaObstacle(500f, 170f, 34f, "天枢星柱"),
                ArenaObstacle(500f, 450f, 34f, "天璇星柱"),
                ArenaObstacle(340f, 310f, 34f, "天玑星柱"),
                ArenaObstacle(660f, 310f, 34f, "天权星柱")
            ),
            listOf(
                ArenaObstacle(280f, 200f, 36f, "青龙阵柱"),
                ArenaObstacle(720f, 200f, 36f, "白虎阵柱"),
                ArenaObstacle(500f, 390f, 40f, "玄武镇石")
            ),
            listOf(
                ArenaObstacle(420f, 230f, 32f, "阴阳左枢"),
                ArenaObstacle(580f, 390f, 32f, "阴阳右枢")
            )
        )
        val nextObstacles = formations.random()
        val newHazards = current.hazards.filterNot { it.type == BattlefieldHazardType.PORTAL_GATE }.toMutableList()
        newHazards.add(
            ArenaActiveHazard(
                id = nextEntityId++,
                type = BattlefieldHazardType.PORTAL_GATE,
                label = "乾天折跃门",
                x = 220f,
                y = 150f,
                radius = 56f,
                targetX = 780f,
                targetY = 470f
            )
        )
        newHazards.add(
            ArenaActiveHazard(
                id = nextEntityId++,
                type = BattlefieldHazardType.PORTAL_GATE,
                label = "坤地折跃门",
                x = 780f,
                y = 470f,
                radius = 56f,
                targetX = 220f,
                targetY = 150f
            )
        )

        val newSeals = current.sealEffects.toMutableList().apply {
            add(
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = "門",
                    skillName = "移星换斗",
                    element = SpiritElement.WOOD,
                    x = 500f,
                    y = 260f,
                    ticksRemaining = 32,
                    maxTicks = 32
                )
            )
        }
        val feed = current.combatFeed.toMutableList().apply {
            add(0, "⛩️ 御灵师施展【移星换斗】，重排沙盘星柱掩体并贯通乾坤双生折跃阵门！")
        }

        _arenaState.value = current.copy(
            obstacles = nextObstacles,
            hazards = newHazards.takeLast(6),
            sealEffects = newSeals.takeLast(6),
            combatFeed = feed.take(12)
        )
        showToast("已移星换斗重排阵柱并开启太虚折跃阵门！")
    }

    fun toggleManualPossessionMode() {
        val next = !_isManualPossessionMode.value
        _isManualPossessionMode.value = next
        manualTargetPoint = null
        val current = _arenaState.value
        if (current != null) {
            val blueName = current.fighterBlue.spirit.name
            val msg = if (next) {
                "🎮 【元神附体】已开启！点击沙盘任意位置或方向盘操控【$blueName】走位，亲手释放四阶神通！"
            } else {
                "🤖 已切回【天道智能托管】，由进化基因自主推演走位与技能。"
            }
            _arenaState.value = current.copy(
                fighterBlue = current.fighterBlue.copy(
                    currentIntent = if (next) "元神附体·玩家亲控" else "恢复天道AI推演"
                ),
                combatFeed = (listOf(msg) + current.combatFeed).take(12)
            )
            showToast(if (next) "已开启「元神附体」手动微操模式！" else "已恢复 AI 自动托管模式")
        }
    }

    fun manualTapArenaPosition(arenaX: Float, arenaY: Float) {
        if (!_isManualPossessionMode.value) {
            _isManualPossessionMode.value = true
        }
        val tx = arenaX.coerceIn(55f, 945f)
        val ty = arenaY.coerceIn(55f, 565f)
        manualTargetPoint = Pair(tx, ty)
        val current = _arenaState.value ?: return
        val blue = current.fighterBlue
        val newFloating = current.floatingTexts.toMutableList()
        newFloating.add(
            ArenaFloatingText(
                id = nextEntityId++,
                x = tx,
                y = ty - 12f,
                text = "✦ 御令行军",
                isSkill = true,
                ticksRemaining = 14
            )
        )
        _arenaState.value = current.copy(
            fighterBlue = blue.copy(currentIntent = "御令移步 (${tx.roundToInt()},${ty.roundToInt()})"),
            floatingTexts = newFloating
        )
    }

    fun manualMoveBlueDirection(dx: Float, dy: Float) {
        if (!_isManualPossessionMode.value) {
            _isManualPossessionMode.value = true
        }
        val current = _arenaState.value ?: return
        val blue = current.fighterBlue
        val tx = (blue.x + dx * 125f).coerceIn(55f, 945f)
        val ty = (blue.y + dy * 125f).coerceIn(55f, 565f)
        manualTargetPoint = Pair(tx, ty)
        _arenaState.value = current.copy(
            fighterBlue = blue.copy(currentIntent = "元神御风走位")
        )
    }

    fun manualCastBlueSkill(skillCategory: String) {
        val current = _arenaState.value ?: return
        val blue = current.fighterBlue
        val red = current.fighterRed
        val toFoeX = red.x - blue.x
        val toFoeY = red.y - blue.y
        val distToFoe = hypot(toFoeX, toFoeY).coerceAtLeast(1f)
        val aimAngle = atan2(toFoeY, toFoeX)

        val newProj = current.projectiles.toMutableList()
        val newZones = current.domainZones.toMutableList()
        val newSeals = current.sealEffects.toMutableList()
        val newBlooms = current.inkBlooms.toMutableList()
        val newAfterimages = current.afterimages.toMutableList()
        val newFloating = current.floatingTexts.toMutableList()
        val feed = current.combatFeed.toMutableList()

        val relicMult = 1f + (blue.equippedRelic?.bonusAtkPct ?: 0f) * (1f + (blue.relicForgeLevel - 1) * 0.15f)
        val baseDmg = (blue.spirit.baseAtk * 0.45f + blue.spirit.baseSpiritualPower * 0.50f) * relicMult

        when (skillCategory) {
            "主动神通" -> {
                val activeSkill = blue.spirit.divineSkills.firstOrNull { it.type == "主动神通" }
                    ?: blue.spirit.divineSkills.first()
                val angles = listOf(-0.15f, 0f, 0.15f)
                for (offset in angles) {
                    val a = aimAngle + offset
                    newProj.add(
                        ArenaProjectile(
                            id = nextEntityId++,
                            fromBlueSide = true,
                            skillName = activeSkill.name,
                            sealGlyph = activeSkill.sealGlyph,
                            pattern = activeSkill.pattern,
                            element = blue.spirit.element,
                            x = blue.x + cos(a) * 28f,
                            y = blue.y + sin(a) * 28f,
                            vx = cos(a) * 12.2f,
                            vy = sin(a) * 12.2f,
                            radius = 13f,
                            damage = baseDmg * 0.78f,
                            isUltimate = false
                        )
                    )
                }
                newSeals.add(
                    ArenaSealEffect(
                        id = nextEntityId++,
                        sealGlyph = activeSkill.sealGlyph,
                        skillName = activeSkill.name,
                        element = blue.spirit.element,
                        x = blue.x,
                        y = (blue.y - 34f).coerceAtLeast(60f),
                        ticksRemaining = 22,
                        maxTicks = 22
                    )
                )
                feed.add(0, "⚔️ [元神手操] 【${blue.spirit.name}】听令齐射「${activeSkill.name}」！")
                _arenaState.value = current.copy(
                    fighterBlue = blue.copy(
                        shotsFired = blue.shotsFired + angles.size,
                        facingAngleRad = aimAngle,
                        currentIntent = "手操·${activeSkill.name}"
                    ),
                    projectiles = newProj,
                    sealEffects = newSeals.takeLast(6),
                    combatFeed = feed.take(12)
                )
            }
            "踏虚闪现" -> {
                val targetPair = manualTargetPoint
                val jumpX: Float
                val jumpY: Float
                if (targetPair != null && hypot(targetPair.first - blue.x, targetPair.second - blue.y) > 40f) {
                    val dx = targetPair.first - blue.x
                    val dy = targetPair.second - blue.y
                    val d = hypot(dx, dy).coerceAtLeast(1f)
                    jumpX = (blue.x + (dx / d) * 155f).coerceIn(60f, 940f)
                    jumpY = (blue.y + (dy / d) * 155f).coerceIn(60f, 560f)
                } else {
                    jumpX = (blue.x + (toFoeX / distToFoe) * 135f - (toFoeY / distToFoe) * 65f).coerceIn(60f, 940f)
                    jumpY = (blue.y + (toFoeY / distToFoe) * 135f + (toFoeX / distToFoe) * 65f).coerceIn(60f, 560f)
                }
                for (s in 0..3) {
                    val frac = s / 3f
                    newAfterimages.add(
                        ArenaAfterimage(
                            id = nextEntityId++,
                            spirit = blue.spirit,
                            element = blue.spirit.element,
                            x = blue.x + (jumpX - blue.x) * frac,
                            y = blue.y + (jumpY - blue.y) * frac,
                            isMutated = blue.doctrine.generation >= 4,
                            ticksRemaining = 16 + s * 2,
                            maxTicks = 20
                        )
                    )
                }
                manualTargetPoint = Pair(jumpX, jumpY)
                newBlooms.add(
                    ArenaInkBloom(
                        id = nextEntityId++,
                        element = blue.spirit.element,
                        x = jumpX,
                        y = jumpY,
                        maxRadius = 78f,
                        ticksRemaining = 18,
                        maxTicks = 18
                    )
                )
                newFloating.add(
                    ArenaFloatingText(
                        id = nextEntityId++,
                        x = jumpX,
                        y = jumpY - 28f,
                        text = "踏虚瞬闪 +护盾!",
                        isSkill = true
                    )
                )
                feed.add(0, "💨 [元神手操] 【${blue.spirit.name}】化作四道水墨残影踏虚瞬移，并凝练 160 点护体罡气！")
                _arenaState.value = current.copy(
                    fighterBlue = blue.copy(
                        x = jumpX,
                        y = jumpY,
                        shield = blue.shield + 160f,
                        currentIntent = "手操·踏虚瞬移"
                    ),
                    afterimages = newAfterimages.takeLast(10),
                    inkBlooms = newBlooms.takeLast(8),
                    floatingTexts = newFloating,
                    combatFeed = feed.take(12)
                )
            }
            "法则灵域" -> {
                val domainSkill = blue.spirit.divineSkills.find { it.type == "法则灵域" } ?: blue.spirit.divineSkills.last()
                val radiusBonus = if (blue.equippedRelic?.effectType == RelicEffectType.DOMAIN_EXPANSION) 1.32f else 1.0f
                val zx = (blue.x * 0.3f + red.x * 0.7f).coerceIn(140f, 860f)
                val zy = (blue.y * 0.3f + red.y * 0.7f).coerceIn(110f, 510f)
                newZones.add(
                    ArenaDomainZone(
                        id = nextEntityId++,
                        fromBlueSide = true,
                        skillName = domainSkill.name,
                        sealGlyph = domainSkill.sealGlyph,
                        element = blue.spirit.element,
                        x = zx,
                        y = zy,
                        radius = 138f * radiusBonus,
                        dpsPerTick = 5.4f * relicMult,
                        ticksRemaining = 96,
                        maxTicks = 96
                    )
                )
                newSeals.add(
                    ArenaSealEffect(
                        id = nextEntityId++,
                        sealGlyph = domainSkill.sealGlyph,
                        skillName = domainSkill.name,
                        element = blue.spirit.element,
                        x = zx,
                        y = (zy - 36f).coerceAtLeast(60f),
                        ticksRemaining = 32,
                        maxTicks = 32
                    )
                )
                feed.add(0, "☯️ [元神手操] 【${blue.spirit.name}】强行镇压敌阵，展开法则灵域「${domainSkill.name}」！")
                _arenaState.value = current.copy(
                    fighterBlue = blue.copy(currentIntent = "手操·${domainSkill.name}"),
                    domainZones = newZones.takeLast(4),
                    sealEffects = newSeals.takeLast(6),
                    combatFeed = feed.take(12)
                )
            }
            else -> {
                val ultSkill = blue.spirit.divineSkills.find { it.type == "本命绝技" } ?: blue.spirit.divineSkills.last()
                val fanAngles = listOf(-0.24f, -0.12f, 0f, 0.12f, 0.24f)
                for (offset in fanAngles) {
                    val a = aimAngle + offset
                    newProj.add(
                        ArenaProjectile(
                            id = nextEntityId++,
                            fromBlueSide = true,
                            skillName = ultSkill.name,
                            sealGlyph = ultSkill.sealGlyph,
                            pattern = if (offset == 0f) SkillTrajectoryPattern.GIANT_SEAL else SkillTrajectoryPattern.PIERCING_LANCE,
                            element = blue.spirit.element,
                            x = blue.x + cos(a) * 30f,
                            y = blue.y + sin(a) * 30f,
                            vx = cos(a) * 13.8f,
                            vy = sin(a) * 13.8f,
                            radius = if (offset == 0f) 22f else 15f,
                            damage = baseDmg * 1.15f,
                            isUltimate = true
                        )
                    )
                }
                newSeals.add(
                    ArenaSealEffect(
                        id = nextEntityId++,
                        sealGlyph = ultSkill.sealGlyph,
                        skillName = ultSkill.name,
                        element = blue.spirit.element,
                        x = blue.x,
                        y = (blue.y - 38f).coerceAtLeast(60f),
                        ticksRemaining = 34,
                        maxTicks = 34
                    )
                )
                newBlooms.add(
                    ArenaInkBloom(
                        id = nextEntityId++,
                        element = blue.spirit.element,
                        x = blue.x,
                        y = blue.y,
                        maxRadius = 105f,
                        ticksRemaining = 24,
                        maxTicks = 24
                    )
                )
                newFloating.add(
                    ArenaFloatingText(
                        id = nextEntityId++,
                        x = blue.x,
                        y = blue.y - 34f,
                        text = "★手操绝技·${ultSkill.name}★",
                        isCrit = true,
                        isSkill = true
                    )
                )
                feed.add(0, "🔥 [元神手操] 【${blue.spirit.name}】倾尽元神祭出本命绝技「${ultSkill.name}」，漫天金印呼啸而出！")
                _arenaState.value = current.copy(
                    fighterBlue = blue.copy(
                        shotsFired = blue.shotsFired + fanAngles.size,
                        facingAngleRad = aimAngle,
                        currentIntent = "手操绝技·${ultSkill.name}"
                    ),
                    projectiles = newProj,
                    sealEffects = newSeals.takeLast(6),
                    inkBlooms = newBlooms.takeLast(8),
                    floatingTexts = newFloating,
                    combatFeed = feed.take(12)
                )
            }
        }
    }

    fun placeDivinationStake(betOnBlue: Boolean, amount: Int) {
        val curStones = _spiritStones.value
        if (curStones < amount) {
            showToast("灵石不足 $amount，可先领取「天道赐福」保底灵石！")
            return
        }
        val currentDiv = _divinationState.value
        // Refund previous stake if switching in the same match
        val refundedStones = curStones + currentDiv.stakeAmount - amount
        _spiritStones.value = refundedStones
        val currentArena = _arenaState.value
        val targetName = if (betOnBlue) {
            currentArena?.fighterBlue?.spirit?.name ?: "青方"
        } else {
            currentArena?.fighterRed?.worldBossTitle ?: currentArena?.fighterRed?.spirit?.name ?: "朱方"
        }
        val odds = if (betOnBlue) currentDiv.blueOdds else currentDiv.redOdds
        _divinationState.value = currentDiv.copy(
            betOnBlue = betOnBlue,
            stakeAmount = amount,
            lastResultBanner = "🎲 已押注 $amount 灵石推演【$targetName】获胜（预计回报 ${(amount * odds).roundToInt()} 灵石）"
        )
        showToast("已投入 $amount 灵石推演【$targetName】胜出！")
    }

    fun claimHeavenlySubsidy() {
        _spiritStones.value += 600
        showToast("✨ 天道赐福降临！已免费获赠 600 极品灵石！")
    }

    fun forgeOrUpgradeRelic(relic: AncientRelic) {
        val currentMap = _unlockedRelics.value
        val currentLv = currentMap[relic.id] ?: 0
        val cost = if (currentLv == 0) relic.forgeCost else (relic.forgeCost * 0.75f * (currentLv + 1)).roundToInt()
        if (_spiritStones.value < cost) {
            showToast("炼制【${relic.name}】需 $cost 灵石，当前灵石不足！")
            return
        }
        _spiritStones.value -= cost
        val nextLv = (currentLv + 1).coerceAtMost(10)
        _unlockedRelics.value = currentMap + (relic.id to nextLv)
        // Auto-equip onto current blue fighter as well
        equipRelicOnCurrentBlue(relic)
        showToast("🏺 成功祭炼上古法宝【${relic.name}】至 +$nextLv 阶！")
    }

    fun equipRelicOnCurrentBlue(relic: AncientRelic) {
        val lv = _unlockedRelics.value[relic.id] ?: 0
        if (lv <= 0) {
            showToast("请先消耗灵石炼制解锁【${relic.name}】！")
            return
        }
        val current = _arenaState.value ?: return
        val blueSpirit = current.fighterBlue.spirit
        _equippedRelicBySpirit.value = _equippedRelicBySpirit.value + (blueSpirit.id to relic.id)

        val levelScale = 1f + (lv - 1) * 0.15f
        val newMaxHp = blueSpirit.baseHp.toFloat() * 1.15f * (1f + relic.bonusHpPct * levelScale)
        val bonusShield = if (relic.effectType == RelicEffectType.OPENING_AEGIS_SHIELD) {
            newMaxHp * (relic.bonusShieldPct * levelScale)
        } else {
            current.fighterBlue.shield
        }

        _arenaState.value = current.copy(
            fighterBlue = current.fighterBlue.copy(
                equippedRelic = relic,
                relicForgeLevel = lv,
                maxHp = newMaxHp,
                hp = (current.fighterBlue.hp + newMaxHp * 0.12f).coerceAtMost(newMaxHp),
                shield = bonusShield,
                currentIntent = "佩古宝「${relic.name}+$lv」"
            ),
            combatFeed = (listOf("🏺 【${blueSpirit.name}】装配先天古宝【${relic.name} +$lv】（${relic.passiveDesc}）！") + current.combatFeed).take(12)
        )
        showToast("已为【${blueSpirit.name}】装配【${relic.name} +$lv】！")
    }

    fun startWorldBossRaid(boss: ShanHaiWorldBoss) {
        _activeWorldBoss.value = boss
        _selectedRealmId.value = boss.preferredRealmId
        viewModelScope.launch {
            startNewArenaDuel(preferredBlueSpirit = _arenaState.value?.fighterBlue?.spirit, overrideBoss = boss)
            showToast("👹 山海凶兽劫开启！讨伐第 ${_bossRaidStage.value} 重凶神【${boss.bossName}】！")
        }
    }

    fun exitWorldBossRaid() {
        _activeWorldBoss.value = null
        viewModelScope.launch {
            startNewArenaDuel(preferredBlueSpirit = _arenaState.value?.fighterBlue?.spirit, overrideBoss = null)
            showToast("已退出山海凶兽劫，恢复常规万灵切磋演武")
        }
    }

    private suspend fun startNewArenaDuel(
        preferredBlueSpirit: SpiritPet? = null,
        overrideBoss: ShanHaiWorldBoss? = _activeWorldBoss.value
    ) {
        val spirits = repository.allSpirits
        val blueSpirit = preferredBlueSpirit
            ?: requestedChallengerSpiritId?.let { id -> spirits.find { it.id == id } }
            ?: spirits.random()
        requestedChallengerSpiritId = null

        val redCandidates = spirits.filter { it.id != blueSpirit.id }
        val redSpirit = if (overrideBoss != null) {
            spirits.find { it.id == overrideBoss.baseSpiritId } ?: redCandidates.random()
        } else {
            redCandidates.random()
        }

        val blueDoc = repository.getOrCreateDoctrine(blueSpirit)
        val redDoc = repository.getOrCreateDoctrine(redSpirit)

        // Apply Equipped Ancient Relic stats to Blue & Red
        val blueRelicId = _equippedRelicBySpirit.value[blueSpirit.id]
        val blueRelic = ancientRelics.find { it.id == blueRelicId }
        val blueRelicLv = blueRelicId?.let { _unlockedRelics.value[it] ?: 1 } ?: 1
        val blueRelicScale = 1f + (blueRelicLv - 1) * 0.15f

        val redRelic = if (overrideBoss != null) {
            ancientRelics.find { it.id == overrideBoss.rewardRelicId }
        } else {
            ancientRelics.random()
        }
        val redRelicLv = if (overrideBoss != null) (_bossRaidStage.value + 1).coerceAtMost(10) else 1

        val blueMaxHp = blueSpirit.baseHp.toFloat() * 1.15f * (1f + (blueRelic?.bonusHpPct ?: 0f) * blueRelicScale)
        val bossStageScale = 1f + (_bossRaidStage.value - 1) * 0.22f
        val redMaxHp = if (overrideBoss != null) {
            redSpirit.baseHp.toFloat() * overrideBoss.hpMultiplier * bossStageScale
        } else {
            redSpirit.baseHp.toFloat() * 1.15f
        }

        val blueOpeningShield = if (blueRelic?.effectType == RelicEffectType.OPENING_AEGIS_SHIELD) {
            blueMaxHp * blueRelic.bonusShieldPct * blueRelicScale
        } else 0f

        val redOpeningShield = if (overrideBoss != null) redMaxHp * 0.18f else 0f

        // Compute dynamic ELO / Boss odds for Celestial Divination
        val bluePower = blueDoc.eloRating + blueRelicLv * 35
        val redPower = if (overrideBoss != null) redDoc.eloRating + 260 else redDoc.eloRating
        val diff = (redPower - bluePower).coerceIn(-350, 350)
        val computedBlueOdds = (1.85f + (diff / 550f)).coerceIn(1.45f, 2.65f)
        val computedRedOdds = (1.85f - (diff / 550f)).coerceIn(1.45f, 2.65f)
        _divinationState.update {
            it.copy(
                betOnBlue = null,
                stakeAmount = 0,
                blueOdds = (computedBlueOdds * 100).roundToInt() / 100f,
                redOdds = (computedRedOdds * 100).roundToInt() / 100f
            )
        }

        val matchNum = (_arenaState.value?.matchNumber ?: 0) + 1
        val previousEvolution = _arenaState.value?.lastEvolutionResult

        val lockedRealmId = overrideBoss?.preferredRealmId ?: _selectedRealmId.value
        val chosenRealm = if (lockedRealmId != null) {
            battlefieldRealms.find { it.id == lockedRealmId } ?: battlefieldRealms.first()
        } else {
            battlefieldRealms[(matchNum - 1) % battlefieldRealms.size]
        }

        val initialObstacles = chosenRealm.obstacles.map {
            ArenaObstacle(it.x, it.y, it.radius, it.label)
        }
        val initialHazards = chosenRealm.hazards.mapIndexed { idx, spec ->
            ArenaActiveHazard(
                id = nextEntityId++,
                type = spec.type,
                label = spec.label,
                x = spec.x,
                y = spec.y,
                radius = spec.radius,
                targetX = spec.targetX,
                targetY = spec.targetY,
                pulseTicks = idx * 12
            )
        }

        val blueDomainSkill = blueSpirit.divineSkills.find { it.type == "法则灵域" } ?: blueSpirit.divineSkills.last()
        val redUltSkill = redSpirit.divineSkills.find { it.type == "本命绝技" } ?: redSpirit.divineSkills.first()
        val redDisplayName = overrideBoss?.bossName ?: redSpirit.name

        _arenaState.value = ArenaMatchState(
            matchNumber = matchNum,
            battlefieldRealm = chosenRealm,
            fighterBlue = ArenaFighter(
                spirit = blueSpirit,
                doctrine = blueDoc,
                isBlueSide = true,
                x = 180f,
                y = 310f + Random.nextFloat() * 80f - 40f,
                hp = blueMaxHp,
                maxHp = blueMaxHp,
                shield = blueOpeningShield,
                facingAngleRad = 0f,
                currentIntent = if (_isManualPossessionMode.value) "元神附体·玩家亲控" else "载入「${blueDoc.doctrineTitle}」v${blueDoc.generation}",
                domainCooldownTicks = 18,
                movementCooldownTicks = 12,
                equippedRelic = blueRelic,
                relicForgeLevel = blueRelicLv
            ),
            fighterRed = ArenaFighter(
                spirit = redSpirit,
                doctrine = redDoc,
                isBlueSide = false,
                x = 820f,
                y = 310f + Random.nextFloat() * 80f - 40f,
                hp = redMaxHp,
                maxHp = redMaxHp,
                shield = redOpeningShield,
                facingAngleRad = PI.toFloat(),
                currentIntent = if (overrideBoss != null) "凶威·${overrideBoss.specialMechanic}" else "载入「${redDoc.doctrineTitle}」v${redDoc.generation}",
                domainCooldownTicks = 26,
                movementCooldownTicks = 15,
                equippedRelic = redRelic,
                relicForgeLevel = redRelicLv,
                isWorldBoss = overrideBoss != null,
                worldBossTitle = overrideBoss?.bossName
            ),
            domainZones = listOf(
                ArenaDomainZone(
                    id = nextEntityId++,
                    fromBlueSide = true,
                    skillName = blueDomainSkill.name,
                    sealGlyph = blueDomainSkill.sealGlyph,
                    element = blueSpirit.element,
                    x = 340f,
                    y = 310f,
                    radius = if (blueRelic?.effectType == RelicEffectType.DOMAIN_EXPANSION) 165f else 125f,
                    dpsPerTick = 4.6f,
                    ticksRemaining = 80,
                    maxTicks = 80
                )
            ),
            sealEffects = listOf(
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = chosenRealm.sealGlyph,
                    skillName = chosenRealm.name,
                    element = chosenRealm.primaryElement,
                    x = 500f,
                    y = 220f,
                    ticksRemaining = 34,
                    maxTicks = 34
                ),
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = blueDomainSkill.sealGlyph,
                    skillName = blueDomainSkill.name,
                    element = blueSpirit.element,
                    x = 340f,
                    y = 260f,
                    ticksRemaining = 32,
                    maxTicks = 32
                ),
                ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = redUltSkill.sealGlyph,
                    skillName = redDisplayName,
                    element = redSpirit.element,
                    x = 760f,
                    y = 260f,
                    ticksRemaining = 28,
                    maxTicks = 28
                )
            ),
            inkBlooms = listOf(
                ArenaInkBloom(
                    id = nextEntityId++,
                    element = chosenRealm.primaryElement,
                    x = 500f,
                    y = 310f,
                    maxRadius = 110f,
                    ticksRemaining = 24,
                    maxTicks = 24
                )
            ),
            obstacles = initialObstacles,
            hazards = initialHazards,
            combatFeed = listOf(
                if (overrideBoss != null) {
                    "👹 【山海凶兽劫·第 ${_bossRaidStage.value} 重】上古凶神【${overrideBoss.bossName}】降临【${chosenRealm.name}】（${overrideBoss.specialMechanic}）！"
                } else {
                    "⚡ 第 $matchNum 场演武于古战场【${chosenRealm.name}】开启（${chosenRealm.mechanismTitle}）：【${blueSpirit.name}】对决【$redDisplayName】"
                }
            ),
            lastEvolutionResult = previousEvolution
        )
    }

    fun triggerComboSkillInArena(combo: ElementalComboSkill) {
        val current = _arenaState.value ?: return
        val blue = current.fighterBlue
        val red = current.fighterRed
        val primaryElement = combo.elements.firstOrNull() ?: blue.spirit.element
        val secondaryElement = combo.elements.lastOrNull() ?: red.spirit.element

        val newProj = current.projectiles.toMutableList()
        val newZones = current.domainZones.toMutableList()
        val newSeals = current.sealEffects.toMutableList()
        val newBlooms = current.inkBlooms.toMutableList()
        val newFloating = current.floatingTexts.toMutableList()
        val newFeed = current.combatFeed.toMutableList()

        // Spawn a persistent Law Domain Zone at the center of the arena or on Red fighter
        val targetX = (blue.x + red.x) * 0.5f
        val targetY = (blue.y + red.y) * 0.5f
        newZones.add(
            ArenaDomainZone(
                id = nextEntityId++,
                fromBlueSide = true,
                skillName = combo.name,
                sealGlyph = combo.sealGlyph,
                element = primaryElement,
                x = targetX,
                y = targetY,
                radius = 155f,
                dpsPerTick = 7.5f,
                ticksRemaining = 110,
                maxTicks = 110
            )
        )

        // Spawn Cinnabar Seal-Script Mantra Stamp & Multi-Ring Ink Wash Blooms
        newSeals.add(
            ArenaSealEffect(
                id = nextEntityId++,
                sealGlyph = combo.sealGlyph,
                skillName = combo.name,
                element = primaryElement,
                x = targetX,
                y = (targetY - 45f).coerceAtLeast(70f),
                ticksRemaining = 40,
                maxTicks = 40
            )
        )
        newBlooms.add(
            ArenaInkBloom(
                id = nextEntityId++,
                element = primaryElement,
                x = targetX,
                y = targetY,
                maxRadius = 130f,
                ticksRemaining = 28,
                maxTicks = 28
            )
        )
        newBlooms.add(
            ArenaInkBloom(
                id = nextEntityId++,
                element = secondaryElement,
                x = red.x,
                y = red.y,
                maxRadius = 96f,
                ticksRemaining = 24,
                maxTicks = 24
            )
        )

        // Also fire multi-pattern combo projectiles from Blue toward Red
        val aimDx = red.x - blue.x
        val aimDy = red.y - blue.y
        val baseAngle = atan2(aimDy, aimDx)
        val spreadAngles = listOf(-0.28f, -0.14f, 0f, 0.14f, 0.28f)
        spreadAngles.forEachIndexed { idx, offsetRad ->
            val ang = baseAngle + offsetRad
            val elem = if (idx % 2 == 0) primaryElement else secondaryElement
            newProj.add(
                ArenaProjectile(
                    id = nextEntityId++,
                    fromBlueSide = true,
                    skillName = combo.name,
                    sealGlyph = combo.sealGlyph,
                    pattern = combo.pattern,
                    element = elem,
                    x = blue.x + cos(ang) * 30f,
                    y = blue.y + sin(ang) * 30f,
                    vx = cos(ang) * 13.5f,
                    vy = sin(ang) * 13.5f,
                    radius = 18f,
                    damage = 280f,
                    isUltimate = true
                )
            )
        }

        newFloating.add(
            ArenaFloatingText(
                id = nextEntityId++,
                x = targetX,
                y = targetY - 38f,
                text = "★羁绊合击·${combo.name}★",
                isSkill = true,
                ticksRemaining = 30
            )
        )
        newFeed.add(0, "☯️ 触发五行羁绊合击绝学【${combo.name}】(${combo.sealGlyph}字法印镇压全场)！")

        _arenaState.value = current.copy(
            projectiles = newProj,
            domainZones = newZones.takeLast(4),
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            floatingTexts = newFloating,
            combatFeed = newFeed.take(12)
        )
        showToast("已引动五行合击绝学：${combo.name}")
    }

    private fun startArenaSimulationLoop() {
        viewModelScope.launch {
            while (true) {
                delay(35L)
                val stats = _autopilotStats.value
                if (!stats.isEnabled) continue

                val steps = stats.speedMultiplier
                repeat(steps) {
                    stepArenaPhysicsAndAi()
                }
            }
        }
    }

    private suspend fun stepArenaPhysicsAndAi() {
        val current = _arenaState.value ?: return
        val realm = current.battlefieldRealm
        var blue = current.fighterBlue
        var red = current.fighterRed
        val obstacles = current.obstacles
        val newProjectiles = mutableListOf<ArenaProjectile>()
        val newFloating = current.floatingTexts.mapNotNull {
            if (it.ticksRemaining > 1) it.copy(y = it.y - 1.8f, ticksRemaining = it.ticksRemaining - 1) else null
        }.toMutableList()
        val newSeals = current.sealEffects.mapNotNull {
            if (it.ticksRemaining > 1) it.copy(y = it.y - 0.55f, ticksRemaining = it.ticksRemaining - 1) else null
        }.toMutableList()
        val newBlooms = current.inkBlooms.mapNotNull {
            if (it.ticksRemaining > 1) it.copy(ticksRemaining = it.ticksRemaining - 1) else null
        }.toMutableList()
        val newAfterimages = current.afterimages.mapNotNull {
            if (it.ticksRemaining > 1) it.copy(ticksRemaining = it.ticksRemaining - 1) else null
        }.toMutableList()
        val newDomains = mutableListOf<ArenaDomainZone>()
        val newHazards = mutableListOf<ArenaActiveHazard>()
        val feed = current.combatFeed.toMutableList()

        val dx = red.x - blue.x
        val dy = red.y - blue.y
        val distBetween = hypot(dx, dy).coerceAtLeast(1f)

        val blueStep = computeFighterAiTick(
            me = blue,
            foe = red,
            realm = realm,
            hazards = current.hazards,
            gravityInverted = current.gravityInverted,
            incomingProjectiles = current.projectiles.filter { !it.fromBlueSide },
            obstacles = obstacles
        )
        blue = blueStep.updatedFighter
        newProjectiles.addAll(blueStep.spawnedProjectiles)
        blueStep.spawnedDomain?.let { newDomains.add(it) }
        blueStep.spawnedSeal?.let { newSeals.add(it) }
        blueStep.spawnedBloom?.let { newBlooms.add(it) }
        newAfterimages.addAll(blueStep.spawnedAfterimages)
        blueStep.combatLog?.let { feed.add(0, it) }
        blueStep.floatingText?.let { newFloating.add(it) }

        val redStep = computeFighterAiTick(
            me = red,
            foe = blue,
            realm = realm,
            hazards = current.hazards,
            gravityInverted = current.gravityInverted,
            incomingProjectiles = current.projectiles.filter { it.fromBlueSide },
            obstacles = obstacles
        )
        red = redStep.updatedFighter
        newProjectiles.addAll(redStep.spawnedProjectiles)
        redStep.spawnedDomain?.let { newDomains.add(it) }
        redStep.spawnedSeal?.let { newSeals.add(it) }
        redStep.spawnedBloom?.let { newBlooms.add(it) }
        newAfterimages.addAll(redStep.spawnedAfterimages)
        redStep.combatLog?.let { feed.add(0, it) }
        redStep.floatingText?.let { newFloating.add(it) }

        // Process Battlefield Interactive Hazards & Environmental Mechanisms (秘境地形机关结算)
        for (hazard in current.hazards) {
            val nextPulse = hazard.pulseTicks + 1
            newHazards.add(hazard.copy(pulseTicks = nextPulse))

            when (hazard.type) {
                BattlefieldHazardType.SPIRIT_SPRING -> {
                    // Heal HP & recharge Mana for fighters inside the Spirit Spring
                    if (hypot(blue.x - hazard.x, blue.y - hazard.y) <= hazard.radius) {
                        blue = blue.copy(
                            hp = (blue.hp + 6.5f).coerceAtMost(blue.maxHp),
                            mana = (blue.mana + 1.4f).coerceAtMost(blue.maxMana),
                            currentIntent = "沐浴${hazard.label}回灵"
                        )
                        if (nextPulse % 25 == 0) {
                            newFloating.add(
                                ArenaFloatingText(
                                    id = nextEntityId++,
                                    x = blue.x,
                                    y = blue.y - 26f,
                                    text = "灵泉 +气血真元",
                                    isSkill = true,
                                    ticksRemaining = 16
                                )
                            )
                        }
                    }
                    if (hypot(red.x - hazard.x, red.y - hazard.y) <= hazard.radius) {
                        red = red.copy(
                            hp = (red.hp + 6.5f).coerceAtMost(red.maxHp),
                            mana = (red.mana + 1.4f).coerceAtMost(red.maxMana),
                            currentIntent = "沐浴${hazard.label}回灵"
                        )
                        if (nextPulse % 25 == 0) {
                            newFloating.add(
                                ArenaFloatingText(
                                    id = nextEntityId++,
                                    x = red.x,
                                    y = red.y - 26f,
                                    text = "灵泉 +气血真元",
                                    isSkill = true,
                                    ticksRemaining = 16
                                )
                            )
                        }
                    }
                }

                BattlefieldHazardType.ERUPTION_HAZARD -> {
                    // Periodic Magma / Thunder Eruption every 48 ticks
                    if (nextPulse % 48 == 0) {
                        val eruptElem = realm.primaryElement
                        newBlooms.add(
                            ArenaInkBloom(
                                id = nextEntityId++,
                                element = eruptElem,
                                x = hazard.x,
                                y = hazard.y,
                                maxRadius = hazard.radius * 1.25f,
                                ticksRemaining = 20,
                                maxTicks = 20
                            )
                        )
                        newSeals.add(
                            ArenaSealEffect(
                                id = nextEntityId++,
                                sealGlyph = hazard.type.sealGlyph,
                                skillName = hazard.label,
                                element = eruptElem,
                                x = hazard.x,
                                y = (hazard.y - 34f).coerceAtLeast(60f),
                                ticksRemaining = 24,
                                maxTicks = 24
                            )
                        )
                        if (hypot(blue.x - hazard.x, blue.y - hazard.y) <= hazard.radius + 18f) {
                            if (blue.spirit.element == eruptElem) {
                                blue = blue.copy(mana = (blue.mana + 30f).coerceAtMost(blue.maxMana))
                                newFloating.add(
                                    ArenaFloatingText(
                                        id = nextEntityId++,
                                        x = blue.x,
                                        y = blue.y - 28f,
                                        text = "汲取地脉 +30灵气",
                                        isSkill = true
                                    )
                                )
                            } else {
                                blue = blue.copy(hp = (blue.hp - 135f).coerceAtLeast(0f))
                                newFloating.add(
                                    ArenaFloatingText(
                                        id = nextEntityId++,
                                        x = blue.x,
                                        y = blue.y - 28f,
                                        text = "${hazard.label} -135",
                                        isCrit = true
                                    )
                                )
                            }
                        }
                        if (hypot(red.x - hazard.x, red.y - hazard.y) <= hazard.radius + 18f) {
                            if (red.spirit.element == eruptElem) {
                                red = red.copy(mana = (red.mana + 30f).coerceAtMost(red.maxMana))
                                newFloating.add(
                                    ArenaFloatingText(
                                        id = nextEntityId++,
                                        x = red.x,
                                        y = red.y - 28f,
                                        text = "汲取地脉 +30灵气",
                                        isSkill = true
                                    )
                                )
                            } else {
                                red = red.copy(hp = (red.hp - 135f).coerceAtLeast(0f))
                                newFloating.add(
                                    ArenaFloatingText(
                                        id = nextEntityId++,
                                        x = red.x,
                                        y = red.y - 28f,
                                        text = "${hazard.label} -135",
                                        isCrit = true
                                    )
                                )
                            }
                        }
                    }
                }

                BattlefieldHazardType.VORTEX_CURRENT -> {
                    // Pull or repel fighters inside or near the Vortex
                    val sign = if (current.gravityInverted) -1f else 1f
                    val pullPower = (realm.gravityPullStrength.coerceAtLeast(0.75f)) * 1.45f * sign
                    val bDist = hypot(hazard.x - blue.x, hazard.y - blue.y).coerceAtLeast(1f)
                    if (bDist <= hazard.radius * 1.85f) {
                        val resist = if (blue.spirit.element == SpiritElement.EARTH || blue.spirit.element == SpiritElement.WATER) 0.5f else 1.0f
                        val bx = (blue.x + ((hazard.x - blue.x) / bDist) * pullPower * resist).coerceIn(55f, 945f)
                        val by = (blue.y + ((hazard.y - blue.y) / bDist) * pullPower * resist).coerceIn(55f, 565f)
                        blue = blue.copy(x = bx, y = by)
                        if (blue.spirit.element == SpiritElement.WATER && bDist <= hazard.radius) {
                            blue = blue.copy(hp = (blue.hp + 3.2f).coerceAtMost(blue.maxHp))
                        }
                    }
                    val rDist = hypot(hazard.x - red.x, hazard.y - red.y).coerceAtLeast(1f)
                    if (rDist <= hazard.radius * 1.85f) {
                        val resist = if (red.spirit.element == SpiritElement.EARTH || red.spirit.element == SpiritElement.WATER) 0.5f else 1.0f
                        val rx = (red.x + ((hazard.x - red.x) / rDist) * pullPower * resist).coerceIn(55f, 945f)
                        val ry = (red.y + ((hazard.y - red.y) / rDist) * pullPower * resist).coerceIn(55f, 565f)
                        red = red.copy(x = rx, y = ry)
                        if (red.spirit.element == SpiritElement.WATER && rDist <= hazard.radius) {
                            red = red.copy(hp = (red.hp + 3.2f).coerceAtMost(red.maxHp))
                        }
                    }
                }

                BattlefieldHazardType.PORTAL_GATE -> {
                    // Teleport fighters stepping into the Portal Gate when portalCooldownTicks == 0
                    if (blue.portalCooldownTicks == 0 && hypot(blue.x - hazard.x, blue.y - hazard.y) <= hazard.radius * 0.85f) {
                        newAfterimages.add(
                            ArenaAfterimage(
                                id = nextEntityId++,
                                spirit = blue.spirit,
                                element = blue.spirit.element,
                                x = blue.x,
                                y = blue.y,
                                isMutated = blue.doctrine.generation >= 4,
                                ticksRemaining = 18,
                                maxTicks = 18
                            )
                        )
                        blue = blue.copy(
                            x = hazard.targetX,
                            y = hazard.targetY,
                            portalCooldownTicks = 65,
                            currentIntent = "太虚阵门折跃奇袭!"
                        )
                        newSeals.add(
                            ArenaSealEffect(
                                id = nextEntityId++,
                                sealGlyph = "門",
                                skillName = hazard.label,
                                element = SpiritElement.WOOD,
                                x = hazard.targetX,
                                y = (hazard.targetY - 34f).coerceAtLeast(60f),
                                ticksRemaining = 24,
                                maxTicks = 24
                            )
                        )
                        feed.add(0, "⛩️ 【${blue.spirit.name}】踏入${hazard.label}，瞬间折跃至敌侧发动奇袭！")
                    }
                    if (red.portalCooldownTicks == 0 && hypot(red.x - hazard.x, red.y - hazard.y) <= hazard.radius * 0.85f) {
                        newAfterimages.add(
                            ArenaAfterimage(
                                id = nextEntityId++,
                                spirit = red.spirit,
                                element = red.spirit.element,
                                x = red.x,
                                y = red.y,
                                isMutated = red.doctrine.generation >= 4,
                                ticksRemaining = 18,
                                maxTicks = 18
                            )
                        )
                        red = red.copy(
                            x = hazard.targetX,
                            y = hazard.targetY,
                            portalCooldownTicks = 65,
                            currentIntent = "太虚阵门折跃奇袭!"
                        )
                        newSeals.add(
                            ArenaSealEffect(
                                id = nextEntityId++,
                                sealGlyph = "門",
                                skillName = hazard.label,
                                element = SpiritElement.WOOD,
                                x = hazard.targetX,
                                y = (hazard.targetY - 34f).coerceAtLeast(60f),
                                ticksRemaining = 24,
                                maxTicks = 24
                            )
                        )
                        feed.add(0, "⛩️ 【${red.spirit.name}】踏入${hazard.label}，瞬间折跃至敌侧发动奇袭！")
                    }
                }

                BattlefieldHazardType.THUNDER_CHAIN -> {
                    // Conductive Thunder Chain: periodic shock that supercharges Mana (+26)
                    if (nextPulse % 36 == 0) {
                        if (hypot(blue.x - hazard.x, blue.y - hazard.y) <= hazard.radius + 15f) {
                            blue = blue.copy(
                                hp = (blue.hp - 55f).coerceAtLeast(40f),
                                mana = (blue.mana + 28f).coerceAtMost(blue.maxMana)
                            )
                            newFloating.add(
                                ArenaFloatingText(
                                    id = nextEntityId++,
                                    x = blue.x,
                                    y = blue.y - 26f,
                                    text = "雷链灌顶 +28灵气",
                                    isSkill = true
                                )
                            )
                        }
                        if (hypot(red.x - hazard.x, red.y - hazard.y) <= hazard.radius + 15f) {
                            red = red.copy(
                                hp = (red.hp - 55f).coerceAtLeast(40f),
                                mana = (red.mana + 28f).coerceAtMost(red.maxMana)
                            )
                            newFloating.add(
                                ArenaFloatingText(
                                    id = nextEntityId++,
                                    x = red.x,
                                    y = red.y - 26f,
                                    text = "雷链灌顶 +28灵气",
                                    isSkill = true
                                )
                            )
                        }
                    }
                }
            }
        }

        // Process active persistent Law Domain Fields (法则灵域)
        for (zone in current.domainZones) {
            if (zone.ticksRemaining <= 1) continue
            val target = if (zone.fromBlueSide) red else blue
            val caster = if (zone.fromBlueSide) blue else red
            val distToTarget = hypot(target.x - zone.x, target.y - zone.y)
            val distToCaster = hypot(caster.x - zone.x, caster.y - zone.y)

            if (distToTarget <= zone.radius) {
                val dmg = zone.dpsPerTick
                if (zone.fromBlueSide) {
                    red = red.copy(hp = (red.hp - dmg).coerceAtLeast(0f))
                } else {
                    blue = blue.copy(hp = (blue.hp - dmg).coerceAtLeast(0f))
                }
                if (zone.ticksRemaining % 18 == 0) {
                    newFloating.add(
                        ArenaFloatingText(
                            id = nextEntityId++,
                            x = target.x + Random.nextFloat() * 18f - 9f,
                            y = target.y - 22f,
                            text = "灵域 -${(dmg * 12).roundToInt()}",
                            isSkill = true,
                            ticksRemaining = 15
                        )
                    )
                }
            }
            if (distToCaster <= zone.radius) {
                val heal = zone.dpsPerTick * 0.42f
                if (zone.fromBlueSide) {
                    blue = blue.copy(hp = (blue.hp + heal).coerceAtMost(blue.maxHp))
                } else {
                    red = red.copy(hp = (red.hp + heal).coerceAtMost(red.maxHp))
                }
            }
            newDomains.add(zone.copy(ticksRemaining = zone.ticksRemaining - 1))
        }

        // Process Projectiles & Multi-Pattern Trajectories (including Vortex gravity curving)
        for (proj in current.projectiles) {
            val target = if (proj.fromBlueSide) red else blue

            var curVx = proj.vx
            var curVy = proj.vy
            if (proj.pattern == SkillTrajectoryPattern.HOMING_ORB) {
                val speed = hypot(curVx, curVy).coerceAtLeast(6f)
                val toTx = target.x - proj.x
                val toTy = target.y - proj.y
                val toDist = hypot(toTx, toTy).coerceAtLeast(1f)
                val desiredVx = (toTx / toDist) * speed
                val desiredVy = (toTy / toDist) * speed
                curVx = curVx * 0.88f + desiredVx * 0.12f
                curVy = curVy * 0.88f + desiredVy * 0.12f
            } else if (realm.gravityPullStrength > 0.1f) {
                // Battlefield vortex subtly curves non-piercing projectile trajectories
                val sign = if (current.gravityInverted) -1f else 1f
                val gDx = 500f - proj.x
                val gDy = 310f - proj.y
                val gDist = hypot(gDx, gDy).coerceAtLeast(1f)
                curVx += (gDx / gDist) * 0.25f * sign
                curVy += (gDy / gDist) * 0.25f * sign
            }

            val nx = proj.x + curVx
            val ny = proj.y + curVy

            if (nx < 20f || nx > 980f || ny < 20f || ny > 600f) continue

            // Piercing Lance ignores obstacles; other projectiles collide with sacred pillars
            val hitObstacle = proj.pattern != SkillTrajectoryPattern.PIERCING_LANCE &&
                    obstacles.any { obs -> hypot(nx - obs.x, ny - obs.y) < (obs.radius + proj.radius * 0.55f) }
            if (hitObstacle) {
                newBlooms.add(
                    ArenaInkBloom(
                        id = nextEntityId++,
                        element = proj.element,
                        x = nx,
                        y = ny,
                        maxRadius = 46f,
                        ticksRemaining = 14,
                        maxTicks = 14
                    )
                )
                newFloating.add(
                    ArenaFloatingText(
                        id = nextEntityId++,
                        x = nx,
                        y = ny,
                        text = "阵柱格挡",
                        ticksRemaining = 14
                    )
                )
                continue
            }

            val distToTarget = hypot(nx - target.x, ny - target.y)
            val hitRadius = 32f + proj.radius

            if (distToTarget <= hitRadius) {
                val targetSpeed = hypot(target.vx, target.vy)
                val grazeChance = (target.doctrine.dodgeSensitivity * 0.16f) + (targetSpeed / 90f) + realm.dodgeBonus
                if (Random.nextFloat() < grazeChance && !proj.isUltimate) {
                    newFloating.add(
                        ArenaFloatingText(
                            id = nextEntityId++,
                            x = target.x,
                            y = target.y - 25f,
                            text = if (realm.dodgeBonus > 0f) "幻雾闪避!" else "凌波闪避!",
                            isSkill = true
                        )
                    )
                    continue
                }

                val isCrit = Random.nextFloat() < (0.18f + (if (proj.isUltimate) 0.25f else 0f))
                val terrainAffinityMult = if (proj.element == realm.primaryElement || proj.element == realm.secondaryElement) 1.18f else 1.0f
                val rawDmg = proj.damage * terrainAffinityMult * (if (isCrit) 1.55f else 1.0f)
                val absorbedByShield = min(target.shield, rawDmg)
                val hpDamage = (rawDmg - absorbedByShield).coerceAtLeast(15f)

                if (proj.fromBlueSide) {
                    val leechHeal = if (blue.equippedRelic?.effectType == RelicEffectType.VAMPIRIC_LEECH) {
                        hpDamage * 0.24f
                    } else 0f
                    blue = blue.copy(
                        shotsHit = blue.shotsHit + 1,
                        hp = (blue.hp + leechHeal).coerceAtMost(blue.maxHp)
                    )
                    red = red.copy(
                        hp = (red.hp - hpDamage).coerceAtLeast(0f),
                        shield = (red.shield - absorbedByShield).coerceAtLeast(0f)
                    )
                } else {
                    val leechHeal = if (red.equippedRelic?.effectType == RelicEffectType.VAMPIRIC_LEECH) {
                        hpDamage * 0.22f
                    } else if (red.isWorldBoss) {
                        hpDamage * 0.14f
                    } else 0f
                    red = red.copy(
                        shotsHit = red.shotsHit + 1,
                        hp = (red.hp + leechHeal).coerceAtMost(red.maxHp)
                    )
                    blue = blue.copy(
                        hp = (blue.hp - hpDamage).coerceAtLeast(0f),
                        shield = (blue.shield - absorbedByShield).coerceAtLeast(0f)
                    )
                }

                // Check Nuwa Five-Color Stone Nirvana Rebirth (女娲五彩石·补天涅槃)
                if (blue.hp <= 0f && !blue.hasUsedNirvana && blue.equippedRelic?.effectType == RelicEffectType.NIRVANA_REBIRTH) {
                    val rebirthHp = blue.maxHp * 0.42f
                    val rebirthShield = blue.maxHp * 0.22f
                    blue = blue.copy(
                        hp = rebirthHp,
                        shield = rebirthShield,
                        hasUsedNirvana = true,
                        currentIntent = "五彩补天·涅槃重生!"
                    )
                    newFloating.add(
                        ArenaFloatingText(
                            id = nextEntityId++,
                            x = blue.x,
                            y = blue.y - 34f,
                            text = "★女娲五彩石·补天涅槃★",
                            isCrit = true,
                            isSkill = true
                        )
                    )
                    feed.add(0, "🌈 【${blue.spirit.name}】触发先天古宝【女娲五彩石】，于绝境中补天涅槃恢复 42% 气血！")
                }

                // Spawn Five-Element Ink Wash Bloom on hit, and Seal Stamp on Ultimate/Giant Seal/Crit hit
                newBlooms.add(
                    ArenaInkBloom(
                        id = nextEntityId++,
                        element = proj.element,
                        x = target.x,
                        y = target.y,
                        maxRadius = if (proj.isUltimate || proj.pattern == SkillTrajectoryPattern.GIANT_SEAL) 96f else 56f,
                        ticksRemaining = if (proj.isUltimate) 22 else 15,
                        maxTicks = if (proj.isUltimate) 22 else 15
                    )
                )
                if (proj.isUltimate || proj.pattern == SkillTrajectoryPattern.GIANT_SEAL || isCrit) {
                    newSeals.add(
                        ArenaSealEffect(
                            id = nextEntityId++,
                            sealGlyph = proj.sealGlyph,
                            skillName = proj.skillName,
                            element = proj.element,
                            x = target.x,
                            y = (target.y - 36f).coerceAtLeast(60f),
                            ticksRemaining = 26,
                            maxTicks = 26
                        )
                    )
                }

                newFloating.add(
                    ArenaFloatingText(
                        id = nextEntityId++,
                        x = target.x + Random.nextFloat() * 24f - 12f,
                        y = target.y - 28f,
                        text = "${if (isCrit) "暴击 " else "-"}${hpDamage.roundToInt()}",
                        isCrit = isCrit
                    )
                )
            } else {
                val updatedTrail = (proj.trail + Pair(proj.x, proj.y)).takeLast(7)
                newProjectiles.add(proj.copy(x = nx, y = ny, vx = curVx, vy = curVy, trail = updatedTrail))
            }
        }

        val nextTicks = current.elapsedTicks + 1
        val nextDistSum = current.distanceSampleSum + distBetween

        if (blue.hp <= 0f || red.hp <= 0f || nextTicks >= 850) {
            val blueWon = if (blue.hp <= 0f && red.hp <= 0f) {
                blue.shotsHit >= red.shotsHit
            } else {
                blue.hp >= red.hp
            }

            val winner = if (blueWon) blue else red
            val loser = if (blueWon) red else blue
            val avgDist = nextDistSum / nextTicks.coerceAtLeast(1)

            val telemetry = MatchTelemetry(
                winnerSpirit = winner.spirit,
                loserSpirit = loser.spirit,
                winnerRemainingHpRatio = (winner.hp / winner.maxHp).coerceIn(0.01f, 1f),
                winnerShotsFired = winner.shotsFired,
                winnerShotsHit = winner.shotsHit,
                loserShotsFired = loser.shotsFired,
                loserShotsHit = loser.shotsHit,
                durationSeconds = (nextTicks * 35 / 1000).coerceAtLeast(8),
                averageDistance = avgDist
            )

            recentMatchesBuffer.add(telemetry)
            if (recentMatchesBuffer.size > 8) {
                recentMatchesBuffer.removeAt(0)
            }

            val evolved = repository.recordMatchAndEvolve(
                winnerSpirit = winner.spirit,
                loserSpirit = loser.spirit,
                telemetry = telemetry
            )

            // 1. Settle Celestial Divination Stake (天机论道结算)
            val div = _divinationState.value
            if (div.betOnBlue != null && div.stakeAmount > 0) {
                val guessedRight = (div.betOnBlue == blueWon)
                if (guessedRight) {
                    val odds = if (div.betOnBlue) div.blueOdds else div.redOdds
                    val payout = (div.stakeAmount * odds).roundToInt()
                    _spiritStones.value += payout
                    _divinationState.update {
                        it.copy(
                            betOnBlue = null,
                            stakeAmount = 0,
                            lastResultBanner = "🎉 天机应验！【${winner.worldBossTitle ?: winner.spirit.name}】获胜，赢得 $payout 灵石！"
                        )
                    }
                } else {
                    val consolation = (div.stakeAmount * 0.25f).roundToInt()
                    _spiritStones.value += consolation
                    _divinationState.update {
                        it.copy(
                            betOnBlue = null,
                            stakeAmount = 0,
                            lastResultBanner = "☯️ 天机莫测，本局由【${winner.worldBossTitle ?: winner.spirit.name}】胜出，返还 $consolation 灵石抚恤"
                        )
                    }
                }
            }

            // 2. Settle World Boss Raid Bounty (山海凶兽劫讨伐结算)
            val activeBoss = _activeWorldBoss.value
            if (activeBoss != null && blueWon) {
                val bounty = activeBoss.rewardStones + _bossRaidStage.value * 80
                _spiritStones.value += bounty
                val curRelicLv = _unlockedRelics.value[activeBoss.rewardRelicId] ?: 0
                val nextRelicLv = (curRelicLv + 1).coerceAtMost(10)
                _unlockedRelics.value = _unlockedRelics.value + (activeBoss.rewardRelicId to nextRelicLv)
                _bossRaidStage.value += 1
                val rewardRelicName = ancientRelics.find { it.id == activeBoss.rewardRelicId }?.name ?: "先天古宝"
                showToast("🏆 讨伐【${activeBoss.bossName}】大捷！斩获 $bounty 灵石与古宝【$rewardRelicName +$nextRelicLv】！")
            }

            _spiritStones.value += 45
            val newMatchTotal = _autopilotStats.value.totalArenaMatches + 1
            _autopilotStats.update {
                it.copy(
                    totalArenaMatches = newMatchTotal,
                    latestActionTicker = "[演武进化] ${evolved.matchSummaryNarrative}"
                )
            }

            _arenaState.value = current.copy(
                fighterBlue = blue,
                fighterRed = red,
                lastEvolutionResult = evolved
            )

            // Periodically run the full Strategy Evolution Model every N matches
            val interval = _providerConfig.value.evolutionIntervalMatches.coerceAtLeast(1)
            if (newMatchTotal % interval == 0) {
                triggerPeriodicStrategyEvolution()
            }

            startNewArenaDuel(preferredBlueSpirit = if (_isManualPossessionMode.value) blue.spirit else null)
            return
        }

        _arenaState.value = current.copy(
            fighterBlue = blue,
            fighterRed = red,
            projectiles = newProjectiles,
            domainZones = newDomains.takeLast(4),
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            afterimages = newAfterimages.takeLast(10),
            floatingTexts = newFloating,
            hazards = newHazards,
            elapsedTicks = nextTicks,
            distanceSampleSum = nextDistSum,
            combatFeed = feed.take(12)
        )
    }

    private data class FighterTickResult(
        val updatedFighter: ArenaFighter,
        val spawnedProjectiles: List<ArenaProjectile> = emptyList(),
        val spawnedDomain: ArenaDomainZone? = null,
        val spawnedSeal: ArenaSealEffect? = null,
        val spawnedBloom: ArenaInkBloom? = null,
        val spawnedAfterimages: List<ArenaAfterimage> = emptyList(),
        val combatLog: String? = null,
        val floatingText: ArenaFloatingText? = null
    )

    private fun computeFighterAiTick(
        me: ArenaFighter,
        foe: ArenaFighter,
        realm: BattlefieldRealm,
        hazards: List<ArenaActiveHazard>,
        gravityInverted: Boolean,
        incomingProjectiles: List<ArenaProjectile>,
        obstacles: List<ArenaObstacle>
    ): FighterTickResult {
        val doc = me.doctrine
        val toFoeX = foe.x - me.x
        val toFoeY = foe.y - me.y
        val distToFoe = hypot(toFoeX, toFoeY).coerceAtLeast(1f)
        val dirX = toFoeX / distToFoe
        val dirY = toFoeY / distToFoe
        val angleToFoe = atan2(toFoeY, toFoeX)

        val moveSpeed = (3.6f + (me.spirit.baseSpd / 160f)).coerceIn(3.8f, 6.8f)

        var desiredVx: Float
        var desiredVy: Float
        var intentLabel = me.currentIntent

        val evadeRadius = 65f + doc.dodgeSensitivity * 85f
        val nearestProj = incomingProjectiles.minByOrNull { hypot(it.x - me.x, it.y - me.y) }
        val projDist = nearestProj?.let { hypot(it.x - me.x, it.y - me.y) } ?: 9999f

        val hpRatio = me.hp / me.maxHp
        val nearestSpring = hazards.filter { it.type == BattlefieldHazardType.SPIRIT_SPRING }
            .minByOrNull { hypot(it.x - me.x, it.y - me.y) }

        val manualPoint = if (me.isBlueSide && _isManualPossessionMode.value) manualTargetPoint else null

        if (manualPoint != null) {
            val mdx = manualPoint.first - me.x
            val mdy = manualPoint.second - me.y
            val mdist = hypot(mdx, mdy)
            if (mdist > 14f) {
                desiredVx = (mdx / mdist) * moveSpeed * 1.32f
                desiredVy = (mdy / mdist) * moveSpeed * 1.32f
                intentLabel = "元神御令行军"
            } else {
                desiredVx = 0f
                desiredVy = 0f
                intentLabel = "元神驻足凝神"
            }
        } else if (nearestProj != null && projDist < evadeRadius) {
            val pSpeed = hypot(nearestProj.vx, nearestProj.vy).coerceAtLeast(1f)
            val perpX = -nearestProj.vy / pSpeed
            val perpY = nearestProj.vx / pSpeed
            val side = if ((me.x - nearestProj.x) * perpX + (me.y - nearestProj.y) * perpY >= 0f) 1f else -1f
            desiredVx = perpX * side * moveSpeed * 1.25f
            desiredVy = perpY * side * moveSpeed * 1.25f
            intentLabel = "凌波规避弹道"
        } else if (hpRatio < 0.48f && nearestSpring != null && hypot(nearestSpring.x - me.x, nearestSpring.y - me.y) > 38f) {
            // Tactical Environment AI: seek nearest Spirit Spring when low HP!
            val sx = nearestSpring.x - me.x
            val sy = nearestSpring.y - me.y
            val sDist = hypot(sx, sy).coerceAtLeast(1f)
            desiredVx = (sx / sDist) * moveSpeed * 1.1f
            desiredVy = (sy / sDist) * moveSpeed * 1.1f
            intentLabel = "寻觅${nearestSpring.label}"
        } else {
            val idealRange = 135f + doc.preferredRange * 260f
            val rangeError = distToFoe - idealRange

            val radialFactor = when {
                rangeError > 45f -> 0.85f
                rangeError < -35f -> -0.80f * (0.4f + doc.kitingTendency * 0.6f)
                else -> 0.0f
            }

            val orbitSign = if (me.isBlueSide) 1f else -1f
            val tangentX = -dirY * orbitSign
            val tangentY = dirX * orbitSign
            val flankStrength = 0.35f + doc.flankAngleBias * 0.65f

            val rawVx = dirX * radialFactor + tangentX * flankStrength
            val rawVy = dirY * radialFactor + tangentY * flankStrength
            val norm = hypot(rawVx, rawVy).coerceAtLeast(0.01f)

            desiredVx = (rawVx / norm) * moveSpeed
            desiredVy = (rawVy / norm) * moveSpeed

            intentLabel = when {
                radialFactor < -0.25f -> "风筝后撤拉扯"
                radialFactor > 0.45f -> "突进逼近敌阵"
                else -> "侧翼环绕游走"
            }
        }

        // Apply environmental Ocean Current push (e.g. Guixu Abyssal Maelstrom)
        desiredVx += realm.ambientCurrentVx
        desiredVy += realm.ambientCurrentVy

        for (obs in obstacles) {
            val odx = me.x - obs.x
            val ody = me.y - obs.y
            val odist = hypot(odx, ody).coerceAtLeast(1f)
            if (odist < obs.radius + 48f) {
                val push = (obs.radius + 48f - odist) / 20f
                desiredVx += (odx / odist) * push * moveSpeed
                desiredVy += (ody / odist) * push * moveSpeed
            }
        }

        var nx = (me.x + desiredVx).coerceIn(55f, 945f)
        var ny = (me.y + desiredVy).coerceIn(55f, 565f)

        val manaHarmonyBonus = if (me.equippedRelic?.effectType == RelicEffectType.MANA_HARMONY) 1.38f else 1.0f
        var nextMana = (me.mana + 1.25f * realm.manaRegenMultiplier * manaHarmonyBonus).coerceAtMost(me.maxMana)
        var nextShield = (me.shield * 0.992f).coerceAtLeast(0f)
        var nextCanShield = me.canCastShield
        var floating: ArenaFloatingText? = null
        var logMsg: String? = null
        var spawnedDomain: ArenaDomainZone? = null
        var spawnedSeal: ArenaSealEffect? = null
        var spawnedBloom: ArenaInkBloom? = null
        val spawnedAfterimages = mutableListOf<ArenaAfterimage>()

        val shieldThreshold = 0.22f + doc.survivalPriority * 0.33f
        if (nextCanShield && hpRatio <= shieldThreshold) {
            nextShield = me.maxHp * 0.26f
            nextCanShield = false
            intentLabel = "激发护体仙罡!"
            floating = ArenaFloatingText(
                id = nextEntityId++,
                x = nx,
                y = ny - 32f,
                text = "+护体仙盾 ${nextShield.roundToInt()}",
                isSkill = true
            )
            logMsg = "🛡️ 【${me.spirit.name}】残血触发灵识护盾，展开 ${nextShield.roundToInt()} 点真元壁障！"
        }

        var nextFireCooldown = (me.fireCooldownTicks - 1).coerceAtLeast(0)
        var nextDomainCooldown = (me.domainCooldownTicks - 1).coerceAtLeast(0)
        var nextMoveCooldown = (me.movementCooldownTicks - 1).coerceAtLeast(0)
        val nextPortalCooldown = (me.portalCooldownTicks - 1).coerceAtLeast(0)
        val spawnedProjs = mutableListOf<ArenaProjectile>()
        var nextShotsFired = me.shotsFired
        val isMutated = doc.generation >= 4

        // 1. Check Law Domain Field (法则灵域) deployment
        val domainSkill = me.spirit.divineSkills.find { it.type == "法则灵域" || it.pattern == SkillTrajectoryPattern.DOMAIN_FIELD }
        if (domainSkill != null && nextDomainCooldown == 0 && nextMana >= 36f) {
            val zoneX = (nx * 0.35f + foe.x * 0.65f).coerceIn(140f, 860f)
            val zoneY = (ny * 0.35f + foe.y * 0.65f).coerceIn(110f, 510f)
            spawnedDomain = ArenaDomainZone(
                id = nextEntityId++,
                fromBlueSide = me.isBlueSide,
                skillName = domainSkill.name,
                sealGlyph = domainSkill.sealGlyph,
                element = me.spirit.element,
                x = zoneX,
                y = zoneY,
                radius = 132f,
                dpsPerTick = (3.8f + me.spirit.baseSpiritualPower / 150f),
                ticksRemaining = 92,
                maxTicks = 92
            )
            spawnedSeal = ArenaSealEffect(
                id = nextEntityId++,
                sealGlyph = domainSkill.sealGlyph,
                skillName = domainSkill.name,
                element = me.spirit.element,
                x = zoneX,
                y = (zoneY - 40f).coerceAtLeast(65f),
                ticksRemaining = 34,
                maxTicks = 34
            )
            spawnedBloom = ArenaInkBloom(
                id = nextEntityId++,
                element = me.spirit.element,
                x = zoneX,
                y = zoneY,
                maxRadius = 110f,
                ticksRemaining = 24,
                maxTicks = 24
            )
            nextDomainCooldown = 105
            nextMana = (nextMana - 32f).coerceAtLeast(0f)
            intentLabel = "展开灵域·${domainSkill.name}"
            logMsg = "☯️ 【${me.spirit.name}】祭出古篆「${domainSkill.sealGlyph}」字法印，展开法则灵域「${domainSkill.name}」！"
        }

        // 2. Check Blink Teleport (踏虚瞬移) or Savage Charge (裂地冲锋)
        val moveSkill = me.spirit.divineSkills.find {
            it.pattern == SkillTrajectoryPattern.BLINK_STEP || it.pattern == SkillTrajectoryPattern.SAVAGE_CHARGE
        }
        if ( nextMoveCooldown == 0 && (moveSkill != null || projDist < 55f || distToFoe > 390f) ) {
            val isCharge = moveSkill?.pattern == SkillTrajectoryPattern.SAVAGE_CHARGE || distToFoe > 360f
            val stepCount = 3
            val jumpX: Float
            val jumpY: Float
            if (isCharge) {
                jumpX = (nx + dirX * 125f).coerceIn(65f, 935f)
                jumpY = (ny + dirY * 125f).coerceIn(65f, 555f)
            } else {
                val sideSign = if (Random.nextBoolean()) 1f else -1f
                jumpX = (nx - dirY * sideSign * 115f + dirX * 45f).coerceIn(65f, 935f)
                jumpY = (ny + dirX * sideSign * 115f + dirY * 45f).coerceIn(65f, 555f)
            }
            for (s in 0 until stepCount) {
                val frac = s.toFloat() / stepCount
                spawnedAfterimages.add(
                    ArenaAfterimage(
                        id = nextEntityId++,
                        spirit = me.spirit,
                        element = me.spirit.element,
                        x = nx + (jumpX - nx) * frac,
                        y = ny + (jumpY - ny) * frac,
                        isMutated = isMutated,
                        ticksRemaining = 14 + s * 2,
                        maxTicks = 18
                    )
                )
            }
            nx = jumpX
            ny = jumpY
            nextMoveCooldown = 52
            val moveTitle = moveSkill?.name ?: if (isCharge) "裂地冲锋" else "踏虚瞬移"
            val moveGlyph = moveSkill?.sealGlyph ?: if (isCharge) "衝" else "虛"
            intentLabel = "身法·$moveTitle"
            if (spawnedSeal == null) {
                spawnedSeal = ArenaSealEffect(
                    id = nextEntityId++,
                    sealGlyph = moveGlyph,
                    skillName = moveTitle,
                    element = me.spirit.element,
                    x = nx,
                    y = (ny - 36f).coerceAtLeast(60f),
                    ticksRemaining = 24,
                    maxTicks = 24
                )
            }
            if (spawnedBloom == null) {
                spawnedBloom = ArenaInkBloom(
                    id = nextEntityId++,
                    element = me.spirit.element,
                    x = nx,
                    y = ny,
                    maxRadius = 68f,
                    ticksRemaining = 18,
                    maxTicks = 18
                )
            }
        }

        // 3. Multi-Pattern Projectile Attack (扇形散射 / 追踪灵弹 / 贯日穿刺 / 巨印镇压 / 灵诀飞弹)
        val manaTrigger = 88f - (doc.skillBurstBias * 42f)
        if (nextFireCooldown == 0 && nextMana >= 24f) {
            val isUltimate = nextMana >= manaTrigger
            val activeSkills = me.spirit.divineSkills.filter {
                it.type == "主动神通" || it.type == "本命绝技"
            }.ifEmpty { me.spirit.divineSkills }

            val chosenSkill = if (isUltimate) {
                activeSkills.lastOrNull() ?: me.spirit.divineSkills.first()
            } else {
                activeSkills.first()
            }

            val pattern = chosenSkill.pattern
            val baseSpeed = when (pattern) {
                SkillTrajectoryPattern.PIERCING_LANCE -> 15.5f
                SkillTrajectoryPattern.GIANT_SEAL -> 9.2f
                SkillTrajectoryPattern.HOMING_ORB -> 10.2f
                else -> if (isUltimate) 13.2f else 10.8f
            }

            val timeToHit = (distToFoe / baseSpeed).coerceAtMost(28f)
            val predictedX = foe.x + foe.vx * timeToHit * (0.45f + doc.flankAngleBias * 0.5f)
            val predictedY = foe.y + foe.vy * timeToHit * (0.45f + doc.flankAngleBias * 0.5f)
            val aimDx = predictedX - nx
            val aimDy = predictedY - ny
            val aimAngle = atan2(aimDy, aimDx)

            val relicAtkMult = 1f + (me.equippedRelic?.bonusAtkPct ?: 0f) * (1f + (me.relicForgeLevel - 1) * 0.15f)
            val bossAtkMult = if (me.isWorldBoss) 1.25f else 1.0f
            val baseDmg = (me.spirit.baseAtk * 0.42f + me.spirit.baseSpiritualPower * 0.48f) *
                    (if (isUltimate) 1.48f else 0.92f) * relicAtkMult * bossAtkMult

            when (pattern) {
                SkillTrajectoryPattern.FAN_SCATTER -> {
                    val angles = if (isUltimate) {
                        listOf(-0.30f, -0.15f, 0f, 0.15f, 0.30f)
                    } else {
                        listOf(-0.20f, 0f, 0.20f)
                    }
                    for (offset in angles) {
                        val a = aimAngle + offset
                        spawnedProjs.add(
                            ArenaProjectile(
                                id = nextEntityId++,
                                fromBlueSide = me.isBlueSide,
                                skillName = chosenSkill.name,
                                sealGlyph = chosenSkill.sealGlyph,
                                pattern = SkillTrajectoryPattern.FAN_SCATTER,
                                element = me.spirit.element,
                                x = nx + cos(a) * 28f,
                                y = ny + sin(a) * 28f,
                                vx = cos(a) * baseSpeed,
                                vy = sin(a) * baseSpeed,
                                radius = if (isUltimate) 14f else 11f,
                                damage = baseDmg * 0.62f,
                                isUltimate = isUltimate
                            )
                        )
                    }
                }
                SkillTrajectoryPattern.GIANT_SEAL -> {
                    spawnedProjs.add(
                        ArenaProjectile(
                            id = nextEntityId++,
                            fromBlueSide = me.isBlueSide,
                            skillName = chosenSkill.name,
                            sealGlyph = chosenSkill.sealGlyph,
                            pattern = SkillTrajectoryPattern.GIANT_SEAL,
                            element = me.spirit.element,
                            x = nx + cos(aimAngle) * 30f,
                            y = ny + sin(aimAngle) * 30f,
                            vx = cos(aimAngle) * baseSpeed,
                            vy = sin(aimAngle) * baseSpeed,
                            radius = 22f,
                            damage = baseDmg * 1.25f,
                            isUltimate = true
                        )
                    )
                }
                SkillTrajectoryPattern.PIERCING_LANCE -> {
                    spawnedProjs.add(
                        ArenaProjectile(
                            id = nextEntityId++,
                            fromBlueSide = me.isBlueSide,
                            skillName = chosenSkill.name,
                            sealGlyph = chosenSkill.sealGlyph,
                            pattern = SkillTrajectoryPattern.PIERCING_LANCE,
                            element = me.spirit.element,
                            x = nx + cos(aimAngle) * 30f,
                            y = ny + sin(aimAngle) * 30f,
                            vx = cos(aimAngle) * baseSpeed,
                            vy = sin(aimAngle) * baseSpeed,
                            radius = 15f,
                            damage = baseDmg * 1.15f,
                            isUltimate = isUltimate
                        )
                    )
                }
                else -> {
                    val effectivePattern = if (pattern == SkillTrajectoryPattern.HOMING_ORB) {
                        SkillTrajectoryPattern.HOMING_ORB
                    } else {
                        SkillTrajectoryPattern.SINGLE_BOLT
                    }
                    spawnedProjs.add(
                        ArenaProjectile(
                            id = nextEntityId++,
                            fromBlueSide = me.isBlueSide,
                            skillName = chosenSkill.name,
                            sealGlyph = chosenSkill.sealGlyph,
                            pattern = effectivePattern,
                            element = me.spirit.element,
                            x = nx + cos(aimAngle) * 28f,
                            y = ny + sin(aimAngle) * 28f,
                            vx = cos(aimAngle) * baseSpeed,
                            vy = sin(aimAngle) * baseSpeed,
                            radius = if (isUltimate) 18f else 13f,
                            damage = baseDmg,
                            isUltimate = isUltimate
                        )
                    )
                }
            }

            // Xuanyuan Sword Relic Effect: Extra Golden Piercing Sword Bolt (轩辕夏禹剑·皇道剑气)
            if (me.equippedRelic?.effectType == RelicEffectType.EXTRA_SWORD_BOLT) {
                spawnedProjs.add(
                    ArenaProjectile(
                        id = nextEntityId++,
                        fromBlueSide = me.isBlueSide,
                        skillName = "轩辕皇道剑气",
                        sealGlyph = "劍",
                        pattern = SkillTrajectoryPattern.PIERCING_LANCE,
                        element = SpiritElement.METAL,
                        x = nx + cos(aimAngle + 0.08f) * 30f,
                        y = ny + sin(aimAngle + 0.08f) * 30f,
                        vx = cos(aimAngle + 0.04f) * 15.2f,
                        vy = sin(aimAngle + 0.04f) * 15.2f,
                        radius = 14f,
                        damage = baseDmg * 0.52f,
                        isUltimate = false
                    )
                )
            }

            nextMana = (nextMana - (if (isUltimate) 44f else 24f)).coerceAtLeast(0f)
            nextFireCooldown = if (isUltimate) 22 else 14
            nextShotsFired += spawnedProjs.size
            intentLabel = "${chosenSkill.pattern.label}·${chosenSkill.name}"

            if (isUltimate) {
                if (spawnedSeal == null) {
                    spawnedSeal = ArenaSealEffect(
                        id = nextEntityId++,
                        sealGlyph = chosenSkill.sealGlyph,
                        skillName = chosenSkill.name,
                        element = me.spirit.element,
                        x = nx,
                        y = (ny - 38f).coerceAtLeast(60f),
                        ticksRemaining = 28,
                        maxTicks = 28
                    )
                }
                floating = ArenaFloatingText(
                    id = nextEntityId++,
                    x = nx,
                    y = ny - 34f,
                    text = "★${chosenSkill.name}★",
                    isSkill = true
                )
                logMsg = "🔥 【${me.spirit.name}】凝练古篆「${chosenSkill.sealGlyph}」字真言，释放${chosenSkill.pattern.label}绝技「${chosenSkill.name}」！"
            }
        }

        return FighterTickResult(
            updatedFighter = me.copy(
                x = nx,
                y = ny,
                vx = desiredVx,
                vy = desiredVy,
                mana = nextMana,
                shield = nextShield,
                canCastShield = nextCanShield,
                facingAngleRad = angleToFoe,
                currentIntent = intentLabel,
                shotsFired = nextShotsFired,
                fireCooldownTicks = nextFireCooldown,
                domainCooldownTicks = nextDomainCooldown,
                movementCooldownTicks = nextMoveCooldown,
                portalCooldownTicks = nextPortalCooldown
            ),
            spawnedProjectiles = spawnedProjs,
            spawnedDomain = spawnedDomain,
            spawnedSeal = spawnedSeal,
            spawnedBloom = spawnedBloom,
            spawnedAfterimages = spawnedAfterimages,
            combatLog = logMsg,
            floatingText = floating
        )
    }

    // =========================================================================
    // 2. FULL-SYSTEM WORLD AUTOPILOT DAEMON
    // =========================================================================

    private fun startWorldAutopilotDaemon() {
        viewModelScope.launch {
            var cycleStep = 0
            while (true) {
                val stats = _autopilotStats.value
                val waitMs = (4800L / stats.speedMultiplier.coerceAtLeast(1)).coerceAtLeast(1200L)
                delay(waitMs)

                if (!_autopilotStats.value.isEnabled) continue

                when (cycleStep % 3) {
                    0 -> runAutoExpeditionCycle()
                    1 -> runAutoCaptureCycle()
                    2 -> runAutoBreedingCycle()
                }
                cycleStep++
            }
        }
    }

    private suspend fun runAutoExpeditionCycle() {
        val now = System.currentTimeMillis()
        val pets = capturedPets.value
        if (pets.isEmpty()) return

        val finishedPets = pets.filter { it.activeExpeditionQuestId != null && it.expeditionFinishTimestamp <= now }
        for (pet in finishedPets) {
            val res = repository.finishExpedition(pet.id)
            if (res != null) {
                val (stones, elixir) = res
                _spiritStones.value += stones
                val msg = "【${pet.customNickname}】远游归来，自动收获 $stones 灵石与【$elixir】，等级升至 Lv.${pet.level + 1}！"
                repository.logAutonomousEvent("秘境远游", "远游自动领赏 · +$stones 灵石", msg)
                _autopilotStats.update {
                    it.copy(
                        totalAutoExpeditions = it.totalAutoExpeditions + 1,
                        latestActionTicker = "[秘境远游] $msg"
                    )
                }
                return
            }
        }

        val busyQuestIds = pets.mapNotNull { it.activeExpeditionQuestId }.toSet()
        val availableQuest = expeditions.firstOrNull { !busyQuestIds.contains(it.id) } ?: return
        val idlePets = pets.filter { it.activeExpeditionQuestId == null }
        if (idlePets.isEmpty()) return

        val bestPet = idlePets.maxByOrNull { pet ->
            val sp = allSpirits.find { it.id == pet.spiritId }
            val elemBonus = if (sp?.element == availableQuest.recommendedElement) 100 else 0
            elemBonus + pet.level * 5 + pet.potentialIV
        } ?: return

        val fastDuration = (availableQuest.durationSeconds / 3).coerceIn(20L, 45L)
        repository.startExpedition(bestPet.id, availableQuest.id, fastDuration)
        val msg = "自动派遣【${bestPet.customNickname}】前往「${availableQuest.title}」历练 (${fastDuration}秒)"
        repository.logAutonomousEvent("秘境远游", "自动派遣秘境历练", msg)
        _autopilotStats.update {
            it.copy(latestActionTicker = "[秘境远游] $msg")
        }
    }

    private suspend fun runAutoCaptureCycle() {
        val currentStones = _spiritStones.value
        if (currentStones < 180) return

        val capturedSet = capturedSpiritIds.value
        val celestialElem = _celestialState.value.elementAffinity

        val targetSpirit = allSpirits.firstOrNull { !capturedSet.contains(it.id) && it.element == celestialElem }
            ?: allSpirits.firstOrNull { !capturedSet.contains(it.id) }
            ?: allSpirits.filter { it.element == celestialElem }.randomOrNull()
            ?: allSpirits.random()

        val useMasterGourd = currentStones >= 420 && targetSpirit.rarity.stars >= 4
        val cost = if (useMasterGourd) 300 else 100
        _spiritStones.value = (currentStones - cost).coerceAtLeast(0)

        val (success, newPet) = repository.attemptCapture(
            spirit = targetSpirit,
            celestialTimeBonus = 0.35f,
            useMasterGourd = useMasterGourd
        )

        if (success && newPet != null) {
            val msg = "趁${_celestialState.value.shichen}${_celestialState.value.weather}，自动以${if (useMasterGourd) "九天锁灵阵" else "万象灵葫"}收服【${targetSpirit.name}】(潜能 ${newPet.potentialIV}%)"
            repository.logAutonomousEvent("天机收摄", "自动收服【${targetSpirit.name}】", msg)
            _autopilotStats.update {
                it.copy(
                    totalAutoCaptures = it.totalAutoCaptures + 1,
                    latestActionTicker = "[天机收摄] $msg"
                )
            }
        }
    }

    private suspend fun runAutoBreedingCycle() {
        val pets = capturedPets.value
        if (pets.size < 2) return

        val topParents = pets.sortedByDescending { it.potentialIV }.take(6).shuffled()
        val pAEntity = topParents.getOrNull(0) ?: return
        val pBEntity = topParents.getOrNull(1) ?: return

        val spiritA = allSpirits.find { it.id == pAEntity.spiritId } ?: return
        val spiritB = allSpirits.find { it.id == pBEntity.spiritId } ?: return

        _breedingParentA.value = spiritA
        _breedingParentB.value = spiritB

        val outcome = repository.simulateBreeding(spiritA, spiritB, _selectedElixir.value)
        _breedingOutcome.value = outcome

        val child = outcome.mutationOffspring ?: outcome.child
        val isUncaptured = !capturedSpiritIds.value.contains(child.id)
        if (outcome.isMutated || isUncaptured || pets.size < 16) {
            repository.attemptCapture(child, celestialTimeBonus = 0.99f, useMasterGourd = true)
        }

        val tag = if (outcome.isMutated) "⚡极品变异降世" else "血脉推演完成"
        val msg = "以【${spiritA.name}】与【${spiritB.name}】合炼，$tag 诞下【${child.name}】(潜能 ${outcome.ivScore}%，${outcome.resonanceTitle})"
        repository.logAutonomousEvent("造化育灵", "$tag · 诞下【${child.name}】", msg)
        _autopilotStats.update {
            it.copy(
                totalAutoBreeds = it.totalAutoBreeds + 1,
                latestActionTicker = "[造化育灵] $msg"
            )
        }
    }

    private fun startCelestialClock() {
        viewModelScope.launch {
            while (true) {
                _celestialState.value = celestialCycles[celestialCycleIndex % celestialCycles.size]
                celestialCycleIndex++
                delay(30000)
            }
        }
    }

    fun cycleCelestialWeather() {
        celestialCycleIndex = (celestialCycleIndex + 1) % celestialCycles.size
        val next = celestialCycles[celestialCycleIndex]
        _celestialState.value = next
        showToast("【天机流转】时辰已移至「${next.shichen} · ${next.weather}」，${next.bonusDescription}")
    }

    // =========================================================================
    // MANUAL USER ACTIONS
    // =========================================================================

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setElementFilter(element: SpiritElement?) {
        _selectedElementFilter.value = if (_selectedElementFilter.value == element) null else element
    }

    fun setRarityFilter(rarity: SpiritRarity?) {
        _selectedRarityFilter.value = if (_selectedRarityFilter.value == rarity) null else rarity
    }

    fun toggleShowOnlyCaptured() {
        _showOnlyCaptured.value = !_showOnlyCaptured.value
    }

    fun selectSpiritDetail(spirit: SpiritPet?) {
        _selectedSpiritDetail.value = spirit
        if (spirit == null) {
            _captureRitualState.value = null
        }
    }

    fun showToast(msg: String) {
        _snackMessage.value = msg
    }

    fun clearToast() {
        _snackMessage.value = null
    }

    fun captureSpirit(spirit: SpiritPet, useMasterGourd: Boolean = false) {
        viewModelScope.launch {
            val cost = if (useMasterGourd) 300 else 100
            if (_spiritStones.value < cost) {
                showToast("灵石不足！需要 $cost 灵石引动万象灵葫法阵。")
                return@launch
            }
            _spiritStones.value -= cost

            val isTimeMatched = spirit.element == _celestialState.value.elementAffinity
            val bonus = if (isTimeMatched) 0.25f else 0.10f

            val (success, pet) = repository.attemptCapture(spirit, celestialTimeBonus = bonus, useMasterGourd = useMasterGourd)
            if (success && pet != null) {
                showToast("【万象收摄】恭喜仙友！成功收服【${spirit.name}】！天道潜能评分：${pet.potentialIV}分！")
            } else {
                showToast("灵兽机敏逃遁！未能在灵葫合拢前锁入，获得补偿灵气微末。")
            }

            // Trigger 3-Stage Ink-Wash Vortex & Celestial Seal Ritual Animation
            val totalSteps = 16
            for (step in 1..totalSteps) {
                val prog = step / totalSteps.toFloat()
                val stageText = when {
                    prog < 0.45f -> "【第一重 · 墨龙聚渊】宣纸宿墨翻涌，漫天微缩灵气向阵眼坍缩..."
                    prog < 0.82f -> if (useMasterGourd) "【第二重 · 九天锁灵】八荒古篆金印旋转镇压，天象异动雷芒贯顶..."
                    else "【第二重 · 灵葫结印】万象灵葫祭起，水墨法阵锁拿真形..."
                    else -> if (success) "【第三重 · 乾坤定鼎】金芒破墨，成功缔结山海主仆灵契！"
                    else "【第三重 · 化雾遁走】灵兽挣脱墨涡残影，遁入山海云雾..."
                }
                _captureRitualState.value = CaptureRitualState(
                    spiritId = spirit.id,
                    spiritName = spirit.name,
                    useMasterGourd = useMasterGourd,
                    isRunning = step < totalSteps,
                    stageLabel = stageText,
                    progress = prog,
                    isSuccess = success,
                    potentialIV = pet?.potentialIV
                )
                delay(75)
            }
        }
    }

    fun toggleFavorite(pet: CapturedPetEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(pet)
        }
    }

    fun releasePet(id: Long) {
        viewModelScope.launch {
            repository.releasePet(id)
            _spiritStones.value += 120
            showToast("放归山林！灵兽化作清风归去，获得 120 灵石反哺。")
        }
    }

    fun updateNickname(id: Long, newName: String) {
        viewModelScope.launch {
            repository.updateNickname(id, newName)
            showToast("灵契赐名成功：$newName")
        }
    }

    fun openFormationSlotSelector(slot: Int) {
        _activeFormationSlotToAssign.value = slot
    }

    fun closeFormationSlotSelector() {
        _activeFormationSlotToAssign.value = null
    }

    fun assignPetToFormation(petId: Long, slot: Int) {
        viewModelScope.launch {
            repository.assignFormationSlot(petId, slot)
            closeFormationSlotSelector()
            showToast("成功布阵！灵宠已就位阵法【${getSlotName(slot)}】！")
        }
    }

    fun removePetFromFormation(petId: Long) {
        viewModelScope.launch {
            repository.removeFromFormation(petId)
            showToast("已撤下灵宠回到本堂备战。")
        }
    }

    fun getSlotName(slot: Int): String {
        return when (slot) {
            1 -> "前锋阵眼 (破煞)"
            2 -> "中坚阵枢 (定岳)"
            3 -> "灵枢阵台 (引灵)"
            4 -> "护法阵翼 (庇佑)"
            5 -> "神将天门 (诛仙)"
            else -> "备战"
        }
    }

    fun dispatchExpedition(petId: Long, questId: String, durationSeconds: Long) {
        viewModelScope.launch {
            repository.startExpedition(petId, questId, durationSeconds)
            showToast("灵宠已御风启程前往秘境历练！")
        }
    }

    fun claimExpedition(petId: Long) {
        viewModelScope.launch {
            val result = repository.finishExpedition(petId)
            if (result != null) {
                val (stones, elixir) = result
                _spiritStones.value += stones
                showToast("历练归来！获得 $stones 灵石与【$elixir】一颗！灵宠修为精进！")
            }
        }
    }

    fun setBreedingParentA(spirit: SpiritPet?) {
        _breedingParentA.value = spirit
    }

    fun setBreedingParentB(spirit: SpiritPet?) {
        _breedingParentB.value = spirit
    }

    fun setSelectedElixir(elixir: String) {
        _selectedElixir.value = elixir
    }

    fun runBreedingSimulation() {
        val parentA = _breedingParentA.value
        val parentB = _breedingParentB.value
        if (parentA == null || parentB == null) {
            showToast("请先选择阴阳两尊育灵亲代灵宠！")
            return
        }

        viewModelScope.launch {
            _isPeriodicEvolutionRunning.value = false
            _isBreedingInProgress.value = true
            delay(800)
            val outcome = repository.simulateBreeding(parentA, parentB, _selectedElixir.value)
            _breedingOutcome.value = outcome
            _isBreedingInProgress.value = false

            val childToEnroll = outcome.mutationOffspring ?: outcome.child
            repository.attemptCapture(childToEnroll, celestialTimeBonus = 0.99f)
            showToast(
                if (outcome.isMutated) "【大道共鸣 · 异化降世】催生极品变异仙兽【${childToEnroll.name}】！"
                else "育灵功成！诞下幼灵【${childToEnroll.name}】，已录入万灵谱！"
            )
        }
    }

    fun resetBreeding() {
        _breedingParentA.value = null
        _breedingParentB.value = null
        _breedingOutcome.value = null
    }
}
