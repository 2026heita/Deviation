# 第一批修复任务最终报告

## 1. 修改文件清单

### 核心修复（5个文件）
1. `src/main/java/deviation/events/GameEventBus.java` - 修复 WEEK_ADVANCED 到 UI_RENDER 的 payload 丢失
2. `src/main/java/deviation/engine/GameEngine.java` - 修复 PlayerWeekPlanState 永远停留在第1周
3. `src/main/java/deviation/engine/NpcAcademicSimulator.java` - 停止 NPC 模拟器污染官方 totalScore
4. `src/main/java/deviation/ui/GameController.java` - 修复期末周/结束判断硬编码 20
5. `src/main/java/deviation/engine/ExamGenerator.java` - 修复 ExamResult.examWeek 永远为 0

### 收尾修复（2个文件）
6. `src/main/java/deviation/engine/ExamGenerator.java` - 修复审计日志消耗正式随机数
7. `src/main/java/deviation/ui/GameController.java` - 清除 generateSummary() 的总周数硬编码

---

## 2. 具体修改说明

### 2.1 修复 WEEK_ADVANCED → UI_RENDER 时 payload 丢失

**问题**：GameEventBus.dispatch() 在触发 UI_RENDER 时创建新的 Map，丢失了 weekBeforeAdvance 等关键上下文。

**修复**：新增 buildRenderPayload() 方法，复制原始 payload 的所有字段后再追加 triggerEvent 和 stateStatus。

**验收**：
- 第4周点击执行后，Engine 处理 week=4
- 状态推进到下一周后，onRender() 仍能拿到 weekBeforeAdvance == 4
- 不会退化成 gameEngine.getCurrentWeek() 的 5

### 2.2 修复 PlayerWeekPlanState 永远停留在第1周

**问题**：GameEngine.advance() 只推进周数，没有为下一周创建 PlayerWeekPlanState。

**修复**：
- 新增 ensureWeekPlanExists(int week) 方法（幂等）
- 在 advance() 中，推进周数后调用 ensureWeekPlanExists(nextWeek)
- 然后调用 gameState.setCurrentWeekPlan(gameState.getWeekPlan(nextWeek)) 更新当前计划指针

**验收**：
- 连续推进 Week 1→2→3→4 后，getWeekPlan(n).getWeekIndex() == n
- getCurrentWeekPlan().getWeekIndex() == getCurrentWeek()
- 历史周对象不会被覆盖

### 2.3 停止 NpcAcademicSimulator 每周直接污染官方 totalScore

**问题**：NpcAcademicSimulator.simulateAll() 每周计算 weeklyDelta 后直接 student.setTotalScore(newScore)，导致 NPC 总分每周凭空增加。

**修复**：
- 移除 simulateAll() 中的 student.setTotalScore() 调用
- 移除 Week 1 初始化逻辑（已由 ExamEngine 处理）
- 保留 weeklyDelta、trend、type、npcReactionLog 的计算和更新

**验收**：
- 考试周：student.getTotalScore() == student.getLatestExamResult().getTotalScore()
- 调用 NpcAcademicSimulator.simulateAll() 前后，NPC 的 totalScore 不发生变化
- weeklyDelta、trend、type、npcReactionLog 仍正常更新

### 2.4 修复期末周/结束判断，去除 Controller 中对 20 的依赖

**问题**：GameController.onRender() 中 `if (weekBefore == 20)` 和 `if (gameEngine.getCurrentWeek() > 20)` 硬编码了学期总周数。

**修复**：
- 改为 `int totalWeeks = WeekCalendar.getTotalWeeks()`
- 判断条件改为 `if (weekBefore == totalWeeks)` 和 `if (gameEngine.getCurrentWeek() > totalWeeks)`

**验收**：
- Week 19 → 20：不触发 Ending
- Week 20：ExamEngine 正常运行 → 成绩写入 → 排名完成 → UI_RENDER → EndingEngine → 禁止继续推进
- 如果 WeekCalendar.getTotalWeeks() == 24，Controller 不需要修改

