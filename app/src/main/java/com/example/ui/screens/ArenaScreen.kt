package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AncientRelic
import com.example.data.model.BattlefieldRealm
import com.example.data.model.SpiritPet
import com.example.data.repository.EvolvedDoctrineResult
import com.example.data.repository.LlmProviderType
import com.example.domain.arena.ArenaFighter
import com.example.ui.components.ArenaCameraMode
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.screens.arena.ArenaSandboxCanvas
import com.example.ui.screens.arena.AutonomousLogSection
import com.example.ui.screens.arena.CustomApiConfigDialog
import com.example.ui.screens.arena.DivineSkillAndComboSection
import com.example.ui.screens.arena.DoctrineInspectorSection
import com.example.ui.screens.arena.LeaderboardSection
import com.example.ui.screens.arena.UniversalAiEvolutionHubSection
import com.example.ui.screens.arena.WorldBossAndAncientRelicSection
import com.example.ui.theme.CinnabarLight
import com.example.ui.theme.CinnabarTertiary
import com.example.ui.theme.ElementWater
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkSurfaceVariant
import com.example.ui.theme.JadeLight
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.WanlingViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

/**
 * Low-frequency snapshot derived from [WanlingViewModel.arenaState].
 * Only emits when match identity, realm, equipped relic, gravity, or evolution report changes,
 * insulating static Arena sections from 28fps physics recompositions.
 */
private data class ArenaMatchMeta(
    val matchNumber: Int,
    val blueSpirit: SpiritPet,
    val redSpirit: SpiritPet,
    val redWorldBossTitle: String?,
    val blueEquippedRelic: AncientRelic?,
    val battlefieldRealm: BattlefieldRealm,
    val gravityInverted: Boolean,
    val lastEvolutionResult: EvolvedDoctrineResult?
)

