# 第二批 F/G 阶段最终报告

## 1. Clean 验证

### 1.1 清空编译输出
```powershell
Remove-Item -Recurse -Force target\classes
New-Item -ItemType Directory -Path target\classes -Force
```
✅ target/classes 已清空并重建

### 1.2 完整编译
```powershell
javac -cp "<USER_HOME>\.m2\repository\org\openjfx\javafx-base\17.0.6\javafx-base-17.0.6-win.jar;<USER_HOME>\.m2\repository\org\openjfx\javafx-controls\17.0.6\javafx-controls-17.0.6-win.jar;<USER_HOME>\.m2\repository\org\openjfx\javafx-graphics\17.0.6\javafx-graphics-17.0.6-win.jar" -d target/classes -encoding UTF-8 (Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```
✅ 编译成功

### 1.3 StudyAllocationRegressionTest
```powershell
java -cp "target/classes;..." deviation.test.StudyAllocationRegressionTest
```
✅ **PASS** - 6/6 测试通过

### 1.4 AcademicAbilityRegressionTest
```powershell
java -cp "target/classes;..." deviation.test.AcademicAbilityRegressionTest
```
✅ **PASS** - 6/6 测试通过

## 2. F/G 修改文件

### F 阶段（动态考试能力系统）
- **AcademicBaseline.java** (新增) - 学业基线快照
- **AcademicAbilityResolver.java** (新增) - 学业能力解析器
- **AcademicProgressConfig.java** (修改) - 增加 effectiveAbility 配置参数
- **Student.java** (修改) - 增加 baseline 捕获和管理
- **DemoDataFactory.java** (修改) - 初始化时捕获 baseline
- **AcademicAbilityRegressionTest.java** (新增) - 回归测试

### G 阶段（Exam 三层统一使用 effectiveAbility）
- **ExamGenerator.java** (修改) - 使用 AcademicAbilityResolver.resolve()
- **ExamConstraintSystem.java** (修改) - applyTimeLoss/applySkillGate 使用 effectiveAbility
- **ExamTopology.java** (修改) - applyCognitiveFriction 使用 effectiveAbility

## 3. AcademicBaseline 数据结构

### 3.1 为什么保存原始状态快照
保存 SubjectState 的 5 个原始维度（mastery, proficiency, confidence, forgetting, trend），而不是单个计算后的 double 值，原因：
- 保持公式一致性：未来调整 AcademicIndex 权重时，baseline 和 current 使用同一套公式
- 避免历史数据失效：旧 baseline 不会因为新权重而失去意义
- 可追溯性：可以查看学生初始的完整学业状态

### 3.2 什么时候捕获
- **NPC 学生**：在 `Student.initByProfile()` 完成后，所有 SubjectState 初始化完成时调用 `captureAcademicBaseline()`
- **玩家**：在 `DemoDataFactory.createInitialGameState()` 中，setExamProfile 和初始化各科 SubjectState 完成后调用 `player.captureAcademicBaseline()`

### 3.3 如何防重复捕获
```java
public void captureAcademicBaseline() {
    if (academicBaselines == null) {
        academicBaselines = new EnumMap<>(Subject.class);
    }
    for (Subject subject : Subject.values()) {
        // 只捕获一次，已存在则跳过
        if (!academicBaselines.containsKey(subject)) {
            SubjectState state = subjects.get(subject);
            if (state != null) {
                academicBaselines.put(subject, new AcademicBaseline(
                    state.getMastery(), state.getProficiency(), 
                    state.getConfidence(), state.getForgetting(), 
                    state.getTrend()
                ));
            }
        }
    }
}
```

### 3.4 baseline 缺失怎么办
在 AcademicAbilityResolver 中：
```java
AcademicBaseline baseline = student.getAcademicBaseline(subject);
if (baseline == null) {
    // baseline 缺失：progressDelta = 0，返回 baseAbility
    System.err.println("[AcademicAbilityResolver] WARNING: baseline missing for " 
        + student.getName() + " " + subject.getChineseName() 
        + ", using baseAbility=" + baseAbility);
    return clamp(baseAbility, MIN, MAX);
}
```
- 不会偷偷捕获 baseline（避免把游戏中期状态错误定义为初始状态）
- 返回 baseAbility（progressDelta = 0）
- 打印诊断日志

## 4. effectiveAbility 实际公式

### 4.1 AcademicIndex 计算
```java
academicIndex = mastery * 0.35
              + proficiency * 0.30
              + confidence * 0.15
              - forgetting * 0.10
              + trend * 0.10
```

### 4.2 effectiveAbility 计算
```java
baseAbility = student.getExamProfile().getAbility(subject)
currentIndex = calculateAcademicIndex(currentSubjectState)
baselineIndex = calculateAcademicIndexFromBaseline(academicBaseline)
progressDelta = currentIndex - baselineIndex
effectiveAbility = baseAbility + progressDelta * 0.5
clamp(0.0, 100.0)
```

### 4.3 配置参数
```java
ACADEMIC_MASTERY_WEIGHT = 0.35
ACADEMIC_PROFICIENCY_WEIGHT = 0.30
ACADEMIC_CONFIDENCE_WEIGHT = 0.15
ACADEMIC_FORGETTING_WEIGHT = 0.10
ACADEMIC_TREND_WEIGHT = 0.10
PROGRESS_TO_ABILITY_SCALE = 0.5
MIN_EFFECTIVE_ABILITY = 0.0
MAX_EFFECTIVE_ABILITY = 100.0
```

