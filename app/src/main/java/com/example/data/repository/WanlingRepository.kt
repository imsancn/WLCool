package com.example.data.repository

import com.example.data.local.CapturedPetDao
import com.example.data.local.CapturedPetEntity
import com.example.data.local.DefaultSpiritsData
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

class WanlingRepository(private val dao: CapturedPetDao) {

    val allSpirits: List<SpiritPet> = DefaultSpiritsData.spirits
    val expeditions: List<ExpeditionQuest> = DefaultSpiritsData.expeditions

    val capturedPets: Flow<List<CapturedPetEntity>> = dao.getAllCaptured()
    val favoritePets: Flow<List<CapturedPetEntity>> = dao.getFavorites()
    val formationPets: Flow<List<CapturedPetEntity>> = dao.getFormationPets()

    suspend fun getPetById(id: Long): CapturedPetEntity? = dao.getPetById(id)

    suspend fun isSpiritCaptured(spiritId: String): Boolean {
        return dao.getCountBySpiritId(spiritId) > 0
    }

    suspend fun attemptCapture(
        spirit: SpiritPet,
        celestialTimeBonus: Float = 0.15f,
        useMasterGourd: Boolean = false
    ): Pair<Boolean, CapturedPetEntity?> {
        val baseRate = spirit.rarity.catchBonusRate
        val gourdBonus = if (useMasterGourd) 0.35f else 0.15f
        val totalSuccessRate = (baseRate + celestialTimeBonus + gourdBonus).coerceIn(0.08f, 0.95f)

        val roll = Random.nextFloat()
        val success = roll <= totalSuccessRate

        if (success) {
            // Roll talent IV (70% - 100% celestial potential)
            val baseIv = Random.nextInt(70, 101)
            val newPet = CapturedPetEntity(
                spiritId = spirit.id,
                customNickname = spirit.name,
                level = Random.nextInt(1, 5),
                potentialIV = baseIv,
                caughtTimestamp = System.currentTimeMillis(),
                isFavorite = spirit.rarity == SpiritRarity.DIVINE || spirit.rarity == SpiritRarity.EXQUISITE,
                formationSlot = 0,
                notes = "收录于${spirit.realm}，身负${spirit.element.title}纯正灵气。"
            )
            val generatedId = dao.insert(newPet)
            return Pair(true, newPet.copy(id = generatedId))
        }
        return Pair(false, null)
    }

    suspend fun updatePet(pet: CapturedPetEntity) {
        dao.update(pet)
    }

    suspend fun releasePet(id: Long) {
        dao.deleteById(id)
    }

    suspend fun toggleFavorite(pet: CapturedPetEntity) {
        dao.update(pet.copy(isFavorite = !pet.isFavorite))
    }

    suspend fun updateNickname(id: Long, newName: String) {
        val pet = dao.getPetById(id) ?: return
        dao.update(pet.copy(customNickname = newName))
    }

    suspend fun assignFormationSlot(petId: Long, targetSlot: Int) {
        // Clear slot if already occupied
        dao.clearFormationSlot(targetSlot)
        dao.setFormationSlot(petId, targetSlot)
    }

    suspend fun removeFromFormation(petId: Long) {
        val pet = dao.getPetById(id = petId) ?: return
        dao.update(pet.copy(formationSlot = 0))
    }

    suspend fun startExpedition(petId: Long, questId: String, durationSeconds: Long) {
        val pet = dao.getPetById(petId) ?: return
        val finishTime = System.currentTimeMillis() + (durationSeconds * 1000)
        dao.update(pet.copy(activeExpeditionQuestId = questId, expeditionFinishTimestamp = finishTime))
    }

    suspend fun finishExpedition(petId: Long): Pair<Int, String>? {
        val pet = dao.getPetById(petId) ?: return null
        val quest = expeditions.find { it.id == pet.activeExpeditionQuestId }
        val stones = quest?.spiritStonesReward ?: 200
        val elixir = quest?.elixirReward ?: "洗髓丹"
        
        // Level up pet by 1
        val newLevel = (pet.level + 1).coerceAtMost(50)
        dao.update(pet.copy(level = newLevel, activeExpeditionQuestId = null, expeditionFinishTimestamp = 0L))
        return Pair(stones, elixir)
    }

    fun simulateBreeding(
        parentA: SpiritPet,
        parentB: SpiritPet,
        elixir: String = "无"
    ): BreedingOutcome {
        val elixirBonus = when (elixir) {
            "洗髓丹" -> 15
            "融灵草" -> 25
            "帝流浆" -> 40
            else -> 5
        }

        // Element Resonance
        val resonanceTitle = when {
            parentA.element == parentB.element -> "同脉归元（${parentA.element.title}属性大契合）"
            (parentA.element == SpiritElement.WATER && parentB.element == SpiritElement.WOOD) ||
                    (parentA.element == SpiritElement.WOOD && parentB.element == SpiritElement.WATER) -> "水木相生（生机浩瀚）"
            (parentA.element == SpiritElement.WOOD && parentB.element == SpiritElement.FIRE) ||
                    (parentA.element == SpiritElement.FIRE && parentB.element == SpiritElement.WOOD) -> "木火通明（真元炽盛）"
            (parentA.element == SpiritElement.FIRE && parentB.element == SpiritElement.EARTH) ||
                    (parentA.element == SpiritElement.EARTH && parentB.element == SpiritElement.FIRE) -> "火土相生（岳立千仞）"
            (parentA.element == SpiritElement.EARTH && parentB.element == SpiritElement.METAL) ||
                    (parentA.element == SpiritElement.METAL && parentB.element == SpiritElement.EARTH) -> "土金相涵（神锋破煞）"
            (parentA.element == SpiritElement.METAL && parentB.element == SpiritElement.WATER) ||
                    (parentA.element == SpiritElement.WATER && parentB.element == SpiritElement.METAL) -> "金水生辉（龙凤同呈）"
            else -> "天地和合（阴阳互补）"
        }

        // Mutation check
        val baseMutationChance = (15 + elixirBonus)
        val roll = Random.nextInt(1, 101)
        val isMutated = roll <= baseMutationChance

        // Child selection: Parent A or Parent B, or rare mutation offspring
        val chosenParent = if (Random.nextBoolean()) parentA else parentB
        val potentialMutations = allSpirits.filter { it.rarity >= chosenParent.rarity && it.id != parentA.id && it.id != parentB.id }
        val mutationOffspring = if (isMutated && potentialMutations.isNotEmpty()) potentialMutations.random() else null

        // Inherited skills
        val skillsPool = (parentA.divineSkills + parentB.divineSkills).map { it.name }.distinct()
        val inherited = skillsPool.shuffled().take(2)

        val iv = Random.nextInt(80, 101)

        return BreedingOutcome(
            child = chosenParent,
            isMutated = isMutated,
            mutationOffspring = mutationOffspring,
            inheritedSkills = inherited,
            resonanceTitle = resonanceTitle,
            ivScore = iv
        )
    }
}
