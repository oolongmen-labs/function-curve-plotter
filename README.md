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

## 许可证

MIT License，详见 [LICENSE](LICENSE)。

## 更新记录

### 1.0.0（初始化）

- 基于 Fabric 官方 1.20.1 模板搭建 Gradle + Loom 工程骨架。
- 配置 `gradle.properties`：Minecraft 1.20.1、Loader 0.20.1、Loom 1.19-SNAPSHOT、Fabric API 0.92.13+1.20.1。
- 新增主入口类 `FunctionCurvePlotterMod`（实现 `ModInitializer`）与 mod 元数据 `fabric.mod.json`。
- 加入 Gradle Wrapper、`.gitignore`、`.gitattributes` 与 GitHub Actions 构建工作流。
- 修正 `fabric.mod.json`：补全 `fabricloader` / `minecraft` / `java` 依赖版本约束，版本号改用 `${version}` 占位由 Gradle 注入。
