package com.example.domain.arena

import com.example.data.local.AgentDoctrineEntity
import com.example.data.model.AncientRelic
import com.example.data.model.BattlefieldHazardType
import com.example.data.model.BattlefieldRealm
import com.example.data.model.ElementalComboSkill
import com.example.data.model.RelicEffectType
import com.example.data.model.ShanHaiWorldBoss
import com.example.data.model.SkillTrajectoryPattern
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritPet
import com.example.data.repository.EvolvedDoctrineResult
import com.example.data.repository.MatchTelemetry
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin 2D/3D-projected Taixu Arena physics, AI tactics, relic, and World Boss simulation engine.
 * Decoupled from Android/ViewModel so physics can run off the main thread and be unit-tested deterministically.
 */
class ArenaSimulationEngine(
    private val random: Random = Random.Default
) {
    private val entityIdGenerator = AtomicLong(1L)

    fun nextId(): Long = entityIdGenerator.getAndIncrement()

    companion object {
        const val FIGHTER_BODY_RADIUS = 24f
        const val MIN_X = 55f
        const val MAX_X = 945f
        const val MIN_Y = 55f
        const val MAX_Y = 565f
        const val MAX_TICKS = 850
    }

    data class NewMatchBundle(
        val state: ArenaMatchState,
        val blueOdds: Float,
        val redOdds: Float
    )

    /**
     * Constructs a new Arena match.
     * - When [overrideBoss] is non-null, uses [overrideBoss.companionSpirit] directly (preserving `"凶神·"` name,
     *   bespoke boss sculpture, bespoke boss skills, and element).
     * - Applies [formationSynergy] buffs to Blue Fighter so 5-element Formation genuinely affects combat.
     */
    fun createNewMatch(
        matchNumber: Int,
        blueSpirit: SpiritPet,
        redSpirit: SpiritPet,
        blueDoc: AgentDoctrineEntity,
        redDoc: AgentDoctrineEntity,
        blueRelic: AncientRelic?,
        blueRelicLv: Int,
        redRelic: AncientRelic?,
        redRelicLv: Int,
        overrideBoss: ShanHaiWorldBoss?,
        bossRaidStage: Int,
        chosenRealm: BattlefieldRealm,
        formationSynergy: FormationSynergySummary,
        isManualPossessionMode: Boolean,
        previousEvolution: EvolvedDoctrineResult?
    ): NewMatchBundle {
        val effectiveRedSpirit = overrideBoss?.companionSpirit ?: redSpirit
        val blueRelicScale = 1f + (blueRelicLv.coerceAtLeast(1) - 1) * 0.15f
        val redRelicScale = 1f + (redRelicLv.coerceAtLeast(1) - 1) * 0.15f

        val blueMaxHp = blueSpirit.baseHp.toFloat() * 1.15f *
            (1f + (blueRelic?.bonusHpPct ?: 0f) * blueRelicScale) *
            formationSynergy.bonusHpMultiplier

        val bossStageScale = 1f + (bossRaidStage.coerceAtLeast(1) - 1) * 0.22f
        val redMaxHp = if (overrideBoss != null) {
            effectiveRedSpirit.baseHp.toFloat() * overrideBoss.hpMultiplier * bossStageScale *
                (1f + (redRelic?.bonusHpPct ?: 0f) * redRelicScale * 0.5f)
        } else {
            effectiveRedSpirit.baseHp.toFloat() * 1.15f *
                (1f + (redRelic?.bonusHpPct ?: 0f) * redRelicScale)
        }

        val blueOpeningShield = if (blueRelic?.effectType == RelicEffectType.OPENING_AEGIS_SHIELD) {
            blueMaxHp * blueRelic.bonusShieldPct * blueRelicScale
        } else 0f

        val redOpeningShield = when {
            overrideBoss != null -> redMaxHp * 0.18f
            redRelic?.effectType == RelicEffectType.OPENING_AEGIS_SHIELD -> redMaxHp * redRelic.bonusShieldPct * redRelicScale
            else -> 0f
        }

        val bluePower = blueDoc.eloRating + blueRelicLv * 35 + formationSynergy.activeSynergies.size * 25
        val redPower = if (overrideBoss != null) redDoc.eloRating + 220 + bossRaidStage * 25 else redDoc.eloRating
        val diff = (redPower - bluePower).coerceIn(-350, 350)
        val blueOdds = (((1.85f + (diff / 550f)).coerceIn(1.45f, 2.65f)) * 100f).roundToInt() / 100f
        val redOdds = (((1.85f - (diff / 550f)).coerceIn(1.45f, 2.65f)) * 100f).roundToInt() / 100f

        val initialObstacles = chosenRealm.obstacles.map {
            ArenaObstacle(it.x, it.y, it.radius, it.label)
        }
        val initialHazards = chosenRealm.hazards.mapIndexed { idx, spec ->
            ArenaActiveHazard(
                id = nextId(),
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
        val redUltSkill = effectiveRedSpirit.divineSkills.find { it.type == "本命绝技" } ?: effectiveRedSpirit.divineSkills.first()
        val redDisplayName = overrideBoss?.bossName ?: effectiveRedSpirit.name

        val (blueStartX, blueStartY) = resolveObstacleCollisions(
            180f,
            310f + random.nextFloat() * 80f - 40f,
            initialObstacles
        )
        val (redStartX, redStartY) = resolveObstacleCollisions(
            820f,
            310f + random.nextFloat() * 80f - 40f,
            initialObstacles
        )

        val synergyBanner = if (formationSynergy.activeSynergies.isNotEmpty()) {
            "（天罡五极阵加持 ×${formationSynergy.activeSynergies.size}）"
        } else ""

        val matchState = ArenaMatchState(
            matchNumber = matchNumber,
            battlefieldRealm = chosenRealm,
            formationSynergy = formationSynergy,
            fighterBlue = ArenaFighter(
                spirit = blueSpirit,
                doctrine = blueDoc,
                isBlueSide = true,
                x = blueStartX,
                y = blueStartY,
                hp = blueMaxHp,
                maxHp = blueMaxHp,
                shield = blueOpeningShield,
                facingAngleRad = 0f,
                currentIntent = if (isManualPossessionMode) "元神附体·玩家亲控" else "载入「${blueDoc.doctrineTitle}」v${blueDoc.generation}",
                domainCooldownTicks = 18,
                movementCooldownTicks = 12,
                equippedRelic = blueRelic,
                relicForgeLevel = blueRelicLv
            ),
            fighterRed = ArenaFighter(
                spirit = effectiveRedSpirit,
                doctrine = redDoc,
                isBlueSide = false,
                x = redStartX,
                y = redStartY,
                hp = redMaxHp,
                maxHp = redMaxHp,
                shield = redOpeningShield,
                facingAngleRad = PI.toFloat(),
                currentIntent = if (overrideBoss != null) "凶威·${overrideBoss.signatureSkillName}" else "载入「${redDoc.doctrineTitle}」v${redDoc.generation}",
                domainCooldownTicks = 26,
                movementCooldownTicks = 15,
                equippedRelic = redRelic,
                relicForgeLevel = redRelicLv,
                isWorldBoss = overrideBoss != null,
                worldBossTitle = overrideBoss?.bossName
            ),
            domainZones = listOf(
                ArenaDomainZone(
                    id = nextId(),
                    fromBlueSide = true,
                    skillName = blueDomainSkill.name,
                    sealGlyph = blueDomainSkill.sealGlyph,
                    element = blueSpirit.element,
                    x = 340f,
                    y = 310f,
                    radius = if (blueRelic?.effectType == RelicEffectType.DOMAIN_EXPANSION) 165f else 125f,
                    dpsPerTick = if (blueRelic?.effectType == RelicEffectType.DOMAIN_EXPANSION) 5.5f else 4.6f,
                    ticksRemaining = 80,
                    maxTicks = 80
                )
            ),
            sealEffects = listOf(
                ArenaSealEffect(
                    id = nextId(),
                    sealGlyph = chosenRealm.sealGlyph,
                    skillName = chosenRealm.name,
                    element = chosenRealm.primaryElement,
                    x = 500f,
                    y = 220f,
                    ticksRemaining = 34,
                    maxTicks = 34
                ),
                ArenaSealEffect(
                    id = nextId(),
                    sealGlyph = blueDomainSkill.sealGlyph,
                    skillName = blueDomainSkill.name,
                    element = blueSpirit.element,
                    x = 340f,
                    y = 260f,
                    ticksRemaining = 32,
                    maxTicks = 32
                ),
                ArenaSealEffect(
                    id = nextId(),
                    sealGlyph = redUltSkill.sealGlyph,
                    skillName = redDisplayName,
                    element = effectiveRedSpirit.element,
                    x = 760f,
                    y = 260f,
                    ticksRemaining = 28,
                    maxTicks = 28
                )
            ),
            inkBlooms = listOf(
                ArenaInkBloom(
                    id = nextId(),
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
                    "👹 【山海凶兽劫·第 $bossRaidStage 重】上古凶神【${overrideBoss.bossName}】降临【${chosenRealm.name}】（${overrideBoss.specialMechanic}）！$synergyBanner"
                } else {
                    "⚡ 第 $matchNumber 场演武于古战场【${chosenRealm.name}】开启（${chosenRealm.mechanismTitle}）：【${blueSpirit.name}】对决【$redDisplayName】$synergyBanner"
                }
            ),
            lastEvolutionResult = previousEvolution
        )

        return NewMatchBundle(matchState, blueOdds, redOdds)
    }

    /**
     * Hard circular push-out against sacred pillar obstacles and arena boundaries so fighters
     * can never clip into obstacles via walking, vortex pull, or blinking.
     */
    fun resolveObstacleCollisions(
        x: Float,
        y: Float,
        obstacles: List<ArenaObstacle>
    ): Pair<Float, Float> {
        var cx = x.coerceIn(MIN_X, MAX_X)
        var cy = y.coerceIn(MIN_Y, MAX_Y)
        for (obs in obstacles) {
            val dx = cx - obs.x
            val dy = cy - obs.y
            val dist = hypot(dx, dy)
            val minDist = obs.radius + FIGHTER_BODY_RADIUS
            if (dist < minDist) {
                val safeDist = dist.coerceAtLeast(0.001f)
                val nx = if (dist < 0.001f) 1f else dx / safeDist
                val ny = if (dist < 0.001f) 0f else dy / safeDist
                cx = (obs.x + nx * minDist).coerceIn(MIN_X, MAX_X)
                cy = (obs.y + ny * minDist).coerceIn(MIN_Y, MAX_Y)
            }
        }
        return cx to cy
    }

    /**
     * Advances the Arena physics & AI simulation by one tick. Pure functional state transition.
     */
    fun stepTick(
        current: ArenaMatchState,
        isManualPossessionMode: Boolean,
        manualTargetPoint: Pair<Float, Float>?
    ): ArenaTickOutcome {
        val realm = current.battlefieldRealm
        val synergy = current.formationSynergy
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

        // Formation Wood Synergy: gentle per-tick HP regeneration for Blue
        if (synergy.regenPerTickRatio > 0f && blue.hp > 0f) {
            blue = blue.copy(hp = (blue.hp + blue.maxHp * synergy.regenPerTickRatio).coerceAtMost(blue.maxHp))
        }

        val dx = red.x - blue.x
        val dy = red.y - blue.y
        val distBetween = hypot(dx, dy).coerceAtLeast(1f)

        val blueStep = computeFighterAiTick(
            me = blue,
            foe = red,
            realm = realm,
            hazards = current.hazards,
            incomingProjectiles = current.projectiles.filter { !it.fromBlueSide },
            obstacles = obstacles,
            manualPoint = if (isManualPossessionMode) manualTargetPoint else null,
            synergyAtkMultiplier = synergy.bonusAtkMultiplier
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
            incomingProjectiles = current.projectiles.filter { it.fromBlueSide },
            obstacles = obstacles,
            manualPoint = null,
            synergyAtkMultiplier = 1.0f
        )
        red = redStep.updatedFighter
        newProjectiles.addAll(redStep.spawnedProjectiles)
        redStep.spawnedDomain?.let { newDomains.add(it) }
        redStep.spawnedSeal?.let { newSeals.add(it) }
        redStep.spawnedBloom?.let { newBlooms.add(it) }
        newAfterimages.addAll(redStep.spawnedAfterimages)
        redStep.combatLog?.let { feed.add(0, it) }
        redStep.floatingText?.let { newFloating.add(it) }

        // Process Battlefield Interactive Hazards
        val activeVortices = mutableListOf<ArenaActiveHazard>()
        for (hazard in current.hazards) {
            val nextPulse = hazard.pulseTicks + 1
            val updatedHazard = hazard.copy(pulseTicks = nextPulse)
            newHazards.add(updatedHazard)

            when (hazard.type) {
                BattlefieldHazardType.SPIRIT_SPRING -> {
                    if (hypot(blue.x - hazard.x, blue.y - hazard.y) <= hazard.radius) {
                        blue = blue.copy(
                            hp = (blue.hp + 6.5f).coerceAtMost(blue.maxHp),
                            mana = (blue.mana + 1.4f).coerceAtMost(blue.maxMana),
                            currentIntent = "沐浴${hazard.label}回灵"
                        )
                        if (nextPulse % 25 == 0) {
                            newFloating.add(
                                ArenaFloatingText(
                                    id = nextId(),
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
                                    id = nextId(),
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
                    if (nextPulse % 48 == 0) {
                        val eruptElem = realm.primaryElement
                        newBlooms.add(
                            ArenaInkBloom(
                                id = nextId(),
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
                                id = nextId(),
                                sealGlyph = hazard.type.sealGlyph,
                                skillName = hazard.label,
                                element = eruptElem,
                                x = hazard.x,
                                y = (hazard.y - 34f).coerceAtLeast(60f),
                                ticksRemaining = 24,
                                maxTicks = 24
                            )
                        )
                        blue = applyEruptionToFighter(blue, hazard, eruptElem, newFloating)
                        red = applyEruptionToFighter(red, hazard, eruptElem, newFloating)
                    }
                }

                BattlefieldHazardType.VORTEX_CURRENT -> {
                    activeVortices.add(updatedHazard)
                    val sign = if (current.gravityInverted) -1f else 1f
                    val pullPower = (realm.gravityPullStrength.coerceAtLeast(0.75f)) * 1.45f * sign
                    blue = applyVortexToFighter(blue, hazard, pullPower, obstacles)
                    red = applyVortexToFighter(red, hazard, pullPower, obstacles)
                }

                BattlefieldHazardType.PORTAL_GATE -> {
                    blue = applyPortalToFighter(blue, hazard, obstacles, newAfterimages, newSeals, feed)
                    red = applyPortalToFighter(red, hazard, obstacles, newAfterimages, newSeals, feed)
                }

                BattlefieldHazardType.THUNDER_CHAIN -> {
                    if (nextPulse % 36 == 0) {
                        if (hypot(blue.x - hazard.x, blue.y - hazard.y) <= hazard.radius + 15f) {
                            blue = blue.copy(
                                hp = (blue.hp - 55f).coerceAtLeast(40f),
                                mana = (blue.mana + 28f).coerceAtMost(blue.maxMana)
                            )
                            newFloating.add(
                                ArenaFloatingText(
                                    id = nextId(),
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
                                    id = nextId(),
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

        // Process Active Persistent Law Domain Fields
        for (zone in current.domainZones) {
            if (zone.ticksRemaining <= 1) continue
            val target = if (zone.fromBlueSide) red else blue
            val caster = if (zone.fromBlueSide) blue else red
            val distToTarget = hypot(target.x - zone.x, target.y - zone.y)
            val distToCaster = hypot(caster.x - zone.x, caster.y - zone.y)

            if (distToTarget <= zone.radius) {
                val dmg = zone.dpsPerTick * (if (zone.fromBlueSide) synergy.enemyDefenseShredMultiplier else 1f)
                if (zone.fromBlueSide) {
                    red = red.copy(hp = (red.hp - dmg).coerceAtLeast(0f))
                } else {
                    blue = blue.copy(hp = (blue.hp - dmg).coerceAtLeast(0f))
                }
                if (zone.ticksRemaining % 18 == 0) {
                    newFloating.add(
                        ArenaFloatingText(
                            id = nextId(),
                            x = target.x + random.nextFloat() * 18f - 9f,
                            y = target.y - 22f,
                            text = "灵域 -${(dmg * 18f).roundToInt()}",
                            isSkill = true,
                            ticksRemaining = 15
                        )
                    )
                }
            }
            if (distToCaster <= zone.radius) {
                val expansionBonus = if (caster.equippedRelic?.effectType == RelicEffectType.DOMAIN_EXPANSION) 1.25f else 1.0f
                val heal = zone.dpsPerTick * 0.42f * expansionBonus
                if (zone.fromBlueSide) {
                    blue = blue.copy(hp = (blue.hp + heal).coerceAtMost(blue.maxHp))
                } else {
                    red = red.copy(hp = (red.hp + heal).coerceAtMost(red.maxHp))
                }
            }
            newDomains.add(zone.copy(ticksRemaining = zone.ticksRemaining - 1))
        }

        // Process Projectiles & Multi-Pattern Trajectories (including Vortex gravity curving from ANY active vortex hazard!)
        val primaryVortex = activeVortices.firstOrNull()
        for (proj in current.projectiles) {
            val target = if (proj.fromBlueSide) red else blue
            val shooter = if (proj.fromBlueSide) blue else red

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
            } else if (proj.pattern != SkillTrajectoryPattern.PIERCING_LANCE &&
                (realm.gravityPullStrength > 0.1f || primaryVortex != null)
            ) {
                val sign = if (current.gravityInverted) -1f else 1f
                val vxCenter = primaryVortex?.x ?: 500f
                val vyCenter = primaryVortex?.y ?: 310f
                val gDx = vxCenter - proj.x
                val gDy = vyCenter - proj.y
                val gDist = hypot(gDx, gDy).coerceAtLeast(1f)
                val curveStrength = (realm.gravityPullStrength.coerceAtLeast(0.75f)) * 0.28f
                curVx += (gDx / gDist) * curveStrength * sign
                curVy += (gDy / gDist) * curveStrength * sign
            }

            val nx = proj.x + curVx
            val ny = proj.y + curVy

            if (nx < 20f || nx > 980f || ny < 20f || ny > 600f) continue

            val hitObstacle = proj.pattern != SkillTrajectoryPattern.PIERCING_LANCE &&
                obstacles.any { obs -> hypot(nx - obs.x, ny - obs.y) < (obs.radius + proj.radius * 0.55f) }
            if (hitObstacle) {
                newBlooms.add(
                    ArenaInkBloom(
                        id = nextId(),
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
                        id = nextId(),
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
                if (random.nextFloat() < grazeChance && !proj.isUltimate) {
                    newFloating.add(
                        ArenaFloatingText(
                            id = nextId(),
                            x = target.x,
                            y = target.y - 25f,
                            text = if (realm.dodgeBonus > 0f) "幻雾闪避!" else "凌波闪避!",
                            isSkill = true
                        )
                    )
                    continue
                }

                val critBonus = if (proj.fromBlueSide) synergy.bonusCritChance else 0f
                val isCrit = random.nextFloat() < (0.18f + critBonus + (if (proj.isUltimate) 0.25f else 0f))
                val terrainAffinityMult = if (proj.element == realm.primaryElement || proj.element == realm.secondaryElement) 1.18f else 1.0f
                val sealCrushBonus = if (shooter.equippedRelic?.effectType == RelicEffectType.SEAL_CRUSH &&
                    proj.pattern == SkillTrajectoryPattern.GIANT_SEAL
                ) 1.25f else 1.0f
                val defShredMult = if (proj.fromBlueSide) synergy.enemyDefenseShredMultiplier else 1.0f

                val rawDmg = proj.damage * terrainAffinityMult * sealCrushBonus * defShredMult * (if (isCrit) 1.55f else 1.0f)

                // SEAL_CRUSH relic: shatters 35% of target shield before damage absorption
                val effectiveTargetShield = if (shooter.equippedRelic?.effectType == RelicEffectType.SEAL_CRUSH &&
                    proj.pattern == SkillTrajectoryPattern.GIANT_SEAL
                ) {
                    target.shield * 0.65f
                } else {
                    target.shield
                }
                val absorbedByShield = min(effectiveTargetShield, rawDmg)
                val hpDamage = (rawDmg - absorbedByShield).coerceAtLeast(15f)
                val remainingShield = (effectiveTargetShield - absorbedByShield).coerceAtLeast(0f)

                // VAMPIRIC_LEECH uses AncientRelic.lifestealPct scaled by forge level
                val shooterRelic = shooter.equippedRelic
                val shooterScale = 1f + (shooter.relicForgeLevel - 1) * 0.15f
                val leechPct = when {
                    shooterRelic?.effectType == RelicEffectType.VAMPIRIC_LEECH -> {
                        val base = if (shooterRelic.lifestealPct > 0f) shooterRelic.lifestealPct else 0.22f
                        (base * (1f + (shooter.relicForgeLevel - 1) * 0.08f)).coerceAtMost(0.45f)
                    }
                    shooter.isWorldBoss -> 0.14f
                    else -> 0f
                }
                val leechHeal = hpDamage * leechPct

                // MIRROR_REFLECT relic: reflects 22% of incoming projectile damage back to shooter
                val reflectDamage = if (target.equippedRelic?.effectType == RelicEffectType.MIRROR_REFLECT) {
                    hpDamage * (0.22f * (1f + (target.relicForgeLevel - 1) * 0.06f)).coerceAtMost(0.40f)
                } else 0f

                if (proj.fromBlueSide) {
                    blue = blue.copy(
                        shotsHit = blue.shotsHit + 1,
                        hp = (blue.hp + leechHeal - reflectDamage).coerceIn(0f, blue.maxHp)
                    )
                    red = red.copy(
                        hp = (red.hp - hpDamage).coerceAtLeast(0f),
                        shield = remainingShield
                    )
                } else {
                    red = red.copy(
                        shotsHit = red.shotsHit + 1,
                        hp = (red.hp + leechHeal - reflectDamage).coerceIn(0f, red.maxHp)
                    )
                    blue = blue.copy(
                        hp = (blue.hp - hpDamage).coerceAtLeast(0f),
                        shield = remainingShield
                    )
                }

                if (reflectDamage > 1f) {
                    newFloating.add(
                        ArenaFloatingText(
                            id = nextId(),
                            x = shooter.x,
                            y = shooter.y - 24f,
                            text = "破妄反震 -${reflectDamage.roundToInt()}",
                            isSkill = true
                        )
                    )
                }

                newBlooms.add(
                    ArenaInkBloom(
                        id = nextId(),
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
                            id = nextId(),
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
                        id = nextId(),
                        x = target.x + random.nextFloat() * 24f - 12f,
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

        // Unified end-of-tick Nuwa Five-Color Stone Nirvana Rebirth check for BOTH Blue & Red
        // (covers lethal hits from projectiles, Law Domain Zones, AND Eruption Hazards!)
        blue = checkNirvanaRebirth(blue, newFloating, feed)
        red = checkNirvanaRebirth(red, newFloating, feed)

        val nextTicks = current.elapsedTicks + 1
        val nextDistSum = current.distanceSampleSum + distBetween

        val updatedState = current.copy(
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

        if (blue.hp <= 0f || red.hp <= 0f || nextTicks >= MAX_TICKS) {
            val blueHpRatio = (blue.hp / blue.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val redHpRatio = (red.hp / red.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val blueWon = when {
                blue.hp <= 0f && red.hp <= 0f -> blue.shotsHit >= red.shotsHit
                blue.hp <= 0f -> false
                red.hp <= 0f -> true
                // Timeout judge uses HP percentage ratio fairly (not raw HP favoring high-HP World Bosses)
                else -> blueHpRatio >= redHpRatio
            }
            val winner = if (blueWon) blue else red
            val loser = if (blueWon) red else blue
            val avgDist = nextDistSum / nextTicks.coerceAtLeast(1)

            val telemetry = MatchTelemetry(
                winnerSpirit = winner.spirit,
                loserSpirit = loser.spirit,
                winnerRemainingHpRatio = (winner.hp / winner.maxHp.coerceAtLeast(1f)).coerceIn(0.01f, 1f),
                winnerShotsFired = winner.shotsFired,
                winnerShotsHit = winner.shotsHit,
                loserShotsFired = loser.shotsFired,
                loserShotsHit = loser.shotsHit,
                durationSeconds = (nextTicks * 35 / 1000).coerceAtLeast(8),
                averageDistance = avgDist
            )

            return ArenaTickOutcome(
                state = updatedState,
                finished = FinishedMatchSummary(
                    blueWon = blueWon,
                    winner = winner,
                    loser = loser,
                    telemetry = telemetry
                )
            )
        }

        return ArenaTickOutcome(state = updatedState, finished = null)
    }

    private fun checkNirvanaRebirth(
        fighter: ArenaFighter,
        newFloating: MutableList<ArenaFloatingText>,
        feed: MutableList<String>
    ): ArenaFighter {
        val relic = fighter.equippedRelic
        if (fighter.hp <= 0f && !fighter.hasUsedNirvana && relic?.effectType == RelicEffectType.NIRVANA_REBIRTH) {
            val scale = 1f + (fighter.relicForgeLevel - 1) * 0.08f
            val rebirthHp = (fighter.maxHp * (0.40f * scale).coerceAtMost(0.65f))
            val shieldPct = if (relic.bonusShieldPct > 0f) relic.bonusShieldPct else 0.20f
            val rebirthShield = fighter.maxHp * shieldPct * scale
            newFloating.add(
                ArenaFloatingText(
                    id = nextId(),
                    x = fighter.x,
                    y = fighter.y - 34f,
                    text = "★女娲五彩石·补天涅槃★",
                    isCrit = true,
                    isSkill = true
                )
            )
            feed.add(0, "🌈 【${fighter.worldBossTitle ?: fighter.spirit.name}】触发先天古宝【${relic.name}】，于绝境中补天涅槃恢复 ${(rebirthHp / fighter.maxHp * 100f).roundToInt()}% 气血！")
            return fighter.copy(
                hp = rebirthHp,
                shield = rebirthShield,
                hasUsedNirvana = true,
                currentIntent = "五彩补天·涅槃重生!"
            )
        }
        return fighter
    }

    private fun applyEruptionToFighter(
        fighter: ArenaFighter,
        hazard: ArenaActiveHazard,
        eruptElem: SpiritElement,
        newFloating: MutableList<ArenaFloatingText>
    ): ArenaFighter {
        if (hypot(fighter.x - hazard.x, fighter.y - hazard.y) > hazard.radius + 18f) return fighter
        return if (fighter.spirit.element == eruptElem) {
            newFloating.add(
                ArenaFloatingText(
                    id = nextId(),
                    x = fighter.x,
                    y = fighter.y - 28f,
                    text = "汲取地脉 +30灵气",
                    isSkill = true
                )
            )
            fighter.copy(mana = (fighter.mana + 30f).coerceAtMost(fighter.maxMana))
        } else {
            newFloating.add(
                ArenaFloatingText(
                    id = nextId(),
                    x = fighter.x,
                    y = fighter.y - 28f,
                    text = "${hazard.label} -135",
                    isCrit = true
                )
            )
            fighter.copy(hp = (fighter.hp - 135f).coerceAtLeast(0f))
        }
    }

    private fun applyVortexToFighter(
        fighter: ArenaFighter,
        hazard: ArenaActiveHazard,
        pullPower: Float,
        obstacles: List<ArenaObstacle>
    ): ArenaFighter {
        val dist = hypot(hazard.x - fighter.x, hazard.y - fighter.y).coerceAtLeast(1f)
        if (dist > hazard.radius * 1.85f) return fighter
        val resist = if (fighter.spirit.element == SpiritElement.EARTH || fighter.spirit.element == SpiritElement.WATER) 0.5f else 1.0f
        val (nx, ny) = resolveObstacleCollisions(
            fighter.x + ((hazard.x - fighter.x) / dist) * pullPower * resist,
            fighter.y + ((hazard.y - fighter.y) / dist) * pullPower * resist,
            obstacles
        )
        var updated = fighter.copy(x = nx, y = ny)
        if (fighter.spirit.element == SpiritElement.WATER && dist <= hazard.radius) {
            updated = updated.copy(hp = (updated.hp + 3.2f).coerceAtMost(updated.maxHp))
        }
        return updated
    }

    private fun applyPortalToFighter(
        fighter: ArenaFighter,
        hazard: ArenaActiveHazard,
        obstacles: List<ArenaObstacle>,
        newAfterimages: MutableList<ArenaAfterimage>,
        newSeals: MutableList<ArenaSealEffect>,
        feed: MutableList<String>
    ): ArenaFighter {
        if (fighter.portalCooldownTicks > 0 || hypot(fighter.x - hazard.x, fighter.y - hazard.y) > hazard.radius * 0.85f) {
            return fighter
        }
        newAfterimages.add(
            ArenaAfterimage(
                id = nextId(),
                spirit = fighter.spirit,
                element = fighter.spirit.element,
                x = fighter.x,
                y = fighter.y,
                isMutated = fighter.doctrine.generation >= 4,
                ticksRemaining = 18,
                maxTicks = 18
            )
        )
        val (tx, ty) = resolveObstacleCollisions(hazard.targetX, hazard.targetY, obstacles)
        newSeals.add(
            ArenaSealEffect(
                id = nextId(),
                sealGlyph = "門",
                skillName = hazard.label,
                element = SpiritElement.WOOD,
                x = tx,
                y = (ty - 34f).coerceAtLeast(60f),
                ticksRemaining = 24,
                maxTicks = 24
            )
        )
        feed.add(0, "⛩️ 【${fighter.worldBossTitle ?: fighter.spirit.name}】踏入${hazard.label}，瞬间折跃至敌侧发动奇袭！")
        return fighter.copy(
            x = tx,
            y = ty,
            portalCooldownTicks = 65,
            currentIntent = "太虚阵门折跃奇袭!"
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
        incomingProjectiles: List<ArenaProjectile>,
        obstacles: List<ArenaObstacle>,
        manualPoint: Pair<Float, Float>?,
        synergyAtkMultiplier: Float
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

        val hpRatio = me.hp / me.maxHp.coerceAtLeast(1f)
        val nearestSpring = hazards.filter { it.type == BattlefieldHazardType.SPIRIT_SPRING }
            .minByOrNull { hypot(it.x - me.x, it.y - me.y) }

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

        desiredVx += realm.ambientCurrentVx
        desiredVy += realm.ambientCurrentVy

        // Soft steering avoidance around pillars + hard circular push-out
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

        var (nx, ny) = resolveObstacleCollisions(me.x + desiredVx, me.y + desiredVy, obstacles)

        // MANA_HARMONY uses AncientRelic.manaRegenBonus scaled by forge level
        val relic = me.equippedRelic
        val relicScale = 1f + (me.relicForgeLevel - 1) * 0.15f
        val extraManaPerTick = if (relic?.effectType == RelicEffectType.MANA_HARMONY) {
            val bonusPerSec = if (relic.manaRegenBonus > 0f) relic.manaRegenBonus else 2.8f
            bonusPerSec * 0.16f * (1f + (me.relicForgeLevel - 1) * 0.10f)
        } else 0f
        var nextMana = (me.mana + 1.25f * realm.manaRegenMultiplier + extraManaPerTick).coerceAtMost(me.maxMana)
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
                id = nextId(),
                x = nx,
                y = ny - 32f,
                text = "+护体仙盾 ${nextShield.roundToInt()}",
                isSkill = true
            )
            logMsg = "🛡️ 【${me.worldBossTitle ?: me.spirit.name}】残血触发灵识护盾，展开 ${nextShield.roundToInt()} 点真元壁障！"
        }

        var nextFireCooldown = (me.fireCooldownTicks - 1).coerceAtLeast(0)
        var nextDomainCooldown = (me.domainCooldownTicks - 1).coerceAtLeast(0)
        var nextMoveCooldown = (me.movementCooldownTicks - 1).coerceAtLeast(0)
        val nextPortalCooldown = (me.portalCooldownTicks - 1).coerceAtLeast(0)
        val nextManualUltCooldown = (me.manualUltCooldownTicks - 1).coerceAtLeast(0)
        val spawnedProjs = mutableListOf<ArenaProjectile>()
        var nextShotsFired = me.shotsFired
        val isMutated = doc.generation >= 4

        // 1. Law Domain Field deployment (respecting DOMAIN_EXPANSION relic!)
        val domainSkill = me.spirit.divineSkills.find { it.type == "法则灵域" || it.pattern == SkillTrajectoryPattern.DOMAIN_FIELD }
        if (domainSkill != null && nextDomainCooldown == 0 && nextMana >= 36f) {
            val zoneX = (nx * 0.35f + foe.x * 0.65f).coerceIn(140f, 860f)
            val zoneY = (ny * 0.35f + foe.y * 0.65f).coerceIn(110f, 510f)
            val isExpanded = relic?.effectType == RelicEffectType.DOMAIN_EXPANSION
            val radiusMult = if (isExpanded) 1.32f * (1f + (me.relicForgeLevel - 1) * 0.04f).coerceAtMost(1.30f) else 1.0f
            val dpsMult = if (isExpanded) 1.22f else 1.0f
            spawnedDomain = ArenaDomainZone(
                id = nextId(),
                fromBlueSide = me.isBlueSide,
                skillName = domainSkill.name,
                sealGlyph = domainSkill.sealGlyph,
                element = me.spirit.element,
                x = zoneX,
                y = zoneY,
                radius = 132f * radiusMult,
                dpsPerTick = (3.8f + me.spirit.baseSpiritualPower / 150f) * dpsMult * synergyAtkMultiplier,
                ticksRemaining = 92,
                maxTicks = 92
            )
            spawnedSeal = ArenaSealEffect(
                id = nextId(),
                sealGlyph = domainSkill.sealGlyph,
                skillName = domainSkill.name,
                element = me.spirit.element,
                x = zoneX,
                y = (zoneY - 40f).coerceAtLeast(65f),
                ticksRemaining = 34,
                maxTicks = 34
            )
            spawnedBloom = ArenaInkBloom(
                id = nextId(),
                element = me.spirit.element,
                x = zoneX,
                y = zoneY,
                maxRadius = 110f * if (isExpanded) 1.2f else 1f,
                ticksRemaining = 24,
                maxTicks = 24
            )
            nextDomainCooldown = 105
            nextMana = (nextMana - 32f).coerceAtLeast(0f)
            intentLabel = "展开灵域·${domainSkill.name}"
            logMsg = "☯️ 【${me.worldBossTitle ?: me.spirit.name}】祭出古篆「${domainSkill.sealGlyph}」字法印，展开法则灵域「${domainSkill.name}」！"
        }

        // 2. Blink Teleport or Savage Charge (only when not under player manual waypoint)
        val moveSkill = me.spirit.divineSkills.find {
            it.pattern == SkillTrajectoryPattern.BLINK_STEP || it.pattern == SkillTrajectoryPattern.SAVAGE_CHARGE
        }
        if (manualPoint == null && nextMoveCooldown == 0 && (moveSkill != null || projDist < 55f || distToFoe > 390f)) {
            val isCharge = moveSkill?.pattern == SkillTrajectoryPattern.SAVAGE_CHARGE || distToFoe > 360f
            val stepCount = 3
            val rawJumpX: Float
            val rawJumpY: Float
            if (isCharge) {
                rawJumpX = nx + dirX * 125f
                rawJumpY = ny + dirY * 125f
            } else {
                val sideSign = if (random.nextBoolean()) 1f else -1f
                rawJumpX = nx - dirY * sideSign * 115f + dirX * 45f
                rawJumpY = ny + dirX * sideSign * 115f + dirY * 45f
            }
            val (jumpX, jumpY) = resolveObstacleCollisions(rawJumpX, rawJumpY, obstacles)
            for (s in 0 until stepCount) {
                val frac = s.toFloat() / stepCount
                spawnedAfterimages.add(
                    ArenaAfterimage(
                        id = nextId(),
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
                    id = nextId(),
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
                    id = nextId(),
                    element = me.spirit.element,
                    x = nx,
                    y = ny,
                    maxRadius = 68f,
                    ticksRemaining = 18,
                    maxTicks = 18
                )
            }
        }

        // 3. Multi-Pattern Projectile Attack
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
            val aimAngle = atan2(predictedY - ny, predictedX - nx)

            val relicAtkMult = 1f + (relic?.bonusAtkPct ?: 0f) * relicScale
            val bossAtkMult = if (me.isWorldBoss) 1.25f else 1.0f
            val baseDmg = (me.spirit.baseAtk * 0.42f + me.spirit.baseSpiritualPower * 0.48f) *
                (if (isUltimate) 1.48f else 0.92f) * relicAtkMult * bossAtkMult * synergyAtkMultiplier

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
                                id = nextId(),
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
                            id = nextId(),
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
                            id = nextId(),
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
                            id = nextId(),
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

            // EXTRA_SWORD_BOLT uses AncientRelic.extraProjectiles
            if (relic?.effectType == RelicEffectType.EXTRA_SWORD_BOLT) {
                val extraCount = relic.extraProjectiles.coerceAtLeast(1)
                for (e in 0 until extraCount) {
                    val spread = 0.08f * (if (e % 2 == 0) 1f else -1f) * (1 + e / 2)
                    val a = aimAngle + spread
                    spawnedProjs.add(
                        ArenaProjectile(
                            id = nextId(),
                            fromBlueSide = me.isBlueSide,
                            skillName = "${relic.name}·皇道剑气",
                            sealGlyph = relic.sealGlyph,
                            pattern = SkillTrajectoryPattern.PIERCING_LANCE,
                            element = relic.element,
                            x = nx + cos(a) * 30f,
                            y = ny + sin(a) * 30f,
                            vx = cos(a) * 15.2f,
                            vy = sin(a) * 15.2f,
                            radius = 14f,
                            damage = baseDmg * 0.52f,
                            isUltimate = false
                        )
                    )
                }
            }

            nextMana = (nextMana - (if (isUltimate) 44f else 24f)).coerceAtLeast(0f)
            nextFireCooldown = if (isUltimate) 22 else 14
            nextShotsFired += spawnedProjs.size
            intentLabel = "${chosenSkill.pattern.label}·${chosenSkill.name}"

            if (isUltimate) {
                if (spawnedSeal == null) {
                    spawnedSeal = ArenaSealEffect(
                        id = nextId(),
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
                    id = nextId(),
                    x = nx,
                    y = ny - 34f,
                    text = "★${chosenSkill.name}★",
                    isSkill = true
                )
                logMsg = "🔥 【${me.worldBossTitle ?: me.spirit.name}】凝练古篆「${chosenSkill.sealGlyph}」字真言，释放${chosenSkill.pattern.label}绝技「${chosenSkill.name}」！"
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
                portalCooldownTicks = nextPortalCooldown,
                manualUltCooldownTicks = nextManualUltCooldown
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
    // INTERACTIVE ARENA COMMANDS (Pure State Transitions)
    // =========================================================================

    fun switchRealm(current: ArenaMatchState, chosenRealm: BattlefieldRealm): ArenaMatchState {
        val newObstacles = chosenRealm.obstacles.map { ArenaObstacle(it.x, it.y, it.radius, it.label) }
        val newHazards = chosenRealm.hazards.mapIndexed { idx, spec ->
            ArenaActiveHazard(
                id = nextId(),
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
        val (bx, by) = resolveObstacleCollisions(current.fighterBlue.x, current.fighterBlue.y, newObstacles)
        val (rx, ry) = resolveObstacleCollisions(current.fighterRed.x, current.fighterRed.y, newObstacles)
        val newSeals = (current.sealEffects + ArenaSealEffect(
            id = nextId(),
            sealGlyph = chosenRealm.sealGlyph,
            skillName = chosenRealm.name,
            element = chosenRealm.primaryElement,
            x = 500f,
            y = 250f,
            ticksRemaining = 36,
            maxTicks = 36
        )).takeLast(6)
        val newBlooms = (current.inkBlooms + ArenaInkBloom(
            id = nextId(),
            element = chosenRealm.primaryElement,
            x = 500f,
            y = 310f,
            maxRadius = 140f,
            ticksRemaining = 26,
            maxTicks = 26
        )).takeLast(8)
        val feed = (listOf("🗺️ 天道演化切换古战场至【${chosenRealm.name}】(${chosenRealm.mechanismTitle})！") + current.combatFeed).take(12)

        return current.copy(
            battlefieldRealm = chosenRealm,
            fighterBlue = current.fighterBlue.copy(x = bx, y = by),
            fighterRed = current.fighterRed.copy(x = rx, y = ry),
            obstacles = newObstacles,
            hazards = newHazards,
            sealEffects = newSeals,
            inkBlooms = newBlooms,
            gravityInverted = false,
            combatFeed = feed
        )
    }

    fun triggerHeavenlyTribulation(current: ArenaMatchState): ArenaMatchState {
        var blue = current.fighterBlue
        var red = current.fighterRed
        val newSeals = current.sealEffects.toMutableList()
        val newBlooms = current.inkBlooms.toMutableList()
        val newFloating = current.floatingTexts.toMutableList()

        val strikePoints = listOf(
            Pair(blue.x + random.nextFloat() * 60f - 30f, blue.y + random.nextFloat() * 60f - 30f),
            Pair(red.x + random.nextFloat() * 60f - 30f, red.y + random.nextFloat() * 60f - 30f),
            Pair(500f, 310f)
        )
        strikePoints.forEachIndexed { idx, (sx, sy) ->
            val elem = if (idx % 2 == 0) SpiritElement.THUNDER else SpiritElement.FIRE
            newSeals.add(
                ArenaSealEffect(
                    id = nextId(),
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
                    id = nextId(),
                    element = elem,
                    x = sx.coerceIn(80f, 920f),
                    y = sy.coerceIn(70f, 550f),
                    maxRadius = 115f,
                    ticksRemaining = 24,
                    maxTicks = 24
                )
            )
        }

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
                id = nextId(),
                x = 500f,
                y = 260f,
                text = "⚡天机令·九霄雷火天劫⚡",
                isSkill = true,
                ticksRemaining = 28
            )
        )
        val feed = (listOf("⚡ 御灵师引动【天机令·九霄天劫】，三道紫霄雷火劈落沙盘，雷火灵兽汲取天威、异系灵兽受震！") + current.combatFeed).take(12)

        return current.copy(
            fighterBlue = blue,
            fighterRed = red,
            sealEffects = newSeals.takeLast(6),
            inkBlooms = newBlooms.takeLast(8),
            floatingTexts = newFloating,
            combatFeed = feed
        )
    }

    fun toggleGravityVortex(current: ArenaMatchState): ArenaMatchState {
        val nextInverted = !current.gravityInverted
        val newHazards = current.hazards.toMutableList()
        if (newHazards.none { it.type == BattlefieldHazardType.VORTEX_CURRENT }) {
            newHazards.add(
                ArenaActiveHazard(
                    id = nextId(),
                    type = BattlefieldHazardType.VORTEX_CURRENT,
                    label = "乾坤引力核心",
                    x = 500f,
                    y = 310f,
                    radius = 150f
                )
            )
        }
        val newSeals = (current.sealEffects + ArenaSealEffect(
            id = nextId(),
            sealGlyph = "渦",
            skillName = if (nextInverted) "斥力排空" else "引力聚拢",
            element = SpiritElement.EARTH,
            x = 500f,
            y = 270f,
            ticksRemaining = 32,
            maxTicks = 32
        )).takeLast(6)
        val newBlooms = (current.inkBlooms + ArenaInkBloom(
            id = nextId(),
            element = SpiritElement.EARTH,
            x = 500f,
            y = 310f,
            maxRadius = 135f,
            ticksRemaining = 24,
            maxTicks = 24
        )).takeLast(8)
        val feed = (listOf(
            if (nextInverted) "🌀 御灵师逆转乾坤涡流为【狂暴斥力场】，震开交战双方与弹道！"
            else "🌀 御灵师激活【太虚引力深渊】，强行牵引双方灵兽与弹道至阵心！"
        ) + current.combatFeed).take(12)

        return current.copy(
            hazards = newHazards.takeLast(6),
            gravityInverted = nextInverted,
            sealEffects = newSeals,
            inkBlooms = newBlooms,
            combatFeed = feed
        )
    }

    fun spawnSpiritSpring(current: ArenaMatchState): ArenaMatchState {
        val blue = current.fighterBlue
        val red = current.fighterRed
        val midX = ((blue.x + red.x) * 0.5f).coerceIn(220f, 780f)
        val midY = ((blue.y + red.y) * 0.5f).coerceIn(140f, 480f)

        val newHazards = (current.hazards.filterNot { it.label == "天赐帝流泉" } + ArenaActiveHazard(
            id = nextId(),
            type = BattlefieldHazardType.SPIRIT_SPRING,
            label = "天赐帝流泉",
            x = midX,
            y = midY,
            radius = 88f
        )).takeLast(6)
        val newSeals = (current.sealEffects + ArenaSealEffect(
            id = nextId(),
            sealGlyph = "泉",
            skillName = "帝流灵泉",
            element = SpiritElement.WATER,
            x = midX,
            y = (midY - 36f).coerceAtLeast(60f),
            ticksRemaining = 32,
            maxTicks = 32
        )).takeLast(6)
        val newBlooms = (current.inkBlooms + ArenaInkBloom(
            id = nextId(),
            element = SpiritElement.WATER,
            x = midX,
            y = midY,
            maxRadius = 105f,
            ticksRemaining = 24,
            maxTicks = 24
        )).takeLast(8)
        val feed = (listOf("🌸 御灵师开启【天赐帝流灵泉】，泉眼内气血与真元急速暴涨，引发双方争夺！") + current.combatFeed).take(12)

        return current.copy(
            fighterBlue = blue.copy(mana = (blue.mana + 30f).coerceAtMost(blue.maxMana)),
            fighterRed = red.copy(mana = (red.mana + 30f).coerceAtMost(red.maxMana)),
            hazards = newHazards,
            sealEffects = newSeals,
            inkBlooms = newBlooms,
            combatFeed = feed
        )
    }

    fun shiftPillarsAndPortals(current: ArenaMatchState): ArenaMatchState {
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
        val nextObstacles = formations.random(random)
        val (bx, by) = resolveObstacleCollisions(current.fighterBlue.x, current.fighterBlue.y, nextObstacles)
        val (rx, ry) = resolveObstacleCollisions(current.fighterRed.x, current.fighterRed.y, nextObstacles)
        val newHazards = (current.hazards.filterNot { it.type == BattlefieldHazardType.PORTAL_GATE } + listOf(
            ArenaActiveHazard(nextId(), BattlefieldHazardType.PORTAL_GATE, "乾天折跃门", 220f, 150f, 56f, 780f, 470f),
            ArenaActiveHazard(nextId(), BattlefieldHazardType.PORTAL_GATE, "坤地折跃门", 780f, 470f, 56f, 220f, 150f)
        )).takeLast(6)
        val newSeals = (current.sealEffects + ArenaSealEffect(
            id = nextId(),
            sealGlyph = "門",
            skillName = "移星换斗",
            element = SpiritElement.WOOD,
            x = 500f,
            y = 260f,
            ticksRemaining = 32,
            maxTicks = 32
        )).takeLast(6)
        val feed = (listOf("⛩️ 御灵师施展【移星换斗】，重排沙盘星柱掩体并贯通乾坤双生折跃阵门！") + current.combatFeed).take(12)

        return current.copy(
            fighterBlue = current.fighterBlue.copy(x = bx, y = by),
            fighterRed = current.fighterRed.copy(x = rx, y = ry),
            obstacles = nextObstacles,
            hazards = newHazards,
            sealEffects = newSeals,
            combatFeed = feed
        )
    }

    fun triggerComboSkill(current: ArenaMatchState, combo: ElementalComboSkill): ArenaMatchState {
        val blue = current.fighterBlue
        val red = current.fighterRed
        val primaryElement = combo.elements.firstOrNull() ?: blue.spirit.element
        val secondaryElement = combo.elements.lastOrNull() ?: red.spirit.element

        val targetX = (blue.x + red.x) * 0.5f
        val targetY = (blue.y + red.y) * 0.5f

        val newZones = (current.domainZones + ArenaDomainZone(
            id = nextId(),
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
        )).takeLast(4)
        val newSeals = (current.sealEffects + ArenaSealEffect(
            id = nextId(),
            sealGlyph = combo.sealGlyph,
            skillName = combo.name,
            element = primaryElement,
            x = targetX,
            y = (targetY - 45f).coerceAtLeast(70f),
            ticksRemaining = 40,
            maxTicks = 40
        )).takeLast(6)
        val newBlooms = (current.inkBlooms + listOf(
            ArenaInkBloom(nextId(), primaryElement, targetX, targetY, 130f, 28, 28),
            ArenaInkBloom(nextId(), secondaryElement, red.x, red.y, 96f, 24, 24)
        )).takeLast(8)

        val baseAngle = atan2(red.y - blue.y, red.x - blue.x)
        val spreadAngles = listOf(-0.28f, -0.14f, 0f, 0.14f, 0.28f)
        val comboProjs = spreadAngles.mapIndexed { idx, offsetRad ->
            val ang = baseAngle + offsetRad
            val elem = if (idx % 2 == 0) primaryElement else secondaryElement
            ArenaProjectile(
                id = nextId(),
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
                damage = 280f * current.formationSynergy.bonusAtkMultiplier,
                isUltimate = true
            )
        }
        val newFloating = current.floatingTexts + ArenaFloatingText(
            id = nextId(),
            x = targetX,
            y = targetY - 38f,
            text = "★羁绊合击·${combo.name}★",
            isSkill = true,
            ticksRemaining = 30
        )
        val feed = (listOf("☯️ 触发五行羁绊合击绝学【${combo.name}】(${combo.sealGlyph}字法印镇压全场)！") + current.combatFeed).take(12)

        return current.copy(
            projectiles = current.projectiles + comboProjs,
            domainZones = newZones,
            sealEffects = newSeals,
            inkBlooms = newBlooms,
            floatingTexts = newFloating,
            combatFeed = feed
        )
    }

    /**
     * Manual Soul-Possession skill cast with fair mana & cooldown checks.
     * Returns Pair(updatedState, rejectionMessageIfOnCooldownOrLowMana).
     */
    fun manualCastBlueSkill(
        current: ArenaMatchState,
        skillCategory: String,
        manualTargetPoint: Pair<Float, Float>?
    ): Pair<ArenaMatchState, String?> {
        val blue = current.fighterBlue
        val red = current.fighterRed
        val toFoeX = red.x - blue.x
        val toFoeY = red.y - blue.y
        val distToFoe = hypot(toFoeX, toFoeY).coerceAtLeast(1f)
        val aimAngle = atan2(toFoeY, toFoeX)

        val relicMult = 1f + (blue.equippedRelic?.bonusAtkPct ?: 0f) * (1f + (blue.relicForgeLevel - 1) * 0.15f)
        val baseDmg = (blue.spirit.baseAtk * 0.45f + blue.spirit.baseSpiritualPower * 0.50f) *
            relicMult * current.formationSynergy.bonusAtkMultiplier

        return when (skillCategory) {
            "主动神通" -> {
                if (blue.fireCooldownTicks > 0) return current to "飞剑齐射调息中，请稍候"
                if (blue.mana < 15f) return current to "真元灵力不足 15，无法释放主动神通"
                val activeSkill = blue.spirit.divineSkills.firstOrNull { it.type == "主动神通" } ?: blue.spirit.divineSkills.first()
                val angles = listOf(-0.15f, 0f, 0.15f)
                val spawned = angles.map { offset ->
                    val a = aimAngle + offset
                    ArenaProjectile(
                        id = nextId(),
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
                }
                val seals = (current.sealEffects + ArenaSealEffect(
                    id = nextId(),
                    sealGlyph = activeSkill.sealGlyph,
                    skillName = activeSkill.name,
                    element = blue.spirit.element,
                    x = blue.x,
                    y = (blue.y - 34f).coerceAtLeast(60f),
                    ticksRemaining = 22,
                    maxTicks = 22
                )).takeLast(6)
                val feed = (listOf("⚔️ [元神手操] 【${blue.spirit.name}】听令齐射「${activeSkill.name}」！") + current.combatFeed).take(12)
                current.copy(
                    fighterBlue = blue.copy(
                        mana = (blue.mana - 15f).coerceAtLeast(0f),
                        fireCooldownTicks = 12,
                        shotsFired = blue.shotsFired + spawned.size,
                        facingAngleRad = aimAngle,
                        currentIntent = "手操·${activeSkill.name}"
                    ),
                    projectiles = current.projectiles + spawned,
                    sealEffects = seals,
                    combatFeed = feed
                ) to null
            }
            "踏虚闪现" -> {
                if (blue.movementCooldownTicks > 0) return current to "踏虚闪现冷却中，请稍候"
                val rawJumpX: Float
                val rawJumpY: Float
                if (manualTargetPoint != null && hypot(manualTargetPoint.first - blue.x, manualTargetPoint.second - blue.y) > 40f) {
                    val dx = manualTargetPoint.first - blue.x
                    val dy = manualTargetPoint.second - blue.y
                    val d = hypot(dx, dy).coerceAtLeast(1f)
                    rawJumpX = blue.x + (dx / d) * 155f
                    rawJumpY = blue.y + (dy / d) * 155f
                } else {
                    rawJumpX = blue.x + (toFoeX / distToFoe) * 135f - (toFoeY / distToFoe) * 65f
                    rawJumpY = blue.y + (toFoeY / distToFoe) * 135f + (toFoeX / distToFoe) * 65f
                }
                val (jumpX, jumpY) = resolveObstacleCollisions(rawJumpX, rawJumpY, current.obstacles)
                val ghosts = (0..3).map { s ->
                    val frac = s / 3f
                    ArenaAfterimage(
                        id = nextId(),
                        spirit = blue.spirit,
                        element = blue.spirit.element,
                        x = blue.x + (jumpX - blue.x) * frac,
                        y = blue.y + (jumpY - blue.y) * frac,
                        isMutated = blue.doctrine.generation >= 4,
                        ticksRemaining = 16 + s * 2,
                        maxTicks = 20
                    )
                }
                val blooms = (current.inkBlooms + ArenaInkBloom(nextId(), blue.spirit.element, jumpX, jumpY, 78f, 18, 18)).takeLast(8)
                val floating = current.floatingTexts + ArenaFloatingText(nextId(), jumpX, jumpY - 28f, "踏虚瞬闪 +护盾!", isSkill = true)
                val feed = (listOf("💨 [元神手操] 【${blue.spirit.name}】化作四道水墨残影踏虚瞬移，并凝练 160 点护体罡气！") + current.combatFeed).take(12)
                current.copy(
                    fighterBlue = blue.copy(
                        x = jumpX,
                        y = jumpY,
                        shield = blue.shield + 160f,
                        movementCooldownTicks = 35,
                        currentIntent = "手操·踏虚瞬移"
                    ),
                    afterimages = (current.afterimages + ghosts).takeLast(10),
                    inkBlooms = blooms,
                    floatingTexts = floating,
                    combatFeed = feed
                ) to null
            }
            "法则灵域" -> {
                if (blue.domainCooldownTicks > 0) return current to "法则灵域冷却中，请稍候"
                if (blue.mana < 30f) return current to "真元灵力不足 30，无法展开法则灵域"
                val domainSkill = blue.spirit.divineSkills.find { it.type == "法则灵域" } ?: blue.spirit.divineSkills.last()
                val radiusBonus = if (blue.equippedRelic?.effectType == RelicEffectType.DOMAIN_EXPANSION) 1.32f else 1.0f
                val zx = (blue.x * 0.3f + red.x * 0.7f).coerceIn(140f, 860f)
                val zy = (blue.y * 0.3f + red.y * 0.7f).coerceIn(110f, 510f)
                val zones = (current.domainZones + ArenaDomainZone(
                    id = nextId(),
                    fromBlueSide = true,
                    skillName = domainSkill.name,
                    sealGlyph = domainSkill.sealGlyph,
                    element = blue.spirit.element,
                    x = zx,
                    y = zy,
                    radius = 138f * radiusBonus,
                    dpsPerTick = 5.4f * relicMult * current.formationSynergy.bonusAtkMultiplier,
                    ticksRemaining = 96,
                    maxTicks = 96
                )).takeLast(4)
                val seals = (current.sealEffects + ArenaSealEffect(
                    id = nextId(),
                    sealGlyph = domainSkill.sealGlyph,
                    skillName = domainSkill.name,
                    element = blue.spirit.element,
                    x = zx,
                    y = (zy - 36f).coerceAtLeast(60f),
                    ticksRemaining = 32,
                    maxTicks = 32
                )).takeLast(6)
                val feed = (listOf("☯️ [元神手操] 【${blue.spirit.name}】强行镇压敌阵，展开法则灵域「${domainSkill.name}」！") + current.combatFeed).take(12)
                current.copy(
                    fighterBlue = blue.copy(
                        mana = (blue.mana - 30f).coerceAtLeast(0f),
                        domainCooldownTicks = 65,
                        currentIntent = "手操·${domainSkill.name}"
                    ),
                    domainZones = zones,
                    sealEffects = seals,
                    combatFeed = feed
                ) to null
            }
            else -> {
                if (blue.manualUltCooldownTicks > 0) return current to "本命绝技调息中，请稍候"
                if (blue.mana < 40f) return current to "真元灵力不足 40，无法祭出本命绝技"
                val ultSkill = blue.spirit.divineSkills.find { it.type == "本命绝技" } ?: blue.spirit.divineSkills.last()
                val fanAngles = listOf(-0.24f, -0.12f, 0f, 0.12f, 0.24f)
                val spawned = fanAngles.map { offset ->
                    val a = aimAngle + offset
                    ArenaProjectile(
                        id = nextId(),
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
                }
                val seals = (current.sealEffects + ArenaSealEffect(
                    id = nextId(),
                    sealGlyph = ultSkill.sealGlyph,
                    skillName = ultSkill.name,
                    element = blue.spirit.element,
                    x = blue.x,
                    y = (blue.y - 38f).coerceAtLeast(60f),
                    ticksRemaining = 34,
                    maxTicks = 34
                )).takeLast(6)
                val blooms = (current.inkBlooms + ArenaInkBloom(nextId(), blue.spirit.element, blue.x, blue.y, 105f, 24, 24)).takeLast(8)
                val floating = current.floatingTexts + ArenaFloatingText(
                    id = nextId(),
                    x = blue.x,
                    y = blue.y - 34f,
                    text = "★手操绝技·${ultSkill.name}★",
                    isCrit = true,
                    isSkill = true
                )
                val feed = (listOf("🔥 [元神手操] 【${blue.spirit.name}】倾尽元神祭出本命绝技「${ultSkill.name}」，漫天金印呼啸而出！") + current.combatFeed).take(12)
                current.copy(
                    fighterBlue = blue.copy(
                        mana = (blue.mana - 40f).coerceAtLeast(0f),
                        manualUltCooldownTicks = 55,
                        shotsFired = blue.shotsFired + spawned.size,
                        facingAngleRad = aimAngle,
                        currentIntent = "手操绝技·${ultSkill.name}"
                    ),
                    projectiles = current.projectiles + spawned,
                    sealEffects = seals,
                    inkBlooms = blooms,
                    floatingTexts = floating,
                    combatFeed = feed
                ) to null
            }
        }
    }
}
