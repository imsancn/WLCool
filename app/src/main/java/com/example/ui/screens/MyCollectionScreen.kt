package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DefaultSpiritsData
import com.example.data.repository.resolveCollectionRank
import com.example.ui.components.Card3DTiltParallaxContainer
import com.example.ui.components.ElementBadge
import com.example.ui.components.ShanHaiInkWeatherBackdrop
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.components.TouchInkRipple
import com.example.ui.components.drawCardInkWashDiffusion
import com.example.ui.components.drawCelestialLightShafts
import com.example.ui.components.drawXuanPaperInkWashFilter
import com.example.ui.components.observeInkRipples
import com.example.ui.components.resolveWeatherFromCelestial
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@Composable
fun MyCollectionScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val capturedPets by viewModel.capturedPets.collectAsStateWithLifecycle()
    val totalCount = viewModel.allSpirits.size
    val capturedSpiritIds by viewModel.capturedSpiritIds.collectAsStateWithLifecycle()
    val distinctCapturedCount = capturedSpiritIds.size

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0: 全部, 1: 收藏精选, 2: 阵法出战
    var petIdToRename by rememberSaveable { mutableStateOf<Long?>(null) }
    var renameInput by rememberSaveable { mutableStateOf("") }
    var petIdToRelease by rememberSaveable { mutableStateOf<Long?>(null) }

    val petToRename = remember(capturedPets, petIdToRename) {
        petIdToRename?.let { id -> capturedPets.find { it.id == id } }
    }
    val petToRelease = remember(capturedPets, petIdToRelease) {
        petIdToRelease?.let { id -> capturedPets.find { it.id == id } }
    }

    val filteredList = remember(capturedPets, selectedSubTab) {
        when (selectedSubTab) {
            1 -> capturedPets.filter { it.isFavorite }
            2 -> capturedPets.filter { it.formationSlot > 0 }
            else -> capturedPets
        }
    }

    val rankInfo = remember(distinctCapturedCount) {
        resolveCollectionRank(distinctCapturedCount)
    }

    val celestialState by viewModel.celestialState.collectAsStateWithLifecycle()
    val weather = resolveWeatherFromCelestial(celestialState)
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

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Master Wanling Title Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant.copy(alpha = 0.90f)),
                    border = BorderStroke(1.2.dp, GoldSecondary.copy(alpha = 0.65f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawXuanPaperInkWashFilter(
                                primaryAccent = JadePrimary,
                                secondaryAccent = GoldLight,
                                skyTint = weather.skyTint,
                                phase = 0.8f,
                                vortexIntensity = 0f
                            )
                            drawCelestialLightShafts(
                                accentColor = GoldLight,
                                secondaryColor = JadeLight,
                                phase = 0.8f
                            )
                            drawCardInkWashDiffusion(
                                elementColor = JadePrimary,
                                rarityColor = GoldLight,
                                isCaptured = true,
                                isCelestialMatched = true,
                                phase = 1.2f
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = "万灵谱 · 御灵仙位", color = TextSecondary, fontSize = 11.sp)
                                    Text(
                                        text = rankInfo.title,
                                        color = GoldLight,
                                        fontSize = 18.sp,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = InkCard,
                                    border = BorderStroke(1.5.dp, GoldLight),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "御",
                                            color = GoldLight,
                                            fontSize = 19.sp,
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                        // Progress
                        val progress = if (totalCount > 0) distinctCapturedCount.toFloat() / totalCount else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "图谱收录进度: $distinctCapturedCount / $totalCount 种",
                                    color = TextPrimary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    color = JadeLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = JadePrimary,
                                trackColor = InkBorder
                            )
                        }

                        Text(
                            text = "✦ 仙位特权: ${rankInfo.privilegeSummary}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Subtabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf("全部已捕获 (${capturedPets.size})", "仙道至爱", "阵法在役")
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedSubTab == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSubTab = index },
                        label = { Text(title, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (index == 0) JadePrimary else GoldSecondary,
                            selectedLabelColor = InkBlack,
                            containerColor = InkSurfaceVariant,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        // Pet List
        if (filteredList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "📭", fontSize = 32.sp)
                        Text(text = "暂无匹配的灵宠", color = TextPrimary, fontSize = 14.sp)
                        Text(text = "快前往【万灵图鉴】使用万象灵葫收服吧！", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        } else {
            items(filteredList, key = { it.id }) { pet ->
                val spirit = DefaultSpiritsData.spiritById[pet.spiritId]
                if (spirit != null) {
                    val isCelestialMatched = spirit.element == celestialState.elementAffinity
                    Card3DTiltParallaxContainer(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (isCelestialMatched) GoldLight else spirit.element.color,
                        ambientPhase = (pet.id % 6) * 1.05f
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captured_pet_card_${pet.id}")
                                .clickable(role = Role.Button) { viewModel.selectSpiritDetail(spirit) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = InkCard.copy(alpha = 0.90f)),
                            border = BorderStroke(
                                width = if (isCelestialMatched) 1.2.dp else 1.dp,
                                color = if (isCelestialMatched) GoldSecondary.copy(alpha = 0.72f) else InkBorder
                            )
                        ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCardInkWashDiffusion(
                                    elementColor = spirit.element.color,
                                    rarityColor = spirit.rarity.color,
                                    isCaptured = true,
                                    isCelestialMatched = isCelestialMatched,
                                    phase = (pet.id % 6) * 0.9f
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Bespoke Shan Hai Jing Portrait
                                ShanHaiSpiritPortrait(
                                    spirit = spirit,
                                    size = 56.dp,
                                    isMutated = pet.isMutatedVariant,
                                    showSealStamp = true
                                )

                                // Details
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = pet.customNickname,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (pet.customNickname != spirit.name) {
                                            Text(text = "(${spirit.name})", color = TextTertiary, fontSize = 11.sp)
                                        }
                                    }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ElementBadge(element = spirit.element, showLabel = false)
                                    Text(
                                        text = "Lv.${pet.level}",
                                        color = GoldLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "潜能: ${pet.potentialIV}%",
                                        color = if (pet.potentialIV >= 90) JadeLight else TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (pet.formationSlot > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = JadePrimary.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "阵位 ${pet.formationSlot}",
                                                color = JadeLight,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (pet.activeExpeditionQuestId != null) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = GoldSecondary.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "远游中",
                                                color = GoldLight,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Actions column
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Favorite toggle
                                IconButton(
                                    onClick = { viewModel.toggleFavorite(pet) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (pet.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "收藏",
                                        tint = if (pet.isFavorite) CinnabarLight else TextTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Rename
                                IconButton(
                                    onClick = {
                                        petIdToRename = pet.id
                                        renameInput = pet.customNickname
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "改名",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Release
                                IconButton(
                                    onClick = { petIdToRelease = pet.id },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "放归",
                                        tint = TextTertiary,
                                        modifier = Modifier.size(16.dp)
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

    // Rename Dialog
    petToRename?.let { pet ->
        AlertDialog(
            onDismissRequest = { petIdToRename = null },
            title = { Text("赐封灵宠法名", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("请为你的灵宠赐予新尊号（如：九天神龙、炎帝朱雀）：", color = TextSecondary, fontSize = 12.sp)
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JadePrimary,
                            unfocusedBorderColor = InkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            viewModel.updateNickname(pet.id, renameInput.trim())
                        }
                        petIdToRename = null
                    }
                ) {
                    Text("封赐", color = JadeLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { petIdToRename = null }) {
                    Text("取消", color = TextTertiary)
                }
            },
            containerColor = InkSurfaceVariant
        )
    }

    // Release Dialog
    petToRelease?.let { pet ->
        val activeStatusHint = buildList {
            if (pet.formationSlot > 0) add("正在天罡阵第 ${pet.formationSlot} 席位护法")
            if (pet.activeExpeditionQuestId != null) add("正在仙家秘境远游历练")
        }.joinToString("，且")
        AlertDialog(
            onDismissRequest = { petIdToRelease = null },
            title = { Text("放归山林确认", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "确认将【${pet.customNickname}】放归天地山海？放归后灵兽回归造化，将为你反哺 120 灵石精粹。",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    if (activeStatusHint.isNotEmpty()) {
                        Text(
                            text = "⚠️ 注意：该灵宠当前$activeStatusHint，放归后将一并卸下阵位与历练进度！",
                            color = CinnabarLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.releasePet(pet.id)
                        petIdToRelease = null
                    }
                ) {
                    Text("放归天地", color = CinnabarLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { petIdToRelease = null }) {
                    Text("留下", color = TextTertiary)
                }
            },
            containerColor = InkSurfaceVariant
        )
    }
}
