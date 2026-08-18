# ScrollSystem Rules

## Status: FROZEN (Phase S4)

This document defines the immutable rules for the scroll system.
**DO NOT** modify these rules without explicit approval from the system architect.

---

## 禁止项 (Prohibited)

全项目禁止以下滚动实现方式：

- ❌ `Timeline` scroll animation
- ❌ `setTranslateY()` scrolling
- ❌ velocity accumulation scrolling
- ❌ inertia / physics scrolling
- ❌ damping / friction decay
- ❌ `smoothScroll()`
- ❌ custom `AnimationTimer` scrolling logic
- ❌ `ScrollPane.setOnScroll()` / `setOnScrollReceived()`
- ❌ Multiple scroll handlers on the same pane
- ❌ Nested `ScrollPane` inside `ScrollPane`

---

## 唯一允许方式 (Only Allowed)

```java
UnifiedScrollController.install(scrollPane);
```

或使用工厂：

```java
ScrollPane pane = ScrollPaneFactory.create(content);
```

---

## 目标体验 (Target Experience)

**不是：**
- macOS 惯性滚动
- 网页 smooth scroll
- 手机滑动回弹

**是：**
- VSCode 编辑器
- IntelliJ IDEA
- IDE Console
- Industrial Control UI

即：
> "输入立即响应 + render 微插值"
> (input immediate response + render micro-interpolation)

---

## 冻结参数 (Frozen Parameters)

```java
LERP = 0.16
WHEEL_SPEED = 0.0012
EPSILON = 0.0005
```

**除非全局 scroll feel 崩坏，否则禁止修改。**

---

## 开发规范 (Development Guidelines)

### 1. 创建 ScrollPane
禁止 `new ScrollPane()`，必须使用 `ScrollPaneFactory.create()`。

### 2. 禁止重复 install
`UnifiedScrollController.install()` 内部已有防重复机制，
但不要在同一个 pane 上调用多次。

### 3. Modal 滚动权限
Modal 打开时，父级 ScrollPane 不应响应滚轮。
由 `ScrollContextManager` 管理权限，不参与滚动计算。

### 4. 调试日志
将 `UnifiedScrollController.DEBUG` 设为 `true` 可查看：
```
[SCROLL] owner=xxx target=0.4200 render=0.3900 timer=15
```

如果 `render` 超过 `target`，说明混入了 physics，立即清理。

---

## 违规检测

`UnifiedScrollController.install()` 会在检测到自定义 scroll handler 时抛出：
```
IllegalStateException: Custom scroll handler forbidden.
Use UnifiedScrollController.install() exclusively.
```

---

## 历史变更

| Phase | Description |
|-------|-------------|
| S1 | 删除旧滚动系统 (GlobalWheelInertiaController, ScrollPhysics) |
| S2 | 新增 render interpolation (AnimationTimer + lerp) |
| S3 | ScrollFeel Tuning (LERP 0.16, WHEEL_SPEED 0.0012, epsilon snap) |
| S4 | ScrollSystem Freeze (工厂、规则、参数冻结) |