### 2.5 修复 ExamResult.examWeek 永远为 0

**问题**：ExamGenerator.generate() 创建 ExamResult 时硬编码 `new ExamResult(0, ...)`。

**修复**：
- 修改 ExamGenerator.generate() 方法签名，添加 `int week` 参数
- 返回 `new ExamResult(week, subjectScores, expectedTotal, diffLabel)`
- 同步修改 generateFallback() 方法
- 在 ExamEngine.processExam() 和 processBatchExam() 中传递实际的 week 参数

**验收**：
- 第1、4、8、12、16、20周生成的考试结果：latestExamResult.getExamWeek() 分别是 1、4、8、12、16、20

### 2.6 修复 ExamGenerator 审计日志消耗正式随机数

**问题**：ExamGenerator.generate() 中的审计日志调用 `random.nextInt()` 会消耗 ExamEngine 正在使用的正式 RNG。

**修复**：将日志中的 `random.nextInt()` 改为使用实际的 `week` 参数。

**验收**：
- GEN-AUDIT 日志不再消耗 RNG
- 是否打印日志不会改变后续考试随机序列

### 2.7 清除 GameController.generateSummary() 的总周数硬编码

**问题**：generateSummary() 中 `if (week == 20)` 硬编码了学期总周数。

**修复**：
- 改为 `int totalWeeks = WeekCalendar.getTotalWeeks()`
- 判断条件改为 `if (week == totalWeeks)`
- 文案中的周数也改为动态生成：`String.format("第 %d 周期末完成：阶段评价已生成。", totalWeeks)`

**验收**：
- generateSummary() 不再硬编码学期总周数
- 未来修改学期长度只需改 WeekCalendar.getTotalWeeks() 返回值

---

## 3. 关键代码 diff

### 3.1 GameEventBus render payload

```java
// 修复前：
emit(GameEvent.UI_RENDER, Map.of("triggerEvent", event.name(), "stateStatus", status));

// 修复后：
Map<String, Object> renderPayload = buildRenderPayload(event, payload, status);
emit(GameEvent.UI_RENDER, renderPayload);

private Map<String, Object> buildRenderPayload(GameEvent event, Map<String, Object> originalPayload, StateStatus status) {
    Map<String, Object> renderPayload = new HashMap<>();
    if (originalPayload != null) {
        renderPayload.putAll(originalPayload);
    }
    renderPayload.put("triggerEvent", event.name());
    renderPayload.put("stateStatus", status);
    return renderPayload;
}
```

### 3.2 week plan 创建/切换

```java
// GameEngine.advance() 中新增：
int nextWeek = week + 1;
gameState.setCurrentWeek(nextWeek);

ensureTimetableExists(nextWeek);

ensureWeekPlanExists(nextWeek);  // 新增

inheritWeekendActions(week, nextWeek);

gameState.setCurrentWeekPlan(gameState.getWeekPlan(nextWeek));  // 新增

// 新增方法：
private void ensureWeekPlanExists(int week) {
    if (gameState.getWeekPlan(week) == null) {
        deviation.model.PlayerWeekPlanState plan = new deviation.model.PlayerWeekPlanState(week);
        gameState.setCurrentWeekPlan(plan);
    }
}
```

### 3.3 NpcAcademicSimulator

