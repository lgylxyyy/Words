# 项目名称：Words —— 基于 MIUIX 的背单词 Android 应用

> 文档版本：v4.2 —— 同步用户交互修改（顶部栏双行布局、模式指示器滑动、查询面板 75% 高度与全屏行为重写），新增统计页折线图（周/月/年）、关于页（开源库声明+GitHub 地址+版本号+作者署名）、版本管理规则。作者：安遥 Justup No.

## 一、项目概述
开发一款 Android 原生应用，使用 Kotlin + Jetpack Compose + MIUIX 组件库，实现导入自定义词书、科学背诵单词的功能。

### 核心设计理念
- **极简留白**：全应用尽可能减少内容元素，保持大量留白，让视觉呼吸感充足
- **信息一目了然**：只保留用户此刻最需要的核心信息（进度、数量），去掉一切装饰性文案
- **首页居中**：首页所有核心内容垂直+水平居中展示，不使用顶部问候语等冗余元素
- **功能拆分**："复习"和"学习"是两个独立入口，用户自主选择
- **动画统一**：全应用使用统一的动画语言和节奏，交互流畅自然，仿小米澎湃OS系统应用的操作手感；同类型的组件或功能必须保证动画完全一致
- **无涟漪反馈**：全应用禁用一切点击涟漪（ripple）效果；可选中组件只保留"选中/未选中"两个状态；按钮类组件使用点击缩小动画作为反馈
- **预见式返回**：所有子页面支持 Android Predictive Back 手势，返回时有平滑的过渡动画
- **大圆角统一**：所有控件、按钮、卡片均使用大圆角（16dp~24dp），保持视觉一致性
- **滑动选择交互**：所有多选场景（如导航栏、单词组选择、模式切换）使用内嵌阴影在胶囊内滑动的交互方式，而非传统的状态切换；所有滑动阴影均带弹性拉伸动画
- **三种学习模式**：阅读、选义、拼写三种模式，通过左右滑动自由切换，同时适用于学习和复习；一个单词必须在选义和拼写两种模式都通过才算正式通过
- **错误加权复习**：记录每个单词的历史错误次数，结合艾宾浩斯遗忘曲线重新设计复习算法——错误次数多的单词优先复习，错误次数少的单词延后复习；复习队列采用两层设计（未完成任务层 + 艾宾浩斯到期层），确保已学习但未正式通过的单词不会丢失

---

## 二、技术栈
- 语言：Kotlin
- UI 框架：Jetpack Compose + MIUIX（top.yukonga.miuix.kmp:miuix）
- 图标库：Compose Icons - Tabler Icons（br.com.devsrsouza.compose.icons:tabler-icons:1.1.1）
- 架构模式：MVVM + Repository
- 本地存储：Room 数据库
- 异步框架：Kotlin Coroutines + Flow
- 文件解析：Apache POI（Excel 导入，Android 平台风险与降级方案见第九章）
- 音频播放：Android TTS（TextToSpeech）
- 导航：Navigation Compose 2.8+（原生支持 Predictive Back）
- 最低 API：26（Android 8.0）
- 目标 API：34+

---

## 三、数据模型（核心设计）

### 3.1 词书导入格式
用户导入的 Excel 文件共四列：

| 序号 | 单词 | 音标 | 释义 |
|------|------|------|------|
| 1 | abandon | /əˈbændən/ | v.放弃，抛弃 |
| (空) | abandoned | /əˈbændənd/ | adj.被放弃的 |
| (空) | abandonment | /əˈbændənmənt/ | n.放弃 |
| 2 | ability | /əˈbɪləti/ | n.能力 |
| ... | ... | ... | ... |

**分组规则**：
- 有"序号"的行是**主词**，该序号标识一个**单词组**
- 序号为空的行是**派生词**，归属于上方最近的有编号的主词
- 一组单词 = 1个主词 + 0~N个派生词
- 用户设置的"每日背诵数量"指的是**组数**，而非单词数（例如设置20组，可能实际包含35个单词）

### 3.2 学习模式定义

应用提供三种学习模式，通过左右滑动切换，同时适用于学习和复习：

| 模式 | 定位 | 排列顺序 | 通过标准 |
|------|------|----------|----------|
| 阅读模式 | 认读熟悉，一组一页整体呈现 | 按单词组序号顺序 | 不参与通过判定（纯浏览） |
| 选义模式 | 看词选义 / 看义选词，双向出题 | 乱序 | 连续通过 3 次，中间错 1 次即重来 |
| 拼写模式 | 看释义+听发音，拼写单词 | 乱序 | 拼对 1 次即通过，拼错重来 |

**正式通过规则**：每个单词必须在选义模式和拼写模式**都通过**，才算正式通过。阅读模式仅用于认读熟悉，不参与通过判定。

### 3.3 数据实体设计
```kotlin
// 单词组（一组 = 主词 + 派生词列表）
data class WordGroup(
    val groupId: Int,           // 组号（即Excel中的序号）
    val mainWord: WordEntry,    // 主词
    val derivatives: List<WordEntry>  // 派生词列表（可为空）
)

// 单个单词条目
data class WordEntry(
    val word: String,       // 单词
    val phonetic: String,   // 音标
    val definition: String  // 释义
)

// 词书
data class WordBook(
    val id: Long,
    val name: String,
    val totalGroups: Int,       // 总组数
    val groups: List<WordGroup>
)

// 学习模式枚举（共三种，已移除听音模式）
enum class StudyMode(val label: String) {
    READING("阅读"),     // 阅读模式：一组一页，按序号顺序，纯认读
    CHOICE("选义"),      // 选义模式：乱序，连续3次通过
    SPELLING("拼写")     // 拼写模式：乱序，拼对1次通过
}

// 单词掌握度（以单词为单位，记录错误次数与两种模式的通过状态）
// v4.1 修复：记录在单词首次在选义/拼写模式被实际作答时创建（阅读模式不创建）；
// 表中存在记录即代表"实际作答过"（第八章两层队列的过滤基础）
data class WordMastery(
    val wordId: Long,
    val errorCount: Int = 0,               // 历史累计错误次数（选义+拼写合计）
    val choiceConsecutivePass: Int = 0,    // 选义模式当前连续通过次数（达到3即通过）
    val choicePassed: Boolean = false,     // 选义模式是否已通过
    val spellingPassed: Boolean = false,   // 拼写模式是否已通过
    val reviewStage: Int = 0,              // 当前艾宾浩斯复习阶段（0起）
    val nextReviewTime: Long = 0L,         // 下次复习时间戳
    // v4.1 修复：移除冗余的 isOfficiallyPassed 存储字段，统一使用派生属性 isOfficial
    // （存储字段与派生属性并存会导致 choicePassed/spellingPassed 更新后忘记同步的风险）
) {
    val isOfficial: Boolean get() = choicePassed && spellingPassed
}

// 学习进度
data class LearningProgress(
    val bookId: Long,
    val currentGroupIndex: Int,     // 当前学到第几组（从0开始）
    // v4.1 移除 reviewQueue：复习队列由 buildReviewQueue() 从 word_mastery 动态计算
    val lastStudyTime: Long,
    val studyMode: StudyMode = StudyMode.READING,  // 当前使用的学习模式
    val isCompleted: Boolean        // 是否已完成所有组的学习
)

// 生词本（手动添加，以单词为单位）
data class SavedWord(
    val id: Long,
    val word: String,
    val phonetic: String,
    val definition: String,      // 可能为空（单词不在词书中），UI 显示"暂无释义"兜底
    val wordId: Long? = null,    // v4：关联词条 ID（不在词书中时为 null）
    val bookId: Long? = null,    // v4：关联词书 ID（不在词书中时为 null）
    val savedTime: Long,
    val consecutivePassCount: Int = 0  // 背诵连续成功次数（达到2自动移除，成功定义见6.9）
)

// 查询历史
data class QueryHistory(
    val id: Long,
    val word: String,
    val queryTime: Long
)

// 学习设置
data class StudySettings(
    val groupsPerSession: Int = 20,                // 每次学习组数
    val studyMode: StudyMode = StudyMode.READING,  // 默认学习模式
    val autoPronounce: Boolean = true,             // 自动发音
    val accent: String = "american",               // 发音口音：american/british
    val themeMode: String = "system"               // v4：深色模式：system/light/dark
)

// 学习记录（v4 新增，统计页数据源，按天一条记录）
data class StudyRecord(
    val date: String,            // 日期 yyyy-MM-dd
    val newGroups: Int = 0,      // 当日新学组数
    val newWords: Int = 0,       // 当日新学单词数
    val reviewedWords: Int = 0,  // 当日复习/背诵单词数
    val studyDuration: Long = 0L // 当日学习时长（毫秒）
)
```

---

## 四、内置开源词库

### 4.1 词库来源
应用内置一套离线英语词库，用于单词查询功能的释义展示：

- **来源**：dwyl/english-words（GitHub）
- **地址**：https://github.com/dwyl/english-words
- **内容**：约 479,000 个英语单词
- **使用文件**：words_dictionary.json（JSON 格式，key 为单词，value 为1表示存在）
- **协议**：Unlicense（公共领域，可免费商用）
- **存储方式**：将 words_dictionary.json 放入 app/src/main/assets/ 目录，应用启动时读取到内存或 Room 数据库中，支持 O(1) 查询单词是否存在

### 4.2 查询词库说明
- 该词库主要用于**验证单词拼写是否正确**以及**快速检索**
- 释义主要来源为用户导入的自定义词书，内置词库作为补充（如查询非词书内的单词时，可结合在线词典API或标注"暂无释义"）

---

## 五、UI/UX 规范

### 5.1 极简留白原则
- 页面背景色：使用 MiuixTheme.colorScheme.surface（浅灰白 #F5F5F5 级别）
- 卡片背景色：纯白 #FFFFFF
- 主文字色：#1D1D1F
- 次要文字色：#86868B
- 行间距：正文行高 1.6 倍
- 页面内边距：横向 20dp，纵向 24dp
- 卡片间距：16dp

**深色模式配色方案（v4 新增，问题修复：原文大量硬编码颜色在深色下不会变化）**：

全应用禁止把颜色值直接硬编码进组件，必须统一从 MiuixTheme.colorScheme（或下表语义色）取值，深色模式自动切换：

| 语义色 | 浅色值 | 深色值 |
|--------|--------|--------|
| 页面背景（surface） | #F5F5F5 | #000000 |
| 卡片背景（card） | #FFFFFF | #1C1C1E |
| 主文字 | #1D1D1F | #F5F5F7 |
| 次要文字 | #86868B | #98989D |
| 分隔/浅灰背景 | #E8E8ED | #2C2C2E |
| 浅灰容器（surfaceVariant） | #E8E8ED | #2C2C2E |
| 主要色（primary） | #007AFF | #0A84FF |
| 正确绿（success） | #34C759 | #30D158 |
| 错误红（error） | #FF3B30 | #FF453A |
| 星标填充色 | #FF9500 | #FF9F0A |
| 高亮块填充（胶囊内） | #FFFFFF | #3A3A3C |

### 5.2 大圆角规范（统一）
| 组件类型 | 圆角值 |
|----------|--------|
| 大卡片（词书卡片、统计卡片） | 20dp |
| 中卡片（单词查询结果卡片、操作菜单卡片、选项卡片） | 16dp |
| 按钮（学习、复习按钮） | 16dp |
| 小标签/芯片 | 12dp |
| 底部弹出查询面板 | 顶部圆角 24dp |
| 悬浮导航胶囊 | 28dp |

### 5.3 点击反馈规范（全应用无涟漪）

**核心规则：全应用禁止使用任何 ripple 涟漪效果。** 所有可点击元素统一使用以下两种反馈之一：

#### 按钮类反馈：点击缩小动画
- 按下时：scale 缩小到 0.96f，时长 150ms，FastOutSlowIn 缓动
- 松开时：弹回 1.0f，时长 150ms
- 实现方式：自定义 Modifier，禁用系统 indication

```kotlin
// 全局统一的点击缩小 Modifier，所有按钮统一使用
// v4 修复：内部使用 remember / animateFloatAsState，必须标注 @Composable
@Composable
fun Modifier.pressScale(onClick: () -> Unit): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "press_scale"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = { onClick() }
            )
        }
}

// 使用示例：所有 clickable 场景统一禁用涟漪
Modifier.clickable(
    interactionSource = interactionSource,
    indication = null  // 关键：禁用涟漪
) { onClick() }
```

#### 可选中组件反馈：仅选中/未选中两个状态
- 适用于：底部胶囊导航 Tab、模式选择器选项、星标收藏按钮、选项卡片等
- 选中态与未选中态仅通过颜色、字重、图标填充方式区分，不叠加任何涟漪或按压变形
- 星标按钮示例：未加入生词本 = 空心星（TablerIcons.Star，灰色描边）；已加入 = 实心星（填充 #FF9500），状态切换带 150ms 交叉淡化

