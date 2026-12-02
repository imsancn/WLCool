package com.example

import com.example.data.local.DefaultSpiritsData
import com.example.data.model.BattlefieldHazardType
import com.example.data.model.RelicEffectType
import com.example.data.model.SkillTrajectoryPattern
import com.example.data.model.SpiritElement
import com.example.data.repository.LocalEvolutionaryAiRepository
import com.example.domain.arena.ArenaActiveHazard
import com.example.domain.arena.ArenaDomainZone
import com.example.domain.arena.ArenaObstacle
import com.example.domain.arena.ArenaProjectile
import com.example.domain.arena.ArenaSimulationEngine
import com.example.domain.arena.FormationSynergySummary
import com.example.domain.arena.computeFormationSynergySummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class ArenaSimulationEngineTest {

    private val aiHelper = LocalEvolutionaryAiRepository()
    private val yinglong = DefaultSpiritsData.spirits.first { it.id == "yinglong" }
    private val zhuque = DefaultSpiritsData.spirits.first { it.id == "zhuque" }
    private val kunlunRealm = DefaultSpiritsData.battlefieldRealms.first { it.id == "realm_kunlun" }

    @Test
    fun `world boss raid uses boss companionSpirit directly`() {
        val engine = ArenaSimulationEngine(Random(42))
        val taotieBoss = DefaultSpiritsData.worldBosses.first { it.id == "boss_taotie" }

        val bundle = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(taotieBoss.companionSpirit),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = taotieBoss,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = false,
            previousEvolution = null
        )

        val red = bundle.state.fighterRed
        assertTrue(red.isWorldBoss)
        assertEquals(taotieBoss.bossName, red.worldBossTitle)
        assertEquals(taotieBoss.companionSpirit.id, red.spirit.id)
        assertTrue("Expected Boss companion spirit name to begin with 凶神·", red.spirit.name.startsWith("凶神·"))
    }

    @Test
    fun `resolveObstacleCollisions pushes fighter cleanly outside obstacle and inside bounds`() {
        val engine = ArenaSimulationEngine(Random(7))
        val pillar = ArenaObstacle(x = 500f, y = 310f, radius = 40f, label = "定海神柱")

        val (rx, ry) = engine.resolveObstacleCollisions(505f, 312f, listOf(pillar))
        val dist = hypot(rx - pillar.x, ry - pillar.y)
        assertTrue("Fighter must be pushed outside obstacle radius + body radius", dist >= pillar.radius + ArenaSimulationEngine.FIGHTER_BODY_RADIUS - 0.1f)

        val (bx, by) = engine.resolveObstacleCollisions(-100f, 999f, listOf(pillar))
        assertEquals(ArenaSimulationEngine.MIN_X, bx, 0.01f)
        assertEquals(ArenaSimulationEngine.MAX_Y, by, 0.01f)
    }

    @Test
    fun `seal crush relic breaks enemy shield and inflicts bonus damage`() {
        val engine = ArenaSimulationEngine(Random(123))
        val sealCrushRelic = DefaultSpiritsData.ancientRelics.first { it.effectType == RelicEffectType.SEAL_CRUSH }

        val base = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong).copy(dodgeSensitivity = 0f),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque).copy(dodgeSensitivity = 0f),
            blueRelic = sealCrushRelic,
            blueRelicLv = 3,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        val redStartHp = base.fighterRed.hp
        val incoming = ArenaProjectile(
            id = 999L,
            fromBlueSide = true,
            skillName = "裂盾神击",
            pattern = SkillTrajectoryPattern.SINGLE_BOLT,
            element = yinglong.element,
            x = base.fighterRed.x - 10f,
            y = base.fighterRed.y,
            vx = 10f,
            vy = 0f,
            radius = 20f,
            damage = 120f,
            isUltimate = true
        )

        val prepared = base.copy(
            fighterRed = base.fighterRed.copy(shield = 500f, vx = 0f, vy = 0f),
            projectiles = listOf(incoming),
            domainZones = emptyList(),
            hazards = emptyList()
        )

        val outcome = engine.stepTick(prepared, isManualPossessionMode = true, manualTargetPoint = null)
        assertTrue("SEAL_CRUSH must shatter target shield", outcome.state.fighterRed.shield < 500f)
        assertTrue("SEAL_CRUSH should deal extra crush damage to HP or heavy shield shred", outcome.state.fighterRed.hp < redStartHp || outcome.state.fighterRed.shield < 200f)
    }

    @Test
    fun `mirror reflect relic returns damage to attacker on projectile impact`() {
        val engine = ArenaSimulationEngine(Random(99))
        val mirrorRelic = DefaultSpiritsData.ancientRelics.first { it.effectType == RelicEffectType.MIRROR_REFLECT }

        val base = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong).copy(dodgeSensitivity = 0f),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque).copy(dodgeSensitivity = 0f),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = mirrorRelic,
            redRelicLv = 2,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        val blueInitialHp = base.fighterBlue.hp
        val proj = ArenaProjectile(
            id = 888L,
            fromBlueSide = true,
            skillName = "神光弹",
            pattern = SkillTrajectoryPattern.SINGLE_BOLT,
            element = yinglong.element,
            x = base.fighterRed.x - 8f,
            y = base.fighterRed.y,
            vx = 8f,
            vy = 0f,
            radius = 22f,
            damage = 300f,
            isUltimate = true
        )

        val prepared = base.copy(
            fighterRed = base.fighterRed.copy(shield = 0f),
            projectiles = listOf(proj),
            domainZones = emptyList(),
            hazards = emptyList()
        )

        val outcome = engine.stepTick(prepared, isManualPossessionMode = true, manualTargetPoint = null)
        assertTrue("Shooter should take reflected damage from MIRROR_REFLECT", outcome.state.fighterBlue.hp < blueInitialHp)
        assertTrue("Should emit mirror reflect callout text", outcome.state.floatingTexts.any { it.text.contains("反震") })
    }

    @Test
    fun `nirvana rebirth saves fighter from lethal law domain damage once`() {
        val engine = ArenaSimulationEngine(Random(11))
        val nirvanaRelic = DefaultSpiritsData.ancientRelics.first { it.effectType == RelicEffectType.NIRVANA_REBIRTH }

        val base = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque),
            blueRelic = nirvanaRelic,
            blueRelicLv = 2,
            redRelic = nirvanaRelic,
            redRelicLv = 2,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        val lethalDomainOnBlue = ArenaDomainZone(
            id = 700L,
            fromBlueSide = false,
            skillName = "焦土劫域",
            sealGlyph = "劫",
            element = SpiritElement.FIRE,
            x = base.fighterBlue.x,
            y = base.fighterBlue.y,
            radius = 200f,
            dpsPerTick = 500f,
            ticksRemaining = 20,
            maxTicks = 20
        )

        val prepared = base.copy(
            fighterBlue = base.fighterBlue.copy(hp = 10f, shield = 0f, hasUsedNirvana = false),
            domainZones = listOf(lethalDomainOnBlue),
            projectiles = emptyList(),
            hazards = emptyList()
        )

        val outcome = engine.stepTick(prepared, isManualPossessionMode = true, manualTargetPoint = null)
        assertNull("Match must NOT finish when Nirvana Rebirth rescues fighter", outcome.finished)
        assertTrue("hasUsedNirvana must flip to true after rescue", outcome.state.fighterBlue.hasUsedNirvana)
        assertTrue("Nirvana Rebirth must restore substantial HP", outcome.state.fighterBlue.hp > base.fighterBlue.maxHp * 0.25f)
    }

    @Test
    fun `domain expansion relic enlarges initial domain zone radius`() {
        val engine = ArenaSimulationEngine(Random(5))
        val domainRelic = DefaultSpiritsData.ancientRelics.first { it.effectType == RelicEffectType.DOMAIN_EXPANSION }

        val withRelic = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque),
            blueRelic = domainRelic,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = false,
            previousEvolution = null
        ).state

        val withoutRelic = engine.createNewMatch(
            matchNumber = 2,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = false,
            previousEvolution = null
        ).state

        assertTrue(
            "DOMAIN_EXPANSION should create larger initial domain zone",
            withRelic.domainZones.first().radius > withoutRelic.domainZones.first().radius
        )
    }

    @Test
    fun `vortex hazard curves projectile even when realm base gravityPullStrength is zero`() {
        val engine = ArenaSimulationEngine(Random(21))
        val zeroGravityRealm = kunlunRealm.copy(gravityPullStrength = 0f, obstacles = emptyList(), hazards = emptyList())

        val base = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = zeroGravityRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        val vortex = ArenaActiveHazard(
            id = 501L,
            type = BattlefieldHazardType.VORTEX_CURRENT,
            label = "乾坤涡流",
            x = 500f,
            y = 500f,
            radius = 120f
        )
        val straightProj = ArenaProjectile(
            id = 502L,
            fromBlueSide = true,
            skillName = "灵弹",
            pattern = SkillTrajectoryPattern.SINGLE_BOLT,
            element = SpiritElement.WATER,
            x = 300f,
            y = 200f,
            vx = 10f,
            vy = 0f,
            radius = 10f,
            damage = 40f
        )

        val prepared = base.copy(
            hazards = listOf(vortex),
            projectiles = listOf(straightProj),
            domainZones = emptyList()
        )
        val outcome = engine.stepTick(prepared, isManualPossessionMode = true, manualTargetPoint = null)
        val movedProj = outcome.state.projectiles.first { it.id == 502L }
        assertTrue("Vortex below projectile should curve vy downward (positive)", movedProj.vy > 0.05f)
    }

    @Test
    fun `timeout winner is decided by HP ratio rather than raw HP`() {
        val engine = ArenaSimulationEngine(Random(33))
        val boss = DefaultSpiritsData.worldBosses.first()

        val base = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(boss.companionSpirit),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = boss,
            bossRaidStage = 2,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        // Blue has 80% HP (~5000 raw HP), Boss has 30% HP (~8000+ raw HP)
        val nearTimeout = base.copy(
            elapsedTicks = ArenaSimulationEngine.MAX_TICKS,
            fighterBlue = base.fighterBlue.copy(hp = base.fighterBlue.maxHp * 0.80f),
            fighterRed = base.fighterRed.copy(hp = base.fighterRed.maxHp * 0.30f),
            projectiles = emptyList(),
            domainZones = emptyList(),
            hazards = emptyList()
        )

        val outcome = engine.stepTick(nearTimeout, isManualPossessionMode = true, manualTargetPoint = null)
        assertNotNull("Match should finish on MAX_TICKS timeout", outcome.finished)
        assertTrue("Higher HP percentage ratio (Blue 80% vs Red 30%) should win timeout", outcome.finished!!.blueWon)
    }

    @Test
    fun `formation synergy increases blue fighter maxHp and triggers wood regen`() {
        val engine = ArenaSimulationEngine(Random(44))
        val fiveElemSpirits = listOf(
            DefaultSpiritsData.spirits.first { it.element == SpiritElement.WATER },
            DefaultSpiritsData.spirits.first { it.element == SpiritElement.FIRE },
            DefaultSpiritsData.spirits.first { it.element == SpiritElement.WOOD },
            DefaultSpiritsData.spirits.last { it.element == SpiritElement.WOOD },
            DefaultSpiritsData.spirits.first { it.element == SpiritElement.METAL }
        )
        val synergy = computeFormationSynergySummary(fiveElemSpirits)
        assertTrue(synergy.regenPerTickRatio > 0f)

        val withSynergy = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = synergy,
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        val wounded = withSynergy.copy(
            fighterBlue = withSynergy.fighterBlue.copy(hp = withSynergy.fighterBlue.maxHp * 0.5f),
            projectiles = emptyList(),
            domainZones = emptyList(),
            hazards = emptyList()
        )
        val afterTick = engine.stepTick(wounded, isManualPossessionMode = true, manualTargetPoint = null)
        assertTrue("Wood synergy should regenerate Blue HP on tick", afterTick.state.fighterBlue.hp > wounded.fighterBlue.hp)
    }

    @Test
    fun `manual skill cast enforces mana cost and cooldown`() {
        val engine = ArenaSimulationEngine(Random(55))
        val state = engine.createNewMatch(
            matchNumber = 1,
            blueSpirit = yinglong,
            redSpirit = zhuque,
            blueDoc = aiHelper.createInitialDoctrineForSpirit(yinglong),
            redDoc = aiHelper.createInitialDoctrineForSpirit(zhuque),
            blueRelic = null,
            blueRelicLv = 1,
            redRelic = null,
            redRelicLv = 1,
            overrideBoss = null,
            bossRaidStage = 1,
            chosenRealm = kunlunRealm,
            formationSynergy = FormationSynergySummary(),
            isManualPossessionMode = true,
            previousEvolution = null
        ).state

        // Insufficient mana for ultimate
        val lowMana = state.copy(fighterBlue = state.fighterBlue.copy(mana = 5f, manualUltCooldownTicks = 0))
        val (_, lowManaErr) = engine.manualCastBlueSkill(lowMana, "本命绝技", null)
        assertNotNull("Should reject ultimate when mana is insufficient", lowManaErr)

        // Enough mana -> succeeds and sets cooldown
        val fullMana = state.copy(fighterBlue = state.fighterBlue.copy(mana = 100f, manualUltCooldownTicks = 0))
        val (afterUlt, okErr) = engine.manualCastBlueSkill(fullMana, "本命绝技", null)
        assertNull("Should succeed with sufficient mana", okErr)
        assertTrue("Ultimate must consume mana", afterUlt.fighterBlue.mana < 100f)
        assertTrue("Ultimate must set manual cooldown", afterUlt.fighterBlue.manualUltCooldownTicks > 0)

        // Immediate second cast rejected due to cooldown
        val (_, cdErr) = engine.manualCastBlueSkill(afterUlt.copy(fighterBlue = afterUlt.fighterBlue.copy(mana = 100f)), "本命绝技", null)
        assertNotNull("Should reject second ultimate while on cooldown", cdErr)
    }
}