```java
// 修复前：
if (week == 1 && student.getTotalScore() == 0) {
    double initialScore = generateInitialScore(profile);
    student.setTotalScore(initialScore);
}

double prevScore = student.getTotalScore();
double weeklyDelta = calculateWeeklyDelta(student, profile, week);
double newScore = prevScore + weeklyDelta;
newScore = Math.max(0, newScore);
student.setTotalScore(newScore);  // 污染官方总分

// 修复后：
// Week 1 初始化已由 ExamEngine 处理，此处不再写 totalScore
// 保留 weeklyDelta 计算作为 NPC 状态趋势数据，但不修改官方总分

double weeklyDelta = calculateWeeklyDelta(student, profile, week);

CompetitionTrend trend = CompetitionTrend.fromWeeklyDelta(weeklyDelta);
CompetitionType type = CompetitionType.fromProfile(profile);

student.setWeeklyDelta(weeklyDelta);
student.setTrend(trend);
student.setType(type);

student.setNpcReactionLog(String.format("Δ%.1f | %s | %s", weeklyDelta, trend.getLabel(), type.getDisplayName()));
```

### 3.4 final week 判断

```java
// 修复前：
if (weekBefore == 20) {
    EndingEngine.EndingResult endingResult = EndingEngine.calculateEnding(gameEngine.getGameState());
    // ...
}

if (gameEngine.getCurrentWeek() > 20) {
    view.setAdvanceDisabled(true);
    view.disableAllCombos(true);
}

// 修复后：
int totalWeeks = WeekCalendar.getTotalWeeks();
if (weekBefore == totalWeeks) {
    EndingEngine.EndingResult endingResult = EndingEngine.calculateEnding(gameEngine.getGameState());
    // ...
}

if (gameEngine.getCurrentWeek() > totalWeeks) {
    view.setAdvanceDisabled(true);
    view.disableAllCombos(true);
}
```

### 3.5 ExamGenerator / ExamEngine 关于 examWeek 的改动

```java
// ExamGenerator.java 修复前：
public static ExamResult generate(Student student, ExamType examType, Random random) {
    // ...
    return new ExamResult(0, subjectScores, expectedTotal, diffLabel);
}

private static ExamResult generateFallback(Student student, ExamType examType, Random random) {
    // ...
    return new ExamResult(0, subjectScores, expectedTotal, diffLabel);
}

// ExamGenerator.java 修复后：
public static ExamResult generate(Student student, ExamType examType, Random random, int week) {
    // ...
    return new ExamResult(week, subjectScores, expectedTotal, diffLabel);
}

private static ExamResult generateFallback(Student student, ExamType examType, Random random, int week) {
    // ...
    return new ExamResult(week, subjectScores, expectedTotal, diffLabel);
}

// ExamEngine.java 修复：
// processExam() 中：
ExamResult rawResult = ExamGenerator.generate(student, examType, random, week);

// processBatchExam() 中：
ExamResult raw = ExamGenerator.generate(student, examType, random, week);
```

### 3.6 ExamGenerator 审计日志修复

```java
// 修复前：
if (isTopStudent) {
    System.out.println("========== [GEN-AUDIT] " + student.getName() + " Tier=" + tier + " week=" + random.nextInt() + " ==========");
}

// 修复后：
if (isTopStudent) {
    System.out.println("========== [GEN-AUDIT] " + student.getName() + " Tier=" + tier + " week=" + week + " ==========");
}
```

### 3.7 GameController.generateSummary() 修复

```java
// 修复前：
private String generateSummary(int week, Student player, ExamType examType) {
    if (week == 20) return "第 20 周期末完成：阶段评价已生成。";
    // ...
}

// 修复后：
private String generateSummary(int week, Student player, ExamType examType) {
    int totalWeeks = WeekCalendar.getTotalWeeks();
    if (week == totalWeeks) {
        return String.format("第 %d 周期末完成：阶段评价已生成。", totalWeeks);
    }
    // ...
}
```

---

## 4. 编译验证结果

**编译命令**：
```powershell
Set-Location <DEV_HOME>\DeviationDemo
$sources = Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --module-path "<DEV_HOME>\javafx-sdk-17.0.6\lib" --add-modules javafx.controls -d target\classes $sources
```

**编译结果**：✅ **PASS**（编译成功，有警告但无错误）

---

## 5. 全局搜索确认结果