#### 一致性要求
- 同类型组件或功能的动画必须完全一致：所有按钮共用同一个 pressScale 参数（0.96f / 150ms），所有胶囊滑动选择器共用同一套弹性拉伸动画参数，禁止页面之间各自定义不同的反馈参数

### 5.4 胶囊内阴影弹性拉伸动画（所有滑动场景通用）

**设计目标**：所有在胶囊容器内滑动的阴影/高亮块（底部导航栏、模式选择器、页码选择器、设置选项等），滑动时都展现"弹性拉伸"效果——移动方向的半圆一侧先运动，与移动方向相反的半圆稍微停留一下，中间短暂拉长，随后后半侧再跟随收缩到位，呈现果冻般的弹性手感。

**实现原理（v4 方向感知修复）**：将高亮块的两条边拆成两个独立的动画值，一条用快弹簧、一条用慢弹簧。**关键：快慢弹簧的分配由移动方向动态决定**——移动方向的前沿用快弹簧（先动），反方向的后沿用慢弹簧（稍停跟随），这样无论向左还是向右移动都会产生"先拉长、再收敛"的果冻效果。旧版固定"leading 恒快"，向左移动时块会被压扁而非拉伸，本版修复。

```kotlin
// 弹性拉伸滑动高亮块组件（所有胶囊滑动场景统一复用）
// v4 方向感知修复：根据移动方向动态分配快慢弹簧——
// 移动方向的前沿用快弹簧（先动），后沿用慢弹簧（稍停跟随），
// 确保向左/向右移动都是"先拉长、再收敛"，修复旧版向左移动时块被压扁的问题
@Composable
fun ElasticHighlight(
    targetOffset: Dp,          // 目标位置（前沿坐标）
    blockWidth: Dp,            // 静止时的固定宽度
    modifier: Modifier = Modifier
) {
    // 通过上一次目标位置判断移动方向
    // （目标变化的重组期间 movingRight 按旧值计算，LaunchedEffect 在组合后再更新记录）
    var lastOffset by remember { mutableStateOf(targetOffset) }
    val movingRight = targetOffset >= lastOffset
    LaunchedEffect(targetOffset) { lastOffset = targetOffset }

    // 快弹簧：移动方向的前沿，先到达目标位置
    val fastEdge by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium  // 约400f，快
        ),
        label = "fast_edge"
    )
    // 慢弹簧：后沿，稍作停留后跟随
    val slowEdge by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessVeryLow  // 约150f，慢
        ),
        label = "slow_edge"
    )

    // 向右移动：右边缘（前沿）先到、左边缘（后沿）慢追；向左移动则相反
    val currentStart: Dp
    val currentEnd: Dp
    if (movingRight) {
        currentStart = slowEdge               // 左边缘（后沿）慢速追赶
        currentEnd = fastEdge + blockWidth    // 右边缘（前沿）先到达
    } else {
        currentStart = fastEdge               // 左边缘（前沿）先到达
        currentEnd = slowEdge + blockWidth    // 右边缘（后沿）慢速追赶
    }
    // 运动过程中 currentEnd - currentStart > blockWidth，块被拉长；收敛后恢复固定宽度
    Box(
        modifier = modifier
            .offset(x = currentStart)
            .width((currentEnd - currentStart).coerceAtLeast(blockWidth))
            .fillMaxHeight()
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .clip(RoundedCornerShape(percent = 50))  // 两端始终半圆
            .background(MiuixTheme.colorScheme.surface)  // v4.1 修复：从主题取色，深色模式自动适配
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(percent = 50),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            )
    )
}

```

**参数规范（全应用统一，禁止各处自定义）**：
| 参数 | 移动方向前沿（快） | 反方向后沿（慢） |
|------|-----------|-----------|
| 动画类型 | spring | spring |
| 阻尼比 | DampingRatioNoBouncy（1.0） | DampingRatioMediumBouncy（0.65） |
| 刚度 | StiffnessMedium（约400f） | StiffnessVeryLow（约150f） |
| 形状 | 两端半圆保持不变（RoundedCornerShape(percent = 50)） | 同左 |

**适用清单**：底部胶囊导航栏高亮块、学习模式切换选择器、起始组页码选择器、设置页内所有胶囊滑动选择器（含深色模式三档选择器）——全部使用 ElasticHighlight 组件，保证动画完全一致。

### 5.5 动画时长规范（仿澎湃OS）

#### 动画时长
| 场景 | 时长 | 缓动曲线 |
|------|------|----------|
| 页面进入/退出（主线导航） | 200ms | FastOutSlowInInterpolator |
| 底部面板弹出/收起 | 250ms | DecelerateInterpolator（弹出）/ AccelerateInterpolator（收起） |
| 胶囊内阴影滑动 | 弹性拉伸弹簧动画（见 5.4） | 前沿 StiffnessMedium + 后沿 StiffnessVeryLow |
| 长按菜单弹出 | 150ms | FastOutSlowIn |
| 模式左右滑动切换（内容过渡） | 200ms | slideInHorizontally + fadeIn / slideOutHorizontally + fadeOut |
| 按钮点击缩小反馈 | 150ms | FastOutSlowIn（scale 1.0 到 0.96 再回弹） |
| 选项卡片依次入场 | stagger fadeIn + slideInVertically | 间隔 50ms，单个 150ms |
| 答题对错变色反馈 | animateColorAsState | 150ms |
| 星标加入生词本状态切换 | 交叉淡化 | 150ms |
| 列表项移除（生词本自动移除） | 高度收缩 + 淡出 | 250ms |

#### Predictive Back（预见式返回）

**v4 修复**：正确的启用方式是在 `AndroidManifest.xml` 中声明 `android:enableOnBackInvokedCallback="true"`，而不是在 Activity 的 `onCreate` 中手动调用 `OnBackInvokedDispatcher.registerOnBackInvokedCallback`（旧版示例写法有误，已废弃）。声明后，Navigation Compose 2.8+ 会自动应用预见式返回动画。

**第一步：AndroidManifest.xml 声明（必需前置条件）**

```xml
<application
    android:enableOnBackInvokedCallback="true"
    ... >
    <!-- 应用内容 -->
</application>
```

**第二步：NavHost 中定制返回转场动画**

```kotlin
NavHost(navController = navController, startDestination = "home") {
    composable(
        route = "settings",
        enterTransition = { slideInFromRight() + fadeIn() },
        exitTransition = { slideOutToRight() + fadeOut() },
        popEnterTransition = { slideInFromLeft() + fadeIn() },
        popExitTransition = { slideOutToLeft() + fadeOut() }
    ) { ... }
}
```

- 预见式返回手势期间，系统按手指进度实时渲染 popEnterTransition / popExitTransition 定义的转场
- minSdk 26 低于 Android 13（API 33）的设备上，系统自动回退为传统返回动画，无需额外处理

#### 页面切换动画示例
```kotlin
// 从右向左进入（新页面）
fun slideInFromRight(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { it },  // 从右侧屏幕宽度外进入
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    ) + fadeIn(animationSpec = tween(200))

// 从左向右退出（旧页面）
fun slideOutToLeft(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    ) + fadeOut(animationSpec = tween(200))
```

### 5.6 底部悬浮胶囊导航栏

#### 视觉结构
```
┌────────────────────────────────────────┐
│                                        │
│    【 首页 】 【 统计 】 【 设置 】       │  ← 大胶囊容器（浅灰，圆角28dp）
│    ━━━━━━                              │  ← 内嵌高亮块（白色，弹性拉伸滑动）
└────────────────────────────────────────┘
```

#### 实现方式
```kotlin
// v4 修复：高亮块偏移改为按实际容器宽度动态计算（BoxWithConstraints），
// 不再硬编码 6/114/222dp，避免不同屏幕宽度下错位
@Composable
fun CapsuleNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "首页", TablerIcons.Home),
        Triple(1, "统计", TablerIcons.ChartBar),
        Triple(2, "设置", TablerIcons.Settings)
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, bottom = 20.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MiuixTheme.colorScheme.surfaceVariant)  // v4.1 修复：从主题取色，深色自动适配（浅色 #E8E8ED / 深色 #2C2C2E）
    ) {
        // v4：按实际宽度动态计算高亮块参数（旧版硬编码 offset 已移除）
        val tabWidth = maxWidth / tabs.size                // 每个 Tab 的宽度
        val highlightWidth = tabWidth - 12.dp              // 高亮块宽度
        val targetOffset = tabWidth * selectedTab + 6.dp   // 随选中项动态推导

        // 内嵌高亮块：统一使用弹性拉伸组件（5.4，方向感知）
        ElasticHighlight(
            targetOffset = targetOffset,
            blockWidth = highlightWidth,
            modifier = Modifier.align(Alignment.CenterStart)
        )

        // Tab 文字和图标（无涟漪，仅选中/未选中两态）
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (index, label, icon) ->
                val isSelected = selectedTab == index
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null  // 禁用涟漪
                        ) { onTabSelected(index) }
                        .weight(1f)
                        .height(56.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isSelected) Color(0xFF007AFF) else Color(0xFF86868B),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        color = if (isSelected) Color(0xFF007AFF) else Color(0xFF86868B)
                    )
                }
            }
        }
    }
}

```

### 5.7 滑动选择交互（所有多选场景通用）

所有需要多选/单选的场景，不使用传统的 Radio Button，而是复用胶囊导航栏的内嵌滑动逻辑：

- 容器：大圆角胶囊（圆角 20dp）
- 高亮块：白色内嵌块，统一使用 5.4 的 ElasticHighlight 弹性拉伸动画
- 支持手指拖拽滑动切换（类似 Tab 切换手感）
- 适用于：单词组范围选择器、设置选项切换、学习模式切换等
- 选项点击反馈：禁用涟漪，选中项仅以颜色/字重区分

---

## 六、所有页面详细说明

### 6.1 首页（HomeScreen）

**布局结构**：
```
┌──────────────────────────┐
│                          │
│     （大量留白）           │
│                          │
│     当前词书：CET-4 核心   │  ← v4.1：显示当前活跃词书名称（点击可切换）
│                          │
│      【学习】             │  ← 大按钮，居中
│      （TablerIcons.Book） │
│                          │
│      【复习】             │  ← 大按钮，居中
│      （TablerIcons.Refresh）│
│                          │
│     进度条（如有进行中任务） │
│                          │
│     （大量留白）           │
│                          │
└──────────────────────────┘
```

**元素说明**：
- 无问候语、无多余文字
- **v4.1 词书显示**：按钮上方居中显示当前活跃词书名称（如"CET-4 核心"），点击弹出词书切换选择器（胶囊滑动选择器，列出所有已导入词书）。若仅有一本词书则不显示切换器。切换词书后，学习进度、复习队列均切换到对应词书
- "学习"和"复习"两个大按钮垂直居中排列，间距 20dp
- 按钮样式：宽 200dp，高 56dp，圆角 16dp，填充色为 MiuixTheme.colorScheme.primary，白色文字
- 按钮点击反馈：使用全局统一的 pressScale 点击缩小动画（5.3），禁用涟漪
- 如果有进行中的学习任务，在两个按钮下方显示进度条：
  - 进度条样式：细长型（高 4dp），圆角 2dp
  - 显示格式："第 X/Y 组"
  - 进度条下方小字显示剩余组数
- 上滑手势：在**内容卡片区域上滑**弹出**单词查询面板**（从底部滑出）。v4 修复：手势导航模式下从屏幕底部边缘上滑会被系统拦截（返回桌面），因此手势识别区域不得覆盖屏幕底部边缘，旧版"任意位置从底部上滑"无法稳定触发

**学习按钮逻辑**：
```kotlin
fun onLearnClicked(navController: NavController, vm: HomeViewModel) {
    val progress = vm.getCurrentProgress()
    if (progress == null || progress.isCompleted) {
        // 无进度或已完成 → 弹出起始单词组选择器
        showGroupSelector = true
    } else {
        // 有未完成任务 → 直接继续（恢复上次的模式与进度）
        navController.navigate("study/continue")  // v4：路由统一见 6.13 路由表
    }
}
```

**复习按钮逻辑**：
```kotlin
fun onReviewClicked(navController: NavController, vm: HomeViewModel) {
    val reviewQueue = vm.getReviewQueue()  // 双层队列：未完成任务优先 + 艾宾浩斯到期（见第八章）
    if (reviewQueue.isEmpty()) {
        // 无待复习内容 → 显示提示（轻量Toast或Snackbar）
        showNoReviewToast()
    } else {
        navController.navigate("review")
    }
}
```

---

### 6.2 起始单词组选择器（GroupSelectorSheet）

**触发条件**：用户点击"学习"按钮，且当前无未完成进度或已完成全部学习

