package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritElement
import com.example.data.model.SpiritRarity
import com.example.ui.components.CelestialBanner
import com.example.ui.components.SpiritCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BestiaryScreen(
    viewModel: WanlingViewModel,
    modifier: Modifier = Modifier
) {
    val allSpirits = viewModel.allSpirits
    val capturedIds by viewModel.capturedSpiritIds.collectAsState()
    val celestialState by viewModel.celestialState.collectAsState()
    val spiritStones by viewModel.spiritStones.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedElement by viewModel.selectedElementFilter.collectAsState()
    val selectedRarity by viewModel.selectedRarityFilter.collectAsState()
    val showOnlyCaptured by viewModel.showOnlyCaptured.collectAsState()

    val filteredSpirits = remember(searchQuery, selectedElement, selectedRarity, showOnlyCaptured, capturedIds) {
        allSpirits.filter { spirit ->
            val matchesSearch = searchQuery.isBlank() ||
                    spirit.name.contains(searchQuery, ignoreCase = true) ||
                    spirit.pinyin.contains(searchQuery, ignoreCase = true) ||
                    spirit.realm.contains(searchQuery, ignoreCase = true) ||
                    spirit.title.contains(searchQuery, ignoreCase = true)
            val matchesElement = selectedElement == null || spirit.element == selectedElement
            val matchesRarity = selectedRarity == null || spirit.rarity == selectedRarity
            val matchesCaptured = !showOnlyCaptured || capturedIds.contains(spirit.id)
            matchesSearch && matchesElement && matchesRarity && matchesCaptured
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Celestial Time banner
        item {
            CelestialBanner(
                celestialState = celestialState,
                spiritStones = spiritStones
            )
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_spirit_input"),
                placeholder = {
                    Text("搜索灵兽尊名、拼音、称号或秘境 (如: 应龙 / fire / 昆仑)...", color = TextTertiary, fontSize = 12.sp)
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "搜索", tint = JadeLight)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "清空", tint = TextTertiary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = JadePrimary,
                    unfocusedBorderColor = InkBorder,
                    focusedContainerColor = InkSurfaceVariant,
                    unfocusedContainerColor = InkSurfaceVariant,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        }

        // Element filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedElement == null,
                    onClick = { viewModel.setElementFilter(null) },
                    label = { Text("全部五行", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JadePrimary,
                        selectedLabelColor = InkBlack,
                        containerColor = InkSurfaceVariant,
                        labelColor = TextSecondary
                    )
                )
                SpiritElement.values().forEach { element ->
                    FilterChip(
                        selected = selectedElement == element,
                        onClick = { viewModel.setElementFilter(element) },
                        label = { Text("${element.glyph} · ${element.title}", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = element.color,
                            selectedLabelColor = InkBlack,
                            containerColor = InkSurfaceVariant,
                            labelColor = element.color
                        )
                    )
                }
            }
        }

        // Rarity & Only Captured Filter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showOnlyCaptured,
                    onClick = { viewModel.toggleShowOnlyCaptured() },
                    label = { Text("仅看已收服", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (showOnlyCaptured) Icons.Default.Check else Icons.Default.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldSecondary,
                        selectedLabelColor = InkBlack,
                        containerColor = InkSurfaceVariant,
                        labelColor = TextSecondary
                    )
                )

                SpiritRarity.values().forEach { rarity ->
                    FilterChip(
                        selected = selectedRarity == rarity,
                        onClick = { viewModel.setRarityFilter(rarity) },
                        label = { Text(rarity.title, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = rarity.color,
                            selectedLabelColor = InkBlack,
                            containerColor = InkSurfaceVariant,
                            labelColor = rarity.color
                        )
                    )
                }
            }
        }

        // Results summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "共收录 ${allSpirits.size} 尊灵兽 · 当前展示 ${filteredSpirits.size} 尊",
                    color = TextTertiary,
                    fontSize = 11.sp
                )
                Text(
                    text = "已开谱 ${capturedIds.size} / ${allSpirits.size}",
                    color = JadeLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Spirit cards
        if (filteredSpirits.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "📜", fontSize = 36.sp)
                        Text(text = "未寻得对应天道灵宠", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(text = "可尝试调整五行或品阶筛选条件", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(filteredSpirits, key = { it.id }) { spirit ->
                val isCaptured = capturedIds.contains(spirit.id)
                SpiritCard(
                    spirit = spirit,
                    isCaptured = isCaptured,
                    onClick = { viewModel.selectSpiritDetail(spirit) }
                )
            }
        }
    }
}