@Composable
fun ArenaScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    DisposableEffect(viewModel) {
        viewModel.setArenaVisible(true)
        onDispose { viewModel.setArenaVisible(false) }
    }

    val matchMetaFlow = remember(viewModel) {
        viewModel.arenaState
            .map { st ->
                st?.let {
                    ArenaMatchMeta(
                        matchNumber = it.matchNumber,
                        blueSpirit = it.fighterBlue.spirit,
                        redSpirit = it.fighterRed.spirit,
                        redWorldBossTitle = it.fighterRed.worldBossTitle,
                        blueEquippedRelic = it.fighterBlue.equippedRelic,
                        battlefieldRealm = it.battlefieldRealm,
                        gravityInverted = it.gravityInverted,
                        lastEvolutionResult = it.lastEvolutionResult
                    )
                }
            }
            .distinctUntilChanged()
    }
    val matchMeta by matchMetaFlow.collectAsStateWithLifecycle(initialValue = null)

    val selectedRealmId by viewModel.selectedRealmId.collectAsStateWithLifecycle()
    val isManualPossessionMode by viewModel.isManualPossessionMode.collectAsStateWithLifecycle()
    val bossRaidStage by viewModel.bossRaidStage.collectAsStateWithLifecycle()
    val activeWorldBoss by viewModel.activeWorldBoss.collectAsStateWithLifecycle()
    val divinationState by viewModel.divinationState.collectAsStateWithLifecycle()
    val unlockedRelics by viewModel.unlockedRelics.collectAsStateWithLifecycle()
    val equippedRelicBySpirit by viewModel.equippedRelicBySpirit.collectAsStateWithLifecycle()
    val spiritStones by viewModel.spiritStones.collectAsStateWithLifecycle()
    val doctrines by viewModel.agentDoctrines.collectAsStateWithLifecycle()
    val autoLogs by viewModel.autonomousLogs.collectAsStateWithLifecycle()
    val providerConfig by viewModel.providerConfig.collectAsStateWithLifecycle()
    val latestPeriodicEvolution by viewModel.latestPeriodicEvolution.collectAsStateWithLifecycle()
    val isPeriodicEvolutionRunning by viewModel.isPeriodicEvolutionRunning.collectAsStateWithLifecycle()
    val autopilotStats by viewModel.autopilotStats.collectAsStateWithLifecycle()

    val allSpirits = viewModel.allSpirits
    val comboSkills = viewModel.elementalComboSkills
    val battlefieldRealms = viewModel.battlefieldRealms
    val ancientRelics = viewModel.ancientRelics
    val worldBosses = viewModel.worldBosses

    var selectedBottomTab by rememberSaveable { mutableIntStateOf(0) } // 0: 凶兽劫与古宝, 1: 灵识基因, 2: 万法神通, 3: 演化API, 4: 太虚天梯, 5: 自治流水
    var showCustomApiDialog by rememberSaveable { mutableStateOf(false) }
    var arenaCameraMode by rememberSaveable { mutableStateOf(ArenaCameraMode.PERSPECTIVE_3D) }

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
            border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.4f)),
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

        val meta = matchMeta
        if (meta != null) {
            val activeRealm = meta.battlefieldRealm

            // 2. Scoped Live Match Header & Fighter VS HUD (only this small card tracks 28fps HP/Mana/Intent)
            ArenaLiveHudCard(
                viewModel = viewModel,
                onForceNextDuel = { viewModel.forceNextArenaDuel() }
            )

            // 2b. Shan Hai Battlefield Environment Switcher & Active Terrain Law Banner
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, activeRealm.primaryElement.color.copy(alpha = 0.55f))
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
                        val isRandomMode = selectedRealmId == null
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isRandomMode) JadePrimary.copy(alpha = 0.25f) else InkSurfaceVariant,
                            border = BorderStroke(1.dp, if (isRandomMode) JadeLight else InkBorder),
                            modifier = Modifier
                                .clickable(role = Role.Button) { viewModel.selectBattlefieldRealm(null) }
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
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) GoldLight else realm.primaryElement.color.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .clickable(role = Role.Button) { viewModel.selectBattlefieldRealm(realm.id) }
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

            // 3. 3D Perspective Camera Mode Switcher & Scoped Real-Time 3D Bagua Sandbox Canvas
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
                    ArenaCameraMode.entries.forEach { mode ->
                        val selected = arenaCameraMode == mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) GoldSecondary.copy(alpha = 0.28f) else InkSurfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 1.1.dp else 0.7.dp,
                                color = if (selected) GoldLight else InkBorder
                            ),
                            modifier = Modifier
                                .clickable(role = Role.Button) { arenaCameraMode = mode }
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

            ArenaLiveCanvasHost(
                viewModel = viewModel,
                cameraMode = arenaCameraMode,
                isManualMode = isManualPossessionMode
            )

            // 3.0 🎮 「元神附体」手动微操控制台 (Soul Possession Manual Micro-Control Deck)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isManualPossessionMode) JadePrimary.copy(alpha = 0.14f) else InkCard
                ),
                border = BorderStroke(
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
                                    "🎮 【元神附体·手操模式】正在亲控青方【${meta.blueSpirit.name}】"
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
                                border = BorderStroke(0.8.dp, JadeLight.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable(role = Role.Button) { viewModel.manualMoveBlueDirection(dx, dy) }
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
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button) { viewModel.manualCastBlueSkill(cat) }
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

            // 3.0b 🎲 「天机论道」气运推演与倍律竞猜栏
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f))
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
                        listOf(100, 300).forEach { amt ->
                            val isSelected = divinationState.betOnBlue == true && divinationState.stakeAmount == amt
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSelected) JadePrimary.copy(alpha = 0.30f) else InkSurfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) JadeLight else JadePrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button) { viewModel.placeDivinationStake(true, amt) }
                                    .testTag("btn_bet_blue_$amt")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "押青方【${meta.blueSpirit.name}】",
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

                        val redTitle = meta.redWorldBossTitle ?: meta.redSpirit.name
                        listOf(100, 300).forEach { amt ->
                            val isSelected = divinationState.betOnBlue == false && divinationState.stakeAmount == amt
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSelected) CinnabarTertiary.copy(alpha = 0.35f) else InkSurfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) CinnabarLight else CinnabarTertiary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button) { viewModel.placeDivinationStake(false, amt) }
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

            // 3a. Interactive Player Battlefield God-Powers
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, JadePrimary.copy(alpha = 0.5f))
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
                            text = if (meta.gravityInverted) "状态：斥力排空" else "状态：乾坤常轨",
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
                            Triple("🌀 逆转涡流", if (meta.gravityInverted) "切换引力" else "切换斥力", { viewModel.toggleGravityVortexInversion() }),
                            Triple("🌸 开启灵泉", "中心涌泉", { viewModel.spawnImmortalSpiritSpring() }),
                            Triple("⛩️ 移星变阵", "重排折跃", { viewModel.shiftSacredPillarsAndPortals() })
                        )
                        godPowers.forEachIndexed { idx, (title, sub, action) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InkSurfaceVariant,
                                border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button) { action() }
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

            // 3b. Quick-Cast Bar for Five-Element Bond Combo Ultimates
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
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
                                border = BorderStroke(0.8.dp, GoldLight)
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
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button) { viewModel.triggerComboSkillInArena(combo) }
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
            meta.lastEvolutionResult?.let { evo ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                    border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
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

            // 5. Sub-navigation tabs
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
                        blueSpirit = meta.blueSpirit,
                        blueEquippedRelic = meta.blueEquippedRelic,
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
                    ArenaLiveDoctrineHost(viewModel = viewModel)
                }
                2 -> {
                    DivineSkillAndComboSection(
                        blueSpirit = meta.blueSpirit,
                        redSpirit = meta.redSpirit,
                        comboSkills = comboSkills,
                        onTriggerCombo = { viewModel.triggerComboSkillInArena(it) }
                    )
                }
                3 -> {
                    UniversalAiEvolutionHubSection(
                        providerConfig = providerConfig,
                        autopilotStats = autopilotStats,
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
                        onTriggerEvolutionNow = { viewModel.triggerPeriodicStrategyEvolution() },
                        onToggleAutoExpedition = { viewModel.toggleAutoExpedition() },
                        onToggleAutoCapture = { viewModel.toggleAutoCapture() },
                        onToggleAutoBreeding = { viewModel.toggleAutoBreeding() },
                        onToggleAutoFormation = { viewModel.toggleAutoFormation() }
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
            }
        )
    }
}