**布局结构**：
```
┌──────────────────────────┐
│         ═══  (拖动条)     │  ← 顶部拖动白条（可下滑关闭）
│                          │
│    选择起始单词组          │  ← 标题
│                          │
│  ┌────────────────────┐   │
│  │                    │   │
│  │   1 ~ 20          │   │  ← 可滑动选择的组范围（大字体，居中）
│  │                    │   │
│  └────────────────────┘   │
│                          │
│   ◀    1    2    3   ▶   │  ← 胶囊滑动选择器（选择"第几页"，弹性拉伸）
│                          │
│    第 1-20 组，共 XX 组   │  ← 辅助说明
│                          │
│ ┌──────────────────────┐ │
│ │ 阅读   选义   拼写     │ │  ← 学习模式胶囊选择器（三项）
│ └──────────────────────┘ │  （弹性拉伸滑动，默认跟随设置）
│                          │
│        【开始学习】       │  ← 大按钮
└──────────────────────────┘
```

**核心逻辑**：
- 每组范围由用户设置的"每次学习组数"决定（如设置20组/次）
- 滑块分页：1~20, 21~40, 41~60, 61~80...
- 使用胶囊滑动选择器选择页码（如第1页、第2页、第3页），高亮块使用 ElasticHighlight 弹性拉伸动画
- 支持手动输入起始组号（输入框 + 数字键盘）
- 学习模式：胶囊滑动选择器三项（阅读 / 选义 / 拼写），默认选中设置页中的"默认学习模式"
- 点击"开始学习"后，记录起始组号与学习模式，保存到 LearningProgress，跳转到学习页面

**实现方式**：
```kotlin
@Composable
fun GroupSelectorSheet(
    totalGroups: Int,
    groupsPerSession: Int,  // 每次学习组数（来自设置）
    onStart: (Int, StudyMode) -> Unit,  // 回调：（起始组号，学习模式）
    onDismiss: () -> Unit
) {
    var selectedPage by remember { mutableStateOf(0) }
    var selectedMode by remember { mutableStateOf(settings.studyMode) }  // 默认跟随设置
    var manualInput by remember { mutableStateOf("") }  // v4 修复：手动输入组号的状态（旧版未声明）
    val totalPages = (totalGroups + groupsPerSession - 1) / groupsPerSession

    // 计算当前页的起始和结束组号
    val startGroup = selectedPage * groupsPerSession + 1
    val endGroup = minOf((selectedPage + 1) * groupsPerSession, totalGroups)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部拖动条
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFC7C7CC))
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text("选择起始单词组", style = MaterialTheme.typography.titleMedium)

            Spacer(modifier = Modifier.height(24.dp))

            // 组范围显示卡片
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFF2F2F7)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$startGroup ~ $endGroup",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007AFF)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 页码滑动选择器（胶囊式，弹性拉伸高亮块）
            // v4 签名统一：CapsuleSlider 全应用只有一种签名
            // CapsuleSlider(items: List<String>, selectedItem: Int, onItemSelected: (Int) -> Unit)
            CapsuleSlider(
                items = (0 until totalPages).map { "第${it + 1}页" },
                selectedItem = selectedPage,
                onItemSelected = { selectedPage = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "第 $startGroup-$endGroup 组，共 $totalGroups 组",
                fontSize = 13.sp,
                color = Color(0xFF86868B)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 手动输入起始组号
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text("或输入组号: ", fontSize = 14.sp, color = Color(0xFF86868B))
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { manualInput = it.filter(Char::isDigit) },  // v4：写入状态，仅保留数字
                    modifier = Modifier.width(80.dp),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 学习模式胶囊选择器（阅读 / 选义 / 拼写，共三项）
            CapsuleSlider(
                items = StudyMode.values().map { it.label },
                selectedItem = selectedMode.ordinal,
                onItemSelected = { selectedMode = StudyMode.values()[it] }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 开始学习按钮（pressScale 反馈，无涟漪）
            Button(
                onClick = { onStart(startGroup, selectedMode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("开始学习", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
```

---

### 6.3 学习与复习公共框架（模式滑动切换 + 生词本星标）

学习页面和复习页面共用同一套页面框架，三种模式（阅读/选义/拼写）通过**左右滑动**切换，框架对所有模式生效。

**顶部栏结构**：
```
┌───────────────────────────────────┐
│  ←    [阅读|选义|拼写]        ☆   │
│ 返回   模式指示器(滑动)     生词本  │
│        进度X/Y （居中）            │
└───────────────────────────────────┘
```

**进度标识（v4 明确定义）**：顶部栏显示的 X/Y——阅读模式表示"当前组号 / 本次会话总组数"；选义/拼写模式表示"已完成单词数 / 当前队列总单词数"。学习页与复习页均遵循此定义；复习页默认从阅读模式开始（见 6.8）

**模式滑动切换规则**：
- 在模式指示器**左滑**：切换到下一个模式（阅读 → 选义 → 拼写）
- 在模式指示器**右滑**：切换到上一个模式（拼写 → 选义 → 阅读）
- 边界处理：在阅读模式右滑、拼写模式左滑时无响应（或轻微回弹提示）
- 切换动画：内容区以水平滑动+淡入淡出过渡（slideInHorizontally + fadeIn / slideOutHorizontally + fadeOut，200ms），滑动方向与手势方向一致
- 顶部模式指示器：一个迷你胶囊（三项），内部高亮块使用 ElasticHighlight 弹性拉伸动画同步滑动到新模式
- **进度保持**：切换模式不丢失当前会话进度；阅读模式显示组进度，选义/拼写模式显示单词进度
- 该滑动切换手势同时适用于学习页面和复习页面

**生词本星标按钮（☆）**：
- 位置：顶部栏右侧，图标按钮，无文字
- 未加入状态：空心星（TablerIcons.Star 描边样式，次要色）
- 点击加入：图标切换为实心星（填充 #FF9500），带 150ms 交叉淡化动画，同时弹出轻量提示"已加入生词本"（Toast 或 Snackbar，1.5 秒后自动消失）
- 再次点击：从生词本移除，图标恢复空心，提示"已从生词本移除"
- 阅读模式下星标语义为当前组的主词；选义/拼写模式下为当前作答的单词
- 点击反馈：禁用涟漪，仅图标填充状态变化 + 点击缩小动画

**长按单词弹出功能卡片**（所有模式通用）：
```kotlin
// 长按单词区域弹出菜单
var showWordMenu by remember { mutableStateOf(false) }
var menuOffset by remember { mutableStateOf(Offset.Zero) }

Box(
    modifier = Modifier
        .fillMaxWidth()
        .onLongPress { offset ->
            menuOffset = offset
            showWordMenu = true
        }
) { ... }

if (showWordMenu) {
    Popup(
        offset = IntOffset(menuOffset.x.toInt(), menuOffset.y.toInt()),
        onDismissRequest = { showWordMenu = false }
    ) {
        Surface(
            modifier = Modifier.width(160.dp),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 8.dp,
            color = Color.White
        ) {
            Column {
                MenuItem(
                    icon = TablerIcons.Copy,
                    label = "复制",
                    onClick = { copyWord(); showWordMenu = false }
                )
                MenuItem(
                    icon = TablerIcons.Search,
                    label = "查询",
                    onClick = { queryWord(); showWordMenu = false }
                )
                MenuItem(
                    icon = TablerIcons.Star,
                    label = "加入生词本",
                    onClick = { saveToWordbook(); showWordMenu = false }
                )
            }
        }
    }
}
```

**上滑弹出查询面板**：在学习/复习页面同样支持从底部上滑弹出单词查询面板（见 6.10）

---

### 6.4 模式一：阅读模式页面（ReadingModeScreen）

**定位**：纯认读熟悉模式，一组一页整体呈现，不参与通过判定。

**布局结构**：
```
┌──────────────────────────┐
│  ←  [阅读|选义|拼写]   ☆ │  ← 顶部栏（模式指示器 + 组进度 + 星标）
│           3/20           │
│                          │
│       abandon    [♪]    │  ← 主词（32sp，比派生词大）+ 发音按钮
│    /əˈbændən/            │  ← 音标
│    v.放弃，抛弃           │  ← 释义
│                          │
│    ──────────────────    │  ← 派生词分隔线
│                          │
│    abandoned      [♪]   │  ← 派生词（24sp）+ 发音按钮
│    adj.被放弃的           │
│                          │
│    abandonment    [♪]   │  ← 派生词（24sp）+ 发音按钮
│    n.放弃               │
│                          │
│                          │
│  【上一词】    【下一词】  │  ← 底部切换按钮（按组切换）
└──────────────────────────┘
```

**元素说明**：
- **一组一页**：页面同时展示当前组的主词和全部派生词，整组作为一个阅读单元
- **主词**：字号 32sp，粗体，居中，比派生词明显更大
- **派生词**：字号 24sp，常规字重，每条独立一行（单词一行，释义一行），整体居中
- **发音按钮**：每个单词（主词和每个派生词）右侧都有独立发音按钮（TablerIcons.Volume2，圆形 40dp），点击播放该单词发音（TTS，跟随发音设置）；按钮使用 pressScale 点击缩小动画，无涟漪
- **上一词/下一词按钮**：底部两个大按钮（各占屏幕 35% 宽，高 52dp，圆角 16dp），点击切换到上一组/下一组；到达首组时"上一词"置灰不可点，到达末组时"下一词"变为"完成"
- **排列顺序**：严格按单词组的**序号顺序**排列（与选义/拼写的乱序不同）
- **进度显示**：顶部显示当前组号/总组数（如 3/20）
- **无判定按钮**：阅读模式不设"认识/不认识"，不写入通过状态，仅浏览；学习进度以翻到最后一组即完成本批次计
- **v4.1 完成语义澄清**：阅读模式的"完成"仅作为 UI 进度指示（当前批次阅读完毕），**不**触发 `LearningProgressEntity.isCompleted = true`。`isCompleted` 仅在该批次所有组的所有单词（主词+派生词）均正式通过（`isOfficial = true`）后才设为 true。用户阅读完毕后仍需切换到选义/拼写模式完成判定

**动画细节**：
- 切换组时内容以水平滑动过渡（方向与操作一致：下一词从右滑入，上一词从左滑入），200ms，FastOutSlowIn
- 页面进入时主词与派生词依次淡入（stagger 间隔 50ms）

---

### 6.5 模式二：选义模式页面（ChoiceModeScreen）

**定位**：客观判定模式，双向出题，乱序，每词需连续通过 3 次。

**两种出题方向（每道题随机选择其一）**：
- **方向 A 看词选义**：页面显示单词 + 音标 + 发音按钮，下方 4 个中文释义选项
- **方向 B 看义选词**：页面显示中文释义（大字居中），下方 4 个英文单词选项

**布局结构（方向 A 示例）**：
```
┌──────────────────────────┐
│  ←  [阅读|选义|拼写]   ☆ │
│           3/20           │
│       abandon            │  ← 单词（32sp，居中）
│     /əˈbændən/           │  ← 音标
│       [♪]                │  ← 发音按钮
│                          │
│  ┌────────────────────┐  │
│  │ v.放弃，抛弃        │  │  ← 选项 A
│  └────────────────────┘  │
│  ┌────────────────────┐  │
│  │ n.能力              │  │  ← 选项 B
│  └────────────────────┘  │
│  ┌────────────────────┐  │
│  │ adj.被放弃的        │  │  ← 选项 C
│  └────────────────────┘  │
│  ┌────────────────────┐  │
│  │ v.适应              │  │  ← 选项 D
│  └────────────────────┘  │
└──────────────────────────┘
```

**元素说明**：
- 题干区：方向 A 显示单词 32sp + 音标 16sp 灰色 + 发音按钮；方向 B 显示中文释义 28sp 居中
- 选项卡片：4 个纵向排列，每个高度 56dp，圆角 16dp，卡片间距 12dp；选项文字 16sp
- 选项区整体位于页面下半部垂直居中，保持留白
- 顶部进度：已判定单词序号/待判定单词总数（乱序队列长度）

**排列与出题规则**：
- **乱序**：待判定单词队列随机打乱，不按词书序号
- 判定对象：以单词为单位（组内主词和派生词都单独出题判定）
- 干扰项：从同一词书中随机抽取 3 个其他词条（不重复，同会话内干扰项不重复使用）。**v4.1 边界处理**：若当前词书可选干扰项不足 3 个，从其他已导入词书借用；仍不足时降级为 3 选 1 / 2 选 1
- 选项顺序随机，正确答案位置随机

**通过规则（核心）**：
- 每个单词必须**连续通过 3 次**才算选义模式通过（choiceConsecutivePass 累计）
- 中间**答错 1 次**，该单词连续计数清零（重来），重新插入队列尾部，从第 1 次重新累计
- 每次答错：errorCount +1（历史累计，供复习算法加权）
- 达到连续 3 次通过：choicePassed = true，该单词从选义队列移除
- **v4.1 跨会话行为**：`choiceConsecutivePass` 持久化在数据库中，关闭 App 后不丢失。当用户再次进入选义模式遇到该单词时，UI 应显示"已连续通过 N/3 次"的进度提示，让用户清楚当前状态

