package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SpiritDetailBottomSheet
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WanlingViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            WanlingPuTheme {
                val currentTab by viewModel.currentTab.collectAsState()
                val selectedSpirit by viewModel.selectedSpiritDetail.collectAsState()
                val celestialState by viewModel.celestialState.collectAsState()
                val spiritStones by viewModel.spiritStones.collectAsState()
                val snackMessage by viewModel.snackMessage.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                var showAboutDialog by remember { mutableStateOf(false) }

                // BackHandler: Return to Tab 0 if currently on another tab
                BackHandler(enabled = currentTab != 0) {
                    viewModel.setTab(0)
                }

                LaunchedEffect(snackMessage) {
                    snackMessage?.let {
                        snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
                        viewModel.clearToast()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldLight
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = JadePrimary.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "仙界秘典",
                                                color = JadeLight,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.app_subtitle),
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showAboutDialog = true },
                                    modifier = Modifier.testTag("btn_about_info")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "典籍渊源",
                                        tint = GoldLight
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = InkSurface,
                                titleContentColor = TextPrimary
                            ),
                            windowInsets = WindowInsets.statusBars
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = InkSurface,
                            contentColor = TextPrimary,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 6.dp
                        ) {
                            val items = listOf(
                                NavigationItem(0, "万灵图鉴", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_bestiary"),
                                NavigationItem(1, "育灵推演", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_breeding"),
                                NavigationItem(2, "阵法羁绊", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_formation"),
                                NavigationItem(3, "山海远游", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_expedition"),
                                NavigationItem(4, "灵兽录", Icons.Filled.Pets, Icons.Outlined.Pets, "nav_collection")
                            )

                            items.forEach { item ->
                                val selected = currentTab == item.index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.setTab(item.index) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                            contentDescription = item.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = InkBlack,
                                        selectedTextColor = JadeLight,
                                        indicatorColor = if (item.index == 1) GoldSecondary else JadePrimary,
                                        unselectedIconColor = TextTertiary,
                                        unselectedTextColor = TextTertiary
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    },
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 80.dp)
                        ) { data ->
                            Snackbar(
                                containerColor = InkCardElevated,
                                contentColor = TextPrimary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = data.visuals.message, fontSize = 12.sp)
                            }
                        }
                    },
                    containerColor = InkBlack
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_switch"
                        ) { tab ->
                            when (tab) {
                                0 -> BestiaryScreen(viewModel = viewModel)
                                1 -> BreedingScreen(viewModel = viewModel)
                                2 -> FormationScreen(viewModel = viewModel)
                                3 -> ExpeditionScreen(viewModel = viewModel)
                                4 -> MyCollectionScreen(viewModel = viewModel)
                            }
                        }
                    }

                    // Detail Bottom Sheet
                    selectedSpirit?.let { spirit ->
                        val capturedIds by viewModel.capturedSpiritIds.collectAsState()
                        SpiritDetailBottomSheet(
                            spirit = spirit,
                            isCaptured = capturedIds.contains(spirit.id),
                            celestialState = celestialState,
                            spiritStones = spiritStones,
                            onDismiss = { viewModel.selectSpiritDetail(null) },
                            onAttemptCapture = { useMasterGourd ->
                                viewModel.captureSpirit(spirit, useMasterGourd = useMasterGourd)
                            }
                        )
                    }

                    // About / Lore Dialog
                    if (showAboutDialog) {
                        AlertDialog(
                            onDismissRequest = { showAboutDialog = false },
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = "📜", fontSize = 20.sp)
                                    Text(text = "关于《万灵谱》", color = GoldLight, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                }
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "《万灵谱》（Wanling Pu）乃太古流传之仙家秘典，汇聚《山海经》大荒神兽、东方仙侠异兽与万灵仙宠之全录。",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                    Divider(color = InkBorder)
                                    Text(
                                        text = "✦ 万灵图鉴：记录十八路神兽五行、神通、品阶与出没时辰\n" +
                                                "✦ 育灵推演：以造化灵药推演阴阳亲代灵胎，激变稀世异化种\n" +
                                                "✦ 阵法羁绊：天罡五极阵法，推演五行俱全与四象至尊加护\n" +
                                                "✦ 山海远游：派遣契约仙宠游历秘境，采掘灵石与造化丹药\n" +
                                                "✦ 灵兽录：赐名封号、品评资质潜能、御灵仙位进阶",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 17.sp
                                    )
                                    Text(
                                        text = "开源奉献 · 锦岚山人 (imsan) 东方文化意象传承",
                                        color = GoldLight,
                                        fontSize = 10.sp
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showAboutDialog = false }) {
                                    Text(text = "谨遵仙训", color = JadeLight)
                                }
                            },
                            containerColor = InkSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    private data class NavigationItem(
        val index: Int,
        val label: String,
        val activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
        val inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector,
        val testTag: String
    )
}