@Composable
private fun ArenaLiveHudCard(
    viewModel: WanlingViewModel,
    onForceNextDuel: () -> Unit
) {
    val state by viewModel.arenaState.collectAsStateWithLifecycle()
    val current = state ?: return
    val blue = current.fighterBlue
    val red = current.fighterRed
    val activeRealm = current.battlefieldRealm

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkBorder)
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
                        text = "⚔️ 太虚沙盘演武 #${current.matchNumber}",
                        color = GoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = activeRealm.primaryElement.color.copy(alpha = 0.22f),
                        border = BorderStroke(0.6.dp, activeRealm.primaryElement.color)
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
                    onClick = onForceNextDuel,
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
}

@Composable
private fun ArenaLiveCanvasHost(
    viewModel: WanlingViewModel,
    cameraMode: ArenaCameraMode,
    isManualMode: Boolean
) {
    val state by viewModel.arenaState.collectAsStateWithLifecycle()
    val current = state ?: return
    ArenaSandboxCanvas(
        state = current,
        cameraMode = cameraMode,
        isManualMode = isManualMode,
        onTapArena = { arenaX, arenaY ->
            viewModel.manualTapArenaPosition(arenaX, arenaY)
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(292.dp)
            .testTag("arena_2d_canvas")
    )
}

@Composable
private fun ArenaLiveDoctrineHost(
    viewModel: WanlingViewModel
) {
    val state by viewModel.arenaState.collectAsStateWithLifecycle()
    val current = state ?: return
    DoctrineInspectorSection(
        blueFighter = current.fighterBlue,
        redFighter = current.fighterRed,
        combatFeed = current.combatFeed
    )
}

@Composable
private fun FighterHudColumn(
    fighter: ArenaFighter,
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
