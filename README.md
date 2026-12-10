# Function Curve Plotter

在 Minecraft 中输入数学函数，用方块绘制 2D / 3D 函数曲线、图像。支持自定义定义域、缩放、方块类型、预览与撤销。

## Documentation Index

Everything lives in this README, ordered for reading front to back. When the file outgrows a comfortable read, split it into `docs/` and register each new file in the table below.

| Doc | Location | Purpose | When to read |
| --- | --- | --- | --- |
| This file | `README.md` | Overview, build, mod info, commands, expression syntax, server test commands, changelog | First time in the repo |
| Link status & checklist | `docs/STATUS.md` | Per-link progress (artifact → service → consumer), status evidence, P0/P1/P2 real-machine checklist, empty test-record table | After a feature change, to check which links are done and what still must be verified on a real client |

**Reading order**: `README` → Environment → Build → Commands → Test commands.

**Maintenance rules**:

- One topic per doc; do not add scratch notes such as `notes.md`. Docs change in the same commit as the code.
- **The changelog always sits at the end of the document** (currently after `License`), newest entry first.
- Keep only the **latest 20 entries** in the changelog; move older ones to `docs/CHANGELOG_ARCHIVE.md`, grouped by year. Fewer than 20 entries today, so no archive file yet.
- When a doc is added or moved, register it in this table with its purpose and when to read it.

## 环境要求

- Minecraft Java 版 1.20.1
- Fabric Loader >= 0.20.1
- Fabric API >= 0.90.0
- Java 17

## 构建

```bash
./gradlew build
```

构建产物位于 `build/libs/`。IDE 导入与开发环境配置说明见 [Fabric 官方文档](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up)。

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

## 更新记录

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

---

# English Version

Enter mathematical functions in Minecraft and draw 2D / 3D function curves and plots with blocks. Supports custom domains, scaling, block type, preview and undo.

## Requirements

- Minecraft Java Edition 1.20.1
- Fabric Loader >= 0.20.1
- Fabric API >= 0.90.0
- Java 17

## Build

```bash
./gradlew build
```

Build artifacts are located in `build/libs/`. For IDE import and development environment setup, see the [Fabric documentation](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up).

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

### Added: link status and real-machine checklist (docs/STATUS.md)

- Split the coordinate system, curve, domain, drawing, persistence and client-presentation links into artifact → service → consumer stages, marked with ✅/🟡/🟠/⛔ status and evidence; includes a P0/P1/P2 client checklist and an empty test-record table.

### Docs: documentation index and changelog policy (2026-12-10)

- Added a documentation index plus maintenance rules (one topic per doc, changelog fixed at the end of the document).
- Changelog now keeps the latest 20 entries; older ones are archived to `docs/CHANGELOG_ARCHIVE.md` by year (no archive file yet, fewer than 20 entries).

### Fix: Parenthesized `||` Union Domain Parsing

- Rewrote the `math/Domain` recursive-descent parser: intervals are returned by the OR layer, parenthesized sub-intervals are merged and collected; the outermost parentheses are no longer stripped bluntly at entry.
- Fixed `(interval A) || (interval B)` being wrongly rejected as "unparsed trailing content"; nested parentheses, open/closed intervals, two-parenthesis intersections and excluded points all pass smoke tests.

### Fix: Curves Not Restored on Save Reload

- Fixed `CoordinateSystemStore` restoring only the origin and axes from JSON while dropping the curve list; curves are no longer lost after a server restart.

### Origin Center Snapping and Boolean Domain

- The origin model changed from integer block coordinates to center floating-point coordinates: when creating or re-setting the origin, each grid component gets +0.5 to align with the block center; the save JSON uses `double` accordingly.
- Rewrote `math/Domain`: supports `&&` (AND), `||` (OR) and parenthesized grouping; `&&` binds tighter than `||`; each `&&` group forms an interval and `||` forms the union.
- Drawing mapping uses the floating-point origin as the base; block placement uses `BlockPos.containing`.
- Added acceptance commands for symmetry, reciprocal rejection / exclusion of 0 / symmetry about `y=x`.

### Constraint Domain and Bad-point Pre-check

- Added `math/Domain`: parses constraint domains of the form `(x>=a,x<=b,x!=c)`, supports `>= <= > < == !=`, forms intervals, excluded points and required points, and generates the sample sequence.
- Refactored `CurveDrawer`: pre-scans curves before drawing; curves with NaN / infinity / evaluation errors are skipped entirely and their bad points are recorded, while good curves are placed; the result reports placed count and problems.
- Refactored the `/fcp draw` command: the domain changed from separate "start, end" values to a parenthesized constraint expression.

### 1.0.0 (First Batch)

- Set up the Gradle + Loom project skeleton from the official Fabric 1.20.1 template.
- Configured `gradle.properties`: Minecraft 1.20.1, Loader 0.20.1, Loom 1.19-SNAPSHOT, Fabric API 0.92.13+1.20.1.
- Added the main entry class `FunctionCurvePlotterMod` (implementing `ModInitializer`) and mod metadata `fabric.mod.json`.
- Added the Gradle Wrapper, `.gitignore`, `.gitattributes`, and the GitHub Actions build workflow.
- Fixed `fabric.mod.json`: completed the `fabricloader` / `minecraft` / `java` dependency version constraints; the version number uses the `${version}` placeholder injected by Gradle.
- Added the coordinate system models `CoordinateSystem` / `Curve`: origin, horizontal/vertical axis directions, and curve collection.
- Added persistence `CoordinateSystemStore`: one JSON per system, loaded on server start and written back on stop; changes are persisted immediately.
- Added the recursive-descent expression parser `ExpressionParser`: arithmetic, powers, parentheses, common trigonometric/algebraic functions and constants.
- Added the `/fcp` command tree: system create/delete/list/origin/axis, curve add/remove/list, and drawing all or a single curve by domain, step and block.
- Added the drawing logic `CurveDrawer`: coordinate mapping, world-border and air-block protection, skipping out-of-bounds/invalid points.
