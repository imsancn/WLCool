package com.example

import com.example.data.local.DefaultSpiritsData
import com.example.data.local.SecretCipher
import com.example.data.model.SpiritElement
import com.example.data.repository.resolveCollectionRank
import com.example.domain.arena.computeFormationSynergySummary
import com.example.domain.filterBestiarySpirits
import com.example.domain.normalizeForSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BestiaryAndSynergyTest {

    private val allSpirits = DefaultSpiritsData.spirits

    @Test
    fun `normalizeForSearch strips pinyin tone diacritics`() {
        assertEquals("ying long", normalizeForSearch("Yīng Lóng"))
        assertEquals("zhu que", normalizeForSearch("Zhū Què"))
    }

    @Test
    fun `filterBestiarySpirits matches english element, chinese element, tone-free pinyin, and realm`() {
        val fireMatches = filterBestiarySpirits(
            allSpirits = allSpirits,
            searchQuery = "fire",
            selectedElement = null,
            selectedRarity = null,
            showOnlyCaptured = false,
            capturedIds = emptySet()
        )
        assertTrue("Query 'fire' must return FIRE spirits", fireMatches.isNotEmpty())
        assertTrue(fireMatches.all { it.element == SpiritElement.FIRE })

        val pinyinMatches = filterBestiarySpirits(
            allSpirits = allSpirits,
            searchQuery = "yinglong",
            selectedElement = null,
            selectedRarity = null,
            showOnlyCaptured = false,
            capturedIds = emptySet()
        )
        assertTrue("Compact tone-free pinyin 'yinglong' must find 应龙神君", pinyinMatches.any { it.id == "yinglong" })

        val chineseElementMatches = filterBestiarySpirits(
            allSpirits = allSpirits,
            searchQuery = "炽火",
            selectedElement = null,
            selectedRarity = null,
            showOnlyCaptured = false,
            capturedIds = emptySet()
        )
        assertTrue(chineseElementMatches.any { it.id == "zhuque" })

        val capturedOnly = filterBestiarySpirits(
            allSpirits = allSpirits,
            searchQuery = "",
            selectedElement = null,
            selectedRarity = null,
            showOnlyCaptured = true,
            capturedIds = setOf("yinglong", "baihu")
        )
        assertEquals(setOf("yinglong", "baihu"), capturedOnly.map { it.id }.toSet())
    }

    @Test
    fun `computeFormationSynergySummary activates 5-element and Dragon-Phoenix synergies`() {
        val lineup = listOf(
            allSpirits.first { it.id == "yinglong" }, // WATER
            allSpirits.first { it.id == "zhuque" },   // FIRE
            allSpirits.first { it.id == "baihu" },    // METAL
            allSpirits.first { it.id == "qingluan" }, // WOOD
            allSpirits.first { it.element == SpiritElement.EARTH } // EARTH
        )
        val summary = computeFormationSynergySummary(lineup)
        val names = summary.activeSynergies.map { it.first }
        assertTrue("Should activate 5-element synergy", names.any { it.contains("五行天道大圆满") })
        assertTrue("Should activate Water+Fire synergy", names.any { it.contains("水火既济") })
        assertTrue("Should activate Yinglong+Zhuque synergy", names.any { it.contains("龙凤呈祥") })
        assertTrue(summary.bonusAtkMultiplier > 1.10f)
        assertTrue(summary.bonusHpMultiplier > 1.10f)
        assertTrue(summary.bonusCritChance >= 0.15f)
        assertTrue(summary.enemyDefenseShredMultiplier > 1.10f)
        assertTrue(summary.totalCombatPower > lineup.sumOf { it.totalCombatPower })
    }

    @Test
    fun `resolveCollectionRank scales catch bonus and expedition multiplier across all tiers`() {
        val tier0 = resolveCollectionRank(1)
        val tier1 = resolveCollectionRank(4)
        val tier2 = resolveCollectionRank(9)
        val tier3 = resolveCollectionRank(15)

        assertEquals(0.00f, tier0.catchRateBonus, 0.001f)
        assertEquals(0.05f, tier1.catchRateBonus, 0.001f)
        assertEquals(0.10f, tier2.catchRateBonus, 0.001f)
        assertEquals(0.15f, tier3.catchRateBonus, 0.001f)
        assertTrue(tier3.expeditionRewardMultiplier > tier2.expeditionRewardMultiplier)
        assertTrue(tier2.expeditionRewardMultiplier > tier1.expeditionRewardMultiplier)
        assertTrue(tier1.expeditionRewardMultiplier > tier0.expeditionRewardMultiplier)
    }

    @Test
    fun `SecretCipher round-trips API key and does not store raw plaintext`() {
        val rawSecret = "sk-test-wanling-secret-123456"
        val encoded = SecretCipher.encrypt(rawSecret)
        assertNotEquals(rawSecret, encoded)
        assertFalse("Encoded value should not expose raw secret directly", encoded.contains(rawSecret))
        assertEquals(rawSecret, SecretCipher.decrypt(encoded))
    }
}
