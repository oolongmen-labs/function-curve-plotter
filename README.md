# Function Curve Plotter

在 Minecraft 中输入数学函数，用方块绘制 2D / 3D 函数曲线、图像。支持自定义定义域、缩放、方块类型、预览与撤销。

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
| `/fcp system create <名称> <坐标>` | 创建坐标系，原点取命令执行时解析后的绝对坐标（支持 `~ ~ ~` 相对坐标）。默认横轴 east、纵轴 up。 |
| `/fcp system delete <名称>` | 删除坐标系及其存档文件。 |
| `/fcp system list` | 列出全部坐标系、原点、两轴与曲线数量。 |
| `/fcp system origin <名称> <坐标>` | 重新设置坐标系原点（绝对坐标）。 |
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

- **定义域**：写作括号包裹、逗号分隔的约束式，例如 `(x>=1,x<=10,x!=2)`。上下界必须在约束内给出；步长仍为独立参数，必须大于 0。
- **比较符**：`>=` `<=` `>` `<` `==` `!=`。`>=/>` 合成下界，`<=/<` 合成上界，`!=` 排除指定点，`==` 只绘制等值点。
- **坏点预校验**：正式落块前先按曲线逐点预扫描。某条曲线在任一采样点得到无穷大（如除零、`tan(90°)`）或非数 `NaN`（如 `sqrt(-1)`、`asin(2)`、`ln(-1)`），整条曲线跳过并在聊天栏报告出错的 `x` 位置；其余曲线照常绘制。
- 坐标换算：世界坐标 = 原点 + round(x)·横轴向量 + round(y)·纵轴向量，其中 `y = f(x)`。
- 默认只替换空气方块，不破坏已有方块；超出世界边界的点自动跳过。

### 表达式语法

- 运算：`+ - * / ^`，括号，一元负号。
- 变量：`x`；常量：`pi`、`e`。
- 函数：`sin cos tan asin acos atan sqrt abs exp ln log min max`（`ln` 为自然对数，`log` 为常用对数）。
- 名称（坐标系名、曲线名）只允许小写字母、数字、下划线，长度 1–32。

### 服务端测试命令（单世界 OP 环境）

按玩家操作链路顺序执行：

```mcfunction
# 1. 在脚下创建坐标系 my，原点为执行者当前位置
/fcp system create my ~ ~ ~

# 2. 指定横轴 east、纵轴 up
/fcp system axis my east up

# 3. 添加抛物线 y = x^2
/fcp curve add my parabola x^2

# 4. 添加正弦曲线 y = sin(x)
/fcp curve add my sine sin(x)

# 5. 查看坐标系内曲线
/fcp curve list my

# 6. 单独绘制抛物线：定义域 [-10, 10]，步长 1，白色羊毛
/fcp draw my parabola (x>=-10,x<=10) 1 white_wool

# 7. 绘制坐标系内全部曲线，步长 1，石头
/fcp draw my (x>=-10,x<=10) 1 stone

# 8. 查看全部坐标系
/fcp system list

# 9. 删除正弦曲线
/fcp curve remove my sine

# 10. 删除整个坐标系
/fcp system delete my
```

#### 坏点校验示例

```mcfunction
# 添加反比例函数 y = 1/x
/fcp curve add my reciprocal 1/x

# 约束包含 0：x=0 处为无穷，该曲线会被整条跳过并报告 x=0
/fcp draw my reciprocal (x>=-5,x<=5) 1 stone

# 用 != 排除 0 后即可正常绘制两侧分支
/fcp draw my reciprocal (x>=-5,x<=5,x!=0) 1 stone
```

## 许可证

MIT License，详见 [LICENSE](LICENSE)。

## 更新记录

### 约束式定义域与坏点预校验

- 新增 `math/Domain`：解析 `(x>=a,x<=b,x!=c)` 形式的约束式定义域，支持 `>= <= > < == !=`，合成区间、排除点与等值点并生成采样序列。
- 改造 `CurveDrawer`：绘制前按曲线预扫描，`NaN` / 无穷大 / 求值异常的曲线整条跳过并记录坏点，好曲线照常落块；结果包含放置数量与问题报告。
- 改造 `/fcp draw` 命令：定义域由独立的「起点、终点」改为括号包裹的约束式，命令格式为 `/fcp draw <坐标系> [曲线名] (<约束>) <步长> <方块>`。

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