**交互逻辑**：
```kotlin
// scope：ViewModel 中为 viewModelScope，Composable 中为 rememberCoroutineScope()
// v4 修复：delay 是 suspend 函数，不能接受 lambda 回调，必须在协程中调用
fun onOptionClicked(option: OptionItem) {
    if (answered) return  // 防止重复点击
    answered = true
    if (option.isCorrect) {
        // 答对：该选项卡片变绿（#34C759），轻微触觉反馈
        consecutivePass++
        if (consecutivePass >= 3) {
            markChoicePassed(currentWord)  // 选义模式通过，移出队列
        } else {
            requeue(currentWord)  // 重新入队，继续累计
        }
        scope.launch {
            delay(600)
            nextWord()
        }
    } else {
        // 答错：被点卡片变红（#FF3B30），正确卡片高亮绿色
        errorCount++                 // 记录错误次数
        consecutivePass = 0          // 连续通过清零，重来
        scope.launch {
            delay(900)
            // 自动跳转到单词详情页，展示正确答案（v4：路由统一为 word_detail）
            navController.navigate("word_detail/${currentWord.id}")
        }
    }
}
```

**动画细节**：
- 选项入场：4 张卡片依次上滑淡入（stagger 间隔 50ms，单个 150ms，FastOutSlowIn）
- 对错反馈：animateColorAsState 切换卡片背景色，150ms
- 答错后跳转详情页：选项区淡出，200ms 后导航至单词详情页

---

### 6.6 单词详情页（WordDetailScreen）

**触发条件**：选义模式答错后自动跳转（展示正确答案，强化记忆）。

**布局结构**：
```
┌──────────────────────────┐
│  ←  [阅读|选义|拼写]   ☆ │
│           3/20           │
│                          │
│                          │
│       abandon            │  ← 单词（36sp，粗体，居中）
│     /əˈbændən/           │  ← 音标（18sp，灰色）
│                          │
│       [♪]                │  ← 发音按钮（圆形 56dp，可重播）
│                          │
│    v.放弃，抛弃           │  ← 释义（18sp，居中）
│                          │
│                          │
│        【下一词】         │  ← 仅此一个按钮
└──────────────────────────┘
```

**元素说明**：
- 单词：36sp 粗体居中；音标 18sp 灰色；释义 18sp 居中（含词性）
- 发音按钮：圆形 56dp，主要色背景，白色 TablerIcons.Volume2 图标；进入页面时自动播放一次发音（跟随"自动发音"设置），点击可重播；pressScale 反馈
- 底部**只有"下一词"按钮**（大按钮，高 52dp，圆角 16dp，主要色），点击后返回选义模式队列继续作答（该单词已重新入队）
- 页面极简，仅展示这一个单词的完整信息，大量留白
- 支持预见式返回（返回选义模式页面）

---

### 6.7 模式三：拼写模式页面（SpellingModeScreen）

**定位**：高强度输出模式，看释义听发音拼写单词，乱序，拼对 1 次即通过。

**布局结构**：
```
┌──────────────────────────┐
│  ←  [阅读|选义|拼写]   ☆ │
│           2/20           │
│                          │
│    v.放弃，抛弃           │  ← 中文释义（24sp，居中，含词性）
│        [♪]               │  ← 发音按钮（进入时自动发音）
│                          │
│   ┌──────────────────┐   │
│   │  a b a n d o n   │   │  ← 拼写输入框（字距样式，自动聚焦）
│   └──────────────────┘   │
│                          │
│              【确认】     │  ← 确认按钮（键盘回车也可提交）
└──────────────────────────┘
```

**元素说明**：
- 中文释义：24sp，居中，含词性前缀
- 发音按钮：圆形 56dp，进入页面时自动播放单词发音（跟随"自动发音"设置），点击可重播
- 拼写输入框：单行 TextField，高度 56dp，圆角 16dp，文字居中，letterSpacing 4sp（字距样式），自动聚焦，英文键盘
- 确认按钮：主要色，圆角 16dp（键盘回车也可提交）；pressScale 反馈，无涟漪。**v4 明确：拼错后按钮文案由【确认】变为【继续】**，点击后进入下一词（上方布局图展示的是初始状态）

**排列与判定规则**：
- **乱序**：待拼写单词队列随机打乱
- 判定对象：以单词为单位（组内主词和派生词都单独拼写）
- **拼对 1 次即通过**：spellingPassed = true，该单词从拼写队列移除
- **拼错重来**：
  - errorCount +1（历史累计，供复习算法加权）
  - 输入框变红，下方显示正确拼写，拼错的字母以红色逐个标注（按位对齐比较）
  - 该单词重新插入队列尾部，后续再次出现时需要重新拼写
  - 用户点击"继续"后进入下一词

**交互逻辑**：
```kotlin
fun onSubmitSpelling(input: String) {
    val correct = currentWord.word
    if (input.equals(correct, ignoreCase = true)) {
        // 正确：输入框变绿，展示该单词完整信息（单词+音标+释义）1 秒，
        // spellingPassed = true，移出队列，进入下一词
        markSpellingPassed(currentWord)
    } else {
        // 错误：输入框变红，下方显示正确拼写，
        // 拼错的字母按位对齐以红色标注
        errorCount++
        requeue(currentWord)  // 重新入队，后续重来
    }
}
```

**判定细节**：
- 比较忽略大小写，但拼写必须完全一致
- 答错时逐字母对比，错误位置的字母红色高亮展示
- 不设提示按钮（保持模式简洁，强化记忆强度）

---

### 6.8 通过判定与模式协作规则

**三模式分工**：
| 模式 | 顺序 | 判定 | 作用 |
|------|------|------|------|
| 阅读 | 按组序号顺序 | 无判定 | 认读熟悉，初步建立印象 |
| 选义 | 乱序 | 连续 3 次通过 | 识别记忆，错误计次 |
| 拼写 | 乱序 | 拼对 1 次 | 输出记忆，错误计次 |

**正式通过判定**：
- 每个单词维护独立的 WordMastery 记录
- `isOfficial = choicePassed && spellingPassed`（派生属性，选义和拼写都通过）
- 阅读模式不写入任何通过状态
- 正式通过的单词不再出现在新学队列中，转入艾宾浩斯长期复习轨道（见第八章算法）
- 组级状态：一组内所有单词（主词+全部派生词）都正式通过，该组标记为完成

**复习场景下的模式**：
- 复习页面同样支持三种模式滑动切换，进入复习页默认从**阅读模式**开始（与学习页默认一致）
- 复习时阅读模式用于复习前的快速唤醒；选义/拼写模式用于复习判定
- 复习中答错同样累计 errorCount，并触发该单词的间隔缩短（错误加权）
- **复习判定标准（区别于学习，v4 明确）**：复习/背诵场景按"答对 1 次 = 1 次成功"判定——选义答对 1 次即计 1 次成功（不要求连续 3 次），拼写拼对 1 次即计 1 次成功（详见 8.4）
- **双层复习队列（v4 关键修复）**：复习队列 = 第一层"未完成任务"（已学但未正式通过，按 errorCount 降序）+ 第二层"艾宾浩斯到期"（正式通过且到达复习时间），第一层恒排在最前。修复了旧版"组号范围已过但未正式通过"的单词既不在新学队列也不在复习队列、彻底失踪的问题（算法详见第八章）

---

### 6.9 生词本页面（SavedWordsScreen）

**入口**：
1. 学习/复习页面顶部栏星标按钮（☆）手动添加
2. 设置页"生词本"卡片，点击直接跳转到生词本页面

**布局结构**：
```
┌──────────────────────────┐
│  ←        生词本           │
│                          │
│  ┌────────────────────┐  │
│  │      【背诵生词】    │  │  ← 顶部大按钮（主要色，圆角16dp）
│  └────────────────────┘  │
│                          │
│  ┌────────────────────┐  │
│  │ abandon            │  │  ← 单词（18sp，粗体）
│  │ /əˈbændən/         │  │  ← 音标（14sp，灰色）
│  │ v.放弃，抛弃        │  │  ← 释义（14sp）
│  └────────────────────┘  │
│  ┌────────────────────┐  │
│  │ elaborate          │  │
│  │ /ɪˈlæbərət/        │  │
│  │ adj.精心制作的      │  │
│  └────────────────────┘  │
│       ...                │
└──────────────────────────┘
```

**元素说明**：
- 顶部"背诵生词"按钮：大按钮（宽占满减边距，高 52dp，圆角 16dp，主要色），pressScale 反馈，无涟漪；生词本为空时置灰不可点
- 生词列表：大卡片列表（圆角 16dp，卡片间距 12dp），每张卡片显示单词 + 音标 + 释义
- 列表按添加时间倒序排列
- 左滑卡片：手动删除该生词（高度收缩 + 淡出动画，250ms）
- 长按卡片：弹出功能菜单（复制/查询），复用 6.3 的长按菜单组件

**背诵生词功能**：
- 点击"背诵生词"进入背诵页面，**页面与复习页完全一致**（共用复习页面框架，支持三种模式滑动切换）
- 数据源：仅当前生词本中的单词
- **自动移除规则**：在背诵生词过程中，某个单词**连续 2 次背诵成功**（consecutivePassCount 累计），该单词自动从生词本中移除。**"1 次成功"的定义（v4 明确）**：复习/背诵场景下，任一模式答对 1 次即计"1 次成功"——选义模式答对 1 次算 1 次成功（不要求连续 3 次）、拼写模式拼对 1 次算 1 次成功；阅读模式纯认读不计成功次数
- **v4.1 成功计数粒度澄清**：每次作答（选义答对 或 拼写答对）独立计为 1 次成功，而非一个完整轮次。即同一会话内选义答对 1 次 + 拼写答对 1 次 = 2 次成功 → 触发自动移除。此设计意图是：能在两种模式都答对说明记忆已牢固，无需再留
  - 移除时：轻量提示"abandon 已从生词本移除"，列表中该卡片以高度收缩 + 淡出动画消失（250ms）
  - 背诵失败（选义答错或拼写错误）：consecutivePassCount 清零，重新累计
- 背诵进度与模式切换逻辑与复习页一致
- **词库关联（v4 补充）**：加入生词本时，若该单词存在于当前词书，则关联 wordId/bookId，与主词书掌握度联动展示；生词移除（自动或手动）不修改 word_mastery 的掌握度状态，二者相互独立

---

### 6.10 单词查询面板（QueryBottomSheet）

**触发方式**：
1. 首页与**内容卡片区域**上滑（v4：避免与系统手势导航冲突，见 6.1）
2. 学习页上滑（所有模式）
3. 复习页上滑（所有模式）
4. 长按学习或复习页面内的单词点击"查询"

**布局结构**：
```
┌──────────────────────────┐
│         ═══  (细长拖动条)   │  ← 顶部白条（可上下拖动）
│                          │
│  ┌────────────────────┐   │
│  │  [搜索框]       ✕  │   │  ← 搜索框 + 一键清除按钮
│  └────────────────────┘   │
│                          │
│  (无输入时)                │
│  最近查询                  │
│  • abandon                │
│  • ability                │
│  • accommodate            │
│                          │
│  (有输入时)                │
│  abandon                  │
│  /əˈbændən/              │
│  v.放弃，抛弃              │
│                          │
│  ──────────────────────   │
│  abandoned                │
│  /əˈbændənd/             │
│  adj.被放弃的              │
│                          │
│       【加入生词本】       │  ← 底部按钮
└──────────────────────────┘
```

**尺寸规范**：
- 默认高度：屏幕高度的 75%
- 最大高度：全屏（向上拖动白条至顶部时展开）
- 顶部圆角：24dp

**交互逻辑**：
- 向上拖动顶部白条 → 面板由"默认 75% 高度"切换到"全屏",全屏过程中注意内容不得处于状态栏下方，全屏过程中小白条消失，出现左上角返回按钮，圆角变直角（有动画），全屏时预见式返回为从左向右，半屏时为从上往下。
- 向下拖动白条 → 面板关闭（有动画）
- 搜索框：有内容时右侧显示 ✕ 按钮，点击一键清除
- 无输入时：显示最近查询历史（最多20条，按时间倒序；插入时的清理策略见第七章 query_history 表说明）
- 有输入时：实时搜索（debounce 300ms），展示匹配结果
- "加入生词本"按钮：将该单词加入生词本，加入后按钮变为"已加入"状态（选中/未选中两态，无涟漪）。v4 补充：从查询面板加入的单词若不在用户词书中，释义可能为空，卡片显示"暂无释义"占位；重复加入被 saved_words.word 唯一索引拦截，仅提示"已在生词本中"

