package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CapturedPetEntity
import com.example.data.local.DefaultSpiritsData
import com.example.data.model.SpiritPet
import com.example.ui.components.ElementBadge
import com.example.ui.components.Formation3DCompassStage
import com.example.ui.components.ShanHaiInkWeatherBackdrop
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.components.TouchInkRipple
import com.example.ui.components.observeInkRipples
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormationScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val formationPets by viewModel.formationPets.collectAsStateWithLifecycle()
    val allCaptured by viewModel.capturedPets.collectAsStateWithLifecycle()
    val slotSelecting by viewModel.activeFormationSlotToAssign.collectAsStateWithLifecycle()
    val synergySummary by viewModel.formationSynergy.collectAsStateWithLifecycle()
    val autopilotStats by viewModel.autopilotStats.collectAsStateWithLifecycle()

    // Map formation slot 1..5 to (CapturedPet, SpiritPet) in O(1) per slot
    val slotMap = remember(formationPets) {
        val bySlot = formationPets.associateBy { it.formationSlot }
        val map = mutableMapOf<Int, Pair<CapturedPetEntity, SpiritPet>?>()
        for (i in 1..5) {
            val pet = bySlot[i]
            val spirit = pet?.let { DefaultSpiritsData.spiritById[it.spiritId] }
            map[i] = if (pet != null && spirit != null) Pair(pet, spirit) else null
        }
        map
    }

    val presentSpirits = slotMap.values.filterNotNull().map { it.second }
    val activeSynergies = synergySummary.activeSynergies
    val totalPower = synergySummary.totalCombatPower

    val celestialState by viewModel.celestialState.collectAsStateWithLifecycle()
    val touchRipples = remember { mutableStateListOf<TouchInkRipple>() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .observeInkRipples { pos ->
                val now = System.currentTimeMillis()
                touchRipples.removeAll { now - it.createdAtMs > 1400L }
                touchRipples.add(TouchInkRipple(position = pos, createdAtMs = now))
                if (touchRipples.size > 6) {
                    touchRipples.removeAt(0)
                }
            }
    ) {
        ShanHaiInkWeatherBackdrop(
            celestialState = celestialState,
            touchRipples = touchRipples
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Formation Power Header + AI Auto-Formation Lock Toggle
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant.copy(alpha = 0.90f)),
                border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = "阵法罗盘 · 天罡五极阵", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "$totalPower",
                                color = GoldLight,
                                fontSize = 26.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "出战灵宠: ${presentSpirits.size} / 5 尊（羁绊增益实装至太虚演武）",
                                color = JadeLight,
                                fontSize = 11.sp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = InkCard,
                            border = BorderStroke(1.2.dp, JadePrimary),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "阵",
                                    fontSize = 24.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = JadeLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (autopilotStats.autoFormationEnabled) {
                                "AI 周期演化可自动重排阵位"
                            } else {
                                "手动阵法已锁定（AI 不会覆盖你的排兵）"
                            },
                            color = TextSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = autopilotStats.autoFormationEnabled,
                            onClick = { viewModel.toggleAutoFormation() },
                            label = {
                                Text(
                                    text = if (autopilotStats.autoFormationEnabled) "🤖 AI自动布阵" else "🔒 手动锁定",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JadePrimary.copy(alpha = 0.25f),
                                selectedLabelColor = JadeLight,
                                containerColor = InkCard,
                                labelColor = GoldLight
                            ),
                            modifier = Modifier.testTag("btn_toggle_auto_formation")
                        )
                    }
                }
            }

            // Interactive 3D Perspective Five-Element Lotus Plinth Stage (3D可旋转五极立体阵盘)
            Formation3DCompassStage(
                slotMap = slotMap,
                synergyCount = activeSynergies.size,
                onSelectSlot = { slotIdx -> viewModel.openFormationSlotSelector(slotIdx) }
            )

            // Active Formation Synergies
            Text(
                text = "【当前激活阵法羁绊】",
                color = TextPrimary,
                fontSize = 14.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold
            )
            if (activeSynergies.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant)
                ) {
                    Text(
                        text = "尚未激活羁绊。多派遣不同五行属性或神兽灵宠上阵可触发强力天道加护！",
                        color = TextTertiary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeSynergies.forEach { (name, desc) ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = InkCard),
                            border = BorderStroke(1.dp, JadePrimary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = "✦", color = GoldLight, fontSize = 14.sp)
                                Column {
                                    Text(text = name, color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(text = desc, color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 5 Formation Slots
            Text(text = "【天罡五极大阵席位】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val slotDefs = listOf(
                    1 to "前锋破煞位 · 杀伐冲阵",
                    2 to "中坚定岳位 · 坚磐镇御",
                    3 to "灵枢引元位 · 灵海汇流",
                    4 to "护法庇佑位 · 仙罡固元",
                    5 to "神将天门位 · 诛仙绝杀"
                )

                slotDefs.forEach { (slotIndex, slotTitle) ->
                    val pair = slotMap[slotIndex]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("formation_slot_$slotIndex")
                            .clickable(role = Role.Button) { viewModel.openFormationSlotSelector(slotIndex) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (pair != null) InkCard else InkSurfaceVariant
                        ),
                        border = BorderStroke(1.dp, if (pair != null) JadePrimary.copy(alpha = 0.4f) else InkBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (pair != null) {
                                ShanHaiSpiritPortrait(
                                    spirit = pair.second,
                                    size = 48.dp,
                                    isMutated = pair.first.isMutatedVariant,
                                    showSealStamp = true
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(InkBlack)
                                        .border(1.dp, GoldSecondary.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$slotIndex",
                                        color = TextTertiary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = slotTitle, color = GoldLight, fontSize = 11.sp)
                                if (pair != null) {
                                    val (pet, spirit) = pair
                                    Text(
                                        text = pet.customNickname,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ElementBadge(element = spirit.element, showLabel = false)
                                        Text(
                                            text = "Lv.${pet.level} · 潜能 ${pet.potentialIV}%",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                } else {
                                    Text(text = "席位空置 · 点击派遣灵宠上阵", color = TextTertiary, fontSize = 12.sp)
                                }
                            }

                            if (pair != null) {
                                IconButton(
                                    onClick = { viewModel.removePetFromFormation(pair.first.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "撤下灵宠",
                                        tint = CinnabarLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "派遣上阵",
                                    tint = JadeLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Sheet to pick a pet for selected slot
    slotSelecting?.let { targetSlot ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeFormationSlotSelector() },
            sheetState = sheetState,
            containerColor = InkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "派遣灵宠入阵【${viewModel.getSlotName(targetSlot)}】",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                if (allCaptured.isEmpty()) {
                    Text(
                        text = "暂无已收服灵宠，快去万灵图鉴中收服吧！",
                        color = TextTertiary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allCaptured, key = { it.id }) { pet ->
                            val spirit = DefaultSpiritsData.spiritById[pet.spiritId]
                            if (spirit != null) {
                                val isAlreadyInFormation = pet.formationSlot > 0
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("formation_picker_pet_${pet.id}")
                                        .clickable(role = Role.Button) {
                                            viewModel.assignPetToFormation(pet.id, targetSlot)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (pet.formationSlot == targetSlot) JadeContainer else InkSurfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ShanHaiSpiritPortrait(
                                            spirit = spirit,
                                            size = 42.dp,
                                            isMutated = pet.isMutatedVariant
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pet.customNickname,
                                                color = TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${spirit.name} · Lv.${pet.level} (潜能: ${pet.potentialIV}%)",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        ElementBadge(element = spirit.element, showLabel = false)
                                        if (isAlreadyInFormation) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = GoldSecondary.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "阵位${pet.formationSlot}",
                                                    color = GoldLight,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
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
    }
}
