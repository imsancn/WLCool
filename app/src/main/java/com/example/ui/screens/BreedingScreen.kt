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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SpiritPet
import com.example.data.repository.elixirMutationBonus
import com.example.data.repository.evaluateBreedingResonance
import com.example.ui.components.ElementBadge
import com.example.ui.components.RarityBadge
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreedingScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val parentA by viewModel.breedingParentA.collectAsStateWithLifecycle()
    val parentB by viewModel.breedingParentB.collectAsStateWithLifecycle()
    val selectedElixir by viewModel.selectedElixir.collectAsStateWithLifecycle()
    val outcome by viewModel.breedingOutcome.collectAsStateWithLifecycle()
    val isBreeding by viewModel.isBreedingInProgress.collectAsStateWithLifecycle()
    val capturedSpiritIds by viewModel.capturedSpiritIds.collectAsStateWithLifecycle()
    val allSpirits = viewModel.allSpirits

    var showParentPickerForSlot by rememberSaveable { mutableStateOf<Int?>(null) } // 1 for A, 2 for B

    val sortedPickerSpirits = remember(allSpirits, capturedSpiritIds) {
        allSpirits.sortedWith(
            compareByDescending<SpiritPet> { capturedSpiritIds.contains(it.id) }
                .thenByDescending { it.rarity.stars }
        )
    }

    val currentBreedingCost = when (selectedElixir) {
        "洗髓丹" -> 60
        "融灵草" -> 100
        "帝流浆" -> 160
        else -> 30
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
            border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "☯", fontSize = 18.sp, color = GoldLight)
                    Text(text = "太虚育灵鼎 · 血脉化生", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "以两尊同源或互生灵宠为亲代，投入造化鼎中推演灵胎。五行相生可激发出奇迹变异，诞下绝品神兽血脉！",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // Two Parent Slots + Interactive Swap Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ParentSlotCard(
                slotTitle = "亲代【阴】位",
                spirit = parentA,
                onSelectClick = { showParentPickerForSlot = 1 },
                onClearClick = { viewModel.setBreedingParentA(null) },
                modifier = Modifier.weight(1f),
                testTag = "parent_slot_a"
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(InkCard)
                    .border(1.dp, GoldLight.copy(alpha = 0.5f), CircleShape)
                    .clickable(
                        enabled = parentA != null || parentB != null,
                        role = Role.Button,
                        onClick = { viewModel.swapBreedingParents() }
                    )
                    .testTag("btn_swap_breeding_parents"),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "⇌", color = GoldLight, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            ParentSlotCard(
                slotTitle = "亲代【阳】位",
                spirit = parentB,
                onSelectClick = { showParentPickerForSlot = 2 },
                onClearClick = { viewModel.setBreedingParentB(null) },
                modifier = Modifier.weight(1f),
                testTag = "parent_slot_b"
            )
        }

        // Elemental Resonance Preview (Single source of truth with simulateBreeding)
        val pA = parentA
        val pB = parentB
        if (pA != null && pB != null) {
            val resonance = remember(pA.element, pB.element) {
                evaluateBreedingResonance(pA.element, pB.element)
            }
            val predictedMutationPct = (10 + elixirMutationBonus(selectedElixir) + resonance.mutationChanceBonus)
                .coerceIn(5, 95)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("breeding_resonance_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, JadePrimary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "✨", fontSize = 16.sp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "【${resonance.title}】",
                                color = JadeLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GoldSecondary.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "预计异化率 $predictedMutationPct%",
                                    color = GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "亲代属性：${pA.element.title} + ${pB.element.title} · ${resonance.detail}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Elixir Catalyst Selector
        Text(text = "【投入育灵灵药】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        val elixirs = listOf(
            Triple("无", "30 灵石", "+5% 变异率"),
            Triple("洗髓丹", "60 灵石", "+15% 变异率"),
            Triple("融灵草", "100 灵石", "+25% 变异率"),
            Triple("帝流浆", "160 灵石", "+40% 极品异化")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            elixirs.forEach { (name, costLabel, boost) ->
                val isSelected = selectedElixir == name
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("elixir_card_$name")
                        .clickable(role = Role.Button) { viewModel.setSelectedElixir(name) },
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) GoldSecondary.copy(alpha = 0.2f) else InkSurfaceVariant
                    ),
                    border = BorderStroke(1.dp, if (isSelected) GoldLight else InkBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = name,
                            color = if (isSelected) GoldLight else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = boost,
                            color = if (isSelected) JadeLight else TextTertiary,
                            fontSize = 9.sp
                        )
                        Text(
                            text = "💎 $costLabel",
                            color = if (isSelected) GoldLight else TextSecondary,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        // Action button
        Button(
            onClick = { viewModel.runBreedingSimulation() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_run_breeding"),
            enabled = parentA != null && parentB != null && !isBreeding,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldDark,
                disabledContainerColor = InkBorder
            )
        ) {
            if (isBreeding) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = InkBlack,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "造化鼎引动天地灵气中...", color = InkBlack, fontSize = 13.sp)
            } else {
                Text(
                    text = "起鼎 · 开启育灵推演 ($currentBreedingCost 灵石)",
                    color = if (parentA != null && parentB != null) InkBlack else TextTertiary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Breeding Result Display
        outcome?.let { res ->
            val child = res.mutationOffspring ?: res.child
            val displayChildName = if (res.isMutated) {
                child.mutationVariantName ?: child.name
            } else {
                child.name
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("breeding_result_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkCardElevated),
                border = BorderStroke(1.5.dp, if (res.isMutated) CinnabarLight else GoldLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (res.isMutated) CinnabarTertiary.copy(alpha = 0.3f) else JadePrimary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (res.isMutated) "⚡【极品天地变异降世！】" else "🌟【太虚育灵成功】",
                            color = if (res.isMutated) CinnabarLight else JadeLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Render the actual child (including mutationOffspring when mutated)
                    ShanHaiSpiritPortrait(
                        spirit = child,
                        size = 76.dp,
                        isMutated = res.isMutated,
                        showSealStamp = true,
                        animated = true
                    )

                    Text(
                        text = displayChildName,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (res.isMutated && displayChildName != child.name) {
                        Text(
                            text = "原典本相：${child.name}",
                            color = GoldLight,
                            fontSize = 11.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ElementBadge(element = child.element)
                        RarityBadge(rarity = child.rarity)
                    }

                    HorizontalDivider(color = InkBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "天资潜能", color = TextSecondary, fontSize = 10.sp)
                            Text(text = "${res.ivScore} / 100", color = GoldLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "共鸣象位", color = TextSecondary, fontSize = 10.sp)
                            Text(text = res.resonanceTitle, color = JadeLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (res.inheritedSkills.isNotEmpty()) {
                        Text(
                            text = "继承血脉神通: ${res.inheritedSkills.joinToString("、")}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        text = "✓ 该幼灵已正式缔结仙契，收录进万灵谱与灵兽录！",
                        color = JadeLight,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // Modal Sheet to pick a Parent Spirit
    showParentPickerForSlot?.let { slot ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showParentPickerForSlot = null },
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
                    text = "选择亲代灵宠 (位阶: ${if (slot == 1) "阴位" else "阳位"})",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedPickerSpirits, key = { it.id }) { spirit ->
                        val isCaptured = capturedSpiritIds.contains(spirit.id)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("picker_spirit_${spirit.id}")
                                .clickable(role = Role.Button) {
                                    if (slot == 1) viewModel.setBreedingParentA(spirit)
                                    else viewModel.setBreedingParentB(spirit)
                                    showParentPickerForSlot = null
                                },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCaptured) InkCard else InkSurfaceVariant
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isCaptured) JadePrimary.copy(alpha = 0.35f) else InkBorder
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
                                    isMutated = false
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = spirit.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        if (isCaptured) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = JadePrimary.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = "✓ 已开谱",
                                                    color = JadeLight,
                                                    fontSize = 9.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(text = spirit.title, color = TextSecondary, fontSize = 11.sp)
                                }
                                ElementBadge(element = spirit.element, showLabel = false)
                                RarityBadge(rarity = spirit.rarity)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentSlotCard(
    slotTitle: String,
    spirit: SpiritPet?,
    onSelectClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Card(
        modifier = modifier
            .testTag(testTag)
            .height(130.dp)
            .clickable(role = Role.Button, onClick = onSelectClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (spirit != null) InkCard else InkSurfaceVariant
        ),
        border = BorderStroke(1.dp, if (spirit != null) JadePrimary.copy(alpha = 0.5f) else InkBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = slotTitle, color = GoldLight, fontSize = 10.sp)
                Spacer(modifier = Modifier.height(4.dp))
                if (spirit != null) {
                    ShanHaiSpiritPortrait(
                        spirit = spirit,
                        size = 48.dp,
                        isMutated = false,
                        showSealStamp = true
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spirit.name,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${spirit.element.glyph} · ${spirit.rarity.title}",
                        color = spirit.element.color,
                        fontSize = 10.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = "选择灵兽",
                        tint = TextTertiary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "点击选取亲代", color = TextTertiary, fontSize = 11.sp)
                }
            }

            if (spirit != null) {
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "清除亲代",
                        tint = TextTertiary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