**实现方式（v4 修复：手动控制内容高度，支持默认 75% + 点击/拖至全屏）**：
```kotlin
@Composable
fun QueryBottomSheet(
    onDismiss: () -> Unit,
    viewModel: QueryViewModel
) {
    // v4.2 修复：ModalBottomSheet 高度由内容撑开，skipPartiallyExpanded 对它不生效
    // （那是 BottomSheetScaffold 的参数）。正确做法：始终全量展开（skipPartiallyExpanded = true），
    // 面板内部通过屏幕高度比例手动控制内容高度，在 75% 与全屏之间动画切换
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var queryText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    // v4.1 修复：使用 WindowInsets 获取实际可用高度（排除状态栏和导航栏），
    // 而非 LocalConfiguration.current.screenHeightDp（包含系统栏，会导致面板溢出）
    val density = LocalDensity.current
    val systemBars = WindowInsets.systemBars
    val screenHeight = with(density) {
        (systemBars.getTop(density) + systemBars.getBottom(density)).let { systemBarsHeight ->
            LocalConfiguration.current.screenHeightDp.dp - with(density) { systemBarsHeight.toDp() }
        }
    }
    val defaultHeight = screenHeight * 0.75f           // v4.2：默认高度 75%（用户修改）
    var expanded by remember { mutableStateOf(false) } // 是否全屏
    val contentHeight by animateDpAsState(
        targetValue = if (expanded) screenHeight else defaultHeight,
        animationSpec = tween(250, easing = FastOutSlowInEasing),
        label = "sheet_height"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            // v4.2：点击顶部白条切换 75% 高度与全屏（内容高度动画实现）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null  // 禁用涟漪
                    ) { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFC7C7CC))
                )
            }
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(contentHeight)  // v4.2：手动控制面板内容高度（75% 屏幕高 <-> 全屏）
                .padding(horizontal = 20.dp)
                .imePadding()
        ) {
            // 搜索框
            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                placeholder = { Text("输入单词查询...", color = Color(0xFF86868B)) },
                trailingIcon = if (queryText.isNotEmpty()) {
                    {
                        IconButton(onClick = { queryText = "" }) {
                            Icon(TablerIcons.X, contentDescription = "清除", tint = Color(0xFF86868B))
                        }
                    }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF007AFF),
                    unfocusedBorderColor = Color(0xFFE5E5EA)
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (queryText.isBlank()) {
                // 无输入：显示最近查询
                RecentQueries(viewModel.recentQueries) { word ->
                    queryText = word
                }
            } else {
                // 有输入：显示查询结果
                QueryResults(queryText, viewModel)
            }
        }
    }
}
```

---

### 6.11 统计页面（StatsScreen）

**布局结构**：
```
┌──────────────────────────┐
│                          │
│    统计                   │  ← 大标题
│                          │
│   ┌──────────────────┐   │
│   │  今日学习          │   │
│   │  12 组 / 45 单词   │   │
│   │  学习时长 45 分钟   │   │
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │  累计正式通过       │   │
│   │  156 词  掌握率 72% │   │
│   └──────────────────┘   │
│                          │
│ ┌──────────────────────┐ │
│ │  ◀ 周  月  年 ▶      │ │  ← 时间范围胶囊选择器
│ └──────────────────────┘ │
│                          │
│   ┌──────────────────┐   │
│   │  学习单词数折线图   │   │  ← 折线图（可点击折点）
│   │  ╱╲    ╱╲        │   │
│   │ ╱  ╲╱╱  ╲╱╲     │   │
│   │╱        15       │   │
│   │ 一 二 三 四 五 六 日 │   │  ← X轴：周/月/日
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │  复习单词数折线图   │   │  ← 折线图（可点击折点）
│   │  ╲╱╲    ╱╲      │   │
│   │    ╲╱╲╱  ╲╱╲   │   │
│   │         8        │   │
│   │ 一 二 三 四 五 六 日 │   │
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │  学习时长折线图     │   │  ← 折线图（可点击折点）
│   │  ╱─╲   ╱──╲     │   │
│   │ ╱   ╲─╱    ╲╱   │   │
│   │      30min       │   │
│   │ 一 二 三 四 五 六 日 │   │
│   └──────────────────┘   │
│                          │
└──────────────────────────┘
```

**数据卡片说明**：
- **今日学习卡片**：圆角 20dp，白色背景，内边距 20dp。显示今日新学组数、新学单词数、学习时长（分钟）。数据来源：study_records 表中 date = 今日的记录
- **累计卡片**：显示累计正式通过单词数（word_mastery 表 `choicePassed && spellingPassed`）+ 掌握率（正式通过 / 已学习）
- 卡片间距 16dp，标签文字 14sp 灰色（#86868B），数值文字 28sp 粗体深色（#1D1D1F）

**时间范围选择器**：
- 胶囊滑动选择器（三项：周 / 月 / 年），高亮块使用 ElasticHighlight 弹性拉伸动画
- **周视图**：X 轴显示最近 7 天（周一~周日），每个数据点为当日汇总
- **月视图**：X 轴显示最近 30 天（日期），每个数据点为当日汇总
- **年视图**：X 轴显示最近 12 个月（月份），每个数据点为当月汇总

**折线图规范（v4.2 新增）**：

| 属性 | 规范 |
|------|------|
| 图表库 | 自绘 Canvas（Compose Canvas）或 Vico（patrykandpatrick/vico），不引入重量级图表库 |
| 图表数量 | 3 张：学习单词数、复习单词数、学习时长（分钟） |
| 折线颜色 | primary（#007AFF / #0A84FF），深色模式自动适配 |
| 折线宽度 | 2dp，圆角端点（StrokeCap.Round） |
| 折点样式 | 实心圆点（半径 4dp），primary 填充 + 白色描边 2dp |
| 折点点击 | 点击折点弹出轻量信息框（Card，圆角 12dp），显示"日期 + 数值"，1.5 秒后自动消失或点击其他区域消失 |
| 填充区域 | 折线下方渐变填充（primary 透明度 0.1→0），深色模式下透明度降至 0.05 |
| X 轴标签 | 12sp，灰色（#86868B），周视图显示"一二三四五六日"，月视图显示日期（1~31），年视图显示月份（1~12月） |
| Y 轴 | 不显示刻度线，仅在折点处显示数值标签（12sp，primary 色） |
| 网格线 | 无（极简风格） |
| 图表高度 | 180dp |
| 图表卡片 | 圆角 20dp，白色背景（浅色）/ #1C1C1E（深色），内边距 16dp |
| 图表标题 | 16sp，粗体，深色，位于卡片顶部左侧 |
| 动画 | 折线绘制动画：从左到右渐进绘制，时长 500ms，FastOutSlowIn |
| 空数据 | 无数据时显示居中灰色提示文字"暂无数据"（14sp，#86868B） |

**深色模式适配**：
- 图表卡片背景：浅色 #FFFFFF → 深色 #1C1C1E
- 折线颜色：primary 色自动适配（浅色 #007AFF / 深色 #0A84FF）
- X/Y 轴标签：灰色 #86868B → #98989D
- 折线下方填充：透明度从 0.1 降至 0.05（深色背景下过亮会刺眼）
- 折点白色描边：保持不变（在深色背景下增强折点可见性）
- 信息框背景：浅色 #FFFFFF → 深色 #2C2C2E

**数据来源**：
- 学习单词数：study_records.newWords
- 复习单词数：study_records.reviewedWords
- 学习时长：study_records.studyDuration（毫秒→分钟显示）
- 统计页每次进入时从 study_records 表查询对应时间范围的数据，聚合后绘制折线图

---

### 6.12 设置页面（SettingsScreen）

**布局结构**：
```
┌──────────────────────────┐
│                          │
│    设置                   │  ← 大标题
│                          │
│   ┌──────────────────┐   │
│   │ 词书管理          │   │  ← 点击进入词书列表/导入
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │ 生词本        →  │   │  ← 点击直接跳转到生词本页面
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │ 每次学习组数       │   │  ← 滑动选择器（5/10/15/20/25/30）
│   │     ◀═══▶         │   │
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │ 默认学习模式       │   │  ← 胶囊滑动选择器（阅读/选义/拼写）
│   │    ◀═══▶          │   │
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │ 发音设置          │   │  ← 美式/英式 TTS 选择
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │ 深色模式          │   │  ← 三档胶囊滑动选择器
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │ 关于             │   │
│   └──────────────────┘   │
│                          │
└──────────────────────────┘
```

**设置项说明**：
- **词书管理子页面**：词书列表（大卡片展示，圆角 20dp），每张卡片显示词书名称、总组数、学习进度；右上角"+"按钮导入 Excel 文件；点击卡片进入该词书的学习/管理
- **生词本入口**：点击该卡片**直接跳转到生词本页面**（6.9），不经过中间层级；卡片右侧带箭头图标（TablerIcons.ChevronRight）
- **每次学习组数设置**：胶囊滑动选择器，选项：5 / 10 / 15 / 20 / 25 / 30，默认值 20；高亮块使用 ElasticHighlight 弹性拉伸动画
- **默认学习模式设置**：胶囊滑动选择器，选项：阅读 / 选义 / 拼写（三项，无听音），默认值：阅读；决定起始单词组选择器中模式选择器的默认选中项
- **发音设置**：美式 / 英式 TTS 选择（胶囊滑动选择器，两项）
- **深色模式**：**三档胶囊滑动选择器**（跟随系统 / 浅色 / 深色），高亮块复用 ElasticHighlight 弹性拉伸动画，选择结果写入 study_settings 的 themeMode 字段（system/light/dark）。v4 修复：Switch 是二态控件装不下三个选项，且与全应用胶囊选择风格不一致，故改为三档胶囊选择器
- **关于页**（v4.2 重写）：详见下方 6.12.1
- 所有设置卡片点击反馈：禁用涟漪，使用 pressScale 点击缩小动画

---

### 6.12.1 关于页面（AboutScreen）——v4.2 重写

**触发条件**：设置页点击"关于"卡片进入

**布局结构**：
```
┌──────────────────────────┐
│  ←        关于            │
│                          │
│                          │
│        Words             │  ← 应用名称（28sp，粗体）
│       v1.0.0             │  ← 版本号（16sp，灰色）
│                          │
│   ┌──────────────────┐   │
│   │  应用简介          │   │  ← 一段话描述应用功能
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │  GitHub 仓库  →   │   │  ← 点击跳转浏览器打开仓库
│   │  lgylxyyy/Words   │   │
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │  作者              │   │
│   │  安遥 Justup No.  │   │  ← 作者署名
│   └──────────────────┘   │
│                          │
│   ┌──────────────────┐   │
│   │  开源许可          │   │  ← 点击展开完整许可文本
│   └──────────────────┘   │
│                          │
└──────────────────────────┘
```

**版本号管理规则（v4.2 新增）**：
- 版本号格式：`major.minor.patch`（如 1.0.0）
- `build.gradle.kts` 中 `versionCode` 和 `versionName` 必须与文档版本一致
- **每次代码改动后必须更新版本号**：
  - 新功能 → minor +1（如 1.0.0 → 1.1.0）
  - Bug 修复 / 设计调整 → patch +1（如 1.0.0 → 1.0.1）
  - 重大重构 → major +1（如 1.0.0 → 2.0.0）
- 版本号在 `build.gradle.kts` 的 `android.defaultConfig` 中定义，应用启动时读取并显示在关于页
- 文档版本（如 v4.2）与应用版本号（如 1.0.0）独立管理——文档版本用于设计变更追踪，应用版本号用于发布

**GitHub 仓库信息**：
- 仓库地址：`https://github.com/lgylxyyy/Words`
- 关于页显示仓库 URL，点击通过 `Intent(ACTION_VIEW)` 跳转浏览器
- 仓库描述："Words —— 基于 MIUIX 的背单词 Android 应用"

**开源许可声明**：

关于页"开源许可"卡片点击展开以下内容：

| 库名称 | 用途 | 许可证 | 地址 |
|--------|------|--------|------|
| dwyl/english-words | 内置英语词库 | Unlicense | https://github.com/dwyl/english-words |
| MIUIX | UI 组件库 | Apache 2.0 | https://github.com/nicehash/nicehash-calculator |
| Tabler Icons | 图标库 | MIT | https://tabler.io/icons |
| Apache POI | Excel 解析 | Apache 2.0 | https://poi.apache.org |
| Navigation Compose | 页面导航 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/navigation |
| Room | 本地数据库 | Apache 2.0 | https://developer.android.com/jetpack/androidx/releases/room |
| Kotlin Coroutines | 异步框架 | Apache 2.0 | https://github.com/Kotlin/kotlinx.coroutines |
| Android TTS | 语音合成 | Apache 2.0 | Android SDK |
| Coil | 图片加载（自定义背景） | Apache 2.0 | https://github.com/coil-kt/coil |
| Haze | 毛玻璃效果 | Apache 2.0 | https://github.com/chrisbanes/haze |

**开源合规要求**：
- 必须在关于页列出所有使用的开源库及其许可证
- 特别标注：内置英语词表来源于 dwyl/english-words（GitHub），遵循 Unlicense 许可（公共领域）
- 若后续引入新依赖，必须同步更新关于页的开源许可列表
- 关于页代码中应从 `BuildConfig.VERSION_NAME` 读取版本号，确保始终显示最新值

