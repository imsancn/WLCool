package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.local.AgentDoctrineEntity
import com.example.data.model.AncientRelic
import com.example.data.model.BattlefieldHazardType
import com.example.data.model.BattlefieldRealm
import com.example.data.model.ElementalComboSkill
import com.example.data.model.ShanHaiWorldBoss
import com.example.data.model.SkillTrajectoryPattern
import com.example.data.model.SpiritPet
import com.example.data.repository.LlmProviderType
import com.example.data.repository.PeriodicEvolutionResult
import com.example.data.repository.UniversalProviderConfig
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.components.ArenaCameraMode
import com.example.ui.components.Camera3DState
import com.example.ui.components.ElementBadge
import com.example.ui.components.FigurineDetailLevel
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.components.arenaScreenToWorld
import com.example.ui.components.arenaWorldToScreen
import com.example.ui.components.drawArena3DPillar
import com.example.ui.components.drawArena3DStageFloor
import com.example.ui.components.drawShanHaiSpiritTotemAt
import com.example.ui.components.drawSpiritFigurine3D
import com.example.ui.components.rememberDivineFigurineBitmaps
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ArenaScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val arenaState by viewModel.arenaState.collectAsState()
    val selectedRealmId by viewModel.selectedRealmId.collectAsState()
    val isManualPossessionMode by viewModel.isManualPossessionMode.collectAsState()
    val bossRaidStage by viewModel.bossRaidStage.collectAsState()
    val activeWorldBoss by viewModel.activeWorldBoss.collectAsState()
    val divinationState by viewModel.divinationState.collectAsState()
    val unlockedRelics by viewModel.unlockedRelics.collectAsState()
    val equippedRelicBySpirit by viewModel.equippedRelicBySpirit.collectAsState()
    val spiritStones by viewModel.spiritStones.collectAsState()
    val doctrines by viewModel.agentDoctrines.collectAsState()
    val autoLogs by viewModel.autonomousLogs.collectAsState()
    val providerConfig by viewModel.providerConfig.collectAsState()
    val latestPeriodicEvolution by viewModel.latestPeriodicEvolution.collectAsState()
    val isPeriodicEvolutionRunning by viewModel.isPeriodicEvolutionRunning.collectAsState()
    val allSpirits = viewModel.allSpirits
    val comboSkills = viewModel.elementalComboSkills
    val battlefieldRealms = viewModel.battlefieldRealms
    val ancientRelics = viewModel.ancientRelics
    val worldBosses = viewModel.worldBosses

    var selectedBottomTab by remember { mutableStateOf(0) } // 0: 凶兽劫与古宝, 1: 灵识基因, 2: 万法神通, 3: 演化API, 4: 太虚天梯, 5: 自治流水
    var showCustomApiDialog by remember { mutableStateOf(false) }
    var arenaCameraMode by remember { mutableStateOf(ArenaCameraMode.PERSPECTIVE_3D) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. In-app Firebase AI & Universal AI Provider Status Banner
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InkSurfaceVariant,
            border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("firebase_ai_notice_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "AI引擎提示",
                            tint = GoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "通用 AI 策略演化接口 · 当前：${providerConfig.providerType.displayName}",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = { selectedBottomTab = 3 },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(24.dp)
                            .testTag("btn_open_ai_provider_hub")
                    ) {
                        Text(text = "切换API/查看演化 ➔", color = JadeLight, fontSize = 10.sp)
                    }
                }
                Text(
                    text = viewModel.firebaseAiNotice,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // 2. Match Header & Quick Match Switcher
        val state = arenaState
        if (state != null) {
            val blue = state.fighterBlue
            val red = state.fighterRed
            val activeRealm = state.battlefieldRealm

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "⚔️ 太虚沙盘演武 #${state.matchNumber}",
                                color = GoldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = activeRealm.primaryElement.color.copy(alpha = 0.22f),
                                border = androidx.compose.foundation.BorderStroke(0.6.dp, activeRealm.primaryElement.color)
                            ) {
                                Text(
                                    text = "古战场：${activeRealm.name}",
                                    color = GoldLight,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = { viewModel.forceNextArenaDuel() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(28.dp)
                                .testTag("btn_next_duel")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "换一场",
                                tint = JadeLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "换一批对决", color = JadeLight, fontSize = 11.sp)
                        }
                    }

                    // Fighter VS HUD Bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FighterHudColumn(
                            fighter = blue,
                            accentColor = JadeLight,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "VS",
                            color = GoldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        FighterHudColumn(
                            fighter = red,
                            accentColor = CinnabarLight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2b. Shan Hai Battlefield Environment Switcher & Active Terrain Law Banner (山海古战场秘境切换栏)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, activeRealm.primaryElement.color.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Random Rotation Option
                        val isRandomMode = selectedRealmId == null
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isRandomMode) JadePrimary.copy(alpha = 0.25f) else InkSurfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isRandomMode) JadeLight else InkBorder
                            ),
                            modifier = Modifier
                                .clickable { viewModel.selectBattlefieldRealm(null) }
                                .testTag("btn_realm_random")
                        ) {
                            Text(
                                text = "🎲 轮换秘境",
                                color = if (isRandomMode) JadeLight else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }

                        battlefieldRealms.forEach { realm ->
                            val isSelected = activeRealm.id == realm.id
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) realm.primaryElement.color.copy(alpha = 0.24f) else InkSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) GoldLight else realm.primaryElement.color.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .clickable { viewModel.selectBattlefieldRealm(realm.id) }
                                    .testTag("btn_realm_${realm.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "「${realm.sealGlyph}」",
                                        color = GoldLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = realm.name,
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    // Active Realm Mechanism & Elemental Buff Description
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(InkBlack)
                                .border(1.2.dp, CinnabarLight, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeRealm.sealGlyph,
                                color = GoldLight,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "【${activeRealm.name} · ${activeRealm.mechanismTitle}】${activeRealm.elementBuffDesc}",
                                color = GoldLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeRealm.mechanismDesc,
                                color = TextSecondary,
                                fontSize = 9.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }

            // 3. 3D Perspective Camera Mode Switcher & Real-Time 3D Bagua Sandbox Canvas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✦ 太虚3D演武视界",
                    color = GoldLight,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArenaCameraMode.values().forEach { mode ->
                        val selected = arenaCameraMode == mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) GoldSecondary.copy(alpha = 0.28f) else InkSurfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (selected) 1.1.dp else 0.7.dp,
                                color = if (selected) GoldLight else InkBorder
                            ),
                            modifier = Modifier
                                .clickable { arenaCameraMode = mode }
                                .testTag("btn_arena_cam_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) GoldLight else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            ArenaSandboxCanvas(
                state = state,
                cameraMode = arenaCameraMode,
                isManualMode = isManualPossessionMode,
                onTapArena = { arenaX, arenaY ->
                    viewModel.manualTapArenaPosition(arenaX, arenaY)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(292.dp)
                    .testTag("arena_2d_canvas")
            )

            // 3.0 🎮 「元神附体」手动微操控制台 (Soul Possession Manual Micro-Control Deck)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isManualPossessionMode) JadePrimary.copy(alpha = 0.14f) else InkCard
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isManualPossessionMode) 1.5.dp else 1.dp,
                    color = if (isManualPossessionMode) JadeLight else GoldSecondary.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isManualPossessionMode) {
                                    "🎮 【元神附体·手操模式】正在亲控青方【${blue.spirit.name}】"
                                } else {
                                    "🤖 【天道AI托管中】可随时开启「元神附体」接管青方灵兽"
                                },
                                color = if (isManualPossessionMode) JadeLight else GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "直接点击上方3D沙盘任意位置即可御令走位，或使用下方方向键与四阶神通按钮实时微操",
                                color = TextSecondary,
                                fontSize = 9.sp
                            )
                        }
                        Button(
                            onClick = { viewModel.toggleManualPossessionMode() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isManualPossessionMode) CinnabarTertiary else JadePrimary,
                                contentColor = if (isManualPossessionMode) GoldLight else InkBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("btn_toggle_manual_possession")
                        ) {
                            Text(
                                text = if (isManualPossessionMode) "切回AI托管" else "🎮 元神附体手操",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Directional Step Buttons + 4 Active Divine Skill Triggers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dirs = listOf(
                            Triple("⬅️左移", -1f, 0f),
                            Triple("⬆️上移", 0f, -1f),
                            Triple("⬇️下移", 0f, 1f),
                            Triple("➡️右移", 1f, 0f)
                        )
                        dirs.forEachIndexed { idx, (label, dx, dy) ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = InkSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, JadeLight.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { viewModel.manualMoveBlueDirection(dx, dy) }
                                    .testTag("btn_manual_dir_$idx")
                            ) {
                                Text(
                                    text = label,
                                    color = JadeLight,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val manualSkills = listOf(
                            Triple("⚔️ 飞剑齐射", "主动神通", JadeLight),
                            Triple("💨 踏虚闪现", "踏虚闪现", ElementWater),
                            Triple("☯️ 展开灵域", "法则灵域", GoldLight),
                            Triple("🔥 本命绝技", "本命绝技", CinnabarLight)
                        )
                        manualSkills.forEachIndexed { idx, (title, cat, tint) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tint.copy(alpha = 0.16f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.manualCastBlueSkill(cat) }
                                    .testTag("btn_manual_skill_$idx")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = title,
                                        color = tint,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = cat,
                                        color = TextSecondary,
                                        fontSize = 8.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3.0b 🎲 「天机论道」气运推演与倍律竞猜栏 (Celestial Divination & Spirit-Stone Wagering)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "🎲 天机论道 · 气运推演",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "当前灵石：$spiritStones",
                                color = JadeLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { viewModel.claimHeavenlySubsidy() },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(22.dp)
                                .testTag("btn_heavenly_subsidy")
                        ) {
                            Text(text = "✨ 领天道赐福(+600灵石)", color = GoldLight, fontSize = 9.sp)
                        }
                    }

                    Text(
                        text = divinationState.lastResultBanner,
                        color = TextPrimary,
                        fontSize = 9.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Bet on Blue (100 / 300)
                        listOf(100, 300).forEach { amt ->
                            val isSelected = divinationState.betOnBlue == true && divinationState.stakeAmount == amt
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSelected) JadePrimary.copy(alpha = 0.30f) else InkSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) JadeLight else JadePrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.placeDivinationStake(true, amt) }
                                    .testTag("btn_bet_blue_$amt")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "押青方【${blue.spirit.name}】",
                                        color = JadeLight,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$amt 灵石 (${divinationState.blueOdds}x)",
                                        color = GoldLight,
                                        fontSize = 8.sp
                                    )
                                }
                            }
                        }

                        // Bet on Red (100 / 300)
                        val redTitle = red.worldBossTitle ?: red.spirit.name
                        listOf(100, 300).forEach { amt ->
                            val isSelected = divinationState.betOnBlue == false && divinationState.stakeAmount == amt
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSelected) CinnabarTertiary.copy(alpha = 0.35f) else InkSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) CinnabarLight else CinnabarTertiary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.placeDivinationStake(false, amt) }
                                    .testTag("btn_bet_red_$amt")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "押朱方【$redTitle】",
                                        color = CinnabarLight,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$amt 灵石 (${divinationState.redOdds}x)",
                                        color = GoldLight,
                                        fontSize = 8.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3a. Interactive Player Battlefield God-Powers (御灵师天机令 · 战场机关实时操控)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, JadePrimary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔮 御灵师天机令 · 实时操控古战场机关（点击改变沙盘战局）",
                            color = JadeLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.gravityInverted) "状态：斥力排空" else "状态：乾坤常轨",
                            color = GoldLight,
                            fontSize = 9.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val godPowers = listOf(
                            Triple("⚡ 降下天劫", "雷火轰击", { viewModel.triggerHeavenlyTribulationHazard() }),
                            Triple("🌀 逆转涡流", if (state.gravityInverted) "切换引力" else "切换斥力", { viewModel.toggleGravityVortexInversion() }),
                            Triple("🌸 开启灵泉", "中心涌泉", { viewModel.spawnImmortalSpiritSpring() }),
                            Triple("⛩️ 移星变阵", "重排折跃", { viewModel.shiftSacredPillarsAndPortals() })
                        )
                        godPowers.forEachIndexed { idx, (title, sub, action) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InkSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { action() }
                                    .testTag("btn_god_power_$idx")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = title,
                                        color = GoldLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = sub,
                                        color = TextSecondary,
                                        fontSize = 8.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3b. Quick-Cast Bar for Five-Element Bond Combo Ultimates (五行羁绊合击速发栏)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = CinnabarTertiary.copy(alpha = 0.24f),
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, GoldLight)
                            ) {
                                Text(
                                    text = "古篆合击",
                                    color = GoldLight,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "五行羁绊合击与法则灵域演练（点击在沙盘引动法印）",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { selectedBottomTab = 2 },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Text(text = "万法总览 ➔", color = GoldLight, fontSize = 10.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        comboSkills.take(3).forEach { combo ->
                            val primaryColor = combo.elements.firstOrNull()?.color ?: GoldLight
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InkSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.triggerComboSkillInArena(combo) }
                                    .testTag("btn_combo_${combo.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CinnabarTertiary.copy(alpha = 0.32f))
                                            .border(1.dp, GoldLight, RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = combo.sealGlyph,
                                            color = GoldLight,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = combo.subtitle,
                                            color = primaryColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = combo.name.substringAfter(" · "),
                                            color = TextPrimary,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Latest Post-Match Evolution Report Banner
            state.lastEvolutionResult?.let { evo ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "🧬", fontSize = 13.sp)
                            Text(
                                text = "上一场战后 AI 灵识基因自演化报告",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = evo.matchSummaryNarrative,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // 5. Sub-navigation tabs (Added 👹四凶与古宝 as Tab 0 for immediate playability!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val subTabs = listOf(
                    "👹四凶与古宝",
                    "灵识基因",
                    "万法神通",
                    "演化API",
                    "天梯(${doctrines.size})",
                    "流水(${autoLogs.size})"
                )
                subTabs.forEachIndexed { idx, title ->
                    val selected = selectedBottomTab == idx
                    FilterChip(
                        selected = selected,
                        onClick = { selectedBottomTab = idx },
                        label = { Text(title, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (idx == 0) CinnabarTertiary else if (idx <= 3) JadePrimary else GoldSecondary,
                            selectedLabelColor = if (idx == 0) GoldLight else InkBlack,
                            containerColor = InkSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("arena_subtab_$idx")
                    )
                }
            }

            when (selectedBottomTab) {
                0 -> {
                    WorldBossAndAncientRelicSection(
                        blueFighter = blue,
                        worldBosses = worldBosses,
                        activeBoss = activeWorldBoss,
                        bossRaidStage = bossRaidStage,
                        ancientRelics = ancientRelics,
                        unlockedRelics = unlockedRelics,
                        equippedRelicBySpirit = equippedRelicBySpirit,
                        spiritStones = spiritStones,
                        onStartBossRaid = { viewModel.startWorldBossRaid(it) },
                        onExitBossRaid = { viewModel.exitWorldBossRaid() },
                        onForgeRelic = { viewModel.forgeOrUpgradeRelic(it) },
                        onEquipRelic = { viewModel.equipRelicOnCurrentBlue(it) }
                    )
                }
                1 -> {
                    DoctrineInspectorSection(
                        blueFighter = blue,
                        redFighter = red,
                        combatFeed = state.combatFeed
                    )
                }
                2 -> {
                    DivineSkillAndComboSection(
                        blueFighter = blue,
                        redFighter = red,
                        comboSkills = comboSkills,
                        onTriggerCombo = { viewModel.triggerComboSkillInArena(it) }
                    )
                }
                3 -> {
                    UniversalAiEvolutionHubSection(
                        providerConfig = providerConfig,
                        latestEvolution = latestPeriodicEvolution,
                        isRunning = isPeriodicEvolutionRunning,
                        allSpirits = allSpirits,
                        onSelectProvider = { type ->
                            viewModel.selectAiProvider(type)
                            if (type == LlmProviderType.OPENAI_COMPATIBLE) {
                                showCustomApiDialog = true
                            }
                        },
                        onConfigureCustomApi = { showCustomApiDialog = true },
                        onTriggerEvolutionNow = { viewModel.triggerPeriodicStrategyEvolution() }
                    )
                }
                4 -> {
                    LeaderboardSection(
                        doctrines = doctrines,
                        allSpirits = allSpirits,
                        onSelectSpiritForDuel = { viewModel.triggerImmediateDuelWithSpirit(it) }
                    )
                }
                5 -> {
                    AutonomousLogSection(logs = autoLogs)
                }
            }
        }
    }

    if (showCustomApiDialog) {
        CustomApiConfigDialog(
            currentConfig = providerConfig,
            onDismiss = { showCustomApiDialog = false },
            onSave = { endpoint, model, apiKey ->
                viewModel.updateCustomApiSettings(endpoint, model, apiKey)
                showCustomApiDialog = false
            }
        )
    }
}

@Composable
private fun FighterHudColumn(
    fighter: WanlingViewModel.ArenaFighter,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShanHaiSpiritPortrait(
                    spirit = fighter.spirit,
                    size = 28.dp,
                    isMutated = fighter.doctrine.generation >= 4
                )
                Text(
                    text = fighter.worldBossTitle ?: fighter.spirit.name,
                    color = if (fighter.isWorldBoss) GoldLight else TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (fighter.isWorldBoss) "👹 凶神" else "ELO ${fighter.doctrine.eloRating}",
                color = GoldLight,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        val relicTag = fighter.equippedRelic?.let { " · 佩「${it.name}+${fighter.relicForgeLevel}」" } ?: ""
        Text(
            text = "Gen.${fighter.doctrine.generation} · ${fighter.doctrine.doctrineTitle}$relicTag",
            color = accentColor,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // HP Bar
        val hpRatio = (fighter.hp / fighter.maxHp).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { hpRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = accentColor,
            trackColor = InkBorder
        )

        // Mana + Intent row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "HP:${fighter.hp.roundToInt()} ${if (fighter.shield > 1f) "盾:${fighter.shield.roundToInt()}" else ""}",
                color = TextSecondary,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = fighter.currentIntent,
                color = GoldLight,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArenaSandboxCanvas(
    state: WanlingViewModel.ArenaMatchState,
    cameraMode: ArenaCameraMode = ArenaCameraMode.PERSPECTIVE_3D,
    isManualMode: Boolean = false,
    onTapArena: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val realm = state.battlefieldRealm
    val realmColor = realm.primaryElement.color
    val secondaryRealmColor = realm.secondaryElement.color
    val divineBitmaps = rememberDivineFigurineBitmaps()

    val targetPerspective = when (cameraMode) {
        ArenaCameraMode.PERSPECTIVE_3D -> 1.0f
        ArenaCameraMode.ISOMETRIC_25D -> 0.56f
        ArenaCameraMode.TOP_DOWN_TACTICAL -> 0.0f
    }
    val perspectiveFactor by animateFloatAsState(
        targetValue = targetPerspective,
        animationSpec = tween(durationMillis = 380),
        label = "arena_3d_perspective"
    )

    // Dynamic Impact Camera Micro-Shake triggered on heavy HP drops, combo blooms & tribulations
    var shakeOffset by remember { mutableStateOf(Offset.Zero) }
    var lastTotalHp by remember(state.matchNumber) { mutableFloatStateOf(state.fighterBlue.hp + state.fighterRed.hp) }
    var lastBloomCount by remember(state.matchNumber) { mutableIntStateOf(state.inkBlooms.size) }
    var shakeTriggerId by remember { mutableIntStateOf(0) }
    var shakeStrength by remember { mutableFloatStateOf(0f) }

    val curTotalHp = state.fighterBlue.hp + state.fighterRed.hp
    LaunchedEffect(curTotalHp, state.inkBlooms.size) {
        val hpDrop = lastTotalHp - curTotalHp
        val newBloom = state.inkBlooms.size > lastBloomCount
        if (hpDrop > 18f || newBloom) {
            shakeStrength = when {
                hpDrop > 140f || newBloom -> 8.5f
                hpDrop > 65f -> 5.5f
                else -> 3.2f
            }
            shakeTriggerId++
        }
        lastTotalHp = curTotalHp
        lastBloomCount = state.inkBlooms.size
    }

    LaunchedEffect(shakeTriggerId) {
        if (shakeTriggerId > 0 && shakeStrength > 0.5f) {
            val frames = 10
            for (f in 0 until frames) {
                val decay = 1f - (f.toFloat() / frames)
                val sx = sin(f * 2.7f) * shakeStrength * decay
                val sy = cos(f * 3.1f) * shakeStrength * 0.72f * decay
                shakeOffset = Offset(sx, sy)
                kotlinx.coroutines.delay(18L)
            }
            shakeOffset = Offset.Zero
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "arena_sandbox_fx")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing)
        ),
        label = "sandbox_phase"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(InkBlack)
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(GoldLight.copy(alpha = 0.8f), realmColor.copy(alpha = 0.7f), secondaryRealmColor.copy(alpha = 0.6f), GoldDark)
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(perspectiveFactor) {
                detectTapGestures { offset ->
                    val worldPt = arenaScreenToWorld(
                        screenPos = offset,
                        canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                        perspectiveFactor = perspectiveFactor
                    )
                    onTapArena(worldPt.x, worldPt.y)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleX = size.width / 1000f
            val scaleY = size.height / 620f
            val center = arenaWorldToScreen(500f, 310f, 0f, size, perspectiveFactor, shakeOffset).pos

            // 0. 3D Perspective Floating Jade/Obsidian Arena Slab, Grid & Tilted Bagua Compass
            drawArena3DStageFloor(
                realmColor = realmColor,
                secondaryRealmColor = secondaryRealmColor,
                perspectiveFactor = perspectiveFactor,
                animPhase = animPhase,
                shakeOffset = shakeOffset
            )

            // Realm-Specific Environmental Art Details (六大秘境专属地貌纹理)
            when (realm.id) {
                "realm_kunlun" -> {
                    // 昆仑太极仙台: Rotating Yin-Yang curves & drifting golden cloud-scrolls
                    for (c in 0..3) {
                        val cxCloud = size.width * (0.18f + c * 0.22f) + sin(animPhase + c) * 12f
                        val cyCloud = size.height * (if (c % 2 == 0) 0.16f else 0.84f)
                        drawCircle(
                            color = GoldLight.copy(alpha = 0.12f),
                            radius = 28f,
                            center = Offset(cxCloud, cyCloud),
                            style = Stroke(width = 1.2f)
                        )
                    }
                }
                "realm_buzhou" -> {
                    // 不周山断界古墟: Jagged spatial rift fissures across the floor
                    for (rIdx in -1..1) {
                        val rift = Path().apply {
                            moveTo(size.width * (0.22f + rIdx * 0.12f), size.height * 0.12f)
                            lineTo(size.width * (0.45f + rIdx * 0.08f), size.height * 0.44f)
                            lineTo(size.width * (0.38f + rIdx * 0.10f), size.height * 0.62f)
                            lineTo(size.width * (0.68f + rIdx * 0.12f), size.height * 0.88f)
                        }
                        drawPath(rift, color = realmColor.copy(alpha = 0.25f), style = Stroke(width = 3.2f))
                        drawPath(rift, color = GoldLight.copy(alpha = 0.38f), style = Stroke(width = 1.1f))
                    }
                }
                "realm_guixu" -> {
                    // 归墟寒溟九渊: Flowing abyssal ocean current wave lines across arena
                    for (wRow in 1..4) {
                        val wy = size.height * (wRow / 5f)
                        val wave = Path().apply {
                            moveTo(0f, wy)
                            cubicTo(
                                size.width * 0.33f, wy + sin(animPhase + wRow) * 18f,
                                size.width * 0.66f, wy - cos(animPhase + wRow) * 18f,
                                size.width, wy
                            )
                        }
                        drawPath(wave, color = ElementWater.copy(alpha = 0.22f), style = Stroke(width = 1.6f))
                    }
                }
                "realm_nanming" -> {
                    // 南明离火熔岩窟: Glowing subterranean magma veins & rising fire embers
                    for (v in 0..5) {
                        val ang = v * (PI.toFloat() / 3f)
                        val vein = Path().apply {
                            moveTo(center.x, center.y)
                            quadraticTo(
                                center.x + cos(ang + 0.3f) * size.width * 0.22f,
                                center.y + sin(ang + 0.3f) * size.height * 0.22f,
                                center.x + cos(ang) * size.width * 0.46f,
                                center.y + sin(ang) * size.height * 0.46f
                            )
                        }
                        drawPath(vein, color = CinnabarLight.copy(alpha = 0.22f), style = Stroke(width = 2.4f))
                        drawPath(vein, color = GoldLight.copy(alpha = 0.30f), style = Stroke(width = 0.9f))
                    }
                }
                "realm_qingqiu" -> {
                    // 青丘迷雾桃花阵: Drifting peach-blossom petals & pink-jade mirage mist
                    for (p in 0 until 14) {
                        val px = (size.width * ((p * 0.077f + animPhase * 0.05f) % 1f))
                        val py = (size.height * ((p * 0.13f + sin(animPhase + p) * 0.04f).coerceIn(0.05f, 0.95f)))
                        drawCircle(color = Color(0xFFFF758F).copy(alpha = 0.45f), radius = 3.5f, center = Offset(px, py))
                        drawCircle(color = GoldLight.copy(alpha = 0.35f), radius = 1.6f, center = Offset(px + 2f, py - 1f))
                    }
                }
                "realm_leichi" -> {
                    // 九天雷池劫坛: Corner thunder-formation arrays & static arcs
                    for (cornerX in listOf(0.12f, 0.88f)) {
                        for (cornerY in listOf(0.16f, 0.84f)) {
                            val cPt = Offset(size.width * cornerX, size.height * cornerY)
                            drawCircle(color = ElementThunder.copy(alpha = 0.28f), radius = 26f, center = cPt, style = Stroke(width = 1.5f))
                            drawCircle(color = GoldLight.copy(alpha = 0.35f), radius = 16f, center = cPt, style = Stroke(width = 1f))
                        }
                    }
                }
            }

            // 1b. Draw Upgraded Interactive Battlefield Hazards projected onto 3D Floor
            for (hazard in state.hazards) {
                val hProj = arenaWorldToScreen(hazard.x, hazard.y, 0f, size, perspectiveFactor, shakeOffset)
                val hCenter = hProj.pos
                val hRad = hazard.radius * scaleX * hProj.depthScale
                val pulse = (hazard.pulseTicks % 48) / 48f

                when (hazard.type) {
                    BattlefieldHazardType.SPIRIT_SPRING -> {
                        // 帝流灵泉: 8-Petaled Blooming Jade-Gold Immortal Lotus (八瓣金莲瑶池泉)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    JadeLight.copy(alpha = 0.45f),
                                    ElementWater.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.1f
                            ),
                            radius = hRad * 1.1f,
                            center = hCenter
                        )
                        // Expanding water ripple ring
                        drawCircle(
                            color = JadeLight.copy(alpha = 0.72f * (1f - pulse * 0.6f)),
                            radius = hRad * (0.38f + pulse * 0.62f),
                            center = hCenter,
                            style = Stroke(width = 1.8f)
                        )
                        // 8 Blooming Lotus Petals
                        for (petal in 0 until 8) {
                            val pAngle = animPhase * 0.3f + petal * (PI.toFloat() / 4f)
                            val tipX = hCenter.x + cos(pAngle) * (hRad * 0.72f)
                            val tipY = hCenter.y + sin(pAngle) * (hRad * 0.72f)
                            val leftA = pAngle - 0.28f
                            val rightA = pAngle + 0.28f
                            val petalPath = Path().apply {
                                moveTo(hCenter.x, hCenter.y)
                                quadraticTo(
                                    hCenter.x + cos(leftA) * (hRad * 0.46f),
                                    hCenter.y + sin(leftA) * (hRad * 0.46f),
                                    tipX,
                                    tipY
                                )
                                quadraticTo(
                                    hCenter.x + cos(rightA) * (hRad * 0.46f),
                                    hCenter.y + sin(rightA) * (hRad * 0.46f),
                                    hCenter.x,
                                    hCenter.y
                                )
                                close()
                            }
                            drawPath(petalPath, color = JadeLight.copy(alpha = 0.28f))
                            drawPath(petalPath, color = GoldLight.copy(alpha = 0.68f), style = Stroke(width = 1.1f))
                        }
                        drawCircle(color = GoldLight, radius = hRad * 0.14f, center = hCenter)
                    }

                    BattlefieldHazardType.ERUPTION_HAZARD -> {
                        // 地脉火眼/紫霄雷眼: Volcanic/Thunder Crater with Star-Burst Eruption Flare
                        val chargeAlpha = 0.24f + pulse * 0.58f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GoldLight.copy(alpha = chargeAlpha),
                                    CinnabarLight.copy(alpha = chargeAlpha * 0.85f),
                                    ElementFire.copy(alpha = chargeAlpha * 0.4f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.08f
                            ),
                            radius = hRad * 1.08f,
                            center = hCenter
                        )
                        // 8 Radial Magma/Thunder Spokes
                        for (s in 0 until 8) {
                            val sAng = s * (PI.toFloat() / 4f) - animPhase * 0.4f
                            drawLine(
                                color = GoldLight.copy(alpha = 0.55f),
                                start = Offset(hCenter.x + cos(sAng) * hRad * 0.2f, hCenter.y + sin(sAng) * hRad * 0.2f),
                                end = Offset(hCenter.x + cos(sAng) * hRad * (0.5f + 0.45f * pulse), hCenter.y + sin(sAng) * hRad * (0.5f + 0.45f * pulse)),
                                strokeWidth = 1.8f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(
                            color = CinnabarLight.copy(alpha = 0.85f),
                            radius = hRad * pulse.coerceIn(0.18f, 1f),
                            center = hCenter,
                            style = Stroke(width = 2.4f)
                        )
                        drawCircle(
                            color = GoldLight.copy(alpha = 0.65f),
                            radius = hRad,
                            center = hCenter,
                            style = Stroke(
                                width = 1.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), animPhase * 16f)
                            )
                        )
                    }

                    BattlefieldHazardType.VORTEX_CURRENT -> {
                        // 乾坤涡流: 8-Arm Spiral Galaxy Whirlpool with Yin-Yang Core
                        val vColor = if (state.gravityInverted) CinnabarLight else ElementEarth
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    InkBlack.copy(alpha = 0.88f),
                                    vColor.copy(alpha = 0.36f),
                                    GoldSecondary.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.05f
                            ),
                            radius = hRad * 1.05f,
                            center = hCenter
                        )
                        val rot = animPhase * (if (state.gravityInverted) -1.6f else 1.6f)
                        for (arm in 0 until 8) {
                            val a1 = rot + arm * (PI.toFloat() / 4f)
                            val aMid = a1 + (if (state.gravityInverted) -0.45f else 0.45f)
                            val a2 = a1 + (if (state.gravityInverted) -0.95f else 0.95f)
                            val spiralArm = Path().apply {
                                moveTo(hCenter.x + cos(a1) * hRad * 0.16f, hCenter.y + sin(a1) * hRad * 0.16f)
                                quadraticTo(
                                    hCenter.x + cos(aMid) * hRad * 0.58f,
                                    hCenter.y + sin(aMid) * hRad * 0.58f,
                                    hCenter.x + cos(a2) * hRad * 0.96f,
                                    hCenter.y + sin(a2) * hRad * 0.96f
                                )
                            }
                            drawPath(
                                spiralArm,
                                color = (if (arm % 2 == 0) GoldLight else vColor).copy(alpha = 0.62f),
                                style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(color = GoldLight, radius = hRad * 0.16f, center = hCenter, style = Stroke(width = 1.6f))
                    }

                    BattlefieldHazardType.PORTAL_GATE -> {
                        // 太虚阵门: Double-Ring Rotating Space-Time Hexagram Stargate
                        val targetPos = arenaWorldToScreen(hazard.targetX, hazard.targetY, 0f, size, perspectiveFactor, shakeOffset).pos
                        drawLine(
                            color = GoldLight.copy(alpha = 0.24f),
                            start = hCenter,
                            end = targetPos,
                            strokeWidth = 1.4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), -animPhase * 28f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    InkBlack.copy(alpha = 0.85f),
                                    ElementWood.copy(alpha = 0.50f),
                                    GoldLight.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.12f
                            ),
                            radius = hRad * 1.12f,
                            center = hCenter
                        )
                        // Inscribed Rotating Hexagram Star (太虚六芒传送阵)
                        for (tri in 0..1) {
                            val triPath = Path().apply {
                                for (v in 0..2) {
                                    val ang = animPhase * (if (tri == 0) 1.2f else -1.2f) + tri * (PI.toFloat() / 3f) + v * (2f * PI.toFloat() / 3f)
                                    val px = hCenter.x + cos(ang) * hRad * 0.78f
                                    val py = hCenter.y + sin(ang) * hRad * 0.78f
                                    if (v == 0) moveTo(px, py) else lineTo(px, py)
                                }
                                close()
                            }
                            drawPath(
                                triPath,
                                color = if (tri == 0) GoldLight.copy(alpha = 0.80f) else ElementWood.copy(alpha = 0.75f),
                                style = Stroke(width = 1.6f, join = StrokeJoin.Round)
                            )
                        }
                        drawCircle(
                            color = GoldLight,
                            radius = hRad * 0.92f,
                            center = hCenter,
                            style = Stroke(
                                width = 2.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f), animPhase * 24f)
                            )
                        )
                    }

                    BattlefieldHazardType.THUNDER_CHAIN -> {
                        // 导电雷链: Twin Bronze Lightning Coils Connected by Jagged Forked Lightning Arc
                        val leftNode = Offset(hCenter.x - hRad * 1.25f, hCenter.y)
                        val rightNode = Offset(hCenter.x + hRad * 1.25f, hCenter.y)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ElementThunder.copy(alpha = 0.42f),
                                    GoldLight.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = hCenter,
                                radius = hRad * 1.2f
                            ),
                            radius = hRad * 1.2f,
                            center = hCenter
                        )
                        // Multi-segment jagged lightning bolt between leftNode and rightNode
                        val lightningPath = Path().apply {
                            moveTo(leftNode.x, leftNode.y)
                            val segments = 8
                            for (seg in 1 until segments) {
                                val t = seg.toFloat() / segments
                                val lx = leftNode.x + (rightNode.x - leftNode.x) * t
                                val jitter = sin(animPhase * 9f + seg * 2.1f) * (hRad * 0.34f)
                                lineTo(lx, hCenter.y + jitter)
                            }
                            lineTo(rightNode.x, rightNode.y)
                        }
                        drawPath(lightningPath, color = ElementThunder.copy(alpha = 0.85f), style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(lightningPath, color = GoldLight, style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(color = GoldLight, radius = 5.5f, center = leftNode)
                        drawCircle(color = GoldLight, radius = 5.5f, center = rightNode)
                    }
                }
            }

            // 2. Draw Upgraded Persistent Law Domain Fields projected on 3D Arena Floor
            for (zone in state.domainZones) {
                val zProj = arenaWorldToScreen(zone.x, zone.y, 0f, size, perspectiveFactor, shakeOffset)
                val zCenter = zProj.pos
                val zRadius = zone.radius * scaleX * zProj.depthScale
                val lifeRatio = (zone.ticksRemaining.toFloat() / zone.maxTicks.coerceAtLeast(1)).coerceIn(0.15f, 1f)
                val elemColor = zone.element.color

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            elemColor.copy(alpha = 0.32f * lifeRatio),
                            InkBlack.copy(alpha = 0.55f * lifeRatio),
                            elemColor.copy(alpha = 0.16f * lifeRatio),
                            Color.Transparent
                        ),
                        center = zCenter,
                        radius = zRadius
                    ),
                    radius = zRadius,
                    center = zCenter
                )

                // Outer Runic Ring
                drawCircle(
                    color = elemColor.copy(alpha = 0.78f * lifeRatio),
                    radius = zRadius,
                    center = zCenter,
                    style = Stroke(
                        width = 2.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 7f), animPhase * 32f)
                    )
                )
                // Inner Counter-Rotating Gold Ring
                drawCircle(
                    color = GoldLight.copy(alpha = 0.55f * lifeRatio),
                    radius = zRadius * 0.74f,
                    center = zCenter,
                    style = Stroke(
                        width = 1.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), -animPhase * 24f)
                    )
                )

                // Inscribed Sacred Octagram Star inside the Domain
                val rotOffset = animPhase * 0.65f
                for (sq in 0..1) {
                    val squarePath = Path().apply {
                        for (v in 0..3) {
                            val a = rotOffset + sq * (PI.toFloat() / 4f) + v * (PI.toFloat() / 2f)
                            val px = zCenter.x + cos(a) * (zRadius * 0.74f)
                            val py = zCenter.y + sin(a) * (zRadius * 0.74f)
                            if (v == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(
                        squarePath,
                        color = GoldLight.copy(alpha = 0.32f * lifeRatio),
                        style = Stroke(width = 1.2f)
                    )
                }

                for (k in 0 until 12) {
                    val ang = rotOffset + k * (PI.toFloat() / 6f)
                    val innerPt = Offset(
                        zCenter.x + cos(ang) * (zRadius * 0.74f),
                        zCenter.y + sin(ang) * (zRadius * 0.74f)
                    )
                    val outerPt = Offset(
                        zCenter.x + cos(ang) * (zRadius * 0.96f),
                        zCenter.y + sin(ang) * (zRadius * 0.96f)
                    )
                    drawLine(
                        color = GoldLight.copy(alpha = 0.52f * lifeRatio),
                        start = innerPt,
                        end = outerPt,
                        strokeWidth = if (k % 3 == 0) 2.2f else 1.2f
                    )
                }
            }

            // 3. Draw Upgraded Five-Element Ink Wash Blooms projected in 3D
            for (bloom in state.inkBlooms) {
                val bProj = arenaWorldToScreen(bloom.x, bloom.y, 4f * perspectiveFactor, size, perspectiveFactor, shakeOffset)
                val bCenter = bProj.pos
                val progress = 1f - (bloom.ticksRemaining.toFloat() / bloom.maxTicks.coerceAtLeast(1)).coerceIn(0f, 1f)
                val alpha = (1f - progress).coerceIn(0.05f, 1f)
                val curRadius = (bloom.maxRadius * scaleX * bProj.depthScale) * (0.28f + 0.72f * progress)
                val elemColor = bloom.element.color

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            InkBlack.copy(alpha = 0.80f * alpha),
                            elemColor.copy(alpha = 0.55f * alpha),
                            GoldLight.copy(alpha = 0.30f * alpha),
                            Color.Transparent
                        ),
                        center = bCenter,
                        radius = curRadius
                    ),
                    radius = curRadius,
                    center = bCenter
                )
                drawCircle(
                    color = GoldLight.copy(alpha = 0.75f * alpha),
                    radius = curRadius * 0.86f,
                    center = bCenter,
                    style = Stroke(
                        width = 2.6f * alpha,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                    )
                )
                // Organic Ink-Brush Splatter Lobes & Gold Sparks
                for (d in 0 until 8) {
                    val dAng = d * (PI.toFloat() / 4f) + (bloom.id % 7) * 0.25f
                    val dDist = curRadius * (0.62f + (d % 3) * 0.18f)
                    val dropPos = Offset(bCenter.x + cos(dAng) * dDist, bCenter.y + sin(dAng) * dDist)
                    drawCircle(
                        color = (if (d % 3 == 0) GoldLight else elemColor).copy(alpha = 0.68f * alpha),
                        radius = (5.2f - d * 0.35f).coerceAtLeast(2.2f) * alpha,
                        center = dropPos
                    )
                    drawLine(
                        color = elemColor.copy(alpha = 0.48f * alpha),
                        start = Offset(bCenter.x + cos(dAng) * curRadius * 0.25f, bCenter.y + sin(dAng) * curRadius * 0.25f),
                        end = dropPos,
                        strokeWidth = 1.6f * alpha,
                        cap = StrokeCap.Round
                    )
                }
            }

            val blue = state.fighterBlue
            val red = state.fighterRed
            val blueGround = arenaWorldToScreen(blue.x, blue.y, 0f, size, perspectiveFactor, shakeOffset).pos
            val redGround = arenaWorldToScreen(red.x, red.y, 0f, size, perspectiveFactor, shakeOffset).pos

            // 4. Tactical Karma Telemetry Line on 3D Arena Floor
            drawLine(
                color = GoldLight.copy(alpha = 0.24f),
                start = blueGround,
                end = redGround,
                strokeWidth = 1.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), animPhase * 20f)
            )

            // 5. Draw 3D Extruded Sacred Dragon-Carved Jade Pillars (Depth-Sorted Back-to-Front)
            state.obstacles.sortedBy { it.y }.forEach { obs ->
                drawArena3DPillar(
                    worldX = obs.x,
                    worldY = obs.y,
                    worldRadius = obs.radius,
                    realmColor = realmColor,
                    perspectiveFactor = perspectiveFactor,
                    shakeOffset = shakeOffset
                )
            }

            // 6. Draw Upgraded Blink / Savage Charge 3D Afterimages (踏虚瞬移残影)
            for (ghost in state.afterimages) {
                val gProj = arenaWorldToScreen(ghost.x, ghost.y, 16f * perspectiveFactor, size, perspectiveFactor, shakeOffset)
                val gPos = gProj.pos
                val gAlpha = (ghost.ticksRemaining.toFloat() / ghost.maxTicks.coerceAtLeast(1)).coerceIn(0.12f, 0.78f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ghost.element.color.copy(alpha = 0.42f * gAlpha),
                            GoldLight.copy(alpha = 0.20f * gAlpha),
                            Color.Transparent
                        ),
                        center = gPos,
                        radius = 26f * gProj.depthScale
                    ),
                    radius = 26f * gProj.depthScale,
                    center = gPos
                )

                val ghostCam = Camera3DState(yawRad = animPhase * 0.6f, pitchRad = 0.22f, zoom = gProj.depthScale * 0.85f)
                drawSpiritFigurine3D(
                    spirit = ghost.spirit,
                    camera = ghostCam,
                    viewportCenter = gPos,
                    unitPixels = 22f,
                    animPhase = animPhase,
                    isMutated = ghost.isMutated,
                    detailLevel = FigurineDetailLevel.ARENA_MINI,
                    divineBitmaps = divineBitmaps
                )
            }

            // 7. Draw 3D Parabolic Arcing Projectiles & Ground Shadow Trails (3D立体抛物线弹道与影轨)
            for (proj in state.projectiles) {
                val pColor = proj.element.color
                val peakAlt = when {
                    proj.pattern == SkillTrajectoryPattern.GIANT_SEAL -> 42f
                    proj.isUltimate -> 34f
                    else -> 22f
                } * perspectiveFactor

                // Parabolic comet trail + ground shadow trail
                proj.trail.forEachIndexed { idx, pt ->
                    val frac = (idx + 1).toFloat() / (proj.trail.size + 2)
                    val trailAlt = (10f * perspectiveFactor) + sin(frac * PI.toFloat()) * peakAlt
                    val shadowPt = arenaWorldToScreen(pt.first, pt.second, 0f, size, perspectiveFactor, shakeOffset)
                    val airPt = arenaWorldToScreen(pt.first, pt.second, trailAlt, size, perspectiveFactor, shakeOffset)

                    if (perspectiveFactor > 0.1f) {
                        drawOval(
                            color = InkBlack.copy(alpha = frac * 0.42f),
                            topLeft = Offset(shadowPt.pos.x - 5f * shadowPt.depthScale, shadowPt.pos.y - 2.5f * shadowPt.depthScale),
                            size = Size(10f * shadowPt.depthScale, 5f * shadowPt.depthScale)
                        )
                    }
                    drawCircle(
                        color = pColor.copy(alpha = frac * 0.58f),
                        radius = (proj.radius * scaleX * airPt.depthScale * (0.35f + 0.48f * frac)),
                        center = airPt.pos
                    )
                    if (idx % 2 == 0) {
                        drawCircle(
                            color = GoldLight.copy(alpha = frac * 0.48f),
                            radius = (proj.radius * scaleX * airPt.depthScale * 0.25f),
                            center = airPt.pos
                        )
                    }
                }
                val curAlt = (14f * perspectiveFactor) + peakAlt * 0.72f
                val groundProj = arenaWorldToScreen(proj.x, proj.y, 0f, size, perspectiveFactor, shakeOffset)
                val airProj = arenaWorldToScreen(proj.x, proj.y, curAlt, size, perspectiveFactor, shakeOffset)
                val pCenter = airProj.pos
                val pRad = proj.radius * scaleX * airProj.depthScale
                val pAngle = atan2(proj.vy, proj.vx)

                // Dark shadow directly beneath the flying 3D projectile
                if (perspectiveFactor > 0.1f) {
                    drawOval(
                        color = InkBlack.copy(alpha = 0.56f),
                        topLeft = Offset(groundProj.pos.x - pRad * 1.1f, groundProj.pos.y - pRad * 0.48f),
                        size = Size(pRad * 2.2f, pRad * 0.96f)
                    )
                }

                when (proj.pattern) {
                    SkillTrajectoryPattern.PIERCING_LANCE -> {
                        // 贯日长虹飞剑/神枪: Winged Gilded Flying Sword
                        val tip = Offset(pCenter.x + cos(pAngle) * pRad * 2.1f, pCenter.y + sin(pAngle) * pRad * 2.1f)
                        val tail = Offset(pCenter.x - cos(pAngle) * pRad * 2.2f, pCenter.y - sin(pAngle) * pRad * 2.2f)
                        val perpX = -sin(pAngle)
                        val perpY = cos(pAngle)
                        val swordPath = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(pCenter.x + perpX * pRad * 0.65f, pCenter.y + perpY * pRad * 0.65f)
                            lineTo(tail.x, tail.y)
                            lineTo(pCenter.x - perpX * pRad * 0.65f, pCenter.y - perpY * pRad * 0.65f)
                            close()
                        }
                        drawPath(swordPath, color = pColor.copy(alpha = 0.85f))
                        drawPath(swordPath, color = GoldLight, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
                        // Cross-guard wings
                        drawLine(
                            color = GoldLight,
                            start = Offset(pCenter.x + perpX * pRad * 1.25f, pCenter.y + perpY * pRad * 1.25f),
                            end = Offset(pCenter.x - perpX * pRad * 1.25f, pCenter.y - perpY * pRad * 1.25f),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                    }

                    SkillTrajectoryPattern.GIANT_SEAL -> {
                        // 镇岳番天法印: Double-Border Cinnabar & Gold Imperial Stamp with Inner Cross-Runes
                        val boxSide = pRad * 2.3f
                        val half = boxSide / 2f
                        drawRect(
                            color = InkBlack.copy(alpha = 0.90f),
                            topLeft = Offset(pCenter.x - half, pCenter.y - half),
                            size = Size(boxSide, boxSide)
                        )
                        drawRect(
                            color = CinnabarLight,
                            topLeft = Offset(pCenter.x - half, pCenter.y - half),
                            size = Size(boxSide, boxSide),
                            style = Stroke(width = 3.2f)
                        )
                        drawRect(
                            color = GoldLight,
                            topLeft = Offset(pCenter.x - boxSide * 0.36f, pCenter.y - boxSide * 0.36f),
                            size = Size(boxSide * 0.72f, boxSide * 0.72f),
                            style = Stroke(width = 1.6f)
                        )
                        drawLine(GoldLight, Offset(pCenter.x - half * 0.6f, pCenter.y), Offset(pCenter.x + half * 0.6f, pCenter.y), 1.6f)
                        drawLine(GoldLight, Offset(pCenter.x, pCenter.y - half * 0.6f), Offset(pCenter.x, pCenter.y + half * 0.6f), 1.6f)
                    }

                    SkillTrajectoryPattern.HOMING_ORB -> {
                        // 噬魂追星灵珠: Dragon-Pearl Orbited by Rotating Golden Ring Halos
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, pColor, Color.Transparent),
                                center = pCenter,
                                radius = pRad * 1.85f
                            ),
                            radius = pRad * 1.85f,
                            center = pCenter
                        )
                        drawCircle(
                            color = GoldLight,
                            radius = pRad * 1.25f,
                            center = pCenter,
                            style = Stroke(
                                width = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), animPhase * 20f)
                            )
                        )
                        drawCircle(color = pColor, radius = pRad * 0.78f, center = pCenter)
                        drawCircle(color = Color.White, radius = pRad * 0.32f, center = pCenter)
                    }

                    SkillTrajectoryPattern.FAN_SCATTER -> {
                        // 万羽流霞扇: Feathered Crescent Plume Blade
                        val tip = Offset(pCenter.x + cos(pAngle) * pRad * 1.5f, pCenter.y + sin(pAngle) * pRad * 1.5f)
                        val leftWing = Offset(pCenter.x + cos(pAngle + 2.2f) * pRad * 1.2f, pCenter.y + sin(pAngle + 2.2f) * pRad * 1.2f)
                        val rightWing = Offset(pCenter.x + cos(pAngle - 2.2f) * pRad * 1.2f, pCenter.y + sin(pAngle - 2.2f) * pRad * 1.2f)
                        val plume = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(leftWing.x, leftWing.y)
                            quadraticTo(pCenter.x, pCenter.y, rightWing.x, rightWing.y)
                            close()
                        }
                        drawPath(plume, color = pColor)
                        drawPath(plume, color = GoldLight, style = Stroke(width = 1.4f, join = StrokeJoin.Round))
                    }

                    else -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, pColor, Color.Transparent),
                                center = pCenter,
                                radius = pRad * 1.65f
                            ),
                            radius = pRad * 1.65f,
                            center = pCenter
                        )
                        drawCircle(color = pColor, radius = pRad * 0.85f, center = pCenter)
                        if (proj.isUltimate) {
                            drawCircle(
                                color = GoldLight,
                                radius = pRad * 1.22f,
                                center = pCenter,
                                style = Stroke(width = 2.0f)
                            )
                        }
                    }
                }
            }

            // 8. Depth-Sorted 3D Sculpted Spirit Figurines on the 3D Arena Floor (青朱双方3D手办实景交锋)
            listOf(blue to JadePrimary, red to CinnabarTertiary)
                .sortedBy { it.first.y }
                .forEach { (fighter, sideColor) ->
                    val groundProj = arenaWorldToScreen(fighter.x, fighter.y, 0f, size, perspectiveFactor, shakeOffset)
                    val hoverAlt = (22f + sin(animPhase * 2f + fighter.x * 0.01f) * 4f) * (0.25f + 0.75f * perspectiveFactor)
                    val bodyProj = arenaWorldToScreen(fighter.x, fighter.y, hoverAlt, size, perspectiveFactor, shakeOffset)
                    val gPos = groundProj.pos
                    val fPos = bodyProj.pos
                    val radius = 23f * groundProj.depthScale
                    val squashY = 1f - 0.42f * perspectiveFactor
                    val isAscendedMutant = fighter.doctrine.generation >= 4

                    // Perspective Elliptical Ground Shadow & Rotating Elemental Foot-Array
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                InkBlack.copy(alpha = 0.80f),
                                fighter.spirit.element.color.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            center = gPos,
                            radius = radius * 1.65f
                        ),
                        topLeft = Offset(gPos.x - radius * 1.5f, gPos.y - radius * 1.5f * squashY),
                        size = Size(radius * 3.0f, radius * 3.0f * squashY)
                    )
                    drawOval(
                        color = (if (isAscendedMutant) GoldLight else sideColor).copy(alpha = 0.72f),
                        topLeft = Offset(gPos.x - (radius + 6f), gPos.y - (radius + 6f) * squashY),
                        size = Size((radius + 6f) * 2f, (radius + 6f) * 2f * squashY),
                        style = Stroke(
                            width = 1.6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), animPhase * 22f)
                        )
                    )

                    // Directional Golden Sword-Tip Facing Pointer on Arena Floor
                    val pointerTip = Offset(
                        gPos.x + cos(fighter.facingAngleRad) * (radius + 14f),
                        gPos.y + sin(fighter.facingAngleRad) * (radius + 14f) * squashY
                    )
                    val pointerLeft = Offset(
                        gPos.x + cos(fighter.facingAngleRad - 0.28f) * (radius + 3f),
                        gPos.y + sin(fighter.facingAngleRad - 0.28f) * (radius + 3f) * squashY
                    )
                    val pointerRight = Offset(
                        gPos.x + cos(fighter.facingAngleRad + 0.28f) * (radius + 3f),
                        gPos.y + sin(fighter.facingAngleRad + 0.28f) * (radius + 3f) * squashY
                    )
                    val pointerPath = Path().apply {
                        moveTo(pointerTip.x, pointerTip.y)
                        lineTo(pointerLeft.x, pointerLeft.y)
                        lineTo(pointerRight.x, pointerRight.y)
                        close()
                    }
                    drawPath(pointerPath, color = GoldLight)
                    drawPath(pointerPath, color = sideColor, style = Stroke(width = 1.1f))

                    // True 3D Sculpted Spirit Figurine facing toward target with subtle combat pitch!
                    val fighterYaw = -(fighter.facingAngleRad - PI.toFloat() * 0.5f)
                    val fighterCam = Camera3DState(
                        yawRad = fighterYaw,
                        pitchRad = 0.20f + 0.14f * perspectiveFactor,
                        zoom = bodyProj.depthScale * 1.08f,
                        fovDistance = 4.6f
                    )
                    drawSpiritFigurine3D(
                        spirit = fighter.spirit,
                        camera = fighterCam,
                        viewportCenter = fPos,
                        unitPixels = 28f,
                        animPhase = animPhase,
                        isMutated = isAscendedMutant,
                        detailLevel = FigurineDetailLevel.ARENA_MINI,
                        divineBitmaps = divineBitmaps
                    )

                    // 3D Golden Lotus Dome Shield Barrier if active
                    if (fighter.shield > 1f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, GoldLight.copy(alpha = 0.28f), GoldLight.copy(alpha = 0.65f)),
                                center = fPos,
                                radius = radius + 12f
                            ),
                            radius = radius + 12f,
                            center = fPos
                        )
                        drawCircle(
                            color = GoldLight.copy(alpha = 0.72f),
                            radius = radius + 12f,
                            center = fPos,
                            style = Stroke(width = 2.4f)
                        )
                    }

                    // Overhead Dual HP + Mana Bars floating cleanly above the 3D Figurine
                    val barW = 50f * bodyProj.depthScale
                    val hpBarH = 5.5f
                    val mpBarH = 3.0f
                    val hpTopLeft = Offset(fPos.x - barW / 2f, fPos.y - radius * 1.45f - 14f)
                    val mpTopLeft = Offset(fPos.x - barW / 2f, fPos.y - radius * 1.45f - 7.5f)

                    drawRect(color = InkBlack.copy(alpha = 0.88f), topLeft = hpTopLeft, size = Size(barW, hpBarH + mpBarH + 1.5f))
                    val hpPct = (fighter.hp / fighter.maxHp).coerceIn(0f, 1f)
                    drawRect(color = sideColor, topLeft = hpTopLeft, size = Size(barW * hpPct, hpBarH))
                    val mpPct = (fighter.mana / 100f).coerceIn(0f, 1f)
                    drawRect(color = GoldLight, topLeft = mpTopLeft, size = Size(barW * mpPct, mpBarH))
                }
        }

        // Overlay Battlefield Hazard Labels, Domain Labels, Ancient Seal-Script Mantra Stamps, Tactical Intent Labels & Floating Texts
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            val density = LocalDensity.current
            val pxSize = with(density) { Size(w.toPx(), h.toPx()) }

            fun worldToDp(wx: Float, wy: Float, altZ: Float = 0f): Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp> {
                val p = arenaWorldToScreen(wx, wy, altZ, pxSize, perspectiveFactor, shakeOffset).pos
                return with(density) { p.x.toDp() to p.y.toDp() }
            }

            // Top-left Active Battlefield Watermark Tag
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = InkBlack.copy(alpha = 0.84f),
                border = androidx.compose.foundation.BorderStroke(0.9.dp, realmColor.copy(alpha = 0.75f)),
                modifier = Modifier.padding(6.dp)
            ) {
                Text(
                    text = "「${realm.sealGlyph}」${realm.name} · ${cameraMode.label}",
                    color = GoldLight,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Battlefield Interactive Hazard Labels
            state.hazards.forEach { hazard ->
                val (hxRaw, hyRaw) = worldToDp(hazard.x, hazard.y)
                val hx = (hxRaw - 26.dp).coerceIn(4.dp, w - 68.dp)
                val hy = (hyRaw - 8.dp).coerceIn(4.dp, h - 22.dp)
                Text(
                    text = "❖${hazard.label}",
                    color = GoldLight.copy(alpha = 0.82f),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.offset(x = hx, y = hy)
                )
            }

            // Persistent Law Domain Labels
            state.domainZones.forEach { zone ->
                val (zxRaw, zyRaw) = worldToDp(zone.x, zone.y)
                val zx = (zxRaw - 42.dp).coerceIn(4.dp, w - 92.dp)
                val zy = (zyRaw + 14.dp).coerceIn(4.dp, h - 22.dp)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = InkBlack.copy(alpha = 0.85f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, zone.element.color.copy(alpha = 0.8f)),
                    modifier = Modifier.offset(x = zx, y = zy)
                ) {
                    Text(
                        text = "☸ 灵域·${zone.skillName}",
                        color = GoldLight,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // Ancient Seal-Script Mantra Stamps (古籍篆字真言法印 · 双框描金朱砂印)
            state.sealEffects.forEach { seal ->
                val (sxRaw, syRaw) = worldToDp(seal.x, seal.y, 18f * perspectiveFactor)
                val sx = (sxRaw - 24.dp).coerceIn(6.dp, w - 68.dp)
                val sy = (syRaw - 22.dp).coerceIn(6.dp, h - 54.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(x = sx, y = sy)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(CinnabarTertiary.copy(alpha = 0.92f), InkBlack.copy(alpha = 0.94f))
                                )
                            )
                            .border(1.6.dp, GoldLight, RoundedCornerShape(6.dp))
                            .padding(2.5.dp)
                            .border(0.9.dp, CinnabarLight.copy(alpha = 0.9f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = seal.sealGlyph,
                            color = GoldLight,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = InkBlack.copy(alpha = 0.90f),
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, GoldLight.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = seal.skillName,
                            color = GoldLight,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                        )
                    }
                }
            }

            listOf(
                state.fighterBlue to JadeLight,
                state.fighterRed to CinnabarLight
            ).forEach { (fighter, color) ->
                val (xDp, yDp) = worldToDp(fighter.x, fighter.y, 0f)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = InkBlack.copy(alpha = 0.82f),
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, color.copy(alpha = 0.7f)),
                    modifier = Modifier.offset(x = (xDp - 38.dp).coerceIn(4.dp, w - 82.dp), y = (yDp + 10.dp).coerceIn(4.dp, h - 22.dp))
                ) {
                    Text(
                        text = fighter.currentIntent,
                        color = color,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // Floating Combat Damage / Skill Callout Badges
            state.floatingTexts.forEach { ft ->
                val (fxRaw, fyRaw) = worldToDp(ft.x, ft.y, 28f * perspectiveFactor)
                val fx = (fxRaw - 24.dp).coerceIn(6.dp, w - 68.dp)
                val fy = (fyRaw - 10.dp).coerceIn(6.dp, h - 24.dp)
                Text(
                    text = ft.text,
                    color = when {
                        ft.isSkill -> GoldLight
                        ft.isCrit -> CinnabarLight
                        else -> TextPrimary
                    },
                    fontSize = if (ft.isCrit || ft.isSkill) 11.sp else 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.offset(x = fx, y = fy)
                )
            }
        }
    }
}