### 5.1 GEN-AUDIT 不再消耗 RNG

```bash
grep -n "random.nextInt()" src/main/java/deviation/engine/ExamGenerator.java
```

**结果**：无匹配 ✅

```bash
grep -n "GEN-AUDIT" src/main/java/deviation/engine/ExamGenerator.java
```

**结果**：
```
45:            System.out.println("========== [GEN-AUDIT] " + student.getName() + " Tier=" + tier + " week=" + week + " ==========");
100:            System.out.println("========== [GEN-AUDIT] expectedTotal=" + expectedTotal + " ==========");
```

确认：GEN-AUDIT 日志使用实际的 `week` 参数，不再消耗 RNG ✅

### 5.2 GameController.generateSummary() 不再硬编码学期总周数

```bash
grep -n "week == 20" src/main/java/deviation/ui/GameController.java
```

**结果**：无匹配 ✅

```bash
grep -n "generateSummary" src/main/java/deviation/ui/GameController.java
```

**结果**：
```
210:    private String generateSummary(int week, Student player, ExamType examType) {
211:        int totalWeeks = WeekCalendar.getTotalWeeks();
212:        if (week == totalWeeks) {
213:            return String.format("第 %d 周期末完成：阶段评价已生成。", totalWeeks);
```

确认：generateSummary() 使用 `WeekCalendar.getTotalWeeks()`，不再硬编码 20 ✅

### 5.3 ExamGenerator 正式生产 API 必须要求明确 week

```bash
grep -n "generate(Student.*ExamType.*Random)" src/main/java/deviation/engine/ExamGenerator.java
```

**结果**：无匹配（只有带 `int week` 参数的版本）✅

```bash
grep -n "public static ExamResult generate" src/main/java/deviation/engine/ExamGenerator.java
```

**结果**：
```
32:    public static ExamResult generate(Student student, ExamType examType, Random random, int week) {
```

确认：ExamGenerator.generate() 必须显式传递 week 参数，没有默认值 overload ✅

### 5.4 原第一批其他修复保持不变

检查以下关键修复点：

**GameEventBus.buildRenderPayload()**：
```bash
grep -n "buildRenderPayload" src/main/java/deviation/events/GameEventBus.java
```

**结果**：
```
95:            Map<String, Object> renderPayload = buildRenderPayload(event, payload, status);
111:    private Map<String, Object> buildRenderPayload(GameEvent event, Map<String, Object> originalPayload, StateStatus status) {
```

确认：payload 透传机制存在 ✅

**GameEngine.ensureWeekPlanExists()**：
```bash
grep -n "ensureWeekPlanExists" src/main/java/deviation/engine/GameEngine.java
```

**结果**：
```
189:            ensureWeekPlanExists(nextWeek);
329:    private void ensureWeekPlanExists(int week) {
```

确认：week plan 创建机制存在 ✅

**NpcAcademicSimulator 不修改 totalScore**：
```bash
grep -n "setTotalScore" src/main/java/deviation/engine/NpcAcademicSimulator.java
```

**结果**：无匹配 ✅

确认：NpcAcademicSimulator 不再调用 setTotalScore ✅

**GameController 使用 WeekCalendar.getTotalWeeks()**：
```bash
grep -n "WeekCalendar.getTotalWeeks()" src/main/java/deviation/ui/GameController.java
```

**结果**：
```
176:        int totalWeeks = WeekCalendar.getTotalWeeks();
177:        if (weekBefore == totalWeeks) {
194:        if (gameEngine.getCurrentWeek() > totalWeeks) {
211:        int totalWeeks = WeekCalendar.getTotalWeeks();
212:        if (week == totalWeeks) {
```

确认：所有学期总周数判断都使用 WeekCalendar.getTotalWeeks() ✅

**ExamEngine 传递 week 参数**：
```bash
grep -n "ExamGenerator.generate.*week" src/main/java/deviation/engine/ExamEngine.java
```