**深色模式适配**：
- 页面背景：使用 MiuixTheme.colorScheme.surface（浅色 #F5F5F5 / 深色 #000000）
- 卡片背景：使用 MiuixTheme.colorScheme.card（浅色 #FFFFFF / 深色 #1C1C1E）
- 文字颜色：主文字使用 MiuixTheme.colorScheme.onSurface，次要文字使用 MiuixTheme.colorScheme.onSurfaceVariant
- 版本号文字：灰色（#86868B / #98989D）

---

### 6.13 统一页面路由表（v4 新增）

旧版重构后路由散落于各处（如 "recite/continue" 等），v4 统一如下，全文代码均以此表为准：

| 路由 | 页面 | 说明 |
|------|------|------|
| home | HomeScreen | 首页（底部胶囊导航 Tab 1） |
| statistics | StatsScreen | 统计页（底部胶囊导航 Tab 2） |
| settings | SettingsScreen | 设置页（底部胶囊导航 Tab 3） |
| study?startGroup={n}&mode={m} | StudyScreen | 开始新学习（来自起始组选择器：起始组号 + 学习模式） |
| study/continue | StudyScreen | 继续学习（恢复 LearningProgress 的进度与模式） |
| review | ReviewScreen | 复习页（双层队列，详见第八章） |
| recite | ReciteScreen | 背诵生词页（复用复习页框架，数据源为生词本，见 6.9） |
| wordbook | SavedWordsScreen | 生词本页面 |
| word_detail/{wordId} | WordDetailScreen | 单词详情页（选义答错后自动跳转） |

- 所有子页面支持 Predictive Back（启用方式见 5.5，v4 已修正为 Manifest 声明）
- 导航转场统一 200ms FastOutSlowIn，方向感知的水平滑动 + 淡入淡出

---

## 七、数据库设计（Room）

```kotlin
@Database(entities = [
    WordBookEntity::class,
    WordGroupEntity::class,
    WordEntryEntity::class,
    WordMasteryEntity::class,
    LearningProgressEntity::class,
    SavedWordEntity::class,
    QueryHistoryEntity::class,
    StudySettingsEntity::class,
    StudyRecordEntity::class  // v4 新增：学习记录表（统计页数据源）
], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordBookDao(): WordBookDao
    abstract fun wordMasteryDao(): WordMasteryDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun savedWordDao(): SavedWordDao
    abstract fun queryHistoryDao(): QueryHistoryDao
    abstract fun studySettingsDao(): StudySettingsDao
    abstract fun studyRecordDao(): StudyRecordDao  // v4 新增
}

@Entity(tableName = "word_books")
data class WordBookEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val totalGroups: Int,
    val importTime: Long
)

@Entity(tableName = "word_groups")
data class WordGroupEntity(
    @PrimaryKey val id: Long,
    val bookId: Long,
    val groupId: Int,          // Excel中的序号
    val groupIndex: Int        // 在数据库中的排序索引（从0开始）
)

@Entity(tableName = "word_entries")
data class WordEntryEntity(
    @PrimaryKey val id: Long,
    val groupId: Long,
    val word: String,
    val phonetic: String,
    val definition: String,
    val isMainWord: Boolean    // 是否为主词（true=有编号的，false=派生词）
)

// 单词掌握度表（核心：错误次数 + 两模式通过状态，复习算法的数据基础）
// v4.1 修复：移除 isOfficiallyPassed 存储字段，统一使用派生属性 isOfficial
// （避免 choicePassed/spellingPassed 更新后忘记同步 isOfficiallyPassed 的风险）
@Entity(tableName = "word_mastery")
data class WordMasteryEntity(
    @PrimaryKey val wordId: Long,        // 关联 word_entries.id
    val bookId: Long,
    val errorCount: Int = 0,             // 历史累计错误次数（选义+拼写合计）
    val choiceConsecutivePass: Int = 0,  // 选义模式当前连续通过次数
    val choicePassed: Boolean = false,   // 选义模式是否已通过（连续3次）
    val spellingPassed: Boolean = false, // 拼写模式是否已通过（拼对1次）
    val reviewStage: Int = 0,            // 艾宾浩斯复习阶段索引
    val nextReviewTime: Long = 0L,       // 下次复习时间戳
    val lastReviewTime: Long = 0L        // 上次复习时间戳
) {
    // v4.1：正式通过状态统一由派生属性计算，不再存储
    val isOfficial: Boolean get() = choicePassed && spellingPassed
}

@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val bookId: Long,
    val currentGroupIndex: Int,
    // v4.1 移除 reviewQueue 字段：复习队列现由 buildReviewQueue() 从 word_mastery 表动态计算，
    // 静态 JSON 列表会导致数据源冲突（掌握度更新后静态列表不会同步）
    val lastStudyTime: Long,
    val isCompleted: Boolean,
    val studyMode: String = "reading"  // 当前学习模式：reading/choice/spelling
)

// 生词本表（v4 修复：word 加唯一索引防重复加入，并关联词书条目）
@Entity(
    tableName = "saved_words",
    indices = [Index(value = ["word"], unique = true)]  // 唯一索引：重复加入时提示"已在生词本中"
)
data class SavedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val word: String,
    val phonetic: String,
    val definition: String,        // 可能为空：从查询面板加入且不在词书中的单词，UI 显示"暂无释义"
    val wordId: Long? = null,      // v4：关联 word_entries.id（不在任何词书中时为 null）
    val bookId: Long? = null,      // v4：关联 word_books.id（不在任何词书中时为 null）
    val savedTime: Long,
    val consecutivePassCount: Int = 0  // 背诵连续成功次数（达到2自动移除，成功定义见6.9）
)

@Entity(tableName = "query_history")
data class QueryHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val word: String,
    val queryTime: Long
)
// v4.2 更新——查询历史清理策略（DAO 层实现）：
// 1. 每次插入查询记录后，仅保留最近 20 条（v4.2：从 5 条扩展至 20 条）：
//    DELETE FROM query_history WHERE id NOT IN
//      (SELECT id FROM query_history ORDER BY queryTime DESC LIMIT 20)
// 2. 同一单词重复查询不新增记录，仅更新 queryTime 使其置顶

@Entity(tableName = "study_settings")
data class StudySettingsEntity(
    @PrimaryKey val id: Int = 0,        // 单例设置行
    val groupsPerSession: Int = 20,     // 每次学习组数
    val studyMode: String = "reading",  // 默认学习模式：reading/choice/spelling
    val autoPronounce: Boolean = true,  // 自动发音
    val accent: String = "american",    // 发音口音：american/british
    val themeMode: String = "system"    // v4：深色模式：system/light/dark（三档胶囊选择器）
)

// 学习记录表（v4 新增：统计页的数据源，按天一条记录）
// v4.1 修复：DAO 层使用累加策略而非覆盖，解决一天内多次学习时数据丢失问题
@Entity(tableName = "study_records")
data class StudyRecordEntity(
    @PrimaryKey val date: String,          // 日期 yyyy-MM-dd（按天一条）
    val newGroups: Int = 0,                // 当日新学组数
    val newWords: Int = 0,                 // 当日新学单词数
    val reviewedWords: Int = 0,            // 当日复习/背诵单词数
    val studyDuration: Long = 0L           // 当日学习时长（毫秒）
)

// v4.1 新增：StudyRecordDao 累加方法（解决同日多次学习记录覆盖问题）
@Dao
interface StudyRecordDao {
    // 累加式插入：同日记录叠加而非覆盖
    @Query("""
        INSERT INTO study_records (date, newGroups, newWords, reviewedWords, studyDuration)
        VALUES (:date, :newGroups, :newWords, :reviewedWords, :duration)
        ON CONFLICT(date) DO UPDATE SET
            newGroups = newGroups + excluded.newGroups,
            newWords = newWords + excluded.newWords,
            reviewedWords = reviewedWords + excluded.reviewedWords,
            studyDuration = studyDuration + excluded.studyDuration
    """)
    suspend fun upsertAccumulate(date: String, newGroups: Int, newWords: Int, reviewedWords: Int, duration: Long)

    @Query("SELECT * FROM study_records WHERE date = :date")
    suspend fun getByDate(date: String): StudyRecordEntity?

    @Query("SELECT * FROM study_records ORDER BY date DESC")
    suspend fun getAll(): List<StudyRecordEntity>
}
```

---

## 八、复习算法（双层队列 + 艾宾浩斯遗忘曲线 + 错误次数加权）

### 8.1 设计思路

传统艾宾浩斯曲线对所有单词使用固定间隔，但实际记忆强度因人而异、因词而异。本算法在艾宾浩斯曲线基础上引入**错误次数权重**：

- **错误次数多的单词** → 间隔缩短 → **优先复习、更早复习**
- **错误次数少（或从未错）的单词** → 间隔延长 → **晚复习**
- 复习队列内部按"错误次数降序"排列，错误最多的排最前

**两层队列设计（v4 新增，修复"单词失踪"漏洞）**：

旧版复习队列只收录"正式通过且到期"的单词，而新学习按组号范围推进——导致**组号范围已过、但尚未正式通过**的单词既不在新学队列、也不在复习队列，永久丢失。v4 将复习队列改为两层：

- **第一层"未完成任务"**：所有已学但未正式通过的单词，按 errorCount 降序（错误多的优先复习，天然体现错误加权）
- **第二层"艾宾浩斯到期"**：已正式通过且 nextReviewTime 到期的单词，按 errorCount 降序、到期时间升序

构建队列时第一层恒排在最前；第一层单词在复习中正式通过后，按错误加权间隔转入第二层管理。

**v4.1 修复：WordMastery 创建时机**：旧版在用户点击"开始学习"时批量为该批次所有组的单词创建 WordMastery 记录，导致从未在选义/拼写模式实际作答过的单词也被标记为"已学过"，涌入复习队列第一层。修正为：**WordMastery 记录在单词首次在选义模式或拼写模式被实际作答时创建**（阅读模式纯浏览，不创建记录）。因此 word_mastery 表中的记录均为"实际作答过"的单词，第一层过滤条件即 `!it.isOfficial`

### 8.2 算法实现

```kotlin
// 艾宾浩斯基础复习间隔（天数），随复习阶段递进
val BASE_INTERVALS = listOf(1, 2, 4, 7, 15, 30)

// 错误权重系数：根据历史累计错误次数调整间隔倍率
fun errorWeight(errorCount: Int): Float = when {
    errorCount == 0 -> 1.5f     // 从未答错 → 间隔延长 50%，晚复习
    errorCount <= 2 -> 1.0f     // 少量错误 → 标准间隔
    errorCount <= 5 -> 0.6f     // 错误较多 → 间隔缩短 40%
    errorCount <= 10 -> 0.3f    // 错误很多 → 间隔大幅缩短
    else -> 0.15f               // 反复出错 → 极短间隔，最优先复习
}

// 计算某单词下次复习的间隔天数
fun nextIntervalDays(reviewStage: Int, errorCount: Int): Long {
    val stage = reviewStage.coerceIn(0, BASE_INTERVALS.lastIndex)
    val baseDays = BASE_INTERVALS[stage].toFloat()
    val adjusted = baseDays * errorWeight(errorCount)
    return maxOf(1L, round(adjusted).toLong())  // 最少 1 天
}

// 复习通过：推进阶段，按错误权重安排下次复习
fun onReviewPassed(mastery: WordMasteryEntity, now: Long): WordMasteryEntity {
    val newStage = (mastery.reviewStage + 1).coerceAtMost(BASE_INTERVALS.lastIndex)
    val intervalDays = nextIntervalDays(newStage, mastery.errorCount)
    return mastery.copy(
        reviewStage = newStage,
        lastReviewTime = now,
        nextReviewTime = now + intervalDays * 24 * 60 * 60 * 1000L
    )
}

// 复习失败（答错）：阶段回退，errorCount +1，明天重新复习
fun onReviewFailed(mastery: WordMasteryEntity, now: Long): WordMasteryEntity {
    val newStage = maxOf(0, mastery.reviewStage - 1)
    return mastery.copy(
        reviewStage = newStage,
        errorCount = mastery.errorCount + 1,
        lastReviewTime = now,
        nextReviewTime = now + 24 * 60 * 60 * 1000L  // 明天复习
    )
}

// 构建今日复习队列（v4 两层设计，确保未正式通过的单词不丢失）
// allMastery = word_mastery 表全部记录 = 所有"实际作答过"的单词（v4.1 修正注释）
fun buildReviewQueue(allMastery: List<WordMasteryEntity>, now: Long): List<WordMasteryEntity> {
    // 第一层"未完成任务"：已学但未正式通过，
    // 按 errorCount 降序——错误多的优先复习
    val unfinished = allMastery
        .filter { !it.isOfficial }
        .sortedWith(
            compareByDescending<WordMasteryEntity> { it.errorCount }
                .thenBy { it.wordId }
        )
    // 第二层"艾宾浩斯到期"：已正式通过且到达复习时间
    val scheduled = allMastery
        .filter { it.isOfficial && it.nextReviewTime in 1..now }
        .sortedWith(
            compareByDescending<WordMasteryEntity> { it.errorCount }
                .thenBy { it.nextReviewTime }
        )
    return unfinished + scheduled  // 未完成任务恒排最前
}

// 第一层单词在复习中正式通过：进入艾宾浩斯轨道，安排首次复习时间
// v4.1：isOfficial 由 choicePassed && spellingPassed 自动派生，无需显式设置
fun onOfficiallyPassedInReview(mastery: WordMasteryEntity, now: Long): WordMasteryEntity {
    val intervalDays = nextIntervalDays(0, mastery.errorCount)
    return mastery.copy(
        reviewStage = 0,
        lastReviewTime = now,
        nextReviewTime = now + intervalDays * 24 * 60 * 60 * 1000L
    )
}
```

