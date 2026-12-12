# 命令参考（Command Reference）

本文件收录模组全部 `/fcp` 命令、参数格式、定义域与表达式语法及测试示例。项目总览见 [README](README.md)，链路进度与实机清单见 [STATUS.md](STATUS.md)。

> 本文件为双语：上半为中文，English version below。

## 概览

- 所有命令前缀为 `/fcp`，需要 OP 权限等级 2。
- 功能为纯服务端命令；坐标系数据按世界存档持久化，每个坐标系保存为一个 JSON 文件：
  `<世界存档>/data/function_curve_plotter/<坐标系名>.json`。
- 曲线为显式形式 `y = f(x)`，只保存名称与表达式；定义域、步长、方块类型由绘制命令临时指定。

## 命令总览

| 命令 | 作用 |
| --- | --- |
| `/fcp system create <名称> <坐标>` | 创建坐标系，原点自动校准到所在方块中心；默认横轴 east、纵轴 up。 |
| `/fcp system delete <名称>` | 删除坐标系及其存档文件。 |
| `/fcp system list` | 列出全部坐标系、原点（中心浮点坐标）、两轴与曲线数量。 |
| `/fcp system origin <名称> <坐标>` | 重新设置坐标系原点，同样校准到方块中心。 |
| `/fcp system axis <名称> <横轴方向> <纵轴方向>` | 设置横轴、纵轴方向；两轴不能共线。 |
| `/fcp curve add <坐标系> <曲线名> <表达式>` | 添加一条曲线；表达式先做语法校验。 |
| `/fcp curve remove <坐标系> <曲线名>` | 删除指定曲线。 |
| `/fcp curve list <坐标系>` | 列出坐标系内全部曲线及表达式。 |
| `/fcp draw <坐标系> (<约束>) <步长> <方块>` | 绘制坐标系内全部曲线。 |
| `/fcp draw <坐标系> <曲线名> (<约束>) <步长> <方块>` | 只绘制指定的一条曲线。 |
| `/fcp undo` | 撤销最近一次绘制，逐格恢复为绘制前的方块状态。 |
| `/fcp redo` | 重做最近被撤销的绘制。 |

## 坐标系管理

| 命令 | 说明 |
| --- | --- |
| `/fcp system create <名称> <坐标>` | 创建坐标系，原点自动校准到所在方块的中心（格点各分量 +0.5，相对坐标 `~ ~ ~` 同样处理）。默认横轴 east、纵轴 up。 |
| `/fcp system delete <名称>` | 删除坐标系及其存档文件。 |
| `/fcp system list` | 列出全部坐标系、原点（中心浮点坐标）、两轴与曲线数量。 |
| `/fcp system origin <名称> <坐标>` | 重新设置坐标系原点，同样校准到方块中心。 |
| `/fcp system axis <名称> <横轴方向> <纵轴方向>` | 设置横轴、纵轴方向，取值 `east / west / north / south / up / down`；两轴不能共线。 |

## 曲线管理

| 命令 | 说明 |
| --- | --- |
| `/fcp curve add <坐标系> <曲线名> <表达式>` | 添加一条曲线；表达式会先做语法校验。 |
| `/fcp curve remove <坐标系> <曲线名>` | 删除指定曲线。 |
| `/fcp curve list <坐标系>` | 列出坐标系内全部曲线及表达式。 |

## 绘制曲线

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

## 撤销 / 重做

| 命令 | 说明 |
| --- | --- |
| `/fcp undo` | 撤销最近一次绘制，逐格恢复为绘制前的方块状态；没有可撤销操作时给出提示。 |
| `/fcp redo` | 重做最近被撤销的绘制；没有可重做操作时给出提示。 |

- 历史记录按**执行身份隔离**：每个真人玩家各持一对撤销 / 重做栈，互不影响；控制台、命令方块等非玩家来源共用一个固定记录。
- 历史记录为**服务端会话级内存**，不写入存档；服务端重启后历史清空，已落方块与存档坐标系不受影响。
- 一次绘制作为一条历史记录；新绘制压栈后会清空本人重做栈，重做只能回溯到本人上一次绘制之后被撤销的内容。
- 每个身份的历史栈最多保留 64 条，超出丢弃最旧的记录。

## 表达式语法

