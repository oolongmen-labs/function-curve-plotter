# Function Curve Plotter

在 Minecraft 中输入数学函数，用方块绘制 2D / 3D 函数曲线、图像。支持自定义定义域、缩放、方块类型、预览与撤销。

> 本文件为双语：上半为中文，English version below；更新记录只保留中文，放在文件最末尾。

## 文档索引

本仓库文档都在根目录，按「先看哪份」排序。新增文档时同步加一行，写清**什么时候该看它**。

| 文档 | 位置 | 用途 | 什么时候看 |
| --- | --- | --- | --- |
| 本文件 | `README.md` | 项目总览：环境、构建、模块信息 | 第一次进仓库 |
| 命令参考 | `docs/COMMANDS.md` | 全部 `/fcp` 命令、参数格式、定义域与表达式语法、测试示例 | 要查命令用法、参数或示例时 |
| 链路状态与实机清单 | `docs/STATUS.md` | 按「产物 → 服务端 → 消费端」逐环标注状态（✅ / 🟡 / 🟠 / ⛔）与证据，附 P0/P1/P2 客户端实机清单与实测记录表 | 改完功能核对进度；发版前挑要测的项 |

**推荐阅读顺序**：`README` → 环境要求 → 构建 → 命令参考 `docs/COMMANDS.md`。

**维护约定**：

- 一个主题一个文档，不新开“临时说明.md”；文档与代码同一次提交。
- **更新记录固定在文档末尾**，不插在正文中间；新条目加在最上面。
- 更新记录只保留**最近 20 条**，多出的整段移到 `docs/CHANGELOG_ARCHIVE.md`（按年份分段）；目前条目不足 20 条，尚未建归档文件。
- 新增文档必须同时补本表，写明用途和“什么时候看”。

## 环境要求

- Minecraft Java 版 1.20.1（单基线，未做多版本矩阵）
- 加载器：Fabric Loader 0.14.21+（需 Fabric API 0.83.1+1.20.1）或 Forge 47.x（1.20.1-47.4.29+）
- 依赖 Architectury API 9.2.14+，同一套 common 业务代码同时构建 Fabric / Forge 双端产物
- 加载环境：`environment` 为 `*`，客户端与服务端均可安装；现有命令链路在服务端执行，当前无客户端专属界面与网络包
- Java 17

## 构建

```bash
./gradlew build
```

构建产物分别位于 `fabric/build/libs/`（Fabric 端）与 `forge/build/libs/`（Forge 端）；common 业务代码只维护一份。

