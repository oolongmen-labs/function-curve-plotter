# Function Curve Plotter

在 Minecraft 中输入数学函数，用方块绘制 2D / 3D 函数曲线、图像。支持自定义定义域、缩放、方块类型、预览与撤销。

> 本文件为双语：上半为中文，English version below；更新记录只保留中文，放在文件最末尾。

## 文档索引

本仓库文档都在根目录，按「先看哪份」排序。新增文档时同步加一行，写清**什么时候该看它**。

| 文档 | 位置 | 用途 | 什么时候看 |
| --- | --- | --- | --- |
| 本文件 | `README.md` | 项目总览：环境、构建、模块信息、命令、表达式语法、测试命令 | 第一次进仓库 |
| 链路状态与实机清单 | `docs/STATUS.md` | 按「产物 → 服务端 → 消费端」逐环标注状态（✅ / 🟡 / 🟠 / ⛔）与证据，附 P0/P1/P2 客户端实机清单与实测记录表 | 改完功能核对进度；发版前挑要测的项 |

**推荐阅读顺序**：`README` → 环境要求 → 构建 → 命令使用 → 服务端测试命令。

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

构建产物分别位于 `fabric/build/libs/`（Fabric 端）与 `forge/build/libs/`（Forge 端）；common 业务代码只维护一份。IDE 导入与开发环境配置说明见 [Architectury 模板](https://github.com/architectury/architectury-templates)。

## 模块信息

- Mod ID：`function_curve_plotter`
- 主入口类：`com.lamian.functioncurveplotter.FunctionCurvePlotterMod`
- 仓库：https://github.com/oolongmen-labs/function-curve-plotter

## 命令使用

所有命令前缀为 `/fcp`，需要 OP 权限等级 2。功能为纯服务端命令，坐标系数据按世界存档持久化，每个坐标系保存为一个 JSON 文件：
`<世界存档>/data/function_curve_plotter/<坐标系名>.json`。

### 坐标系管理

| 命令 | 说明 |
| --- | --- |
| `/fcp system create <名称> <坐标>` | 创建坐标系，原点自动校准到所在方块的中心（格点各分量 +0.5，相对坐标 `~ ~ ~` 同样处理）。默认横轴 east、纵轴 up。 |
| `/fcp system delete <名称>` | 删除坐标系及其存档文件。 |
| `/fcp system list` | 列出全部坐标系、原点（中心浮点坐标）、两轴与曲线数量。 |
| `/fcp system origin <名称> <坐标>` | 重新设置坐标系原点，同样校准到方块中心。 |
| `/fcp system axis <名称> <横轴方向> <纵轴方向>` | 设置横轴、纵轴方向，取值 `east / west / north / south / up / down`；两轴不能共线。 |

### 曲线管理

曲线为显式形式 `y = f(x)`，只保存名称与表达式；定义域、步长、方块类型由绘制命令临时指定。

| 命令 | 说明 |
| --- | --- |
| `/fcp curve add <坐标系> <曲线名> <表达式>` | 添加一条曲线；表达式会先做语法校验。 |
| `/fcp curve remove <坐标系> <曲线名>` | 删除指定曲线。 |
| `/fcp curve list <坐标系>` | 列出坐标系内全部曲线及表达式。 |

### 绘制曲线

| 命令 | 说明 |
| --- | --- |
| `/fcp draw <坐标系> (<约束>) <步长> <方块>` | 绘制坐标系内全部曲线。 |
| `/fcp draw <坐标系> <曲线名> (<约束>) <步长> <方块>` | 只绘制指定的一条曲线。 |

- **定义域**：整体用一对括号包裹，内部支持括号分组、逻辑与 `&&`、逻辑或 `||`；优先级遵循 C++ 惯例（`&&` 高于 `||`）。每个 `&&` 部分合成一个区间，多个 `||` 部分取并集。
- **比较符**：`>=` `<=` `>` `<` `==` `!=`。`>=/>` 合成下界，`<=/<` 合成上界，`!=` 排除指定点，`==` 只绘制等值点。
- 表达式含空格时，命令中必须用英文引号包裹整段定义域，例如 `"(x>=-10 && x<=10)"`。
- **坏点预校验**：正式落块前先按曲线逐点预扫描。某条曲线在任一采样点得到无穷大（如除零、`tan(90°)`）或非数 `NaN`（如 `sqrt(-1)`、`asin(2)`、`ln(-1)`），整条曲线跳过并在聊天栏报告出错的 `x` 位置；其余曲线照常绘制。
- 坐标换算：世界坐标 = 原点中心 + round(x)·横轴向量 + round(y)·纵轴向量，其中 `y = f(x)`。
- 默认只替换空气方块，不破坏已有方块；超出世界边界的点自动跳过。

### 撤销 / 重做

| 命令 | 说明 |
| --- | --- |
| `/fcp undo` | 撤销最近一次绘制，逐格恢复为绘制前的方块状态；没有可撤销操作时给出提示。 |
| `/fcp redo` | 重做最近被撤销的绘制；没有可重做操作时给出提示。 |

- 历史记录按**执行身份隔离**：每个真人玩家各持一对撤销 / 重做栈，互不影响；控制台、命令方块等非玩家来源共用一个固定记录。
- 历史记录为**服务端会话级内存**，不写入存档；服务端重启后历史清空，已落方块与存档坐标系不受影响。
- 一次绘制作为一条历史记录；新绘制压栈后会清空本人重做栈，重做只能回溯到本人上一次绘制之后被撤销的内容。
- 每个身份的历史栈最多保留 64 条，超出丢弃最旧的记录。

### 表达式语法

- 运算：`+ - * / ^`，括号，一元负号。
- 变量：`x`；常量：`pi`、`e`。
- 函数：`sin cos tan asin acos atan sqrt abs exp ln log min max`（`ln` 为自然对数，`log` 为常用对数）。
- 名称（坐标系名、曲线名）只允许小写字母、数字、下划线，长度 1–32。

### 服务端测试命令（单世界 OP 环境）

按玩家操作链路顺序执行：

```mcfunction
# 1. 原点设在 0 64 0，自动校准到方块中心 (0.5, 64.5, 0.5)
/fcp system create my 0 64 0

# 2. 指定横轴 east、纵轴 up
/fcp system axis my east up

# 3. 添加抛物线 y = x^2（关于纵轴对称）
/fcp curve add my parabola x^2

# 4. 添加正弦曲线 y = sin(x)
/fcp curve add my sine sin(x)

# 5. 查看坐标系内曲线
/fcp curve list my

# 6. 单独绘制抛物线：定义域 [-10, 10]，步长 1，白色羊毛
#    左右两侧方块应关于过原点的竖直线（纵轴）对称
/fcp draw my parabola "(x>=-10 && x<=10)" 1 white_wool

# 7. 绘制坐标系内全部曲线，步长 1，石头
/fcp draw my "(x>=-10 && x<=10)" 1 stone

# 7.5 撤销最近一次绘制（方块恢复为空气），再重做恢复
/fcp undo
/fcp redo

# 8. 查看全部坐标系
/fcp system list

# 9. 删除正弦曲线
/fcp curve remove my sine

# 10. 删除整个坐标系
/fcp system delete my
```

#### 对称性与反比例函数验证

```mcfunction
# 反比例函数 y = 1/x
/fcp curve add my reciprocal 1/x

# 定义域包含 0：x=0 处为无穷，整条曲线被跳过并报告 x=0
/fcp draw my reciprocal "(x>=-5 && x<=5)" 1 stone

# 用 != 排除 0 后成功绘制，一三象限两支关于 y=x 对称
/fcp draw my reciprocal "(x>=-5 && x<=5 && x!=0)" 1 stone

# 多区间并集：[-5,5] 与 [10,15] 两段
/fcp draw my parabola "(x>=-5 && x<=5) || (x>=10 && x<=15)" 1 stone
```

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
| This file | `README.md` | Overview, requirements, build, mod info, commands, expression syntax, server test commands | First time in the repo |
| Link status & checklist | `docs/STATUS.md` | Per-link progress (artifact → server → consumer) with status evidence, plus a P0/P1/P2 client checklist and an empty results table | After a feature change, and before a release, to pick what must be verified |

**Reading order**: `README` → Requirements → Build → Commands → Server test commands.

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

Fabric artifacts go to `fabric/build/libs/` and Forge artifacts to `forge/build/libs/`; the common business code is maintained only once. For IDE import and dev environment setup, see the [Architectury templates](https://github.com/architectury/architectury-templates).

## Mod Information

- Mod ID: `function_curve_plotter`
- Main entry class: `com.lamian.functioncurveplotter.FunctionCurvePlotterMod`
- Repository: https://github.com/oolongmen-labs/function-curve-plotter

## Commands

All commands are prefixed with `/fcp` and require OP permission level 2. This is a server-side command-only feature; coordinate systems are persisted per world save, one JSON file per system:
`<world save>/data/function_curve_plotter/<system name>.json`.

### Coordinate System Management

| Command | Description |
| --- | --- |
| `/fcp system create <name> <position>` | Create a system; the origin is automatically snapped to the block center (each grid component +0.5; relative `~ ~ ~` coordinates are handled the same way). Defaults to east as the horizontal axis and up as the vertical axis. |
| `/fcp system delete <name>` | Delete the system and its save file. |
| `/fcp system list` | List all systems, origins (center floating-point coordinates), axes, and curve counts. |
| `/fcp system origin <name> <position>` | Re-set the origin, likewise snapped to the block center. |
| `/fcp system axis <name> <x-dir> <y-dir>` | Set the horizontal and vertical axis directions, one of `east / west / north / south / up / down`; the two axes must not be collinear. |

### Curve Management

Curves are explicit of the form `y = f(x)`; only the name and expression are stored. Domain, step size and block type are supplied temporarily by the draw command.

| Command | Description |
| --- | --- |
| `/fcp curve add <system> <curve name> <expression>` | Add a curve; the expression is syntax-validated first. |
| `/fcp curve remove <system> <curve name>` | Remove the specified curve. |
| `/fcp curve list <system>` | List all curves in the system and their expressions. |

### Drawing Curves

| Command | Description |
| --- | --- |
| `/fcp draw <system> (<constraints>) <step> <block>` | Draw all curves in the system. |
| `/fcp draw <system> <curve name> (<constraints>) <step> <block>` | Draw only the specified curve. |

- **Domain**: wrapped in a pair of parentheses overall; grouping with parentheses, logical AND `&&`, and logical OR `||` are supported. Precedence follows C++ rules (`&&` binds tighter than `||`). Each `&&` group forms one interval, and multiple `||` groups form the union of intervals.
- **Comparison operators**: `>=` `<=` `>` `<` `==` `!=`. `>=`/`>` form the lower bound, `<=`/`<` the upper bound, `!=` excludes given points, and `==` draws only matching points.
- When the expression contains spaces, wrap the whole domain in English quotes in the command, e.g. `"(x>=-10 && x<=10)"`.
- **Bad-point pre-check**: before placing blocks, each curve is scanned point by point. If any sample yields infinity (e.g. division by zero, `tan(90°)`) or NaN (e.g. `sqrt(-1)`, `asin(2)`, `ln(-1)`), the whole curve is skipped and the offending `x` location is reported in chat; other curves are drawn as usual.
- Coordinate mapping: world position = origin center + round(x)·horizontal-axis vector + round(y)·vertical-axis vector, where `y = f(x)`.
- Only air blocks are replaced by default; existing blocks are not destroyed. Points outside the world border are skipped automatically.

### Undo / Redo

| Command | Description |
| --- | --- |
| `/fcp undo` | Undo the most recent draw, restoring each block to its previous state; prompts if there is nothing to undo. |
| `/fcp redo` | Redo the most recently undone draw; prompts if there is nothing to redo. |

- History is isolated **per actor**: each real player owns an undo/redo stack pair that does not affect others; non-player sources such as the console and command blocks share a single fixed record.
- History is kept in **server-session memory only** and is not persisted to the save; it clears after a server restart, while placed blocks and saved systems stay intact.
- One draw is one history entry; a new draw clears that actor's redo stack, so redo can only restore what that actor undid after the previous draw.
- Each actor's history stack keeps at most 64 entries; older entries are dropped when the limit is exceeded.

### Expression Syntax

- Operators: `+ - * / ^`, parentheses, unary minus.
- Variable: `x`; constants: `pi`, `e`.
- Functions: `sin cos tan asin acos atan sqrt abs exp ln log min max` (`ln` is natural logarithm, `log` is base-10 logarithm).
- Names (system name, curve name) allow only lowercase letters, digits and underscores, length 1–32.

### Server Test Commands (single-player OP environment)

Execute in the player operation order:

```mcfunction
# 1. Origin at 0 64 0, snapped to block center (0.5, 64.5, 0.5)
/fcp system create my 0 64 0

# 2. Set horizontal axis east, vertical axis up
/fcp system axis my east up

# 3. Add parabola y = x^2 (symmetric about the vertical axis)
/fcp curve add my parabola x^2

# 4. Add sine curve y = sin(x)
/fcp curve add my sine sin(x)

# 5. List curves in the system
/fcp curve list my

# 6. Draw the parabola alone: domain [-10, 10], step 1, white wool
#    Blocks on both sides should be symmetric about the vertical line (the vertical axis) through the origin
/fcp draw my parabola "(x>=-10 && x<=10)" 1 white_wool

# 7. Draw all curves in the system, step 1, stone
/fcp draw my "(x>=-10 && x<=10)" 1 stone

# 7.5 Undo the last draw (blocks return to air), then redo to restore
/fcp undo
/fcp redo

# 8. List all systems
/fcp system list

# 9. Remove the sine curve
/fcp curve remove my sine

# 10. Delete the whole system
/fcp system delete my
```

#### Symmetry and Reciprocal Function Check

```mcfunction
# Reciprocal function y = 1/x
/fcp curve add my reciprocal 1/x

# Domain includes 0: x=0 is infinite, the whole curve is skipped and x=0 is reported
/fcp draw my reciprocal "(x>=-5 && x<=5)" 1 stone

# After excluding 0 with !=, it draws successfully; the two branches in quadrants I and III are symmetric about y=x
/fcp draw my reciprocal "(x>=-5 && x<=5 && x!=0)" 1 stone

# Multi-interval union: two segments [-5,5] and [10,15]
/fcp draw my parabola "(x>=-5 && x<=5) || (x>=10 && x<=15)" 1 stone
```

## License

MIT License, see [LICENSE](LICENSE).

## Changelog

The changelog is kept in Chinese only, in the last section of this file.

---

## 更新记录（仅中文）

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
