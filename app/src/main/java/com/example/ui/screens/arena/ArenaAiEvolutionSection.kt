package com.example.ui.screens.arena

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DefaultSpiritsData
import com.example.data.model.SpiritPet
import com.example.data.repository.LlmProviderType
import com.example.data.repository.PeriodicEvolutionResult
import com.example.data.repository.UniversalProviderConfig
import com.example.data.repository.validateCustomEndpointUrl
import com.example.domain.arena.ArenaFighter
import com.example.domain.arena.AutopilotStats
import com.example.ui.components.ShanHaiSpiritPortrait
import com.example.ui.theme.CinnabarLight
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
import com.example.ui.theme.TextTertiary
import kotlin.math.roundToInt

@Composable
internal fun DoctrineInspectorSection(
    blueFighter: ArenaFighter,
    redFighter: ArenaFighter,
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

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkSurfaceVariant),
            border = BorderStroke(1.dp, InkBorder)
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
    fighter: ArenaFighter,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val doc = fighter.doctrine
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UniversalAiEvolutionHubSection(
    providerConfig: UniversalProviderConfig,
    autopilotStats: AutopilotStats,
    latestEvolution: PeriodicEvolutionResult?,
    isRunning: Boolean,
    allSpirits: List<SpiritPet>,
    onSelectProvider: (LlmProviderType) -> Unit,
    onConfigureCustomApi: () -> Unit,
    onTriggerEvolutionNow: () -> Unit,
    onToggleAutoExpedition: () -> Unit,
    onToggleAutoCapture: () -> Unit,
    onToggleAutoBreeding: () -> Unit,
    onToggleAutoFormation: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 0. Granular Autopilot Subsystem Controls
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "🎛️ 天道全托管分项开关（按需控制后台自治行为）",
                    color = GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val toggles = listOf(
                        Triple("自动远游", autopilotStats.autoExpeditionEnabled, onToggleAutoExpedition),
                        Triple("自动捕宠", autopilotStats.autoCaptureEnabled, onToggleAutoCapture),
                        Triple("自动育灵", autopilotStats.autoBreedingEnabled, onToggleAutoBreeding),
                        Triple("AI自动布阵", autopilotStats.autoFormationEnabled, onToggleAutoFormation)
                    )
                    toggles.forEachIndexed { idx, (label, enabled, onClick) ->
                        FilterChip(
                            selected = enabled,
                            onClick = onClick,
                            label = {
                                Text(
                                    text = if (enabled) "✓ $label" else "✕ $label",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JadePrimary.copy(alpha = 0.25f),
                                selectedLabelColor = JadeLight,
                                containerColor = InkSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("chip_autopilot_sub_$idx")
                        )
                    }
                }
            }
        }

        // 1. Pluggable AI Provider Selector Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.dp, JadePrimary.copy(alpha = 0.5f))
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
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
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
                        border = BorderStroke(1.dp, if (isSelected) JadeLight else InkBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onSelectProvider(type) }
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
                border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.5f))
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
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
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
                            val sp = DefaultSpiritsData.spiritById[sid] ?: allSpirits.find { it.id == sid }
                            if (sp != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = InkSurfaceVariant,
                                    border = BorderStroke(1.dp, sp.element.color.copy(alpha = 0.6f)),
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
internal fun CustomApiConfigDialog(
    currentConfig: UniversalProviderConfig,
    onDismiss: () -> Unit,
    onSave: (endpoint: String, model: String, apiKey: String) -> Boolean
) {
    var endpoint by rememberSaveable { mutableStateOf(currentConfig.customEndpointUrl) }
    var model by rememberSaveable { mutableStateOf(currentConfig.customModelName) }
    var apiKey by rememberSaveable { mutableStateOf(currentConfig.customApiKey) }
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    val candidateUrl = endpoint.trim().ifBlank { "https://api.openai.com/v1/chat/completions" }
    val urlError = remember(candidateUrl) { validateCustomEndpointUrl(candidateUrl) }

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
                    text = "遵循通用 AiStrategyRepository 协议，可接入任意 HTTPS /v1/chat/completions 服务（如 DeepSeek、Qwen、OpenAI 等）。密钥将使用 Android Keystore 加密存储：",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("API Endpoint URL (HTTPS)", fontSize = 11.sp) },
                    isError = urlError != null,
                    supportingText = urlError?.let { err -> { Text(err, color = CinnabarLight, fontSize = 10.sp) } },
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
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showApiKey) "隐藏密钥" else "显示密钥",
                                tint = GoldLight
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onSave(endpoint, model, apiKey)) {
                        onDismiss()
                    }
                },
                enabled = urlError == null,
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