- 运算：`+ - * / ^`，括号，一元负号。
- 变量：`x`；常量：`pi`、`e`。
- 函数：`sin cos tan asin acos atan sqrt abs exp ln log min max`（`ln` 为自然对数，`log` 为常用对数）。
- 名称（坐标系名、曲线名）只允许小写字母、数字、下划线，长度 1–32。

## 服务端测试命令（单世界 OP 环境）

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

### 对称性与反比例函数验证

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

---

# English Version

> Chinese version above, English version here.

## Overview

- All commands are prefixed with `/fcp` and require OP permission level 2.
- This is a server-side command-only feature; coordinate systems are persisted per world save, one JSON file per system:
  `<world save>/data/function_curve_plotter/<system name>.json`.
- Curves are explicit of the form `y = f(x)`; only the name and expression are stored. Domain, step size and block type are supplied temporarily by the draw command.

## Command Overview

| Command | Purpose |
| --- | --- |
| `/fcp system create <name> <position>` | Create a system; the origin is snapped to the block center. Defaults to east as the horizontal axis and up as the vertical axis. |
| `/fcp system delete <name>` | Delete the system and its save file. |
| `/fcp system list` | List all systems, origins (center floating-point coordinates), axes, and curve counts. |
| `/fcp system origin <name> <position>` | Re-set the origin, likewise snapped to the block center. |
| `/fcp system axis <name> <x-dir> <y-dir>` | Set the horizontal and vertical axis directions; the two axes must not be collinear. |
| `/fcp curve add <system> <curve name> <expression>` | Add a curve; the expression is syntax-validated first. |
| `/fcp curve remove <system> <curve name>` | Remove the specified curve. |
| `/fcp curve list <system>` | List all curves in the system and their expressions. |
| `/fcp draw <system> (<constraints>) <step> <block>` | Draw all curves in the system. |
| `/fcp draw <system> <curve name> (<constraints>) <step> <block>` | Draw only the specified curve. |
| `/fcp undo` | Undo the most recent draw, restoring each block to its previous state. |
| `/fcp redo` | Redo the most recently undone draw. |

## Coordinate System Management

| Command | Description |
| --- | --- |
| `/fcp system create <name> <position>` | Create a system; the origin is automatically snapped to the block center (each grid component +0.5; relative `~ ~ ~` coordinates are handled the same way). Defaults to east as the horizontal axis and up as the vertical axis. |
| `/fcp system delete <name>` | Delete the system and its save file. |
| `/fcp system list` | List all systems, origins (center floating-point coordinates), axes, and curve counts. |
| `/fcp system origin <name> <position>` | Re-set the origin, likewise snapped to the block center. |
| `/fcp system axis <name> <x-dir> <y-dir>` | Set the horizontal and vertical axis directions, one of `east / west / north / south / up / down`; the two axes must not be collinear. |

## Curve Management

| Command | Description |
| --- | --- |
| `/fcp curve add <system> <curve name> <expression>` | Add a curve; the expression is syntax-validated first. |
| `/fcp curve remove <system> <curve name>` | Remove the specified curve. |
| `/fcp curve list <system>` | List all curves in the system and their expressions. |

## Drawing Curves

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

## Undo / Redo

| Command | Description |
| --- | --- |
| `/fcp undo` | Undo the most recent draw, restoring each block to its previous state; prompts if there is nothing to undo. |
| `/fcp redo` | Redo the most recently undone draw; prompts if there is nothing to redo. |

- History is isolated **per actor**: each real player owns an undo/redo stack pair that does not affect others; non-player sources such as the console and command blocks share a single fixed record.
- History is kept in **server-session memory only** and is not persisted to the save; it clears after a server restart, while placed blocks and saved systems stay intact.
- One draw is one history entry; a new draw clears that actor's redo stack, so redo can only restore what that actor undid after the previous draw.
- Each actor's history stack keeps at most 64 entries; older entries are dropped when the limit is exceeded.

## Expression Syntax

- Operators: `+ - * / ^`, parentheses, unary minus.
- Variable: `x`; constants: `pi`, `e`.
- Functions: `sin cos tan asin acos atan sqrt abs exp ln log min max` (`ln` is natural logarithm, `log` is base-10 logarithm).
- Names (system name, curve name) allow only lowercase letters, digits and underscores, length 1–32.

## Server Test Commands (single-player OP environment)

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

### Symmetry and Reciprocal Function Check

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
