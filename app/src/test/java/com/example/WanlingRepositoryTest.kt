package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DefaultSpiritsData
import com.example.data.local.WanlingDatabase
import com.example.data.repository.LocalEvolutionaryAiRepository
import com.example.data.repository.MatchTelemetry
import com.example.data.repository.SwitchableUniversalAiRepository
import com.example.data.repository.UniversalProviderConfig
import com.example.data.repository.WanlingRepository
import com.example.data.repository.validateCustomEndpointUrl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WanlingRepositoryTest {

    private lateinit var db: WanlingDatabase
    private lateinit var repo: WanlingRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WanlingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = WanlingRepository(db.capturedPetDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `enrollGuaranteedPet is 100 percent deterministic and preserves mutation variant identity`() = runTest {
        val yinglong = DefaultSpiritsData.spiritById.getValue("yinglong")
        repeat(10) { idx ->
            val pet = repo.enrollGuaranteedPet(yinglong, potentialIV = 90 + (idx % 10))
            assertTrue(pet.id > 0L)
        }
        assertEquals(10, repo.getCapturedPetCount())

        val zhuque = DefaultSpiritsData.spiritById.getValue("zhuque")
        val mutatedPet = repo.enrollGuaranteedPet(
            spirit = zhuque,
            potentialIV = 84,
            notes = "普通记录",
            isMutated = true
        )
        assertEquals(zhuque.mutationVariantName, mutatedPet.customNickname)
        assertTrue(mutatedPet.isFavorite)
        assertTrue("Mutated pet must evaluate isMutatedVariant=true even below 92 IV", mutatedPet.isMutatedVariant)
    }

    @Test
    fun `atomic formation slot assignment clears prior occupant and periodic evolution commits doctrines formation and logs atomically`() = runTest {
        repo.ensureDoctrinesInitialized()
        val spirits = DefaultSpiritsData.spirits.take(6)
        val enrolled = spirits.map { repo.enrollGuaranteedPet(it, potentialIV = 88) }

        repo.assignFormationSlot(enrolled[0].id, 1)
        repo.assignFormationSlot(enrolled[1].id, 1) // Should replace pet[0] in slot 1 atomically

        val slot1Pets = repo.formationPets.first().filter { it.formationSlot == 1 }
        assertEquals(1, slot1Pets.size)
        assertEquals(enrolled[1].id, slot1Pets.first().id)

        // With applyFormationUpdates = false, periodic evolution must NOT overwrite manual formation
        val telemetry = MatchTelemetry(
            winnerSpirit = spirits[0],
            loserSpirit = spirits[1],
            winnerRemainingHpRatio = 0.6f,
            winnerShotsFired = 10,
            winnerShotsHit = 7,
            loserShotsFired = 8,
            loserShotsHit = 4,
            durationSeconds = 18,
            averageDistance = 240f
        )
        val resLocked = repo.executePeriodicStrategyEvolution(
            cycleNumber = 1,
            recentMatches = listOf(telemetry),
            capturedEntities = repo.capturedPets.first(),
            doctrinesList = repo.allDoctrines.first(),
            config = UniversalProviderConfig(),
            applyFormationUpdates = false
        )
        val afterLocked = repo.formationPets.first()
        assertEquals(1, afterLocked.size)
        assertEquals(enrolled[1].id, afterLocked.first().id)
        assertTrue("Doctrines must evolve even when formation is locked", resLocked.skillAdjustments.isNotEmpty())

        // With applyFormationUpdates = true, periodic evolution fills 5 slots, advances doctrine generation, and logs event atomically
        val resAuto = repo.executePeriodicStrategyEvolution(
            cycleNumber = 2,
            recentMatches = listOf(telemetry),
            capturedEntities = repo.capturedPets.first(),
            doctrinesList = repo.allDoctrines.first(),
            config = UniversalProviderConfig(),
            applyFormationUpdates = true
        )
        val afterAuto = repo.formationPets.first()
        assertEquals(5, afterAuto.size)
        assertEquals(setOf(1, 2, 3, 4, 5), afterAuto.map { it.formationSlot }.toSet())

        val updatedDoctrineMap = repo.allDoctrines.first().associateBy { it.spiritId }
        resAuto.skillAdjustments.forEach { adj ->
            val persisted = updatedDoctrineMap[adj.spiritId]
            assertNotNull(persisted)
            assertTrue("Doctrine generation must increment", persisted!!.generation >= 2)
            assertEquals(adj.newSkillBurstBias, persisted.skillBurstBias, 0.001f)
        }
        val logs = repo.autonomousLogs.first()
        assertTrue(logs.any { it.category == "天罡布阵" && it.title.contains("#2") })
    }

    @Test
    fun `expedition applies element speedup and atomic double claim protection`() = runTest {
        val quest = DefaultSpiritsData.expeditions.first()
        val matchedSpirit = DefaultSpiritsData.spirits.first { it.element == quest.recommendedElement }
        val pet = repo.enrollGuaranteedPet(matchedSpirit, potentialIV = 90)

        val started = repo.startExpedition(pet.id, quest.id, quest.durationSeconds)
        assertNotNull(started)
        val (effectiveDuration, isMatched) = started!!
        assertTrue("Spirit matching recommended element must flag matched=true", isMatched)
        assertEquals((quest.durationSeconds * 0.70f).toInt().toLong(), effectiveDuration)

        // Simulate expedition finished by setting finish timestamp in the past
        val inDb = repo.getPetById(pet.id)!!
        assertEquals(effectiveDuration, inDb.expeditionDurationSeconds)
        repo.updatePet(inDb.copy(expeditionFinishTimestamp = System.currentTimeMillis() - 5_000L))

        val firstClaim = repo.finishExpedition(pet.id, rankRewardMultiplier = 1.35f)
        assertNotNull("First claim must succeed", firstClaim)
        val (stones, _, claimedMatched) = firstClaim!!
        assertTrue(claimedMatched)
        val expectedStones = Math.round(quest.spiritStonesReward * 1.25f * 1.35f)
        assertEquals(expectedStones, stones)

        // Second concurrent/duplicate claim MUST return null
        val secondClaim = repo.finishExpedition(pet.id, rankRewardMultiplier = 1.35f)
        assertNull("Duplicate claim must be rejected atomically", secondClaim)
    }

    @Test
    fun `releasePet returns false when pet was already deleted`() = runTest {
        val spirit = DefaultSpiritsData.spirits.first()
        val pet = repo.enrollGuaranteedPet(spirit)

        assertTrue(repo.releasePet(pet.id))
        assertFalse("Second release of same id must return false", repo.releasePet(pet.id))
    }

    @Test
    fun `world boss match does not insert boss doctrine into ELO ladder`() = runTest {
        val yinglong = DefaultSpiritsData.spirits.first { it.id == "yinglong" }
        val boss = DefaultSpiritsData.worldBosses.first()
        val telemetry = MatchTelemetry(
            winnerSpirit = yinglong,
            loserSpirit = boss.companionSpirit,
            winnerRemainingHpRatio = 0.55f,
            winnerShotsFired = 15,
            winnerShotsHit = 11,
            loserShotsFired = 14,
            loserShotsHit = 6,
            durationSeconds = 26,
            averageDistance = 260f
        )

        repo.recordMatchAndEvolve(
            winnerSpirit = yinglong,
            loserSpirit = boss.companionSpirit,
            telemetry = telemetry,
            winnerIsWorldBoss = false,
            loserIsWorldBoss = true
        )

        val ladderIds = repo.allDoctrines.first().map { it.spiritId }.toSet()
        assertTrue("Normal spirit doctrine must be persisted", ladderIds.contains(yinglong.id))
        assertFalse("World Boss companion must NOT pollute ladder doctrines", ladderIds.contains(boss.companionSpirit.id))
    }

    @Test
    fun `parseStructuredEvolutionJson parses valid and partial JSON gracefully`() {
        val switchable = SwitchableUniversalAiRepository()
        val spirits = DefaultSpiritsData.spirits.take(5)
        val local = LocalEvolutionaryAiRepository()
        val doctrines = spirits.associate { it.id to local.createInitialDoctrineForSpirit(it) }

        val validJson = """
            {
              "synergyTitle": "太虚五行大阵",
              "synergyReasoning": "测试推理",
              "recommendedFormationSpiritIds": ["yinglong", "zhuque", "baihu"],
              "skillAdjustments": [
                {
                  "spiritId": "yinglong",
                  "newSkillBurstBias": 0.88,
                  "newPreferredRange": 0.42,
                  "newDodgeSensitivity": 0.91,
                  "newSurvivalPriority": 0.60,
                  "adjustmentReason": "提高绝技频率"
                }
              ]
            }
        """.trimIndent()

        val parsed = switchable.parseStructuredEvolutionJson(
            cycleNumber = 3,
            providerName = "TestProvider",
            isFallbackSample = false,
            statusNotice = "OK",
            jsonString = validJson,
            capturedSpirits = spirits,
            currentDoctrines = doctrines
        )
        assertEquals("太虚五行大阵", parsed.synergyTitle)
        assertEquals(listOf("yinglong", "zhuque", "baihu"), parsed.recommendedFormationSpiritIds)
        assertEquals(1, parsed.skillAdjustments.size)
        assertEquals(0.88f, parsed.skillAdjustments.first().newSkillBurstBias, 0.001f)

        // Partial JSON falls back to defaults without crashing
        val partialParsed = switchable.parseStructuredEvolutionJson(
            cycleNumber = 4,
            providerName = "TestProvider",
            isFallbackSample = false,
            statusNotice = "Partial",
            jsonString = "{}",
            capturedSpirits = spirits,
            currentDoctrines = doctrines
        )
        assertEquals(5, partialParsed.recommendedFormationSpiritIds.size)
        assertTrue(partialParsed.skillAdjustments.isEmpty())
    }

    @Test
    fun `buildCodeSnippet always formats dot decimals under comma decimal locales`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val local = LocalEvolutionaryAiRepository()
            val snippet = local.buildCodeSnippet(
                gen = 2,
                title = "沧溟·游龙风筝流",
                range = 0.68f,
                kite = 0.72f,
                dodge = 0.85f,
                burst = 0.60f,
                flank = 0.55f,
                survival = 0.70f
            )
            assertTrue("Expected dot decimal 0.85 in snippet:\n$snippet", snippet.contains("0.85"))
            assertFalse("Must not contain locale comma decimals like 0,85", snippet.contains("0,85"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `validateCustomEndpointUrl enforces https except local debug hosts`() {
        assertNull(validateCustomEndpointUrl("https://api.openai.com/v1/chat/completions"))
        assertNull(validateCustomEndpointUrl("https://api.deepseek.com/v1/chat/completions"))
        assertNull(validateCustomEndpointUrl("http://localhost:11434/v1/chat/completions"))
        assertNull(validateCustomEndpointUrl("http://127.0.0.1:8080/v1/chat/completions"))
        assertNotNull(validateCustomEndpointUrl("http://evil.example.com/v1/chat/completions"))
        assertNotNull(validateCustomEndpointUrl("ftp://api.openai.com/v1"))
        assertNotNull(validateCustomEndpointUrl("   "))
    }

    @Test
    fun `WanlingPreferencesStore persists and restores economy, relics, autopilot, and encrypted API key`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.example.data.local.WanlingPreferencesStore(context)

        store.saveEconomyAndProgression(
            spiritStones = 4321,
            bossRaidStage = 5,
            unlockedRelics = mapOf("relic_xuanyuan" to 7, "relic_pangu" to 3),
            equippedRelicBySpirit = mapOf("yinglong" to "relic_pangu")
        )
        store.saveAutopilotPrefs(
            com.example.data.local.PersistedAutopilotPrefs(
                isEnabled = false,
                speedMultiplier = 4,
                autoExpeditionEnabled = true,
                autoCaptureEnabled = false,
                autoBreedingEnabled = false,
                autoFormationEnabled = true,
                totalAutoCaptures = 9,
                totalAutoBreeds = 4,
                totalAutoExpeditions = 7,
                totalArenaMatches = 31,
                totalPeriodicEvolutions = 6
            )
        )
        store.saveProviderConfig(
            UniversalProviderConfig(
                providerType = com.example.data.repository.LlmProviderType.OPENAI_COMPATIBLE,
                customEndpointUrl = "https://api.deepseek.com/v1/chat/completions",
                customModelName = "deepseek-chat",
                customApiKey = "sk-persisted-secret-999",
                evolutionIntervalMatches = 5
            )
        )

        val restored = store.loadSnapshot()
        assertEquals(4321, restored.spiritStones)
        assertEquals(5, restored.bossRaidStage)
        assertEquals(7, restored.unlockedRelics["relic_xuanyuan"])
        assertEquals(3, restored.unlockedRelics["relic_pangu"])
        assertEquals("relic_pangu", restored.equippedRelicBySpirit["yinglong"])
        assertFalse(restored.autopilotPrefs.isEnabled)
        assertEquals(4, restored.autopilotPrefs.speedMultiplier)
        assertTrue(restored.autopilotPrefs.autoFormationEnabled)
        assertFalse(restored.autopilotPrefs.autoCaptureEnabled)
        assertEquals(31, restored.autopilotPrefs.totalArenaMatches)
        assertEquals("deepseek-chat", restored.providerConfig.customModelName)
        assertEquals("sk-persisted-secret-999", restored.providerConfig.customApiKey)
    }

    @Test
    fun `room migrations 1_2, 2_3, and 3_4 preserve captured_pets rows and create expected indexes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_to_v4.db"
        context.deleteDatabase(dbName)

        // Create a raw v1 schema SQLite database with a pre-existing row
        val sqliteHelper = object : android.database.sqlite.SQLiteOpenHelper(context, dbName, null, 1) {
            override fun onCreate(sqldb: android.database.sqlite.SQLiteDatabase) {
                sqldb.execSQL(
                    """
                    CREATE TABLE `captured_pets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `spiritId` TEXT NOT NULL,
                        `customNickname` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `potentialIV` INTEGER NOT NULL,
                        `caughtTimestamp` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `formationSlot` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `expeditionFinishTimestamp` INTEGER NOT NULL,
                        `activeExpeditionQuestId` TEXT
                    )
                    """.trimIndent()
                )
                sqldb.execSQL(
                    """
                    INSERT INTO `captured_pets`
                    (spiritId, customNickname, level, potentialIV, caughtTimestamp, isFavorite, formationSlot, notes, expeditionFinishTimestamp, activeExpeditionQuestId)
                    VALUES ('yinglong', '太古应龙', 12, 95, 1700000000000, 1, 1, 'v1老档灵兽', 0, NULL)
                    """.trimIndent()
                )
            }
            override fun onUpgrade(sqldb: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        sqliteHelper.writableDatabase.close()

        // Open via Room v4 with all explicit migrations and verify data + schema integrity
        val migratedDb = Room.databaseBuilder(context, WanlingDatabase::class.java, dbName)
            .addMigrations(
                WanlingDatabase.MIGRATION_1_2,
                WanlingDatabase.MIGRATION_2_3,
                WanlingDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .build()

        try {
            val count = kotlinx.coroutines.runBlocking { migratedDb.capturedPetDao().getCapturedPetCount() }
            assertEquals("Pre-existing v1 row must survive v1->v4 migration", 1, count)
            val pets = kotlinx.coroutines.runBlocking { migratedDb.capturedPetDao().getAllCaptured().first() }
            assertEquals("太古应龙", pets.first().customNickname)
            assertEquals(0L, pets.first().expeditionDurationSeconds)

            // Verify indexes created by MIGRATION_3_4
            val cursor = migratedDb.openHelper.readableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type='index' AND tbl_name IN ('captured_pets', 'autonomous_logs')"
            )
            val indexNames = mutableSetOf<String>()
            cursor.use {
                while (it.moveToNext()) indexNames.add(it.getString(0))
            }
            assertTrue(indexNames.contains("index_captured_pets_spiritId"))
            assertTrue(indexNames.contains("index_captured_pets_formationSlot"))
            assertTrue(indexNames.contains("index_captured_pets_isFavorite"))
            assertTrue(indexNames.contains("index_autonomous_logs_timestamp"))
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