**这两份 jar 直接入库**：`.gitignore` 只忽略编译中间件、`*-sources.jar` 与 `*-dev-shadow.jar`，`fabric/build/libs/*.jar`、`forge/build/libs/*.jar` 会被跟踪。改完代码构建一次并提交，GitHub 上随时能下到最新双端产物；根目录与 `common/` 下那两个 261 B 空壳、`*-transformProduction*.jar` 属中间件，不入库。IDE 导入与开发环境配置说明见 [Architectury 模板](https://github.com/architectury/architectury-templates)。

## 模块信息

- Mod ID：`function_curve_plotter`
- 主入口类：`com.lamian.functioncurveplotter.FunctionCurvePlotterMod`
- 仓库：https://github.com/oolongmen-labs/function-curve-plotter

## 命令

全部命令前缀为 `/fcp`，需要 OP 权限等级 2；坐标系数据按世界存档持久化。完整命令清单、参数格式、定义域与表达式语法及测试示例见 [命令参考 `docs/COMMANDS.md`](docs/COMMANDS.md)。

## 许可证

MIT License，详见 [LICENSE](LICENSE)。

---

# English Version

> Chinese version above, English version here. The changelog is kept in Chinese only, at the end of this file.

Enter mathematical functions in Minecraft and draw 2D / 3D function curves and plots with blocks. Supports custom domains, scaling, block type, preview and undo.

## Documentation Index

Everything lives in this README, ordered for reading front to back. When the file outgrows a comfortable read, split it into `docs/` and register each new file in the table below.

| Doc | Location | Purpose | When to read |
| --- | --- | --- | --- |
| This file | `README.md` | Overview, requirements, build, mod info | First time in the repo |
| Command reference | `docs/COMMANDS.md` | All `/fcp` commands, parameter format, domain and expression syntax, test examples | Looking up a command, its parameters or examples |
| Link status & checklist | `docs/STATUS.md` | Per-link progress (artifact → server → consumer) with status evidence, plus a P0/P1/P2 client checklist and an empty results table | After a feature change, and before a release, to pick what must be verified |

**Reading order**: `README` → Requirements → Build → Command reference `docs/COMMANDS.md`.

**Maintenance rules**:

- One topic per doc; no scratch notes such as `notes.md`. Docs change in the same commit as the code.
- **The changelog always sits at the end of the document**, newest entry first.
- Keep only the **latest 20 entries**; older ones move to `docs/CHANGELOG_ARCHIVE.md`, grouped by year. Fewer than 20 entries today, so no archive file yet.
- When a doc is added or moved, register it in this table with its purpose and when to read it.

## Requirements

- Minecraft Java Edition 1.20.1 (single baseline; no multi-version matrix)
- Loader: Fabric Loader 0.14.21+ (needs Fabric API 0.83.1+1.20.1) or Forge 47.x (1.20.1-47.4.29+)
- Architectury API 9.2.14+; the single common codebase builds both Fabric and Forge artifacts
- Load side: `environment` is `*`, so it installs on both client and dedicated server; the current command chain runs server-side, and there is no client-specific UI or network packet yet
- Java 17

## Build

```bash
./gradlew build
```

Fabric artifacts go to `fabric/build/libs/` and Forge artifacts to `forge/build/libs/`; the common business code is maintained only once.

**Both artifacts are committed**: only compiler intermediates, `*-sources.jar` and `*-dev-shadow.jar` stay ignored, while `fabric/build/libs/*.jar` and `forge/build/libs/*.jar` are tracked, so the repo always carries the latest dual-loader jars. The 261 B shells at the root and under `common/` plus `*-transformProduction*.jar` are intermediates and stay out. For IDE import and dev environment setup, see the [Architectury templates](https://github.com/architectury/architectury-templates).

## Mod Information

- Mod ID: `function_curve_plotter`
- Main entry class: `com.lamian.functioncurveplotter.FunctionCurvePlotterMod`
- Repository: https://github.com/oolongmen-labs/function-curve-plotter

## Commands

All commands are prefixed with `/fcp` and require OP permission level 2; systems are persisted per world save. For the full command list, parameter format, domain and expression syntax, and test examples, see the [Command Reference `docs/COMMANDS.md`](docs/COMMANDS.md).

## License

MIT License, see [LICENSE](LICENSE).

## Changelog

The changelog is kept in Chinese only, in the last section of this file.

---

## 更新记录（仅中文）

### 仓库：双端 jar 入库（2026-12-13）

- `.gitignore` 原先没有 `build/` 规则（构建目录整体裸露），现改为只放行 `fabric/build/libs/*.jar` 与 `forge/build/libs/*.jar`；`*-sources.jar`、`*-dev-shadow.jar`、`common/` 的 `*-transformProduction*.jar` 与 loom 缓存一律不入库。
- 首次提交 Fabric 54 KB、Forge 55 KB 两个 remapJar，仓库里直接可下；以后每次构建完顺手提交。

### 文档：命令参考迁出至独立文档 `docs/COMMANDS.md`

- 全部 `/fcp` 命令清单、参数格式、定义域与表达式语法、测试示例从 README 迁入新建的 `docs/COMMANDS.md`（中英双语）；README 仅保留指向该文档的指引。
- README 文档索引表登记 `docs/COMMANDS.md` 用途与阅读时机，推荐阅读顺序同步调整；本文件不再承载命令清单。
- 纯文档迁移，源码与命令行为无改动。

### 调整：撤销 / 重做历史按执行身份隔离

- 历史栈由全局单例改为按身份键分栈：真人玩家以 UUID 各持一对撤销 / 重做栈，互不影响；控制台、命令方块等非玩家来源共用 `console` 固定键。
- 每个身份独立保留 64 条上限；历史仍为会话级内存，不写入存档，重启清空。
- 文档标注 `environment` 为 `*`：客户端与服务端均可安装；现有命令链路在服务端执行，当前无客户端专属界面与网络包。
- 双端 `./gradlew build` 通过。

### 新增：自研撤销 / 重做命令与历史接口

- 新增 `history` 包：`BlockChange`（单格旧态/新态）、`EditRecord`（整批变更成一条记录）、`UndoRedoManager`（撤销/重做双栈单例，上限 64 条）。
- `CurveDrawer` 落块前记录每格旧态与新态，返回变更清单；`/fcp draw` 绘制后把整批变更压入历史栈。
- 新增命令 `/fcp undo`（撤销最近一次绘制，逐格恢复旧态）与 `/fcp redo`（重做最近撤销的绘制）；空栈给出友好提示，新绘制压栈后清空重做栈。
- 历史为会话级内存，不写入存档，服务端重启后清空；已落方块与存档坐标系不受影响。
- 回归：Fabric 服务端实测抛物线 7 块落块 → undo 回滚空气 → redo 恢复，空栈提示与新绘制清栈均通过；双端 `./gradlew build` BUILD SUCCESSFUL。

### 修复：CI 工作流适配双平台工程（JDK 17 + 多模块产物路径）

- GitHub Actions 构建 JDK 由 25 改为 17，匹配 MC 1.20.1 / Forge 47 / Architectury 9.2 的编译要求。
- 构建产物收集路径由旧单模块 `build/libs/` 改为 `fabric/build/libs/`、`forge/build/libs/`；新增 Gradle 缓存。
- 本地 JDK17 复跑 `./gradlew build` BUILD SUCCESSFUL，Fabric / Forge 双端 jar 均正常产出。

### 重构：基于 Architectury API 拆分 common / fabric / forge 双平台工程

- 工程重构为三模块：`common` 持有全部业务代码（坐标系、曲线、定义域、表达式、绘制、持久化），`fabric` / `forge` 仅放薄入口壳；同一套逻辑同时出 Fabric 与 Forge 产物。
- 入口与生命周期事件由 Fabric 专有 API 改为 Architectury 事件总线（`CommandRegistrationEvent`、`LifecycleEvent`），common 主类改为 `static init()`。
- 基线锁定 MC 1.20.1；Fabric API 降至 0.83.1+1.20.1、Fabric Loader 0.14.21 以兼容老 Loom 与 mixin；Forge 47.4.29、Architectury 9.2.14。
- 回归：Fabric 服务端命令链路（抛物线 11 块、反比例含 0 拒画报 x=0、排除 0 后 9 块）、存档 JSON 落盘与重启重载还原均通过；Forge 端产物已编译，运行时待实机验证。

- 2026-12-11：README 双语结构整理：中文全文在前、英文全文在后，英文部分补齐文档索引；更新记录只保留中文并移到文件最末尾。


### 新增：链路状态与实机测试清单（docs/STATUS.md）

- 按「产物 → 服务端 → 消费端」拆分坐标系、曲线、定义域、绘制、持久化、客户端呈现等链路，标注 ✅/🟡/🟠/⛔ 状态与证据；附 P0/P1/P2 客户端实机清单与空实测记录表。

### 修复：括号分组的 `||` 并集定义域解析

- 重写 `math/Domain` 递归下降解析器：区间由 OR 层返回，括号子区间合并收集；不再在入口粗暴剥除最外层括号。
- 修复 `(区间A) || (区间B)` 写法被误判为「无法解析的剩余内容」的问题；嵌套括号、开闭区间、双括号交集与排除点均通过冒烟测试。

### 修复：存档重载未还原曲线

- 修复 `CoordinateSystemStore` 从 JSON 反序列化时只还原原点与轴、未把曲线列表加回坐标系的问题；重启服务端后曲线不再丢失。

### 原点中心校准与布尔定义域

- 原点模型由整数方块坐标改为中心浮点坐标：创建 / 重设原点时把格点各分量 +0.5，对齐方块中心；存档 JSON 同步为 `double`。
- 重写 `math/Domain`：支持 `&&`（和）、`||`（或）与括号分组，`&&` 高于 `||`；每个 `&&` 块合成区间，`||` 取区间并集。
- 绘制换算改用浮点原点基准，方块定位使用 `BlockPos.containing`。
- 补充对称性、反比例函数拒画 / 排除 0 / 关于 `y=x` 对称的验收命令。

### 约束式定义域与坏点预校验

- 新增 `math/Domain`：解析 `(x>=a,x<=b,x!=c)` 形式的约束式定义域，支持 `>= <= > < == !=`，合成区间、排除点与等值点并生成采样序列。
- 改造 `CurveDrawer`：绘制前按曲线预扫描，`NaN` / 无穷大 / 求值异常的曲线整条跳过并记录坏点，好曲线照常落块；结果包含放置数量与问题报告。
- 改造 `/fcp draw` 命令：定义域由独立的「起点、终点」改为括号包裹的约束式。

### 1.0.0（第一批功能）

- 基于 Fabric 官方 1.20.1 模板搭建 Gradle + Loom 工程骨架。
- 配置 `gradle.properties`：Minecraft 1.20.1、Loader 0.20.1、Loom 1.19-SNAPSHOT、Fabric API 0.92.13+1.20.1。
- 新增主入口类 `FunctionCurvePlotterMod`（实现 `ModInitializer`）与 mod 元数据 `fabric.mod.json`。
- 加入 Gradle Wrapper、`.gitignore`、`.gitattributes` 与 GitHub Actions 构建工作流。
- 修正 `fabric.mod.json`：补全 `fabricloader` / `minecraft` / `java` 依赖版本约束，版本号改用 `${version}` 占位由 Gradle 注入。
- 新增坐标系模型 `CoordinateSystem` / `Curve`：原点、横轴/纵轴方向、曲线集合。
- 新增持久化 `CoordinateSystemStore`：每个坐标系一个 JSON，服务器启动加载、停止写回；变更即时落盘。
- 新增递归下降表达式解析器 `ExpressionParser`：支持四则、幂、括号、常用三角/代数函数与常量。
- 新增 `/fcp` 命令树：坐标系创建/删除/列表/原点/轴设置，曲线添加/删除/列表，以及按定义域、步长、方块绘制全部或单条曲线。
- 新增绘制逻辑 `CurveDrawer`：坐标换算、世界边界与空气方块保护，越界/非法点跳过。
