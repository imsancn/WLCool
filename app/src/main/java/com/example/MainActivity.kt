package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AutopilotPulseBar
import com.example.ui.components.SpiritDetailBottomSheet
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.WanlingViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

class MainActivity : ComponentActivity() {

    private val viewModel: WanlingViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            WanlingPuTheme {
                val currentTab by viewModel.currentTab.collectAsState()
                val selectedSpirit by viewModel.selectedSpiritDetail.collectAsState()
                val celestialState by viewModel.celestialState.collectAsState()
                val spiritStones by viewModel.spiritStones.collectAsState()
                val autopilotStats by viewModel.autopilotStats.collectAsState()
                val snackMessage by viewModel.snackMessage.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                var showAboutDialog by remember { mutableStateOf(false) }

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
                        Column {
                            TopAppBar(
                                title = {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                fontSize = 21.sp,
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.5.sp,
                                                color = GoldLight
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = JadePrimary.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "AI 自治演武版",
                                                    color = JadeLight,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "山海万灵 · 3D手办演武与全托管生态",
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

                            // Global Autopilot Pulse Bar across all screens
                            AutopilotPulseBar(
                                stats = autopilotStats,
                                spiritStones = spiritStones,
                                onToggleAutopilot = { viewModel.toggleAutopilot() },
                                onCycleSpeed = { viewModel.cycleAutopilotSpeed() },
                                onOpenArenaClick = { viewModel.setTab(0) }
                            )
                        }
                    },
                    bottomBar = {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                GoldSecondary.copy(alpha = 0.55f),
                                                JadePrimary.copy(alpha = 0.45f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            NavigationBar(
                                containerColor = InkSurface,
                                contentColor = TextPrimary,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 6.dp
                            ) {
                                val items = listOf(
                                    NavigationItem(0, "演武", Icons.Filled.SportsKabaddi, Icons.Outlined.SportsKabaddi, "nav_arena"),
                                    NavigationItem(1, "图鉴", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_bestiary"),
                                    NavigationItem(2, "育灵", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_breeding"),
                                    NavigationItem(3, "阵法", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_formation"),
                                    NavigationItem(4, "远游", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_expedition"),
                                    NavigationItem(5, "灵录", Icons.Filled.Pets, Icons.Outlined.Pets, "nav_collection")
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
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = InkBlack,
                                            selectedTextColor = JadeLight,
                                            indicatorColor = if (item.index == 0 || item.index == 2) GoldSecondary else JadePrimary,
                                            unselectedIconColor = TextTertiary,
                                            unselectedTextColor = TextTertiary
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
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
                                0 -> ArenaScreen(viewModel = viewModel)
                                1 -> BestiaryScreen(viewModel = viewModel)
                                2 -> BreedingScreen(viewModel = viewModel)
                                3 -> FormationScreen(viewModel = viewModel)
                                4 -> ExpeditionScreen(viewModel = viewModel)
                                5 -> MyCollectionScreen(viewModel = viewModel)
                            }
                        }
                    }

                    selectedSpirit?.let { spirit ->
                        val capturedIds by viewModel.capturedSpiritIds.collectAsState()
                        val captureRitualState by viewModel.captureRitualState.collectAsState()
                        SpiritDetailBottomSheet(
                            spirit = spirit,
                            isCaptured = capturedIds.contains(spirit.id),
                            celestialState = celestialState,
                            spiritStones = spiritStones,
                            onDismiss = { viewModel.selectSpiritDetail(null) },
                            onAttemptCapture = { useMasterGourd ->
                                viewModel.captureSpirit(spirit, useMasterGourd = useMasterGourd)
                            },
                            captureRitualState = captureRitualState,
                            onCycleWeather = { viewModel.cycleCelestialWeather() }
                        )
                    }

                    if (showAboutDialog) {
                        AlertDialog(
                            onDismissRequest = { showAboutDialog = false },
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = "📜", fontSize = 20.sp)
                                    Text(text = "关于《万灵谱 · AI自治演武》", color = GoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "参考 AgenTank (agentank.ai) 的 Agent-First 电子斗兽与策略自演化理念，本系统由内置天道自治引擎驱动全流程运转：",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                    HorizontalDivider(color = InkBorder)
                                    Text(
                                        text = "✦ 太虚演武 (2D沙盘)：实时向量走位、五行弹道预判、风筝拉扯与护盾格挡\n" +
                                                "✦ 灵识自演化：每战过后自动诊断失误，变异迭代6维战术基因与策略脚本\n" +
                                                "✦ 全系统托管：后台自动寻宠收摄、自动育灵异化、自动远游领赏、自动优化五极大阵\n" +
                                                "✦ 云端AI说明：${viewModel.firebaseAiNotice}",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showAboutDialog = false }) {
                                    Text(text = "知晓天机", color = JadeLight)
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