### 8.3 学习阶段的判定流转

```kotlin
// 选义模式答对一次（连续通过计数 +1）
// v4.1：isOfficial 由 choicePassed && spellingPassed 自动派生，无需显式设置
fun onChoiceCorrect(mastery: WordMasteryEntity): WordMasteryEntity {
    val newCount = mastery.choiceConsecutivePass + 1
    val passed = newCount >= 3  // 连续 3 次通过
    return mastery.copy(
        choiceConsecutivePass = newCount,
        choicePassed = mastery.choicePassed || passed
    )
}

// 选义模式答错：连续计数清零（重来），错误次数 +1
fun onChoiceWrong(mastery: WordMasteryEntity): WordMasteryEntity {
    return mastery.copy(
        choiceConsecutivePass = 0,   // 清零重来
        errorCount = mastery.errorCount + 1
    )
}

// 拼写模式拼对：直接通过
// v4.1：isOfficial 由 choicePassed && spellingPassed 自动派生，无需显式设置
fun onSpellingCorrect(mastery: WordMasteryEntity): WordMasteryEntity {
    return mastery.copy(
        spellingPassed = true
    )
}

// 拼写模式拼错：错误次数 +1，单词重新入队
fun onSpellingWrong(mastery: WordMasteryEntity): WordMasteryEntity {
    return mastery.copy(errorCount = mastery.errorCount + 1)
}
```

### 8.4 复习/背诵场景的判定规则（v4 明确）

学习阶段（新学单词）使用严格标准（选义连续 3 次、拼写 1 次）；复习/背诵场景使用宽松标准：

- **任一模式答对 1 次即计"1 次成功"**：选义模式只需答对 1 次（不要求连续 3 次），拼写模式拼对 1 次
- **第一层单词（未正式通过）**：复习中选义、拼写各累计 1 次成功即正式通过，调用 `onOfficiallyPassedInReview` 进入艾宾浩斯轨道，首次间隔按 errorCount 加权
- **第二层单词（已正式通过）**：复习成功 1 次推进阶段（`onReviewPassed`）；答错走 `onReviewFailed`（阶段回退 + errorCount+1 + 明天复习）
- **生词本背诵**：使用同样的复习标准；连续 2 次成功自动移出生词本（consecutivePassCount 累计），任一次失败清零重新累计（与 6.9 一致）

```kotlin
// 复习/背诵场景：作答成功判定（答对 1 次 = 1 次成功）
fun onReviewReciteCorrect(
    mastery: WordMasteryEntity,
    mode: StudyMode,
    now: Long
): WordMasteryEntity {
    return if (!mastery.isOfficial) {  // v4.1：使用派生属性
        // 第一层单词：累计对应模式成功，两者都成功即正式通过
        val updated = when (mode) {
            StudyMode.CHOICE -> mastery.copy(choicePassed = true)
            StudyMode.SPELLING -> mastery.copy(spellingPassed = true)
            else -> mastery
        }
        if (updated.choicePassed && updated.spellingPassed) {
            onOfficiallyPassedInReview(updated, now)
        } else {
            updated
        }
    } else {
        // 第二层单词：推进复习阶段，按错误加权安排下次复习
        onReviewPassed(mastery, now)
    }
}
```

### 8.5 算法要点总结
| 事件 | 影响 |
|------|------|
| 选义连续通过 3 次 | choicePassed = true，从选义队列移除 |
| 选义答错 1 次 | 连续计数清零重来，errorCount +1，跳转单词详情页 |
| 拼写拼对 1 次 | spellingPassed = true，从拼写队列移除 |
| 拼写拼错 | errorCount +1，单词重新入队尾部 |
| 两模式都通过 | isOfficial = true（派生属性），进入艾宾浩斯复习轨道 |
| 复习队列第一层（未完成） | 已学未正式通过的单词，errorCount 降序，恒排队列最前（v4） |
| 复习队列第二层（到期） | 正式通过且 nextReviewTime ≤ now，errorCount 降序、到期时间升序（v4） |
| 第一层单词复习中正式通过 | onOfficiallyPassedInReview：首次间隔按 errorCount 加权（v4） |
| 复习/背诵判定标准 | 任一模式答对 1 次 = 1 次成功，不要求连续 3 次（v4） |
| 正式通过后首次复习到期 | 按 errorCount 加权计算间隔，错误多则间隔短 |
| 复习答错 | 阶段回退一级，errorCount +1，明天重新复习 |
| 复习队列排序 | 错误次数降序 → 到期时间升序 |
| 生词本背诵连续 2 次成功 | 自动移出生词本 |

---

## 九、Excel 文件解析逻辑

**v4 关键修复（两个真实 Bug）**：

- **Bug A 序号误判**：旧版用 `cell.toString()` 读取序号，数字单元格会返回 `"1.0"`，`all { it.isDigit() }` 判断失败——用户文件的序号列几乎必然是数字格式，导致**所有编号行都被误判成派生词**。必须使用 `DataFormatter().formatCellValue(cell)` 读取（返回显示文本，数字 1 返回 `"1"`）
- **Bug B 表头污染**：旧版没有表头行（序号/单词/音标/释义）跳过逻辑，且第一行编号出现时派生词列表未清空，导致**表头文字混进第 1 组的派生词列表**。本版新增表头关键字匹配跳过，并在每组开始时清空派生词列表

```kotlin
fun parseExcelToWordGroups(inputStream: InputStream): List<WordGroup> {
    val workbook = WorkbookFactory.create(inputStream)
    val sheet = workbook.getSheetAt(0)
    // v4 修复（Bug A）：DataFormatter 统一把单元格格式化为显示文本，
    // 数字单元格 1 返回 "1" 而不是 "1.0"，从根本上解决序号误判
    val formatter = DataFormatter()
    val groups = mutableListOf<WordGroup>()
    var currentGroupId = 0
    var currentMainWord: WordEntry? = null
    var currentDerivatives = mutableListOf<WordEntry>()

    // v4 修复（Bug B）：表头关键字集合，命中即视为表头行直接跳过
    val headerKeywords = setOf(
        "序号", "单词", "音标", "释义",
        "no.", "word", "phonetic", "definition"
    )

    for (row in sheet) {
        val seqText = formatter.formatCellValue(row.getCell(0)).trim()     // 序号列
        val word = formatter.formatCellValue(row.getCell(1)).trim()        // 单词列
        val phonetic = formatter.formatCellValue(row.getCell(2)).trim()    // 音标列
        val definition = formatter.formatCellValue(row.getCell(3)).trim()  // 释义列

        // 跳过表头行（防止表头文字污染第 1 组的派生词列表）
        if (seqText.lowercase() in headerKeywords || word.lowercase() in headerKeywords) continue
        if (word.isEmpty()) continue

        if (seqText.isNotEmpty() && seqText.all { it.isDigit() }) {
            // 有编号 -> 主词
            // 先保存上一组
            if (currentMainWord != null) {
                groups.add(WordGroup(
                    groupId = currentGroupId,
                    mainWord = currentMainWord,
                    derivatives = currentDerivatives.toList()
                ))
            }
            // v4 修复：新一组开始时清空派生词列表（旧版遗漏导致跨组污染）
            currentDerivatives = mutableListOf()
            currentGroupId = seqText.toInt()
            currentMainWord = WordEntry(word, phonetic, definition)
        } else if (currentMainWord != null) {
            // 无编号且已有主词 -> 派生词
            // （首个主词之前的孤立行直接跳过，避免无效数据进入第 1 组）
            currentDerivatives.add(WordEntry(word, phonetic, definition))
        }
    }
    // 保存最后一组
    if (currentMainWord != null) {
        groups.add(WordGroup(
            groupId = currentGroupId,
            mainWord = currentMainWord,
            derivatives = currentDerivatives.toList()
        ))
    }
    return groups
}
```

### Android 平台 POI 风险说明与降级方案（v4 新增）

Apache POI 在 Android 上读取 .xlsx 存在已知崩溃风险：因类加载与 Dex 分包问题频发 `BootstrapMethodError` / `NoClassDefFoundError`。词书导入仅有 Excel 一种格式，属于核心路径，必须采取以下措施：

1. **依赖调整**：使用 `poi-ooxml-lite` 替代 `poi-ooxml`（减少类数量与包体积，见第十一章）
2. **开启 Core Library Desugaring**：build.gradle 中 `coreLibraryDesugaringEnabled = true` 并引入 `desugar_jdk_libs` 依赖
3. **配置 packagingOptions**：排除 `META-INF/DEPENDENCIES`、`META-INF/LICENSE` 等重复文件，避免打包冲突
4. **降级方案**：解析全程包裹 try-catch，解析失败时展示明确错误提示（"词书文件解析失败，请检查文件格式后重试"），提供"重试"与"查看格式说明"按钮；文件选择同时支持 .xlsx 与 .xls 两种格式

---

## 十、TTS 发音设置

```kotlin
class TTSManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    var voiceLocale: String = "en-US"  // 默认美式

    fun init() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                setVoiceLocale(voiceLocale)
            }
        }
    }

    fun speak(word: String) {
        // v4 修复：项目 minSdk = 26（高于 LOLLIPOP = 21），
        // 旧 API 分支永不执行，删除死代码
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, word)
    }

    fun setVoiceLocale(locale: String) {
        val lang = Locale.forLanguageTag(locale)
        tts?.setLanguage(lang)
        voiceLocale = locale
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
    }
}
```

**发音使用场景**：
- 阅读模式：每个单词（主词+派生词）的独立发音按钮
- 选义模式：方向 A 题干的发音按钮
- 拼写模式：进入时自动发音 + 发音按钮重播
- 单词详情页：进入时自动发音 + 发音按钮重播
- 单词查询面板：查询结果点击单词发音

---

## 十一、依赖配置

```kotlin
// build.gradle.kts (app)
// v4：android 块需开启 coreLibraryDesugaringEnabled = true（POI 必需，见第九章风险说明）
dependencies {
    // MIUIX
    implementation("top.yukonga.miuix.kmp:miuix:latest")

    // Tabler Icons
    // v4 说明：该库已停更，1.1.1 为最终版本，内置 Tabler v1.39.1 图标集
    // （约 1500 个图标，非当前 5000+）。本文档用到的图标（Home/Settings/Book/
    // Refresh/Star/Copy/Search/Volume2/X/Check/ChevronRight/ChartBar 等）
    // 开发时需逐个核对该图标集中是否存在，缺失时换用近似图标或自定义 ImageVector
    // v4.1 建议：建立 Icons.kt 兼容层，集中管理所有图标引用，缺失图标在此层统一替换为自定义 ImageVector
    implementation("br.com.devsrsouza.compose.icons:tabler-icons:1.1.1")

    // Navigation Compose
    implementation("androidx.navigation:navigation-compose:2.8.0")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

    // Apache POI (Excel解析)
    // v4 风险措施（详见第九章）：
    // 1. 用 poi-ooxml-lite 替代 poi-ooxml
    // 2. 开启 Core Library Desugaring（下方依赖 + android 块配置）
    // 3. android 块配置 packagingOptions 排除 META-INF 重复文件
    implementation("org.apache.poi:poi:5.2.5")
    implementation("org.apache.poi:poi-ooxml-lite:5.2.5")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // Activity Compose
    implementation("androidx.activity:activity-compose:1.9.0")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.0")
}
```

---

## 十二、项目目录结构

