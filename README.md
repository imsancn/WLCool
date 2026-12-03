# 万灵谱 (Wanling Pu) — 山海万灵 3D 手办演武与 AI 自治生态

一款基于 **Android + Kotlin + Jetpack Compose + Room + Jetpack DataStore + Firebase AI Logic** 构建的山海经主题灵兽收集、育灵异化、五极布阵、秘境远游与实时 3D 沙盘 AI 自演化演武应用。

## 核心特性

- **太虚演武（3D 透视沙盘 + AI 灵识自演化）**
  - 六大古战场秘境（昆仑太极仙台、不周山断界古墟、归墟寒溟九渊、南明离火熔岩窟、青丘迷雾桃花阵、九天雷池劫坛），支持 3D 透视 / 2.5D 等轴 / 战术俯视视角切换。
  - 纯 Kotlin 物理演武引擎 [`ArenaSimulationEngine`](app/src/main/java/com/example/domain/arena/ArenaSimulationEngine.kt)，内置四阶神通弹道、法则灵域、阵柱碰撞、涡流牵引、8 件先天古宝词条、五行阵法羁绊实装增益、四凶世界 Boss 讨伐、以及「元神附体」手动微操。
  - 战后自动进化 6 维战术基因与 ELO 天梯，支持周期性 AI 五行布阵与技能释放权重调优。
- **通用 AI 策略演化接口 (`AiStrategyRepository`)**
  - 支持 **内置天道遗传演化引擎**、**Firebase AI Logic (Gemini)** 与 **自定义 OpenAI 兼容 HTTPS API**（密钥通过 Android Keystore AES-GCM 加密存储于 Jetpack DataStore）。
- **万灵图鉴 & 博物馆级 3D 手办展台**
  - 收录 18 尊山海灵兽与 4 尊四凶世界 Boss，支持中文名、无音调拼音（如 `yinglong`）、称号、秘境与中英文五行属性（如 `fire` / `炽火`）搜索。
  - 五大核心神兽手办图已采用 `drawable-nodpi` 512×512 WebP + 异步降采样位图缓存，兼顾清晰度与低内存占用。
- **造化育灵 / 天罡五极阵 / 山海远游 / 灵兽录**
  - 育灵异化、3D 立体五极罗盘（含手动阵法锁与 AI 自动布阵开关）、五行契合远游加速（-30% 耗时 / +25% 奖励）与仙位阶梯特权。
  - 后台天道全托管引擎支持总开关、倍速切换及分项开关（自动远游 / 自动捕宠 / 自动育灵 / AI 自动布阵），切后台或离开演武页自动降频省电。

## 架构概览

```text
app/src/
├── debug/java/com/example/AppCheckInstaller.kt     # Debug 专用 Firebase App Check Debug Provider
├── release/java/com/example/AppCheckInstaller.kt   # Release 专用 reCAPTCHA Provider（无 debug 依赖）
└── main/java/com/example/
    ├── WanlingApplication.kt                       # 进程级 App Check 初始化
    ├── MainActivity.kt                             # Compose 宿主 + 生命周期感知前台通知
    ├── data/
    │   ├── local/                                  # Room v4 (含显式迁移、查询索引与 schema 导出)、DataStore 持久化
    │   ├── model/                                  # 灵兽、神通、秘境、古宝、世界 Boss 模型
    │   └── repository/                             # 仓库与通用 AI 演化协议 (Firebase / OpenAI-Compatible / Local)
    ├── domain/
    │   ├── BestiarySearchHelper.kt                 # 无音调拼音与中英五行检索
    │   └── arena/                                  # 纯 Kotlin 演武模型、阵法羁绊计算与物理引擎
    └── ui/
        ├── components/                             # 3D 引擎、手办位图缓存、水墨天象、图腾矢量绘制
        ├── screens/                                # 六大功能页 + ui/screens/arena/ 模块化子面板
        └── viewmodel/WanlingViewModel.kt           # 轻量状态编排与持久化同步
```

## 本地构建与测试

项目自带 Gradle Wrapper（Gradle 9.3.1 / AGP 9.1.1 / Kotlin 2.2.10 / JDK 17+，Compile SDK 36，Min SDK 24）：

```bash
# 运行全部 JVM 单元测试与 Robolectric 集成测试
./gradlew testDebugUnitTest

# 验证 Release 变体 Kotlin 编译（无 Debug App Check 依赖泄露）
./gradlew compileReleaseKotlin

# 构建 Debug APK
./gradlew assembleDebug
```

## Firebase App Check 与 AI 配置说明

1. **云端 Gemini (Firebase AI Logic)**：需要放置有效的 `app/google-services.json`。
   - **Debug 变体**：仅引入 `debugImplementation(firebase-appcheck-debug)`，可通过启动 Intent 传入 `FIREBASE_APPCHECK_DEBUG_TOKEN`。
   - **Release 变体**：仅引入 `firebase-appcheck-recaptcha`，需在 `app/src/main/res/values/strings.xml` 中配置 `recaptcha_site_key`，并启用了 R8 代码混淆与资源压缩。
2. **自定义 OpenAI 兼容 API**：可在「演武 → 演化API」页填写 HTTPS 节点地址、模型名称与 API Key（仅允许 `https://`，密钥密文存储；留空时自动回退至内置本地演化引擎）。
