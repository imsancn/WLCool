package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CapturedPetEntity
import com.example.data.local.WanlingDatabase
import com.example.data.model.*
import com.example.data.repository.WanlingRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class WanlingViewModel(application: Application) : AndroidViewModel(application) {

    private val database: WanlingDatabase = WanlingDatabase.getDatabase(application)
    private val repository: WanlingRepository = WanlingRepository(database.capturedPetDao())

    val allSpirits: List<SpiritPet> = repository.allSpirits
    val expeditions: List<ExpeditionQuest> = repository.expeditions

    val capturedPets: StateFlow<List<CapturedPetEntity>> = repository.capturedPets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritePets: StateFlow<List<CapturedPetEntity>> = repository.favoritePets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val formationPets: StateFlow<List<CapturedPetEntity>> = repository.formationPets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capturedSpiritIds: StateFlow<Set<String>> = capturedPets.map { list ->
        list.map { it.spiritId }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // UI States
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

    private val _selectedElixir = MutableStateFlow("洗髓丹")
    val selectedElixir: StateFlow<String> = _selectedElixir.asStateFlow()

    private val _breedingOutcome = MutableStateFlow<BreedingOutcome?>(null)
    val breedingOutcome: StateFlow<BreedingOutcome?> = _breedingOutcome.asStateFlow()

    private val _isBreedingInProgress = MutableStateFlow(false)
    val isBreedingInProgress: StateFlow<Boolean> = _isBreedingInProgress.asStateFlow()

    // Formation Slot assignment popup
    private val _activeFormationSlotToAssign = MutableStateFlow<Int?>(null)
    val activeFormationSlotToAssign: StateFlow<Int?> = _activeFormationSlotToAssign.asStateFlow()

    // User Spirit Stones
    private val _spiritStones = MutableStateFlow(1680)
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

    private val _celestialState = MutableStateFlow(
        CelestialState("子夜时分", SpiritElement.WATER, "玄水天雨", "水系灵兽捕获率 +20%，雷系法威增强")
    )
    val celestialState: StateFlow<CelestialState> = _celestialState.asStateFlow()

    init {
        seedInitialPetIfEmpty()
        startCelestialClock()
    }

    private fun seedInitialPetIfEmpty() {
        viewModelScope.launch {
            delay(300)
            if (capturedPets.value.isEmpty()) {
                // Give user their initial bonded spirit: Ying Long or Bi Fang
                val yinglong = repository.allSpirits.first()
                repository.attemptCapture(yinglong, celestialTimeBonus = 0.9f, useMasterGourd = true)
                // Add second companion
                val chiyanhu = repository.allSpirits.find { it.id == "chiyanhu" }
                if (chiyanhu != null) {
                    repository.attemptCapture(chiyanhu, celestialTimeBonus = 0.9f)
                }
            }
        }
    }

    private fun startCelestialClock() {
        viewModelScope.launch {
            val celestialCycles = listOf(
                CelestialState("子夜", SpiritElement.WATER, "玄冥暴雨", "水系灵脉沸腾，水系灵兽捕获率+25%"),
                CelestialState("寅卯破晓", SpiritElement.WOOD, "紫气东来", "苍木逢春，木系灵宠出现率大增"),
                CelestialState("午时", SpiritElement.FIRE, "大日凌空", "纯阳离火充盈，火系灵宠战力飙升"),
                CelestialState("未申", SpiritElement.EARTH, "山岳凝罡", "厚土重铠坚凝，土系灵宠防御翻倍"),
                CelestialState("酉时夕照", SpiritElement.METAL, "太白金芒", "庚金兵伐煞气冲天，金系伤害+30%"),
                CelestialState("戌亥夜幕", SpiritElement.THUNDER, "九天惊雷", "万钧霹雳贯穿幽冥，雷系仙兽现世")
            )
            var index = 0
            while (true) {
                _celestialState.value = celestialCycles[index % celestialCycles.size]
                index++
                delay(45000) // update celestial state periodically
            }
        }
    }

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
    }

    fun showToast(msg: String) {
        _snackMessage.value = msg
    }

    fun clearToast() {
        _snackMessage.value = null
    }

    // Capture Spirit with Wanxiang Gourd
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
            _spiritStones.value += 120 // release rewards spirit stone essence
            showToast("放归山林！灵兽化作清风归去，获得 120 灵石反哺。")
        }
    }

    fun updateNickname(id: Long, newName: String) {
        viewModelScope.launch {
            repository.updateNickname(id, newName)
            showToast("灵契赐名成功：$newName")
        }
    }

    // Formation management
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

    // Expeditions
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
                showToast("历练归来！获得 ${stones} 灵石与【${elixir}】一颗！灵宠修为精进！")
            }
        }
    }

    // Breeding Simulation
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
            _isBreedingInProgress.value = true
            delay(1200) // mystical cauldron animation delay
            val outcome = repository.simulateBreeding(parentA, parentB, _selectedElixir.value)
            _breedingOutcome.value = outcome
            _isBreedingInProgress.value = false

            // Auto-enroll bred child into captured collection!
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
