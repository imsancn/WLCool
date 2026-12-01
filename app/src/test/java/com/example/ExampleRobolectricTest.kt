package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("万灵谱", appName)
  }

  @Test
  fun `ai doctrine self-evolution updates generation and elo`() = kotlinx.coroutines.test.runTest {
    val aiRepo = com.example.data.repository.LocalEvolutionaryAiRepository()
    val yinglong = com.example.data.local.DefaultSpiritsData.spirits[0]
    val zhuque = com.example.data.local.DefaultSpiritsData.spirits[1]

    val docA = aiRepo.createInitialDoctrineForSpirit(yinglong)
    val docB = aiRepo.createInitialDoctrineForSpirit(zhuque)

    val telemetry = com.example.data.repository.MatchTelemetry(
      winnerSpirit = yinglong,
      loserSpirit = zhuque,
      winnerRemainingHpRatio = 0.48f,
      winnerShotsFired = 12,
      winnerShotsHit = 8,
      loserShotsFired = 10,
      loserShotsHit = 4,
      durationSeconds = 24,
      averageDistance = 285f
    )

    val result = aiRepo.evolveDoctrinesAfterMatch(docA, docB, telemetry)
    assertEquals(2, result.updatedWinnerDoctrine.generation)
    assertEquals(2, result.updatedLoserDoctrine.generation)
    org.junit.Assert.assertTrue(result.updatedWinnerDoctrine.eloRating > docA.eloRating)
    org.junit.Assert.assertTrue(result.updatedLoserDoctrine.eloRating < docB.eloRating)

    val switchableRepo = com.example.data.repository.SwitchableUniversalAiRepository()
    val spirits = com.example.data.local.DefaultSpiritsData.spirits.take(6)
    val doctrines = spirits.associate { it.id to aiRepo.createInitialDoctrineForSpirit(it) }
    val periodicResult = switchableRepo.runPeriodicFormationAndSkillEvolution(
      cycleNumber = 1,
      recentMatches = listOf(telemetry),
      capturedSpirits = spirits,
      currentDoctrines = doctrines,
      config = com.example.data.repository.UniversalProviderConfig(
        providerType = com.example.data.repository.LlmProviderType.FIREBASE_GEMINI
      )
    )
    assertEquals(5, periodicResult.recommendedFormationSpiritIds.size)
    org.junit.Assert.assertTrue(periodicResult.skillAdjustments.isNotEmpty())
    org.junit.Assert.assertTrue(periodicResult.rawStructuredJson.contains("recommendedFormationSpiritIds"))
  }

  @Test
  fun `miniature weather and realm micro-climate resolve accurately`() {
    val spirits = com.example.data.local.DefaultSpiritsData.spirits
    val yinglong = spirits.first { it.id == "yinglong" }
    val zhuque = spirits.first { it.id == "zhuque" }

    val waterState = com.example.ui.viewmodel.WanlingViewModel.CelestialState(
      "子夜",
      com.example.data.model.SpiritElement.WATER,
      "玄冥暴雨",
      "水系灵脉沸腾"
    )
    val thunderState = com.example.ui.viewmodel.WanlingViewModel.CelestialState(
      "戌亥夜幕",
      com.example.data.model.SpiritElement.THUNDER,
      "九天惊雷",
      "雷系仙兽现世"
    )

    assertEquals(
      com.example.ui.components.MiniatureWeatherType.RAIN_MIST,
      com.example.ui.components.resolveWeatherFromCelestial(waterState)
    )
    assertEquals(
      com.example.ui.components.MiniatureWeatherType.THUNDER_STORM,
      com.example.ui.components.resolveWeatherFromCelestial(thunderState)
    )

    val yinglongClimate = com.example.ui.components.resolveRealmMicroClimate(yinglong)
    val zhuqueClimate = com.example.ui.components.resolveRealmMicroClimate(zhuque)
    org.junit.Assert.assertNotNull(yinglongClimate.realmTitle)
    org.junit.Assert.assertEquals(com.example.ui.components.RealmMicroClimate.NANMING_VOLCANO, zhuqueClimate)
  }
}
