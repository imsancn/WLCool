package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CapturedPetEntity
import com.example.ui.components.ElementBadge
import com.example.ui.components.RarityBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@Composable
fun MyCollectionScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val capturedPets by viewModel.capturedPets.collectAsState()
    val allSpirits = viewModel.allSpirits
    val totalCount = allSpirits.size
    val capturedSpiritIds by viewModel.capturedSpiritIds.collectAsState()
    val distinctCapturedCount = capturedSpiritIds.size

    var selectedSubTab by remember { mutableStateOf(0) } // 0: 全部, 1: 收藏精选, 2: 阵法出战
    var petToRename by remember { mutableStateOf<CapturedPetEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var petToRelease by remember { mutableStateOf<CapturedPetEntity?>(null) }

    val filteredList = remember(capturedPets, selectedSubTab) {
        when (selectedSubTab) {
            1 -> capturedPets.filter { it.isFavorite }
            2 -> capturedPets.filter { it.formationSlot > 0 }
            else -> capturedPets
        }
    }

    val rankTitle = remember(distinctCapturedCount) {
        when {
            distinctCapturedCount >= 15 -> "统御太虚 · 天道神御"
            distinctCapturedCount >= 9 -> "洞幽察微 · 万灵宗师"
            distinctCapturedCount >= 4 -> "寻山问道 · 驭灵修士"
            else -> "初入仙途 · 识兽童子"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master Wanling Title Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.5f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(JadePrimary.copy(alpha = 0.2f), InkSurfaceVariant)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "万灵谱 · 御灵仙位", color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    text = rankTitle,
                                    color = GoldLight,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = InkCard,
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "御", color = GoldLight, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Progress
                        val progress = distinctCapturedCount.toFloat() / totalCount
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
                            text = "✦ 仙位特权: 仙宠全天道捕获率提升 +15%，秘境远游奖励翻倍！",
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
                val spirit = allSpirits.find { it.id == pet.spiritId }
                if (spirit != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captured_pet_card_${pet.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = InkCard),
                        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Avatar
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.radialGradient(
                                            listOf(spirit.element.color.copy(alpha = 0.35f), InkSurface)
                                        )
                                    )
                                    .border(1.dp, spirit.rarity.color.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = spirit.iconEmoji, fontSize = 28.sp)
                            }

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
                                        fontSize = 14.sp,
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
                                        petToRename = pet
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
                                    onClick = { petToRelease = pet },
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

    // Rename Dialog
    if (petToRename != null) {
        val pet = petToRename!!
        AlertDialog(
            onDismissRequest = { petToRename = null },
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
                        petToRename = null
                    }
                ) {
                    Text("封赐", color = JadeLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { petToRename = null }) {
                    Text("取消", color = TextTertiary)
                }
            },
            containerColor = InkSurfaceVariant
        )
    }

    // Release Dialog
    if (petToRelease != null) {
        val pet = petToRelease!!
        AlertDialog(
            onDismissRequest = { petToRelease = null },
            title = { Text("放归山林确认", color = TextPrimary) },
            text = {
                Text(
                    text = "确认将【${pet.customNickname}】放归天地山海？放归后灵兽回归造化，将为你反哺 120 灵石精粹。",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.releasePet(pet.id)
                        petToRelease = null
                    }
                ) {
                    Text("放归天地", color = CinnabarLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { petToRelease = null }) {
                    Text("留下", color = TextTertiary)
                }
            },
            containerColor = InkSurfaceVariant
        )
    }
}
