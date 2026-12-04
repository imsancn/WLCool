package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.data.local.CapturedPetEntity
import com.example.data.local.DefaultSpiritsData
import com.example.ui.components.ElementBadge
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpeditionScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val expeditions = viewModel.expeditions
    val capturedPets by viewModel.capturedPets.collectAsStateWithLifecycle()

    var selectedQuestId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedQuestToDispatch = selectedQuestId?.let { DefaultSpiritsData.questById[it] }

    val ongoingExpeditionPets = remember(capturedPets) {
        capturedPets.filter { it.activeExpeditionQuestId != null }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
            border = BorderStroke(1.dp, JadePrimary.copy(alpha = 0.4f))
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
                    Text(text = "🏔️", fontSize = 18.sp)
                    Text(
                        text = "山海远游 · 仙府秘境派遣",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "派遣你的灵宠游历三界十洲，探寻太古仙藏、击退异兽邪灵。五行契合的灵宠耗时缩减 30% 且灵石收益提升 25%！",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // Scoped Active Expeditions Tracker (1Hz countdown ticker runs ONLY while an expedition is counting down)
        if (ongoingExpeditionPets.isNotEmpty()) {
            OngoingExpeditionsSection(
                ongoingExpeditionPets = ongoingExpeditionPets,
                onClaimExpedition = { viewModel.claimExpedition(it) }
            )
        }

        // Available Quests
        Text(text = "【仙家秘境历练榜】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            expeditions.forEach { quest ->
                val isBusy = ongoingExpeditionPets.any { it.activeExpeditionQuestId == quest.id }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quest_card_${quest.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                    border = BorderStroke(1.dp, InkBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quest.title,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            ElementBadge(element = quest.recommendedElement, showLabel = true)
                        }

                        Text(
                            text = quest.description,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "💎 +${quest.spiritStonesReward}",
                                    color = GoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "💊 掉落: ${quest.elixirReward}",
                                    color = JadeLight,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "⏱️ ${quest.durationSeconds}秒",
                                    color = TextTertiary,
                                    fontSize = 11.sp
                                )
                            }

                            Button(
                                onClick = { selectedQuestId = quest.id },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InkCardElevated,
                                    disabledContainerColor = InkBorder
                                ),
                                border = BorderStroke(1.dp, if (!isBusy) JadePrimary else InkBorder),
                                modifier = Modifier.testTag("btn_dispatch_${quest.id}")
                            ) {
                                Text(
                                    text = if (isBusy) "游历中" else "派遣灵宠",
                                    color = if (isBusy) TextTertiary else JadeLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal to pick a companion for the quest
    selectedQuestToDispatch?.let { quest ->
        val availablePets = remember(capturedPets, quest.recommendedElement) {
            capturedPets
                .filter { it.activeExpeditionQuestId == null }
                .sortedWith(
                    compareByDescending<CapturedPetEntity> {
                        DefaultSpiritsData.spiritById[it.spiritId]?.element == quest.recommendedElement
                    }.thenByDescending { it.level * 10 + it.potentialIV }
                )
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { selectedQuestId = null },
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
                    text = "选择灵宠前往【${quest.title}】",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "推荐五行：${quest.recommendedElement.glyph} · ${quest.recommendedElement.title}，契合灵宠耗时 -30% 且奖励 +25%！",
                    color = TextSecondary,
                    fontSize = 11.sp
                )

                if (availablePets.isEmpty()) {
                    Text(
                        text = "暂无空闲灵宠（所有灵宠皆在远游中或未收服）",
                        color = TextTertiary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availablePets, key = { it.id }) { pet ->
                            val spirit = DefaultSpiritsData.spiritById[pet.spiritId]
                            if (spirit != null) {
                                val isMatched = spirit.element == quest.recommendedElement
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dispatch_pet_${pet.id}")
                                        .clickable(role = Role.Button) {
                                            viewModel.dispatchExpedition(
                                                pet.id,
                                                quest.id,
                                                quest.durationSeconds
                                            )
                                            selectedQuestId = null
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isMatched) JadeContainer else InkSurfaceVariant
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
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Lv.${pet.level} · ${spirit.element.title} (潜能 ${pet.potentialIV}%)",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        if (isMatched) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = JadePrimary.copy(alpha = 0.25f)
                                            ) {
                                                Text(
                                                    text = "五行大契合",
                                                    color = JadeLight,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

@Composable
private fun OngoingExpeditionsSection(
    ongoingExpeditionPets: List<CapturedPetEntity>,
    onClaimExpedition: (Long) -> Unit
) {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasRunningCountdown = ongoingExpeditionPets.any { it.expeditionFinishTimestamp > currentTime }

    // Only tick at 1Hz while at least one expedition is still counting down
    LaunchedEffect(hasRunningCountdown, ongoingExpeditionPets) {
        if (hasRunningCountdown) {
            while (ongoingExpeditionPets.any { it.expeditionFinishTimestamp > currentTime }) {
                delay(1000L)
                currentTime = System.currentTimeMillis()
            }
        }
    }

    Text(text = "【当前游历中灵宠】", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ongoingExpeditionPets.forEach { pet ->
            val quest = pet.activeExpeditionQuestId?.let { DefaultSpiritsData.questById[it] }
            val spirit = DefaultSpiritsData.spiritById[pet.spiritId]
            val timeLeftMs = (pet.expeditionFinishTimestamp - currentTime).coerceAtLeast(0L)
            val isDone = timeLeftMs <= 0L

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = InkCard),
                border = BorderStroke(1.dp, if (isDone) JadePrimary else GoldSecondary.copy(alpha = 0.5f))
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (spirit != null) {
                                ShanHaiSpiritPortrait(
                                    spirit = spirit,
                                    size = 40.dp,
                                    isMutated = pet.isMutatedVariant
                                )
                            }
                            Column {
                                Text(
                                    text = pet.customNickname,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = quest?.title ?: "秘境探索",
                                    color = GoldLight,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (isDone) {
                            Button(
                                onClick = { onClaimExpedition(pet.id) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = JadePrimary),
                                modifier = Modifier.testTag("btn_claim_expedition_${pet.id}")
                            ) {
                                Text(text = "历练圆满 · 领赏", color = InkBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            val secondsLeft = timeLeftMs / 1000L
                            val min = secondsLeft / 60L
                            val sec = secondsLeft % 60L
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = InkBlack.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "⏳ ${min}分${sec}秒",
                                    color = GoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = {
                            val totalSec = pet.expeditionDurationSeconds.takeIf { it > 0L }
                                ?: quest?.durationSeconds
                                ?: 60L
                            val total = totalSec * 1000f
                            val elapsed = total - timeLeftMs
                            (elapsed / total).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (isDone) JadePrimary else GoldSecondary,
                        trackColor = InkBorder
                    )
                }
            }
        }
    }
}
