package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.repository.*
import com.example.domain.arena.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class WanlingViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, SavedStateHandle())

    companion object {
        private const val KEY_CURRENT_TAB = "wanling_current_tab"
        private const val KEY_SEARCH_QUERY = "wanling_search_query"
        private const val KEY_ELEMENT_FILTER = "wanling_element_filter"
        private const val KEY_RARITY_FILTER = "wanling_rarity_filter"
        private const val KEY_SHOW_ONLY_CAPTURED = "wanling_show_only_captured"
        private const val KEY_SELECTED_REALM_ID = "wanling_selected_realm_id"
        private const val KEY_BREEDING_PARENT_A = "wanling_breeding_parent_a"
        private const val KEY_BREEDING_PARENT_B = "wanling_breeding_parent_b"
        private const val KEY_SELECTED_ELIXIR = "wanling_selected_elixir"
        private const val KEY_ACTIVE_FORMATION_SLOT = "wanling_active_formation_slot"
    }

    private val database: WanlingDatabase = WanlingDatabase.getDatabase(application)
    private val repository: WanlingRepository = WanlingRepository(database.capturedPetDao())
    private val prefsStore: WanlingPreferencesStore = WanlingPreferencesStore(application.applicationContext)
    private val arenaEngine: ArenaSimulationEngine = ArenaSimulationEngine()
    private val arenaMutationMutex = Mutex()
    private val persistenceMutex = Mutex()
    @Volatile
    private var isPersistenceHydrated = false

    val allSpirits: List<SpiritPet> = repository.allSpirits
    val elementalComboSkills: List<ElementalComboSkill> = DefaultSpiritsData.elementalComboSkills
    val battlefieldRealms: List<BattlefieldRealm> = DefaultSpiritsData.battlefieldRealms
    val ancientRelics: List<AncientRelic> = DefaultSpiritsData.ancientRelics
    val worldBosses: List<ShanHaiWorldBoss> = DefaultSpiritsData.worldBosses
    val expeditions: List<ExpeditionQuest> = repository.expeditions
    val firebaseAiNotice: String = repository.aiRepository.requiresFirebaseNotice

    private val initialTab: Int = (savedStateHandle.get<Int>(KEY_CURRENT_TAB) ?: 0).coerceIn(0, 5)

    // Lifecycle & Visibility gates (pauses high-frequency arena physics when off-tab or backgrounded)
    private val _isAppForeground = MutableStateFlow(true)
    private val _isArenaVisible = MutableStateFlow(initialTab == 0)

    private val _selectedRealmId = MutableStateFlow<String?>(
        savedStateHandle.get<String>(KEY_SELECTED_REALM_ID)
    ) // null = 每场随机轮换山海秘境
    val selectedRealmId: StateFlow<String?> = _selectedRealmId.asStateFlow()

    // 1. 「元神附体」手动微操模式状态
    private val _isManualPossessionMode = MutableStateFlow(false)
    val isManualPossessionMode: StateFlow<Boolean> = _isManualPossessionMode.asStateFlow()
    @Volatile
    private var manualTargetPoint: Pair<Float, Float>? = null

    // 2. 「山海凶兽劫」四凶世界 Boss 讨伐状态
    private val _bossRaidStage = MutableStateFlow(1)
    val bossRaidStage: StateFlow<Int> = _bossRaidStage.asStateFlow()
    private val _activeWorldBoss = MutableStateFlow<ShanHaiWorldBoss?>(null)
    val activeWorldBoss: StateFlow<ShanHaiWorldBoss?> = _activeWorldBoss.asStateFlow()

    // 3. 「天机论道」气运推演与倍律竞猜状态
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

    val formationSynergy: StateFlow<FormationSynergySummary> = formationPets.map { pets ->
        val spirits = pets.mapNotNull { pet -> DefaultSpiritsData.spiritById[pet.spiritId] }
        computeFormationSynergySummary(spirits)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FormationSynergySummary())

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

    // Navigation & UI States (backed by SavedStateHandle for process-death survival)
    private val _currentTab = MutableStateFlow(initialTab)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_SEARCH_QUERY) ?: "")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedElementFilter = MutableStateFlow(
        savedStateHandle.get<String>(KEY_ELEMENT_FILTER)?.let { name ->
            SpiritElement.entries.find { it.name == name }
        }
    )
    val selectedElementFilter: StateFlow<SpiritElement?> = _selectedElementFilter.asStateFlow()

    private val _selectedRarityFilter = MutableStateFlow(
        savedStateHandle.get<String>(KEY_RARITY_FILTER)?.let { name ->
            SpiritRarity.entries.find { it.name == name }
        }
    )
    val selectedRarityFilter: StateFlow<SpiritRarity?> = _selectedRarityFilter.asStateFlow()

    private val _showOnlyCaptured = MutableStateFlow(
        savedStateHandle.get<Boolean>(KEY_SHOW_ONLY_CAPTURED) ?: false
    )
    val showOnlyCaptured: StateFlow<Boolean> = _showOnlyCaptured.asStateFlow()

    private val _selectedSpiritDetail = MutableStateFlow<SpiritPet?>(null)
    val selectedSpiritDetail: StateFlow<SpiritPet?> = _selectedSpiritDetail.asStateFlow()

    // Breeding State (manual-only; persisted in SavedStateHandle; autopilot never overwrites user selection)
    private val _breedingParentA = MutableStateFlow<SpiritPet?>(
        savedStateHandle.get<String>(KEY_BREEDING_PARENT_A)?.let { DefaultSpiritsData.spiritById[it] }
    )
    val breedingParentA: StateFlow<SpiritPet?> = _breedingParentA.asStateFlow()

    private val _breedingParentB = MutableStateFlow<SpiritPet?>(
        savedStateHandle.get<String>(KEY_BREEDING_PARENT_B)?.let { DefaultSpiritsData.spiritById[it] }
    )
    val breedingParentB: StateFlow<SpiritPet?> = _breedingParentB.asStateFlow()

    private val _selectedElixir = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_ELIXIR) ?: "帝流浆"
    )
    val selectedElixir: StateFlow<String> = _selectedElixir.asStateFlow()

    private val _breedingOutcome = MutableStateFlow<BreedingOutcome?>(null)
    val breedingOutcome: StateFlow<BreedingOutcome?> = _breedingOutcome.asStateFlow()

    private val _isBreedingInProgress = MutableStateFlow(false)
    val isBreedingInProgress: StateFlow<Boolean> = _isBreedingInProgress.asStateFlow()

    // Formation Slot assignment popup
    private val _activeFormationSlotToAssign = MutableStateFlow<Int?>(
        savedStateHandle.get<Int>(KEY_ACTIVE_FORMATION_SLOT)
    )
    val activeFormationSlotToAssign: StateFlow<Int?> = _activeFormationSlotToAssign.asStateFlow()

    // User Spirit Stones & Subsidy Cooldown
    private val _spiritStones = MutableStateFlow(2400)
    val spiritStones: StateFlow<Int> = _spiritStones.asStateFlow()
    private var lastSubsidyClaimMs: Long = 0L

    // Notification Snackbar / Banner message
    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    // Dynamic Celestial Time (天道时辰 & 气候) — kept nested for API compatibility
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

    private val _autopilotStats = MutableStateFlow(AutopilotStats())
    val autopilotStats: StateFlow<AutopilotStats> = _autopilotStats.asStateFlow()

    private val _arenaState = MutableStateFlow<ArenaMatchState?>(null)
    val arenaState: StateFlow<ArenaMatchState?> = _arenaState.asStateFlow()

    private var requestedChallengerSpiritId: String? = null

    init {
        viewModelScope.launch {
            restorePersistedState()
            repository.ensureDoctrinesInitialized()
            seedInitialPetIfEmpty()
            startNewArenaDuel()
            triggerPeriodicStrategyEvolution(allowFormationOverride = _autopilotStats.value.autoFormationEnabled)
            startArenaSimulationLoop()
            startWorldAutopilotDaemon()
        }
        startCelestialClock()
    }

    private suspend fun restorePersistedState() {
        try {
            val snap = runCatching { prefsStore.loadSnapshot() }.getOrElse { PersistedGameSnapshot() }
            _spiritStones.value = snap.spiritStones
            _bossRaidStage.value = snap.bossRaidStage
            _unlockedRelics.value = snap.unlockedRelics
            _equippedRelicBySpirit.value = snap.equippedRelicBySpirit
            _providerConfig.value = snap.providerConfig
            periodicCycleCounter = snap.autopilotPrefs.totalPeriodicEvolutions
            _autopilotStats.update { current ->
                current.copy(
                    isEnabled = snap.autopilotPrefs.isEnabled,
                    speedMultiplier = snap.autopilotPrefs.speedMultiplier,
                    autoExpeditionEnabled = snap.autopilotPrefs.autoExpeditionEnabled,
                    autoCaptureEnabled = snap.autopilotPrefs.autoCaptureEnabled,
                    autoBreedingEnabled = snap.autopilotPrefs.autoBreedingEnabled,
                    autoFormationEnabled = snap.autopilotPrefs.autoFormationEnabled,
                    totalAutoCaptures = snap.autopilotPrefs.totalAutoCaptures,
                    totalAutoBreeds = snap.autopilotPrefs.totalAutoBreeds,
                    totalAutoExpeditions = snap.autopilotPrefs.totalAutoExpeditions,
                    totalArenaMatches = snap.autopilotPrefs.totalArenaMatches,
                    totalPeriodicEvolutions = snap.autopilotPrefs.totalPeriodicEvolutions
                )
            }
        } finally {
            isPersistenceHydrated = true
        }
    }

    private fun persistEconomyAsync() {
        if (!isPersistenceHydrated) return
        viewModelScope.launch(Dispatchers.IO) {
            persistenceMutex.withLock {
                val stones = _spiritStones.value
                val bossStage = _bossRaidStage.value
                val relics = _unlockedRelics.value
                val equipped = _equippedRelicBySpirit.value
                runCatching {
                    prefsStore.saveEconomyAndProgression(stones, bossStage, relics, equipped)
                }
            }
        }
    }

    private fun persistAutopilotAsync() {
        if (!isPersistenceHydrated) return
        viewModelScope.launch(Dispatchers.IO) {
            persistenceMutex.withLock {
                val s = _autopilotStats.value
                runCatching {
                    prefsStore.saveAutopilotPrefs(
                        PersistedAutopilotPrefs(
                            isEnabled = s.isEnabled,
                            speedMultiplier = s.speedMultiplier,
                            autoExpeditionEnabled = s.autoExpeditionEnabled,
                            autoCaptureEnabled = s.autoCaptureEnabled,
                            autoBreedingEnabled = s.autoBreedingEnabled,
                            autoFormationEnabled = s.autoFormationEnabled,
                            totalAutoCaptures = s.totalAutoCaptures,
                            totalAutoBreeds = s.totalAutoBreeds,
                            totalAutoExpeditions = s.totalAutoExpeditions,
                            totalArenaMatches = s.totalArenaMatches,
                            totalPeriodicEvolutions = s.totalPeriodicEvolutions
                        )
                    )
                }
            }
        }
    }

    private fun persistProviderConfigAsync() {
        if (!isPersistenceHydrated) return
        viewModelScope.launch(Dispatchers.IO) {
            persistenceMutex.withLock {
                val cfg = _providerConfig.value
                runCatching { prefsStore.saveProviderConfig(cfg) }
            }
        }
    }

    /**
     * Checks Room row count directly (eliminating the WhileSubscribed startup race)
     * and deterministically enrolls all 5 starter spirits (eliminating the 95% cap drop bug).
     */
    private suspend fun seedInitialPetIfEmpty() {
        if (repository.getCapturedPetCount() > 0) return

        val starterIds = listOf("yinglong", "zhuque", "baihu", "qingluan", "chiyanhu")
        val enrolledIds = mutableListOf<Long>()
        starterIds.forEach { id ->
            val spirit = DefaultSpiritsData.spiritById[id] ?: return@forEach
            val pet = repository.enrollGuaranteedPet(
                spirit = spirit,
                potentialIV = 86 + (enrolledIds.size * 2).coerceAtMost(12),
                level = 1,
                notes = "初始本命缔结于${spirit.realm}，身负${spirit.element.title}纯正灵气。"
            )
            enrolledIds.add(pet.id)
        }
        if (enrolledIds.isNotEmpty()) {
            // Atomically place the 5 starter spirits into the 5-slot formation on first launch
            enrolledIds.take(5).forEachIndexed { idx, petId ->
                repository.assignFormationSlot(petId, idx + 1)
            }
            repository.logAutonomousEvent(
                category = "天机收摄",
                title = "初始缔结五尊本命灵宠",
                detail = "天道自运行系统已自动收录【应龙神君】、【焚天朱雀】、【庚金白虎】、【青鸾仙鸟】与【赤焰赤狐】并就位天罡五极阵。"
            )
        }
    }

    // =========================================================================
    // LIFECYCLE & VISIBILITY GATES
    // =========================================================================

    fun setAppForeground(inForeground: Boolean) {
        _isAppForeground.value = inForeground
    }

    fun setArenaVisible(visible: Boolean) {
        _isArenaVisible.value = visible
    }

    // =========================================================================
    // UNIVERSAL AI PROVIDER CONFIGURATION & PERIODIC EVOLUTION
    // =========================================================================

    fun selectAiProvider(type: LlmProviderType) {
        _providerConfig.update { it.copy(providerType = type) }
        persistProviderConfigAsync()
        showToast("已切换策略演化接口至：${type.displayName}")
        triggerPeriodicStrategyEvolution(allowFormationOverride = _autopilotStats.value.autoFormationEnabled)
    }

    fun updateCustomApiSettings(endpointUrl: String, modelName: String, apiKey: String): Boolean {
        val candidateUrl = endpointUrl.trim().ifBlank { "https://api.openai.com/v1/chat/completions" }
        val error = validateCustomEndpointUrl(candidateUrl)
        if (error != null) {
            showToast("配置无效：$error")
            return false
        }
        val safeModel = modelName.trim().ifBlank { "gpt-4o-mini" }
        _providerConfig.update {
            it.copy(
                customEndpointUrl = candidateUrl,
                customModelName = safeModel,
                customApiKey = apiKey.trim()
            )
        }
        persistProviderConfigAsync()
        showToast("已加密保存通用 API 节点配置 ($safeModel)")
        return true
    }

    fun triggerPeriodicStrategyEvolution(allowFormationOverride: Boolean = _autopilotStats.value.autoFormationEnabled) {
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

                val capturedSnapshot = repository.capturedPets.first()
                val doctrinesSnapshot = repository.allDoctrines.first()

                val result = repository.executePeriodicStrategyEvolution(
                    cycleNumber = periodicCycleCounter,
                    recentMatches = sampleMatches,
                    capturedEntities = capturedSnapshot,
                    doctrinesList = doctrinesSnapshot,
                    config = _providerConfig.value,
                    applyFormationUpdates = allowFormationOverride
                )
                _latestPeriodicEvolution.value = result
                _autopilotStats.update {
                    it.copy(
                        totalPeriodicEvolutions = it.totalPeriodicEvolutions + 1,
                        latestActionTicker = "[周期策略演化 #$periodicCycleCounter] 激活「${result.synergyTitle}」，已调优技能权重${if (allowFormationOverride) "并重排五极阵" else ""}！"
                    )
                }
                persistAutopilotAsync()
            } finally {
                _isPeriodicEvolutionRunning.value = false
            }
        }
    }

    // =========================================================================
    // 1. ARENA SIMULATION LOOP & INTERACTIVE COMMANDS
    // =========================================================================

    fun toggleAutopilot() {
        val next = !_autopilotStats.value.isEnabled
        _autopilotStats.update {
            it.copy(
                isEnabled = next,
                latestActionTicker = if (next) "天道自运行已恢复 · 全系统自主演进中" else "天道自运行已暂停 · 等待御灵师检阅"
            )
        }
        persistAutopilotAsync()
    }

    fun toggleAutoExpedition() {
        _autopilotStats.update { it.copy(autoExpeditionEnabled = !it.autoExpeditionEnabled) }
        persistAutopilotAsync()
    }

    fun toggleAutoCapture() {
        _autopilotStats.update { it.copy(autoCaptureEnabled = !it.autoCaptureEnabled) }
        persistAutopilotAsync()
    }

    fun toggleAutoBreeding() {
        _autopilotStats.update { it.copy(autoBreedingEnabled = !it.autoBreedingEnabled) }
        persistAutopilotAsync()
    }

    fun toggleAutoFormation() {
        val next = !_autopilotStats.value.autoFormationEnabled
        _autopilotStats.update { it.copy(autoFormationEnabled = next) }
        persistAutopilotAsync()
        showToast(if (next) "已开启 AI 自动重排五极阵" else "已锁定手动五极阵（AI 仅调优技能权重）")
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
        persistAutopilotAsync()
    }

    private fun refundPendingDivinationStakeIfAny() {
        val div = _divinationState.value
        if (div.betOnBlue != null && div.stakeAmount > 0) {
            _spiritStones.update { it + div.stakeAmount }
            _divinationState.update {
                it.copy(
                    betOnBlue = null,
                    stakeAmount = 0,
                    lastResultBanner = "♻️ 中途切局已自动全额退还押注 ${div.stakeAmount} 灵石"
                )
            }
            persistEconomyAsync()
        }
    }

    fun triggerImmediateDuelWithSpirit(spirit: SpiritPet) {
        requestedChallengerSpiritId = spirit.id
        viewModelScope.launch {
            refundPendingDivinationStakeIfAny()
            startNewArenaDuel(preferredBlueSpirit = spirit)
            showToast("已指定【${spirit.name}】登台开启新一轮太虚沙盘对决！")
        }
    }

    fun forceNextArenaDuel() {
        viewModelScope.launch {
            refundPendingDivinationStakeIfAny()
            startNewArenaDuel()
        }
    }

    fun selectBattlefieldRealm(realmId: String?) {
        _selectedRealmId.value = realmId
        savedStateHandle[KEY_SELECTED_REALM_ID] = realmId
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                val chosenRealm = if (realmId != null) {
                    DefaultSpiritsData.realmById[realmId] ?: battlefieldRealms.first()
                } else {
                    battlefieldRealms.filter { it.id != current.battlefieldRealm.id }.randomOrNull() ?: battlefieldRealms.first()
                }
                _arenaState.value = arenaEngine.switchRealm(current, chosenRealm)
                showToast(if (realmId == null) "已开启每场随机轮换秘境（当前：${chosenRealm.name}）" else "已切换古战场秘境：${chosenRealm.name}")
            }
        }
    }

    fun triggerHeavenlyTribulationHazard() {
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                _arenaState.value = arenaEngine.triggerHeavenlyTribulation(current)
            }
            showToast("已降下九霄雷火天劫！")
        }
    }

    fun toggleGravityVortexInversion() {
        viewModelScope.launch {
            var inverted = false
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                val next = arenaEngine.toggleGravityVortex(current)
                inverted = next.gravityInverted
                _arenaState.value = next
            }
            showToast(if (inverted) "乾坤涡流已切换为：狂暴斥力推开" else "乾坤涡流已切换为：中心引力牵引")
        }
    }

    fun spawnImmortalSpiritSpring() {
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                _arenaState.value = arenaEngine.spawnSpiritSpring(current)
            }
            showToast("已在战圈中央开启帝流灵泉！")
        }
    }

    fun shiftSacredPillarsAndPortals() {
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                _arenaState.value = arenaEngine.shiftPillarsAndPortals(current)
            }
            showToast("已移星换斗重排阵柱并开启太虚折跃阵门！")
        }
    }

    fun triggerComboSkillInArena(combo: ElementalComboSkill) {
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                _arenaState.value = arenaEngine.triggerComboSkill(current, combo)
            }
            showToast("已引动五行合击绝学：${combo.name}")
        }
    }

    fun toggleManualPossessionMode() {
        val next = !_isManualPossessionMode.value
        _isManualPossessionMode.value = next
        manualTargetPoint = null
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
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
            }
            showToast(if (next) "已开启「元神附体」手动微操模式！" else "已恢复 AI 自动托管模式")
        }
    }

    fun manualTapArenaPosition(arenaX: Float, arenaY: Float) {
        if (!_isManualPossessionMode.value) _isManualPossessionMode.value = true
        val tx = arenaX.coerceIn(ArenaSimulationEngine.MIN_X, ArenaSimulationEngine.MAX_X)
        val ty = arenaY.coerceIn(ArenaSimulationEngine.MIN_Y, ArenaSimulationEngine.MAX_Y)
        manualTargetPoint = Pair(tx, ty)
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                val newFloating = current.floatingTexts + ArenaFloatingText(
                    id = arenaEngine.nextId(),
                    x = tx,
                    y = ty - 12f,
                    text = "✦ 御令行军",
                    isSkill = true,
                    ticksRemaining = 14
                )
                _arenaState.value = current.copy(
                    fighterBlue = current.fighterBlue.copy(currentIntent = "御令移步 (${tx.roundToInt()},${ty.roundToInt()})"),
                    floatingTexts = newFloating
                )
            }
        }
    }

    fun manualMoveBlueDirection(dx: Float, dy: Float) {
        if (!_isManualPossessionMode.value) _isManualPossessionMode.value = true
        val current = _arenaState.value ?: return
        val blue = current.fighterBlue
        val tx = (blue.x + dx * 125f).coerceIn(ArenaSimulationEngine.MIN_X, ArenaSimulationEngine.MAX_X)
        val ty = (blue.y + dy * 125f).coerceIn(ArenaSimulationEngine.MIN_Y, ArenaSimulationEngine.MAX_Y)
        manualTargetPoint = Pair(tx, ty)
        viewModelScope.launch {
            arenaMutationMutex.withLock {
                val latest = _arenaState.value ?: return@withLock
                _arenaState.value = latest.copy(fighterBlue = latest.fighterBlue.copy(currentIntent = "元神御风走位"))
            }
        }
    }

    fun manualCastBlueSkill(skillCategory: String) {
        viewModelScope.launch {
            var rejection: String? = null
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                val (updated, err) = arenaEngine.manualCastBlueSkill(current, skillCategory, manualTargetPoint)
                if (err != null) {
                    rejection = err
                } else {
                    if (skillCategory == "踏虚闪现") {
                        manualTargetPoint = Pair(updated.fighterBlue.x, updated.fighterBlue.y)
                    }
                    _arenaState.value = updated
                }
            }
            rejection?.let { showToast(it) }
        }
    }

    // =========================================================================
    // DIVINATION, RELICS, AND WORLD BOSSES
    // =========================================================================

    fun placeDivinationStake(betOnBlue: Boolean, amount: Int) {
        if (amount <= 0) {
            showToast("押注灵石必须大于 0！")
            return
        }
        val currentDiv = _divinationState.value
        val availableAfterRefund = _spiritStones.value + currentDiv.stakeAmount
        if (availableAfterRefund < amount) {
            showToast("灵石不足 $amount，可先领取「天道赐福」保底灵石！")
            return
        }
        _spiritStones.value = availableAfterRefund - amount
        persistEconomyAsync()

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
        val now = System.currentTimeMillis()
        val cooldownMs = 60_000L
        val elapsed = now - lastSubsidyClaimMs
        if (lastSubsidyClaimMs > 0L && elapsed < cooldownMs && _spiritStones.value >= 300) {
            val remainSec = ((cooldownMs - elapsed) / 1000L).coerceAtLeast(1L)
            showToast("天道赐福调息中，请 $remainSec 秒后再领（或灵石低于 300 时可紧急领取）")
            return
        }
        lastSubsidyClaimMs = now
        _spiritStones.update { it + 600 }
        persistEconomyAsync()
        showToast("✨ 天道赐福降临！已获赠 600 极品灵石！")
    }

    fun forgeOrUpgradeRelic(relic: AncientRelic) {
        val currentMap = _unlockedRelics.value
        val currentLv = currentMap[relic.id] ?: 0
        if (currentLv >= 10) {
            showToast("🏺 【${relic.name}】已祭炼至 +10 圆满之境，无需继续消耗灵石！")
            return
        }
        val cost = if (currentLv == 0) relic.forgeCost else (relic.forgeCost * 0.75f * (currentLv + 1)).roundToInt()
        if (_spiritStones.value < cost) {
            showToast("炼制【${relic.name}】需 $cost 灵石，当前灵石不足！")
            return
        }
        _spiritStones.update { it - cost }
        val nextLv = (currentLv + 1).coerceAtMost(10)
        _unlockedRelics.value = currentMap + (relic.id to nextLv)
        persistEconomyAsync()
        equipRelicOnCurrentBlue(relic)
        showToast("🏺 成功祭炼上古法宝【${relic.name}】至 +$nextLv 阶！")
    }

    fun equipRelicOnCurrentBlue(relic: AncientRelic) {
        val lv = _unlockedRelics.value[relic.id] ?: 0
        if (lv <= 0) {
            showToast("请先消耗灵石炼制解锁【${relic.name}】！")
            return
        }
        viewModelScope.launch {
            var equippedSpiritName: String? = null
            arenaMutationMutex.withLock {
                val current = _arenaState.value ?: return@withLock
                val blueSpirit = current.fighterBlue.spirit
                equippedSpiritName = blueSpirit.name
                _equippedRelicBySpirit.value = _equippedRelicBySpirit.value + (blueSpirit.id to relic.id)

                val levelScale = 1f + (lv - 1) * 0.15f
                val newMaxHp = blueSpirit.baseHp.toFloat() * 1.15f *
                    (1f + relic.bonusHpPct * levelScale) *
                    current.formationSynergy.bonusHpMultiplier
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
            }
            persistEconomyAsync()
            equippedSpiritName?.let { showToast("已为【$it】装配【${relic.name} +$lv】！") }
        }
    }

    fun startWorldBossRaid(boss: ShanHaiWorldBoss) {
        _activeWorldBoss.value = boss
        _selectedRealmId.value = boss.preferredRealmId
        savedStateHandle[KEY_SELECTED_REALM_ID] = boss.preferredRealmId
        viewModelScope.launch {
            refundPendingDivinationStakeIfAny()
            startNewArenaDuel(preferredBlueSpirit = _arenaState.value?.fighterBlue?.spirit, overrideBoss = boss)
            showToast("👹 山海凶兽劫开启！讨伐第 ${_bossRaidStage.value} 重凶神【${boss.bossName}】！")
        }
    }

    fun exitWorldBossRaid() {
        _activeWorldBoss.value = null
        viewModelScope.launch {
            refundPendingDivinationStakeIfAny()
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
            ?: requestedChallengerSpiritId?.let { id -> DefaultSpiritsData.spiritById[id] }
            ?: spirits.random()
        requestedChallengerSpiritId = null

        val redCandidates = spirits.filter { it.id != blueSpirit.id }
        // World Boss uses its own bespoke companionSpirit directly!
        val redSpirit = overrideBoss?.companionSpirit ?: redCandidates.random()

        val blueDoc = repository.getOrCreateDoctrine(blueSpirit, persist = true)
        val redDoc = repository.getOrCreateDoctrine(redSpirit, persist = overrideBoss == null)

        val blueRelicId = _equippedRelicBySpirit.value[blueSpirit.id]
        val blueRelic = blueRelicId?.let { DefaultSpiritsData.relicById[it] }
        val blueRelicLv = blueRelicId?.let { _unlockedRelics.value[it] ?: 1 } ?: 1

        val redRelic = if (overrideBoss != null) {
            DefaultSpiritsData.relicById[overrideBoss.rewardRelicId]
        } else {
            ancientRelics.random()
        }
        val redRelicLv = if (overrideBoss != null) (_bossRaidStage.value + 1).coerceAtMost(10) else 1

        val matchNum = (_arenaState.value?.matchNumber ?: 0) + 1
        val previousEvolution = _arenaState.value?.lastEvolutionResult
        val lockedRealmId = overrideBoss?.preferredRealmId ?: _selectedRealmId.value
        val chosenRealm = if (lockedRealmId != null) {
            DefaultSpiritsData.realmById[lockedRealmId] ?: battlefieldRealms.first()
        } else {
            battlefieldRealms[(matchNum - 1) % battlefieldRealms.size]
        }

        val currentFormationSpirits = repository.formationPets.first()
            .mapNotNull { pet -> DefaultSpiritsData.spiritById[pet.spiritId] }
        val synergySummary = computeFormationSynergySummary(currentFormationSpirits)

        val bundle = arenaEngine.createNewMatch(
            matchNumber = matchNum,
            blueSpirit = blueSpirit,
            redSpirit = redSpirit,
            blueDoc = blueDoc,
            redDoc = redDoc,
            blueRelic = blueRelic,
            blueRelicLv = blueRelicLv,
            redRelic = redRelic,
            redRelicLv = redRelicLv,
            overrideBoss = overrideBoss,
            bossRaidStage = _bossRaidStage.value,
            chosenRealm = chosenRealm,
            formationSynergy = synergySummary,
            isManualPossessionMode = _isManualPossessionMode.value,
            previousEvolution = previousEvolution
        )

        _divinationState.update {
            it.copy(
                betOnBlue = null,
                stakeAmount = 0,
                blueOdds = bundle.blueOdds,
                redOdds = bundle.redOdds
            )
        }
        arenaMutationMutex.withLock {
            _arenaState.value = bundle.state
        }
    }

    /**
     * Lifecycle-aware Arena physics loop:
     * - Automatically pauses when app is backgrounded or user switches away from the Arena tab.
     * - Executes physics stepping on [Dispatchers.Default] and emits state ONCE per frame even at 4x speed!
     */
    private fun startArenaSimulationLoop() {
        viewModelScope.launch {
            while (true) {
                delay(35L)
                val stats = _autopilotStats.value
                if (!stats.isEnabled || !_isAppForeground.value || !_isArenaVisible.value) {
                    delay(120L)
                    continue
                }

                val steps = stats.speedMultiplier.coerceIn(1, 4)
                val manualMode = _isManualPossessionMode.value
                val targetPt = manualTargetPoint

                var finishedMatch: FinishedMatchSummary? = null
                arenaMutationMutex.withLock {
                    val startState = _arenaState.value ?: return@withLock
                    val result = withContext(Dispatchers.Default) {
                        var state = startState
                        var finish: FinishedMatchSummary? = null
                        for (i in 0 until steps) {
                            val tickOutcome = arenaEngine.stepTick(state, manualMode, targetPt)
                            state = tickOutcome.state
                            if (tickOutcome.finished != null) {
                                finish = tickOutcome.finished
                                break
                            }
                        }
                        ArenaTickOutcome(state, finish)
                    }
                    _arenaState.value = result.state
                    finishedMatch = result.finished
                }

                finishedMatch?.let { settleFinishedMatch(it) }
            }
        }
    }

    private suspend fun settleFinishedMatch(summary: FinishedMatchSummary) {
        val telemetry = summary.telemetry
        recentMatchesBuffer.add(telemetry)
        if (recentMatchesBuffer.size > 8) {
            recentMatchesBuffer.removeAt(0)
        }

        val evolved = repository.recordMatchAndEvolve(
            winnerSpirit = summary.winner.spirit,
            loserSpirit = summary.loser.spirit,
            telemetry = telemetry,
            winnerIsWorldBoss = summary.winner.isWorldBoss,
            loserIsWorldBoss = summary.loser.isWorldBoss
        )

        // 1. Settle Celestial Divination Stake
        val div = _divinationState.value
        if (div.betOnBlue != null && div.stakeAmount > 0) {
            val guessedRight = (div.betOnBlue == summary.blueWon)
            if (guessedRight) {
                val odds = if (div.betOnBlue) div.blueOdds else div.redOdds
                val payout = (div.stakeAmount * odds).roundToInt()
                _spiritStones.update { it + payout }
                _divinationState.update {
                    it.copy(
                        betOnBlue = null,
                        stakeAmount = 0,
                        lastResultBanner = "🎉 天机应验！【${summary.winner.worldBossTitle ?: summary.winner.spirit.name}】获胜，赢得 $payout 灵石！"
                    )
                }
            } else {
                val consolation = (div.stakeAmount * 0.25f).roundToInt()
                _spiritStones.update { it + consolation }
                _divinationState.update {
                    it.copy(
                        betOnBlue = null,
                        stakeAmount = 0,
                        lastResultBanner = "☯️ 天机莫测，本局由【${summary.winner.worldBossTitle ?: summary.winner.spirit.name}】胜出，返还 $consolation 灵石抚恤"
                    )
                }
            }
        }

        // 2. Settle World Boss Raid Bounty
        val activeBoss = _activeWorldBoss.value
        if (activeBoss != null && summary.blueWon) {
            val bounty = activeBoss.rewardStones + _bossRaidStage.value * 80
            _spiritStones.update { it + bounty }
            val curRelicLv = _unlockedRelics.value[activeBoss.rewardRelicId] ?: 0
            val nextRelicLv = (curRelicLv + 1).coerceAtMost(10)
            _unlockedRelics.value = _unlockedRelics.value + (activeBoss.rewardRelicId to nextRelicLv)
            _bossRaidStage.update { it + 1 }
            val rewardRelicName = DefaultSpiritsData.relicById[activeBoss.rewardRelicId]?.name ?: "先天古宝"
            showToast("🏆 讨伐【${activeBoss.bossName}】大捷！斩获 $bounty 灵石与古宝【$rewardRelicName +$nextRelicLv】！")
        }

        _spiritStones.update { it + 45 }
        persistEconomyAsync()

        val newMatchTotal = _autopilotStats.value.totalArenaMatches + 1
        _autopilotStats.update {
            it.copy(
                totalArenaMatches = newMatchTotal,
                latestActionTicker = "[演武进化] ${evolved.matchSummaryNarrative}"
            )
        }
        persistAutopilotAsync()

        arenaMutationMutex.withLock {
            _arenaState.update { it?.copy(lastEvolutionResult = evolved) }
        }

        val interval = _providerConfig.value.evolutionIntervalMatches.coerceAtLeast(1)
        if (newMatchTotal % interval == 0) {
            triggerPeriodicStrategyEvolution(allowFormationOverride = _autopilotStats.value.autoFormationEnabled)
        }

        val blueSpiritToKeep = if (_isManualPossessionMode.value) _arenaState.value?.fighterBlue?.spirit else null
        startNewArenaDuel(preferredBlueSpirit = blueSpiritToKeep)
    }

    // =========================================================================
    // 2. FULL-SYSTEM WORLD AUTOPILOT DAEMON (Granular & Non-Intrusive)
    // =========================================================================

    private fun startWorldAutopilotDaemon() {
        viewModelScope.launch {
            var cycleStep = 0
            while (true) {
                val stats = _autopilotStats.value
                val waitMs = (4800L / stats.speedMultiplier.coerceAtLeast(1)).coerceAtLeast(1200L)
                delay(waitMs)

                val latestStats = _autopilotStats.value
                if (!latestStats.isEnabled || !_isAppForeground.value) continue

                when (cycleStep % 3) {
                    0 -> if (latestStats.autoExpeditionEnabled) runAutoExpeditionCycle()
                    1 -> if (latestStats.autoCaptureEnabled) runAutoCaptureCycle()
                    2 -> if (latestStats.autoBreedingEnabled) runAutoBreedingCycle()
                }
                cycleStep++
            }
        }
    }

    private suspend fun runAutoExpeditionCycle() {
        val now = System.currentTimeMillis()
        val pets = repository.capturedPets.first()
        if (pets.isEmpty()) return

        val rankInfo = resolveCollectionRank(pets.map { it.spiritId }.distinct().size)
        val finishedPets = pets.filter { it.activeExpeditionQuestId != null && it.expeditionFinishTimestamp <= now }
        for (pet in finishedPets) {
            val res = repository.finishExpedition(pet.id, rankRewardMultiplier = rankInfo.expeditionRewardMultiplier)
            if (res != null) {
                val (stones, elixir, matched) = res
                _spiritStones.update { it + stones }
                persistEconomyAsync()
                val matchTag = if (matched) "（五行契合 +25%）" else ""
                val msg = "【${pet.customNickname}】远游归来，自动收获 $stones 灵石$matchTag 与【$elixir】，等级升至 Lv.${(pet.level + 1).coerceAtMost(60)}！"
                repository.logAutonomousEvent("秘境远游", "远游自动领赏 · +$stones 灵石", msg)
                _autopilotStats.update {
                    it.copy(
                        totalAutoExpeditions = it.totalAutoExpeditions + 1,
                        latestActionTicker = "[秘境远游] $msg"
                    )
                }
                persistAutopilotAsync()
                return
            }
        }

        val busyQuestIds = pets.mapNotNull { it.activeExpeditionQuestId }.toSet()
        val availableQuest = expeditions.firstOrNull { !busyQuestIds.contains(it.id) } ?: return
        val idlePets = pets.filter { it.activeExpeditionQuestId == null }
        if (idlePets.isEmpty()) return

        val bestPet = idlePets.maxByOrNull { pet ->
            val sp = DefaultSpiritsData.spiritById[pet.spiritId]
            val elemBonus = if (sp?.element == availableQuest.recommendedElement) 100 else 0
            elemBonus + pet.level * 5 + pet.potentialIV
        } ?: return

        val fastDuration = (availableQuest.durationSeconds / 3).coerceIn(20L, 45L)
        val started = repository.startExpedition(bestPet.id, availableQuest.id, fastDuration) ?: return
        val msg = "自动派遣【${bestPet.customNickname}】前往「${availableQuest.title}」历练 (${started.first}秒)"
        repository.logAutonomousEvent("秘境远游", "自动派遣秘境历练", msg)
        _autopilotStats.update { it.copy(latestActionTicker = "[秘境远游] $msg") }
    }

    private suspend fun runAutoCaptureCycle() {
        val currentStones = _spiritStones.value
        if (currentStones < 320) return // Keep a healthy reserve for manual player usage

        val pets = repository.capturedPets.first()
        val capturedSet = pets.map { it.spiritId }.toSet()
        val uncaptured = allSpirits.filter { !capturedSet.contains(it.id) }

        // Prevent infinite Room bloat & stone drain once all 18 spirits are collected and roster cap is reached
        if (uncaptured.isEmpty() && pets.size >= 24) return

        val celestialElem = _celestialState.value.elementAffinity
        val targetSpirit = uncaptured.firstOrNull { it.element == celestialElem }
            ?: uncaptured.firstOrNull()
            ?: allSpirits.filter { it.element == celestialElem }.randomOrNull()
            ?: allSpirits.random()

        val useMasterGourd = currentStones >= 520 && targetSpirit.rarity.stars >= 4
        val cost = if (useMasterGourd) 300 else 100
        _spiritStones.update { (it - cost).coerceAtLeast(0) }
        persistEconomyAsync()

        val rankInfo = resolveCollectionRank(capturedSet.size)
        val (success, newPet) = repository.attemptCapture(
            spirit = targetSpirit,
            celestialTimeBonus = 0.35f,
            useMasterGourd = useMasterGourd,
            rankCatchBonus = rankInfo.catchRateBonus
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
            persistAutopilotAsync()
        }
    }

    /**
     * Background autonomous breeding: NEVER overwrites the user's manual BreedingScreen selections,
     * and enrolls offspring deterministically via [WanlingRepository.enrollGuaranteedPet].
     */
    private suspend fun runAutoBreedingCycle() {
        val pets = repository.capturedPets.first()
        if (pets.size < 2) return

        val topParents = pets.sortedByDescending { it.potentialIV }.take(6).shuffled()
        val pAEntity = topParents.getOrNull(0) ?: return
        val pBEntity = topParents.getOrNull(1) ?: return

        val spiritA = DefaultSpiritsData.spiritById[pAEntity.spiritId] ?: return
        val spiritB = DefaultSpiritsData.spiritById[pBEntity.spiritId] ?: return

        val outcome = repository.simulateBreeding(spiritA, spiritB, _selectedElixir.value)
        val child = outcome.mutationOffspring ?: outcome.child
        val childDisplayName = if (outcome.isMutated) {
            child.mutationVariantName ?: child.name
        } else {
            child.name
        }
        val capturedSet = pets.map { it.spiritId }.toSet()
        val isUncaptured = !capturedSet.contains(child.id)

        if ((outcome.isMutated && pets.size < 28) || isUncaptured || pets.size < 16) {
            val note = if (outcome.isMutated) {
                "造化鼎自主异化变异降世（${outcome.resonanceTitle}）"
            } else {
                "造化鼎自主育灵诞下（${outcome.resonanceTitle}）"
            }
            repository.enrollGuaranteedPet(
                spirit = child,
                potentialIV = outcome.ivScore,
                notes = note,
                isMutated = outcome.isMutated
            )
        }

        val tag = if (outcome.isMutated) "⚡极品变异降世" else "血脉推演完成"
        val msg = "以【${spiritA.name}】与【${spiritB.name}】合炼，$tag 诞下【$childDisplayName】(潜能 ${outcome.ivScore}%，${outcome.resonanceTitle})"
        repository.logAutonomousEvent("造化育灵", "$tag · 诞下【$childDisplayName】", msg)
        _autopilotStats.update {
            it.copy(
                totalAutoBreeds = it.totalAutoBreeds + 1,
                latestActionTicker = "[造化育灵] $msg"
            )
        }
        persistAutopilotAsync()
    }

    private fun startCelestialClock() {
        viewModelScope.launch {
            while (true) {
                _celestialState.value = celestialCycles[celestialCycleIndex % celestialCycles.size]
                celestialCycleIndex++
                delay(30_000L)
                while (!_isAppForeground.value) {
                    delay(1_000L)
                }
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
        val safeTab = index.coerceIn(0, 5)
        _currentTab.value = safeTab
        _isArenaVisible.value = (safeTab == 0)
        savedStateHandle[KEY_CURRENT_TAB] = safeTab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }

    fun setElementFilter(element: SpiritElement?) {
        val next = if (_selectedElementFilter.value == element) null else element
        _selectedElementFilter.value = next
        savedStateHandle[KEY_ELEMENT_FILTER] = next?.name
    }

    fun setRarityFilter(rarity: SpiritRarity?) {
        val next = if (_selectedRarityFilter.value == rarity) null else rarity
        _selectedRarityFilter.value = next
        savedStateHandle[KEY_RARITY_FILTER] = next?.name
    }

    fun toggleShowOnlyCaptured() {
        val next = !_showOnlyCaptured.value
        _showOnlyCaptured.value = next
        savedStateHandle[KEY_SHOW_ONLY_CAPTURED] = next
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
        if (_captureRitualState.value?.isRunning == true) return
        viewModelScope.launch {
            val cost = if (useMasterGourd) 300 else 100
            if (_spiritStones.value < cost) {
                showToast("灵石不足！需要 $cost 灵石引动万象灵葫法阵。")
                return@launch
            }
            _spiritStones.update { it - cost }
            persistEconomyAsync()

            val isTimeMatched = spirit.element == _celestialState.value.elementAffinity
            val bonus = if (isTimeMatched) 0.25f else 0.10f
            val rankInfo = resolveCollectionRank(capturedSpiritIds.value.size)

            val (success, pet) = repository.attemptCapture(
                spirit = spirit,
                celestialTimeBonus = bonus,
                useMasterGourd = useMasterGourd,
                rankCatchBonus = rankInfo.catchRateBonus
            )

            // Play the 3-Stage Ink-Wash Vortex Ritual first, then announce the result Toast at climax (no spoiler!)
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
                delay(75L)
            }

            if (success && pet != null) {
                showToast("【万象收摄】恭喜仙友！成功收服【${spirit.name}】！天道潜能评分：${pet.potentialIV}分！")
            } else {
                showToast("灵兽机敏逃遁！未能在灵葫合拢前锁入，已积攒微末灵气。")
            }
        }
    }

    fun toggleFavorite(pet: CapturedPetEntity) {
        viewModelScope.launch { repository.toggleFavorite(pet) }
    }

    fun releasePet(id: Long) {
        viewModelScope.launch {
            if (repository.getCapturedPetCount() <= 1) {
                showToast("至少需保留一尊本命灵宠镇守仙府，无法放归最后一尊灵兽！")
                return@launch
            }
            if (repository.releasePet(id)) {
                _spiritStones.update { it + 120 }
                persistEconomyAsync()
                showToast("放归山林！灵兽化作清风归去，获得 120 灵石反哺。")
            }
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
        savedStateHandle[KEY_ACTIVE_FORMATION_SLOT] = slot
    }

    fun closeFormationSlotSelector() {
        _activeFormationSlotToAssign.value = null
        savedStateHandle[KEY_ACTIVE_FORMATION_SLOT] = null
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

    fun getSlotName(slot: Int): String = when (slot) {
        1 -> "前锋阵眼 (破煞)"
        2 -> "中坚阵枢 (定岳)"
        3 -> "灵枢阵台 (引灵)"
        4 -> "护法阵翼 (庇佑)"
        5 -> "神将天门 (诛仙)"
        else -> "备战"
    }

    fun dispatchExpedition(petId: Long, questId: String, durationSeconds: Long) {
        viewModelScope.launch {
            val started = repository.startExpedition(petId, questId, durationSeconds)
            if (started != null) {
                val (effSec, matched) = started
                showToast(
                    if (matched) "五行大契合！历练耗时缩减 30%（${effSec}秒），灵宠已御风启程！"
                    else "灵宠已御风启程前往秘境历练（${effSec}秒）！"
                )
            }
        }
    }

    fun claimExpedition(petId: Long) {
        viewModelScope.launch {
            val rankInfo = resolveCollectionRank(capturedSpiritIds.value.size)
            val result = repository.finishExpedition(petId, rankRewardMultiplier = rankInfo.expeditionRewardMultiplier)
            if (result != null) {
                val (stones, elixir, matched) = result
                _spiritStones.update { it + stones }
                persistEconomyAsync()
                val bonusNote = if (matched) "（含五行契合 +25%）" else ""
                showToast("历练归来！获得 $stones 灵石$bonusNote 与【$elixir】一颗！灵宠修为精进！")
            }
        }
    }

    fun setBreedingParentA(spirit: SpiritPet?) {
        _breedingParentA.value = spirit
        savedStateHandle[KEY_BREEDING_PARENT_A] = spirit?.id
        _breedingOutcome.value = null
    }

    fun setBreedingParentB(spirit: SpiritPet?) {
        _breedingParentB.value = spirit
        savedStateHandle[KEY_BREEDING_PARENT_B] = spirit?.id
        _breedingOutcome.value = null
    }

    fun swapBreedingParents() {
        val a = _breedingParentA.value
        val b = _breedingParentB.value
        if (a == null && b == null) return
        _breedingParentA.value = b
        _breedingParentB.value = a
        savedStateHandle[KEY_BREEDING_PARENT_A] = b?.id
        savedStateHandle[KEY_BREEDING_PARENT_B] = a?.id
        _breedingOutcome.value = null
    }

    fun setSelectedElixir(elixir: String) {
        _selectedElixir.value = elixir
        savedStateHandle[KEY_SELECTED_ELIXIR] = elixir
    }

    fun runBreedingSimulation() {
        if (_isBreedingInProgress.value) return
        val parentA = _breedingParentA.value
        val parentB = _breedingParentB.value
        if (parentA == null || parentB == null) {
            showToast("请先选择阴阳两尊育灵亲代灵宠！")
            return
        }

        val breedingCost = when (_selectedElixir.value) {
            "洗髓丹" -> 60
            "融灵草" -> 100
            "帝流浆" -> 160
            else -> 30
        }
        if (_spiritStones.value < breedingCost) {
            showToast("投入【${_selectedElixir.value}】起鼎需 $breedingCost 灵石，当前灵石不足！")
            return
        }

        viewModelScope.launch {
            _spiritStones.update { it - breedingCost }
            persistEconomyAsync()
            _isBreedingInProgress.value = true
            try {
                delay(800L)
                val outcome = repository.simulateBreeding(parentA, parentB, _selectedElixir.value)
                _breedingOutcome.value = outcome

                val childToEnroll = outcome.mutationOffspring ?: outcome.child
                val displayChildName = if (outcome.isMutated) {
                    childToEnroll.mutationVariantName ?: childToEnroll.name
                } else {
                    childToEnroll.name
                }
                val note = if (outcome.isMutated) {
                    "造化鼎异化变异降世（${outcome.resonanceTitle}）"
                } else {
                    "造化鼎育灵化生（${outcome.resonanceTitle}）"
                }
                repository.enrollGuaranteedPet(
                    spirit = childToEnroll,
                    potentialIV = outcome.ivScore,
                    notes = note,
                    isMutated = outcome.isMutated
                )
                showToast(
                    if (outcome.isMutated) "【大道共鸣 · 异化降世】催生极品变异仙兽【$displayChildName】！"
                    else "育灵功成！诞下幼灵【$displayChildName】，已正式录入万灵谱！"
                )
            } finally {
                _isBreedingInProgress.value = false
            }
        }
    }

    fun resetBreeding() {
        _breedingParentA.value = null
        _breedingParentB.value = null
        savedStateHandle[KEY_BREEDING_PARENT_A] = null
        savedStateHandle[KEY_BREEDING_PARENT_B] = null
        _breedingOutcome.value = null
    }
}