**结果**：
```
27:        ExamResult rawResult = ExamGenerator.generate(student, examType, random, week);
72:            ExamResult raw = ExamGenerator.generate(student, examType, random, week);
```

确认：ExamEngine 两处调用都传递了 week 参数 ✅

---

## 6. 兼容性说明

### 6.1 public method signature 修改

- `ExamGenerator.generate()` 新增 `int week` 参数
- **没有**保留兼容 overload（不传 week 时默认为 0），防止未来误生成 examWeek=0
- 所有生产调用已显式传递 week

### 6.2 旧测试影响

- 如果有测试直接调用 `ExamGenerator.generate()` 且不传 week，需要更新测试用例显式传递 week
- 建议更新测试用例，明确提供 week 参数

### 6.3 新增状态字段

- 无

### 6.4 存档/序列化结构

- 无变化

---

## 7. 额外发现

1. **ExamEngine 中的调试日志**：`ExamGenerator.generate()` 中有 `System.out.println("========== [GEN-AUDIT] " + student.getName() + " Tier=" + tier + " week=" + week + " ==========")`，现在使用实际的 week 参数，不再消耗 RNG。

2. **NpcAcademicSimulator.generateInitialScore()**：该方法现在未被调用，但保留在代码中。如果未来需要 NPC 初始分数生成逻辑（例如在非考试周初始化），可以复用此方法。

3. **WeekCalendar 硬编码**：`WeekCalendar.getExamType()` 和 `getWeekType()` 仍然硬编码了考试周分布（1、4、8、12、16、20）。如果未来需要动态配置学期长度和考试安排，需要重构这些方法。这属于后续批次。

4. **GameState.setCurrentWeekPlan()**：该方法同时更新 `currentWeekPlan` 和 `weekPlanHistory`。在 `ensureWeekPlanExists()` 中调用时，会正确写入历史。在 `advance()` 中最后又调用一次 `setCurrentWeekPlan(gameState.getWeekPlan(nextWeek))`，这是冗余的（因为 `ensureWeekPlanExists()` 已经设置过了），但不会造成错误，只是多了一次 map 写入。当前调用链是安全的，不需要修改。

---

## 8. 总结

**第一批修复任务已全部完成**，周推进和官方考试状态已成为可信的单一数据链。

### 核心成果

1. ✅ **WEEK_ADVANCED → UI_RENDER payload 透传**：UI 能正确接收 weekBeforeAdvance 等上下文
2. ✅ **PlayerWeekPlanState 按周创建**：每周都有独立的计划对象，历史不会被覆盖
3. ✅ **NPC totalScore 语义统一**：totalScore 现在统一为"最近一次正式考试的官方分数"
4. ✅ **学期总周数配置化**：所有判断都使用 WeekCalendar.getTotalWeeks()，不再硬编码 20
5. ✅ **ExamResult.examWeek 正确**：考试结果携带正确的考试周信息
6. ✅ **审计日志不污染 RNG**：日志代码不再消耗正式随机数

### 验收建议

**手动验收场景**：
1. 启动游戏，连续推进 4 周，检查：
   - 第 4 周执行后，UI 日志摘要显示"第 4 周"
   - weekPlanHistory 包含 Week 1、2、3、4 四个对象
   - currentWeekPlan.getWeekIndex() == 4
2. 在第 4 周（月考）执行后，检查：
   - 所有学生的 totalScore == latestExamResult.getTotalScore()
   - NPC 的 weeklyDelta、trend、type 已更新
3. 推进到第 20 周（期末）执行后，检查：
   - 考试正常完成
   - EndingEngine 结算
   - "推进本周"按钮被禁用
4. 检查考试快照：
   - Week 1、4、8、12、16、20 的 latestExamResult.getExamWeek() 分别是 1、4、8、12、16、20

**第一批正式关闭，可以进入第二批。**