```
Words/
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   └── words_dictionary.json      # 内置开源词库
│   │   ├── java/com/words/
│   │   │   ├── data/
│   │   │   │   ├── local/                  # Room 数据库
│   │   │   │   │   ├── AppDatabase.kt
│   │   │   │   │   ├── dao/
│   │   │   │   │   └── entity/
│   │   │   │   ├── repository/
│   │   │   │   └── ExcelParser.kt          # Excel 解析
│   │   │   ├── domain/
│   │   │   │   ├── model/                  # 数据模型
│   │   │   │   └── usecase/
│   │   │   │       └── ReviewAlgorithm.kt  # 艾宾浩斯+错误加权复习算法
│   │   │   ├── ui/
│   │   │   │   ├── navigation/             # 导航
│   │   │   │   ├── screen/
│   │   │   │   │   ├── HomeScreen.kt
│   │   │   │   │   ├── ReadingModeScreen.kt     # 模式一：阅读模式
│   │   │   │   │   ├── ChoiceModeScreen.kt      # 模式二：选义模式
│   │   │   │   │   ├── WordDetailScreen.kt      # 单词详情页（答错后展示）
│   │   │   │   │   ├── SpellingModeScreen.kt    # 模式三：拼写模式
│   │   │   │   │   ├── ReviewScreen.kt          # 复习页（复用模式框架）
│   │   │   │   │   ├── SavedWordsScreen.kt      # 生词本页面
│   │   │   │   │   ├── StatsScreen.kt
│   │   │   │   │   └── SettingsScreen.kt
│   │   │   │   ├── component/              # 可复用组件
│   │   │   │   │   ├── CapsuleNavigationBar.kt  # 胶囊导航栏
│   │   │   │   │   ├── ElasticHighlight.kt      # 弹性拉伸高亮块（全局复用）
│   │   │   │   │   ├── CapsuleSlider.kt         # 胶囊滑动选择器
│   │   │   │   │   ├── ModeIndicator.kt         # 顶部模式指示器（滑动切换）
│   │   │   │   │   ├── StarButton.kt            # 生词本星标按钮
│   │   │   │   │   ├── GroupSelectorSheet.kt
│   │   │   │   │   ├── QueryBottomSheet.kt
│   │   │   │   │   └── PressScaleModifier.kt    # 点击缩小反馈（无涟漪）
│   │   │   │   └── theme/                  # 主题
│   │   │   ├── viewmodel/
│   │   │   │   ├── HomeViewModel.kt
│   │   │   │   ├── StudyViewModel.kt       # 学习/复习共用（模式切换+判定）
│   │   │   │   ├── SavedWordsViewModel.kt  # 生词本
│   │   │   │   ├── QueryViewModel.kt
│   │   │   │   └── StatsViewModel.kt
│   │   │   └── WordsApp.kt
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
└── build.gradle.kts
```

---

## 十三、动画实现总结

| 动画类型 | 实现方式 | 关键代码 |
|----------|----------|----------|
| 页面进入/退出 | slideInHorizontally + fadeIn | Navigation Compose enterTransition/exitTransition |
| 胶囊内阴影滑动（弹性拉伸） | 方向感知双沿弹簧动画（v4） | ElasticHighlight：移动方向前沿 StiffnessMedium、反方向后沿 StiffnessVeryLow |
| 按钮点击反馈（无涟漪） | pressScale 自定义 Modifier | scale 1.0 到 0.96，150ms，indication = null |
| 可选中组件状态切换 | 仅选中/未选中两态 | 颜色/字重/填充区分，无涟漪无变形 |
| 模式左右滑动切换 | AnimatedContent + slideInHorizontally | 200ms，方向与手势一致，进度保持 |
| 底部面板弹出 | ModalBottomSheet + 手动比例高度（v4） | skipPartiallyExpanded = true，内容高度动画控制 |
| 面板展开/收起 | contentHeight 75% ↔ 100% 动画 | v4.2：顶部白条点击/拖动切换，全屏时白条消失+返回按钮+直角，250ms FastOutSlowIn |
| 长按菜单弹出 | Popup + AnimatedVisibility | scaleIn + fadeIn，150ms |
| 阅读模式切组 | AnimatedContent slideInHorizontally | 200ms，方向随上一词/下一词 |
| 选项卡片依次入场 | stagger fadeIn + slideInVertically | 间隔 50ms，单个 150ms |
| 答题对错变色反馈 | animateColorAsState | 150ms |
| 答错跳转单词详情页 | 选项区淡出 + 导航转场 | 900ms 展示正确答案后跳转 |
| 星标加入生词本 | 交叉淡化（空心↔实心） | 150ms，配合轻量提示 |
| 生词本自动移除 | 高度收缩 + 淡出 | 250ms，连续2次通过后触发 |
| 滑块页码切换 | 复用 ElasticHighlight | 与胶囊导航参数一致 |
| 预测式返回 | Navigation Compose 2.8+ 原生 | 设置 popEnterTransition/popExitTransition |

**全局动画纪律**：
1. 全应用零涟漪：所有 clickable 统一 indication = null
2. 同类型组件动画参数完全一致：按钮统一 0.96f/150ms，胶囊滑动统一 ElasticHighlight 弹簧参数
3. 滑动阴影一律弹性拉伸：移动方向半圆先行，反向半圆稍停，中间短暂拉长后收敛
4. 页面转场统一 200ms FastOutSlowIn，配合预见式返回

---

## 十四、版本改动摘要

| 改动项 | 说明 |
|--------|------|
| 模式体系重构 | 移除听音模式与旧卡片模式，改为阅读/选义/拼写三种模式 |
| 滑动切换模式 | 学习/复习页面左右滑动切换三种模式，内容水平滑动过渡，进度保持 |
| 阅读模式（模式1） | 一组一页，主词比派生词大，逐词发音按钮，上一词/下一词按钮，按序号顺序，不参与判定 |
| 选义模式（模式2） | 双向出题（看词选义/看义选词），乱序，连续通过3次才算通过，错1次清零重来，答错展示正确答案后跳转单词详情页 |
| 单词详情页 | 展示单词+音标+释义+发音按钮，仅"下一词"按钮 |
| 拼写模式（模式3） | 显示释义+发音按钮，拼对1次通过，拼错重新入队，乱序 |
| 正式通过规则 | 每个单词必须选义+拼写都通过才算正式通过，阅读模式不参与判定 |
| 复习算法重设计 | 艾宾浩斯基础间隔 × 错误权重系数：错误多间隔短优先复习，零错误间隔延长晚复习；队列按错误次数降序 |
| 生词本 | 学习/复习页星标按钮手动添加（空心→实心+提示）；设置页入口直达；背诵生词连续2次成功自动移除 |
| 去除涟漪 | 全应用禁用 ripple，按钮点击缩小（0.96f/150ms），可选中组件仅两态 |
| 弹性拉伸动画 | 所有滑动阴影统一 ElasticHighlight：前沿快弹簧先行、后沿慢弹簧跟随，中间短暂拉长 |


### v4.0 修复清单（本版新增）

| 修复项 | 说明 |
|--------|------|
| 双层复习队列 | 修复"单词失踪"漏洞：第一层未完成任务（errorCount 降序、恒排最前）+ 第二层艾宾浩斯到期；第一层单词复习中正式通过后按错误加权进入艾宾浩斯轨道 |
| 统计数据源 | 新增 study_records 表（date/newGroups/newWords/reviewedWords/studyDuration），统计页今日与累计数据有了数据来源 |
| 生词本逻辑闭环 | 明确"复习/背诵场景任一模式答对 1 次 = 1 次成功"，连续 2 次成功自动移除，失败清零 |
| saved_words 表 | 新增 wordId/bookId 关联字段，word 加唯一索引防重复，释义为空时显示"暂无释义"兜底 |
| 深色模式 | Switch 改为三档胶囊滑动选择器；新增深色调色板，禁止硬编码颜色，统一走语义色 |
| Predictive Back | 修正为 AndroidManifest 声明 android:enableOnBackInvokedCallback="true"，删除错误的 Activity 注册写法 |
| POI 风险 | 改用 poi-ooxml-lite + Core Library Desugaring + packagingOptions，新增解析失败降级提示 |
| Excel 解析 Bug | DataFormatter 读取序号（修复数字单元格 "1.0" 误判派生词）、新增表头行跳过、每组开始清空派生词列表 |
| ElasticHighlight 方向感知 | 按移动方向动态分配快慢弹簧，修复向左移动时高亮块被压扁的问题 |
| BottomSheet 高度 | 弃用无效的 skipPartiallyExpanded 半屏方案，改为按屏幕高度比例手动控制内容高度，v4.2 调整为 75% 与全屏动画切换 |
| 首页上滑手势 | 改为内容卡片区域触发，避免与系统手势导航冲突 |
| 代码级修复 | pressScale 补 @Composable 注解、delay 改为协程 suspend 调用、CapsuleSlider 签名统一、manualInput 状态声明、胶囊导航偏移按屏宽动态计算、TTS 删除死代码 |
| 路由表 | 新增 6.13 统一页面路由表，收编 "recite/continue" 等散落路由 |
| 进度与默认模式 | 明确顶部 X/Y 在三种模式下的含义；复习页默认从阅读模式开始 |
| 查询历史清理 | 插入后仅保留最近 20 条（v4.2 扩展），重复查询更新 queryTime 置顶 |
| 开源合规 | 关于页列入 dwyl/english-words 的 Unlicense 许可声明 |
| 拼写模式按钮 | 明确拼错后按钮文案由【确认】变为【继续】 |
| Tabler Icons | 说明库已停更（内置 v1.39.1 旧图标集），图标需开发时逐个核对 |


### v4.1 修复清单（设计审查修复）

| 严重度 | 修复项 | 说明 |
|--------|--------|------|
| 🔴 严重 | WordMastery 创建时机 | 旧版会话开始时批量创建 → 修正为选义/拼写模式首次实际作答时创建，阅读模式不创建，防止复习队列被未学单词污染 |
| 🔴 严重 | study_records 累加 | 新增 `upsertAccumulate` DAO 方法（`ON CONFLICT DO UPDATE SET ... + excluded.*`），解决同日多次学习数据覆盖问题 |
| 🔴 严重 | 移除 reviewQueue | 从 LearningProgressEntity/LearningProgress 中删除静态 reviewQueue 字段，复习队列完全由 `buildReviewQueue()` 从 word_mastery 动态计算 |
| 🔴 严重 | 统一 isOfficial | 移除 WordMastery/WordMasteryEntity 的 `isOfficiallyPassed` 存储字段，统一使用派生属性 `isOfficial = choicePassed && spellingPassed`，消除同步风险 |
| 🟡 中等 | 选义跨会话 UI | 明确 `choiceConsecutivePass` 持久化跨会话保持，UI 显示"已连续通过 N/3 次"进度提示 |
| 🟡 中等 | 干扰项边界 | 词书不足 3 个干扰项时从其他词书借用，仍不足降级为 3 选 1 / 2 选 1 |
| 🟡 中等 | 阅读模式完成 | 明确阅读模式"完成"仅为 UI 进度指示，`isCompleted` 需所有单词正式通过后才设为 true |
| 🟡 中等 | 首页多词书 | 首页显示当前活跃词书名称，点击弹出词书切换选择器 |
| 🟡 中等 | 生词本成功粒度 | 澄清每次作答（选义或拼写答对）独立计为 1 次成功，同一会话选义+拼写各对 1 次 = 2 次 = 自动移除 |
| 🟢 轻微 | ElasticHighlight 颜色 | `Color.White` 改为 `MiuixTheme.colorScheme.surface`，深色模式自动适配 |
| 🟢 轻微 | BottomSheet 高度 | 使用 `WindowInsets.systemBars` 获取实际可用高度，排除状态栏和导航栏 |
| 🟢 轻微 | 导航栏背景色 | `Color(0xFFE8E8ED)` 改为 `MiuixTheme.colorScheme.surfaceVariant` |
| 🟢 轻微 | Tabler Icons 兼容层 | 建议建立 Icons.kt 集中管理图标引用，缺失图标统一替换为自定义 ImageVector |
| 🟢 轻微 | 深色模式配色表 | 新增 `surfaceVariant`（浅灰容器）和 `highlight`（高亮块填充）两个语义色 |


### v4.2 修复清单（用户交互修改 + 新功能）

| 改动项 | 说明 |
|--------|------|
| 顶部栏双行布局 | 进度指示器（X/Y）移至第二行居中显示，模式指示器与星标按钮保留在第一行 |
| 模式滑动切换 | 滑动手势从"内容区域"改为"模式指示器"，避免与内容区翻页冲突 |
| 查询面板高度 | 默认高度从 60% 调整为 75%，提升单次查询可见内容量 |
| 查询面板全屏行为 | 全屏时：小白条消失、出现左上角返回按钮、圆角变直角（动画过渡）；预见式返回方向：全屏=左→右，半屏=上→下 |
| 最近查询数量 | 从 5 条扩展至 20 条，满足高频查询用户需求 |
| 统计页折线图 | 新增周/月/年三维度折线图（学习单词数、复习单词数、学习时长），支持点击折点查看详情 |
| 关于页重写 | 新增 GitHub 仓库地址（lgylxyyy/Words）、作者署名（安遥 Justup No.）、完整开源许可列表、版本号自动读取 |
| 版本管理规则 | 每次代码改动必须更新版本号（build.gradle.kts），文档版本与应用版本号独立管理 |
| 作者署名 | 全文及关于页统一标注"安遥 Justup No." |

---

> **作者：安遥 Justup No.**