@Composable
private fun DivineSkillAndComboSection(
    blueFighter: WanlingViewModel.ArenaFighter,
    redFighter: WanlingViewModel.ArenaFighter,
    comboSkills: List<ElementalComboSkill>,
    onTriggerCombo: (ElementalComboSkill) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Active Fighters' 4-Tier Divine Skills (四阶本命神通与法则灵域)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📜 交战灵兽四阶本命神通与法则灵域",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                listOf(
                    blueFighter.spirit to JadeLight,
                    redFighter.spirit to CinnabarLight
                ).forEach { (spirit, sideColor) ->
                    Text(
                        text = "【${spirit.name} · ${spirit.title}】(${spirit.element.title})",
                        color = sideColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    spirit.divineSkills.forEach { skill ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(InkSurfaceVariant)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CinnabarTertiary.copy(alpha = 0.28f))
                                    .border(1.dp, GoldLight, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = skill.sealGlyph,
                                    color = GoldLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = GoldSecondary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = skill.type,
                                            color = GoldLight,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = skill.name,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = JadePrimary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = skill.pattern.label,
                                            color = JadeLight,
                                            fontSize = 8.sp,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = skill.description,
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. All 6 Five-Element Bond Combo Ultimates (五行羁绊合击大阵总览)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "☯️ 山海五行羁绊合击绝学录（点击立即在2D沙盘施放）",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                comboSkills.forEach { combo ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkSurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            (combo.elements.firstOrNull()?.color ?: GoldSecondary).copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTriggerCombo(combo) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CinnabarTertiary.copy(alpha = 0.35f))
                                            .border(1.dp, GoldLight, RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = combo.sealGlyph,
                                            color = GoldLight,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = combo.name,
                                            color = GoldLight,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${combo.subtitle} · 轨迹：${combo.pattern.label}",
                                            color = JadeLight,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldDark
                                ) {
                                    Text(
                                        text = "引动法印",
                                        color = InkBlack,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = combo.description,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoctrineInspectorSection(
    blueFighter: WanlingViewModel.ArenaFighter,
    redFighter: WanlingViewModel.ArenaFighter,
    combatFeed: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DoctrineGenomeCard(
                fighter = blueFighter,
                accentColor = JadeLight,
                modifier = Modifier.weight(1f)
            )
            DoctrineGenomeCard(
                fighter = redFighter,
                accentColor = CinnabarLight,
                modifier = Modifier.weight(1f)
            )
        }

        // Live Combat Telemetry Feed
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
            border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "【实时演武神通与走位战报】",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                combatFeed.take(5).forEach { line ->
                    Text(
                        text = line,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun DoctrineGenomeCard(
    fighter: WanlingViewModel.ArenaFighter,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val doc = fighter.doctrine
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${fighter.spirit.name} · Gen.${doc.generation}",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "胜率 ${doc.winRatePercent}%",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            GenomeBarRow("交战距离", doc.preferredRange, accentColor)
            GenomeBarRow("风筝拉扯", doc.kitingTendency, accentColor)
            GenomeBarRow("弹道规避", doc.dodgeSensitivity, accentColor)
            GenomeBarRow("大招倾泻", doc.skillBurstBias, accentColor)
            GenomeBarRow("侧翼包抄", doc.flankAngleBias, accentColor)

            // Auto-Evolved Script Code Block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(InkBlack)
                    .padding(6.dp)
            ) {
                Text(
                    text = doc.doctrineCodeSnippet,
                    color = JadeLight,
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = doc.lastEvolutionSummary,
                color = TextSecondary,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun GenomeBarRow(label: String, value: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = label, color = TextSecondary, fontSize = 9.sp, modifier = Modifier.width(42.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0.05f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = color,
            trackColor = InkBorder
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            color = TextPrimary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun LeaderboardSection(
    doctrines: List<AgentDoctrineEntity>,
    allSpirits: List<SpiritPet>,
    onSelectSpiritForDuel: (SpiritPet) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        doctrines.forEachIndexed { index, doc ->
            val spirit = allSpirits.find { it.id == doc.spiritId } ?: return@forEachIndexed
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSpiritForDuel(spirit) },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (index < 3) GoldSecondary.copy(alpha = 0.5f) else InkBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (index < 3) GoldSecondary.copy(alpha = 0.25f) else InkSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                color = if (index < 3) GoldLight else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    ShanHaiSpiritPortrait(
                        spirit = spirit,
                        size = 40.dp,
                        isMutated = doc.generation >= 4,
                        showSealStamp = true
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = spirit.name,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            ElementBadge(element = spirit.element, showLabel = false)
                            Text(
                                text = "Gen.${doc.generation}",
                                color = JadeLight,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "${doc.doctrineTitle} · ${doc.wins}胜 ${doc.losses}负 (胜率 ${doc.winRatePercent}%)",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ELO ${doc.eloRating}",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "点击登台 ➔",
                            color = JadeLight,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutonomousLogSection(
    logs: List<com.example.data.local.AutonomousLogEntity>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (logs.isEmpty()) {
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant)
            ) {
                Text(
                    text = "天道自运行正在采集首轮演化与秘境日志...",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            logs.forEach { log ->
                val badgeColor = when (log.category) {
                    "演武进化" -> CinnabarLight
                    "天机收摄" -> JadeLight
                    "造化育灵" -> ElementThunder
                    "秘境远游" -> GoldLight
                    else -> ElementWater
                }
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = badgeColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = log.category,
                                    color = badgeColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = log.title,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = log.detail,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UniversalAiEvolutionHubSection(
    providerConfig: UniversalProviderConfig,
    latestEvolution: PeriodicEvolutionResult?,
    isRunning: Boolean,
    allSpirits: List<SpiritPet>,
    onSelectProvider: (LlmProviderType) -> Unit,
    onConfigureCustomApi: () -> Unit,
    onTriggerEvolutionNow: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Pluggable AI Provider Selector Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, JadePrimary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔌 通用 AI 策略演化模型接口 (AiStrategyRepository)",
                        color = GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onTriggerEvolutionNow,
                        enabled = !isRunning,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JadePrimary,
                            contentColor = InkBlack
                        ),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("btn_trigger_periodic_evolution")
                    ) {
                        Text(
                            text = if (isRunning) "演化推演中..." else "立即执行周期演化",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LlmProviderType.entries.forEach { type ->
                    val isSelected = providerConfig.providerType == type
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) JadePrimary.copy(alpha = 0.16f) else InkSurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) JadeLight else InkBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProvider(type) }
                            .testTag("provider_option_${type.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = type.displayName,
                                    color = if (isSelected) JadeLight else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = type.subtitle,
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                            if (type == LlmProviderType.OPENAI_COMPATIBLE) {
                                TextButton(
                                    onClick = onConfigureCustomApi,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text(text = "配置参数", color = GoldLight, fontSize = 10.sp)
                                }
                            } else if (isSelected) {
                                Text(text = "已激活 ✓", color = JadeLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 2. Latest Periodic 5-Element Synergy & Skill Release Weight Evolution Report
        if (latestEvolution != null) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "☯️ 第 #${latestEvolution.cycleNumber} 轮全自动五行羁绊与技能权重调优",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (latestEvolution.isFallbackSample) GoldSecondary.copy(alpha = 0.22f) else JadePrimary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = if (latestEvolution.isFallbackSample) "示例/本地演化输出" else "云端实时推理",
                                color = if (latestEvolution.isFallbackSample) GoldLight else JadeLight,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = latestEvolution.statusNotice,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )

                    HorizontalDivider(color = InkBorder)

                    // Recommended 5-Element Lineup
                    Text(
                        text = "【自动布阵羁绊】${latestEvolution.synergyTitle}",
                        color = JadeLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = latestEvolution.synergyReasoning,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        latestEvolution.recommendedFormationSpiritIds.forEachIndexed { idx, sid ->
                            val sp = allSpirits.find { it.id == sid }
                            if (sp != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = InkSurfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, sp.element.color.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(text = "${idx + 1}号阵眼", color = TextTertiary, fontSize = 8.sp)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        ShanHaiSpiritPortrait(
                                            spirit = sp,
                                            size = 34.dp,
                                            isMutated = false
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = sp.name,
                                            color = TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sp.element.title,
                                            color = sp.element.color,
                                            fontSize = 8.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = InkBorder)

                    // Skill Release Weight Adjustments
                    Text(
                        text = "【技能释放权重与走位参数自动微调】",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    latestEvolution.skillAdjustments.forEach { adj ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = InkSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = adj.spiritName,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "神通倾泻权重 ${(adj.oldSkillBurstBias * 100).roundToInt()}% ➔ ${(adj.newSkillBurstBias * 100).roundToInt()}%",
                                        color = JadeLight,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "交战距离 ${(adj.newPreferredRange * 100).roundToInt()}% · 弹道规避 ${(adj.newDodgeSensitivity * 100).roundToInt()}% · 护盾优先级 ${(adj.newSurvivalPriority * 100).roundToInt()}%",
                                    color = GoldLight,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = adj.adjustmentReason,
                                    color = TextSecondary,
                                    fontSize = 9.sp,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }

                    // Structured JSON Schema Output Preview
                    Text(
                        text = "【AI 结构化策略 JSON 响应报文】",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(InkBlack)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = latestEvolution.rawStructuredJson,
                            color = JadeLight,
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomApiConfigDialog(
    currentConfig: UniversalProviderConfig,
    onDismiss: () -> Unit,
    onSave: (endpoint: String, model: String, apiKey: String) -> Unit
) {
    var endpoint by remember { mutableStateOf(currentConfig.customEndpointUrl) }
    var model by remember { mutableStateOf(currentConfig.customModelName) }
    var apiKey by remember { mutableStateOf(currentConfig.customApiKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "配置通用 OpenAI 兼容 API",
                color = GoldLight,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "遵循通用 AiStrategyRepository 协议，可接入任意支持 /v1/chat/completions 的模型服务（如 DeepSeek、Qwen、OpenAI 等）。若未填写密钥将自动使用内置示例演化引擎兜底：",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("API Endpoint URL", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model 名称 (如 deepseek-chat / gpt-4o-mini)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (可选，留空使用内置示例演化)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(endpoint, model, apiKey) },
                colors = ButtonDefaults.buttonColors(containerColor = JadePrimary, contentColor = InkBlack)
            ) {
                Text("保存并激活", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TextSecondary)
            }
        },
        containerColor = InkSurfaceVariant
    )
}

@Composable
private fun WorldBossAndAncientRelicSection(
    blueFighter: WanlingViewModel.ArenaFighter,
    worldBosses: List<ShanHaiWorldBoss>,
    activeBoss: ShanHaiWorldBoss?,
    bossRaidStage: Int,
    ancientRelics: List<AncientRelic>,
    unlockedRelics: Map<String, Int>,
    equippedRelicBySpirit: Map<String, String>,
    spiritStones: Int,
    onStartBossRaid: (ShanHaiWorldBoss) -> Unit,
    onExitBossRaid: () -> Unit,
    onForgeRelic: (AncientRelic) -> Unit,
    onEquipRelic: (AncientRelic) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. 👹 山海凶兽劫 · 四凶世界 Boss 讨伐闯关
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, CinnabarLight.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "👹 山海凶兽劫 · 第 $bossRaidStage 重讨伐大阵",
                            color = GoldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "挑战饕餮、穷奇、浑沌、梼杌四大凶神，赢取丰厚灵石并直接掉落先天古宝升阶！",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    if (activeBoss != null) {
                        OutlinedButton(
                            onClick = onExitBossRaid,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("退出讨伐", color = CinnabarLight, fontSize = 10.sp)
                        }
                    }
                }

                worldBosses.forEach { boss ->
                    val isCurrentBoss = activeBoss?.id == boss.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrentBoss) CinnabarTertiary.copy(alpha = 0.25f) else InkSurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isCurrentBoss) GoldLight else CinnabarTertiary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = boss.bossName,
                                        color = GoldLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = boss.title,
                                        color = CinnabarLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "凶威机制：${boss.specialMechanic}",
                                    color = TextPrimary,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "首通悬赏：+${boss.rewardStones} 灵石 & 掉落古宝升阶",
                                    color = JadeLight,
                                    fontSize = 9.sp
                                )
                            }
                            Button(
                                onClick = { onStartBossRaid(boss) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrentBoss) GoldLight else CinnabarTertiary,
                                    contentColor = if (isCurrentBoss) InkBlack else GoldLight
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("btn_boss_raid_${boss.id}")
                            ) {
                                Text(
                                    text = if (isCurrentBoss) "⚔️ 讨伐激战中" else "讨伐凶神",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 🏺 山海古宝阁 · 本命法宝锻造与词条装配
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldSecondary.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🏺 山海古宝阁 · 本命法宝祭炼与装配",
                            color = GoldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "当前出战：【${blueFighter.spirit.name}】 · 已佩古宝：${blueFighter.equippedRelic?.name ?: "未佩戴"}",
                            color = JadeLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "灵石 $spiritStones",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                ancientRelics.forEach { relic ->
                    val lv = unlockedRelics[relic.id] ?: 0
                    val isEquipped = equippedRelicBySpirit[blueFighter.spirit.id] == relic.id
                    val upgradeCost = if (lv == 0) relic.forgeCost else (relic.forgeCost * 0.75f * (lv + 1)).roundToInt()

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEquipped) JadePrimary.copy(alpha = 0.18f) else InkSurfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isEquipped) JadeLight else relic.element.color.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(InkBlack)
                                        .border(1.2.dp, GoldLight, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = relic.sealGlyph,
                                        color = GoldLight,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (lv > 0) "${relic.name} +$lv" else "${relic.name} (未炼制)",
                                            color = GoldLight,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        ElementBadge(element = relic.element)
                                    }
                                    Text(
                                        text = relic.passiveDesc,
                                        color = TextPrimary,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = relic.title,
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { onForgeRelic(relic) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldSecondary,
                                        contentColor = InkBlack
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(26.dp)
                                        .testTag("btn_forge_${relic.id}")
                                ) {
                                    Text(
                                        text = if (lv == 0) "炼制($upgradeCost)" else "升阶($upgradeCost)",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (lv > 0) {
                                    OutlinedButton(
                                        onClick = { onEquipRelic(relic) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .height(24.dp)
                                            .testTag("btn_equip_${relic.id}")
                                    ) {
                                        Text(
                                            text = if (isEquipped) "✓ 已佩戴" else "佩戴此宝",
                                            color = if (isEquipped) JadeLight else GoldLight,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