### 4.4 BASELINE 考试规则
```java
if (examType == ExamType.BASELINE) {
    return clamp(baseAbility, MIN_EFFECTIVE_ABILITY, MAX_EFFECTIVE_ABILITY);
}
```
- BASELINE 考试直接返回 baseAbility，不计算 progressDelta
- 确保第一周的 BASELINE 考试反映初始能力，不受 GrowthEngine 影响

## 5. Exam 三层修改

### 5.1 ExamGenerator
**修改前：**
```java
double baseAbility = profile.getAbility(sb);
```

**修改后：**
```java
double effectiveAbility = AcademicAbilityResolver.resolve(student, sb, examType);
```

**说明：**
- 变量名从 `baseAbility` 改为 `effectiveAbility`，语义更清晰
- 删除了硬编码的 `"林越".equals(student.getName())` 判断
- 统一使用 `auditEnabled` 开关控制审计日志

### 5.2 ExamConstraintSystem
**修改前：**
```java
double ability = profile.getAbility(sb);
score = applyTimeLoss(score, maxScore, ability, difficulty);
score = applySkillGate(score, maxScore, ability);
```

**修改后：**
```java
double effectiveAbility = AcademicAbilityResolver.resolve(student, sb, examType);
score = applyTimeLoss(score, maxScore, effectiveAbility, difficulty);
score = applySkillGate(score, maxScore, effectiveAbility);
```

**说明：**
- applyTimeLoss 和 applySkillGate 的参数名从 `ability` 改为 `effectiveAbility`
- 公式本身未改变，只是数据源从静态 ability 改为动态 effectiveAbility

### 5.3 ExamTopology
**修改前：**
```java
double ability = profile.getAbility(sb);
double logicAbility = profile.getAbility(sb);
double otherAbility = profile.getAbility(other);
double selfAbility = profile.getAbility(sb);
double patternAbility = profile.getAbility(sb);
```

**修改后：**
```java
double effectiveAbility = AcademicAbilityResolver.resolve(student, sb, examType);
double logicAbility = AcademicAbilityResolver.resolve(student, sb, examType);
double otherAbility = AcademicAbilityResolver.resolve(student, other, examType);
double selfAbility = AcademicAbilityResolver.resolve(student, sb, examType);
double patternAbility = AcademicAbilityResolver.resolve(student, sb, examType);
```

**说明：**
- applyQuestionDistribution、applyTimePressure、applyCognitiveFriction 都使用 effectiveAbility
- switching cost 计算中，其他科目和当前科目都通过 resolver 获取
- 所有 cognitive friction 逻辑都基于动态能力

## 6. getAbility 全局搜索结果

### Exam 三层（ExamGenerator, ExamConstraintSystem, ExamTopology）
✅ **无直接调用** - 全部通过 AcademicAbilityResolver.resolve()

### AcademicAbilityResolver
✅ **合理** - 内部获取 baseAbility 的标准路径

### ExamEngine
✅ **合理** - 审计日志输出，用于调试，不影响实际计算

### 其他文件
- **ExamProfile.java** - 自身实现，合理
- **SubjectCorrelationMatrix.java** - 基于 ExamProfile 静态结构计算跨学科相关性，本批保留
- **ExamProfile.getVarianceMultiplier()** - 基于 ExamProfile 静态能力计算波动系数，本批保留

**总结：** Exam 三层不再存在直接的 `profile.getAbility()` 调用用于当前得分能力计算。

## 7. AcademicAbilityRegressionTest

### 测试用例
1. ✅ **Test 1**: 初始 effectiveAbility 等于 profile ability
2. ✅ **Test 2**: BASELINE 考试使用 baseAbility
3. ✅ **Test 3**: 学习提升动态 ability
4. ✅ **Test 4**: 遗忘降低 ability
5. ✅ **Test 5**: effectiveAbility 在 [MIN, MAX] 范围内
6. ✅ **Test 6**: baseline 缺失时不偷捕获

### 测试结果
```
通过: 6
失败: 0
总计: 6
```

## 8. 编译结果

### 最终 clean compile
```powershell
Remove-Item -Recurse -Force target\classes
New-Item -ItemType Directory -Path target\classes -Force
javac -cp "..." -d target/classes -encoding UTF-8 (Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```
✅ **编译成功** - 无错误

## 9. 额外发现

### 9.1 ExamEngine 审计日志
ExamEngine.java 中仍有 `profile.getAbility(sb)` 调用，但仅用于审计日志输出，不影响实际考试计算逻辑。这是合理的调试用途。

### 9.2 SubjectCorrelationMatrix
当前仍基于 ExamProfile 静态结构计算跨学科相关性。这是有意为之，定义为"初始/结构性跨学科相关性"。未来如需动态化，需要单独评估。

### 9.3 varianceMultiplier
ExamProfile.getVarianceMultiplier() 仍使用静态 ability。这是有意为之，定义为"基础能力结构 + consistency 产生的稳定波动特征"。本批未引入动态 variance 公式。

---

**第二批 F/G 阶段完成。**

所有修改已通过 clean 编译验证和回归测试。Exam 三层已统一使用 effectiveAbility，动态考试能力系统已建立。
