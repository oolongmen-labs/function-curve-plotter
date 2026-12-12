package com.lamian.functioncurveplotter.command;

import com.lamian.functioncurveplotter.coord.CoordinateSystem;
import com.lamian.functioncurveplotter.coord.Curve;
import com.lamian.functioncurveplotter.draw.CurveDrawer;
import com.lamian.functioncurveplotter.history.EditRecord;
import com.lamian.functioncurveplotter.history.UndoRedoManager;
import com.lamian.functioncurveplotter.math.Domain;
import com.lamian.functioncurveplotter.math.ExpressionParser;
import com.lamian.functioncurveplotter.store.CoordinateSystemStore;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 注册 {@code /fcp} 命令树：坐标系管理、曲线管理与曲线绘制。
 * 本批功能全部为服务端命令，不包含客户端界面。
 */
public final class FcpCommands {

    private static final int PERMISSION_LEVEL = 2;

    private FcpCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        var allDraw = Commands.argument("domain", StringArgumentType.string())
                .then(Commands.argument("step", DoubleArgumentType.doubleArg())
                        .then(Commands.argument("block", BlockStateArgument.block(context))
                                .executes(ctx -> drawSystem(ctx, false))));
        var singleDraw = Commands.argument("curveName", StringArgumentType.word())
                .then(Commands.argument("domain", StringArgumentType.string())
                        .then(Commands.argument("step", DoubleArgumentType.doubleArg())
                                .then(Commands.argument("block", BlockStateArgument.block(context))
                                        .executes(ctx -> drawSystem(ctx, true)))));

        dispatcher.register(Commands.literal("fcp")
                .then(Commands.literal("system")
                        .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .executes(FcpCommands::systemCreate))))
                        .then(Commands.literal("delete")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(FcpCommands::systemDelete)))
                        .then(Commands.literal("list")
                                .executes(FcpCommands::systemList))
                        .then(Commands.literal("origin")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .executes(FcpCommands::systemSetOrigin))))
                        .then(Commands.literal("axis")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("xDir", StringArgumentType.word())
                                                .then(Commands.argument("yDir", StringArgumentType.word())
                                                        .executes(FcpCommands::systemSetAxis))))))
                .then(Commands.literal("curve")
                        .then(Commands.literal("add")
                                .then(Commands.argument("system", StringArgumentType.word())
                                        .then(Commands.argument("curveName", StringArgumentType.word())
                                                .then(Commands.argument("expression", StringArgumentType.greedyString())
                                                        .executes(FcpCommands::curveAdd)))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("system", StringArgumentType.word())
                                        .then(Commands.argument("curveName", StringArgumentType.word())
                                                .executes(FcpCommands::curveRemove))))
                        .then(Commands.literal("list")
                                .then(Commands.argument("system", StringArgumentType.word())
                                        .executes(FcpCommands::curveList))))
                .then(Commands.literal("draw")
                        .then(Commands.argument("system", StringArgumentType.word())
                                .then(allDraw)
                                .then(singleDraw)))
                .then(Commands.literal("undo").executes(FcpCommands::undoCommand))
                .then(Commands.literal("redo").executes(FcpCommands::redoCommand)));
    }

    // ---- 坐标系 ----

    private static int systemCreate(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "name");
        CoordinateSystemStore store = CoordinateSystemStore.INSTANCE;
        if (!CoordinateSystem.isValidName(name)) {
            source.sendFailure(Component.literal("名称只能包含小写字母、数字、下划线，长度 1-32"));
            return 0;
        }
        if (store.exists(name)) {
            source.sendFailure(Component.literal("坐标系已存在：" + name));
            return 0;
        }
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        // 方块格点校准到方块中心：各分量 +0.5。
        double ox = pos.getX() + 0.5;
        double oy = pos.getY() + 0.5;
        double oz = pos.getZ() + 0.5;
        CoordinateSystem system = new CoordinateSystem(name, ox, oy, oz, Direction.EAST, Direction.UP);
        store.add(system);
        source.sendSuccess(() -> Component.literal("已创建坐标系 " + name + "，原点位于方块中心 "
                + fmt(ox) + " " + fmt(oy) + " " + fmt(oz)), false);
        return 1;
    }

    private static int systemDelete(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "name");
        CoordinateSystem removed = CoordinateSystemStore.INSTANCE.remove(name);
        if (removed == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + name));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已删除坐标系 " + name), false);
        return 1;
    }

    private static int systemList(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        Collection<CoordinateSystem> all = CoordinateSystemStore.INSTANCE.all();
        if (all.isEmpty()) {
            source.sendSuccess(() -> Component.literal("当前没有函数坐标系"), false);
            return 1;
        }
        StringBuilder sb = new StringBuilder("函数坐标系（").append(all.size()).append("）：");
        for (CoordinateSystem system : all) {
            sb.append("\n- ").append(system.getName())
                    .append(" 原点 ").append(fmt(system.getOriginX())).append(' ')
                    .append(fmt(system.getOriginY())).append(' ').append(fmt(system.getOriginZ()))
                    .append(" 轴 ").append(system.getAxisX().getName())
                    .append(" / ").append(system.getAxisY().getName())
                    .append(" 曲线 ").append(system.getCurves().size());
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    private static int systemSetOrigin(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "name");
        CoordinateSystem system = CoordinateSystemStore.INSTANCE.get(name);
        if (system == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + name));
            return 0;
        }
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
        double ox = pos.getX() + 0.5;
        double oy = pos.getY() + 0.5;
        double oz = pos.getZ() + 0.5;
        system.setOrigin(ox, oy, oz);
        CoordinateSystemStore.INSTANCE.persist(system);
        source.sendSuccess(() -> Component.literal("坐标系 " + name + " 原点已设为方块中心 "
                + fmt(ox) + " " + fmt(oy) + " " + fmt(oz)), false);
        return 1;
    }

    private static int systemSetAxis(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "name");
        CoordinateSystem system = CoordinateSystemStore.INSTANCE.get(name);
        if (system == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + name));
            return 0;
        }
        Direction axisX = CoordinateSystem.parseDirection(StringArgumentType.getString(ctx, "xDir"));
        Direction axisY = CoordinateSystem.parseDirection(StringArgumentType.getString(ctx, "yDir"));
        if (axisX == null || axisY == null) {
            source.sendFailure(Component.literal("方向必须是 east/west/north/south/up/down 之一"));
            return 0;
        }
        if (!CoordinateSystem.areValidAxes(axisX, axisY)) {
            source.sendFailure(Component.literal("两轴不能共线（不能位于同一根轴上）"));
            return 0;
        }
        system.setAxes(axisX, axisY);
        CoordinateSystemStore.INSTANCE.persist(system);
        source.sendSuccess(() -> Component.literal("坐标系 " + name + " 轴已设为 " + axisX.getName() + " / " + axisY.getName()), false);
        return 1;
    }

    // ---- 曲线 ----

    private static int curveAdd(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String systemName = StringArgumentType.getString(ctx, "system");
        CoordinateSystem system = CoordinateSystemStore.INSTANCE.get(systemName);
        if (system == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + systemName));
            return 0;
        }
        String curveName = StringArgumentType.getString(ctx, "curveName");
        if (!CoordinateSystem.isValidName(curveName)) {
            source.sendFailure(Component.literal("曲线名称只能包含小写字母、数字、下划线，长度 1-32"));
            return 0;
        }
        if (system.hasCurve(curveName)) {
            source.sendFailure(Component.literal("曲线已存在：" + curveName));
            return 0;
        }
        String expression = StringArgumentType.getString(ctx, "expression");
        try {
            ExpressionParser.compile(expression);
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("表达式非法：" + e.getMessage()));
            return 0;
        }
        system.addCurve(new Curve(curveName, expression));
        CoordinateSystemStore.INSTANCE.persist(system);
        source.sendSuccess(() -> Component.literal("已在坐标系 " + systemName + " 添加曲线 " + curveName), false);
        return 1;
    }

    private static int curveRemove(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String systemName = StringArgumentType.getString(ctx, "system");
        CoordinateSystem system = CoordinateSystemStore.INSTANCE.get(systemName);
        if (system == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + systemName));
            return 0;
        }
        String curveName = StringArgumentType.getString(ctx, "curveName");
        if (!system.removeCurve(curveName)) {
            source.sendFailure(Component.literal("曲线不存在：" + curveName));
            return 0;
        }
        CoordinateSystemStore.INSTANCE.persist(system);
        source.sendSuccess(() -> Component.literal("已从坐标系 " + systemName + " 删除曲线 " + curveName), false);
        return 1;
    }

    private static int curveList(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        String systemName = StringArgumentType.getString(ctx, "system");
        CoordinateSystem system = CoordinateSystemStore.INSTANCE.get(systemName);
        if (system == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + systemName));
            return 0;
        }
        List<Curve> curves = system.getCurves();
        if (curves.isEmpty()) {
            source.sendSuccess(() -> Component.literal("坐标系 " + systemName + " 中没有曲线"), false);
            return 1;
        }
        StringBuilder sb = new StringBuilder("坐标系 ").append(systemName).append(" 的曲线：");
        for (Curve c : curves) {
            sb.append("\n- ").append(c.getName()).append("：").append(c.getExpression());
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    // ---- 绘制 ----

    private static int drawSystem(CommandContext<CommandSourceStack> ctx, boolean singleCurve) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        String systemName = StringArgumentType.getString(ctx, "system");
        CoordinateSystem system = CoordinateSystemStore.INSTANCE.get(systemName);
        if (system == null) {
            source.sendFailure(Component.literal("坐标系不存在：" + systemName));
            return 0;
        }

        List<Curve> targets;
        if (singleCurve) {
            String curveName = StringArgumentType.getString(ctx, "curveName");
            Curve curve = system.findCurve(curveName);
            if (curve == null) {
                source.sendFailure(Component.literal("曲线不存在：" + curveName));
                return 0;
            }
            targets = new ArrayList<>();
            targets.add(curve);
        } else {
            targets = new ArrayList<>(system.getCurves());
            if (targets.isEmpty()) {
                source.sendFailure(Component.literal("坐标系 " + systemName + " 中没有可绘制的曲线"));
                return 0;
            }
        }

        Domain domain;
        try {
            domain = Domain.parse(StringArgumentType.getString(ctx, "domain"));
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("定义域非法：" + e.getMessage()));
            return 0;
        }

        double step = DoubleArgumentType.getDouble(ctx, "step");
        if (step <= 0) {
            source.sendFailure(Component.literal("步长必须大于 0"));
            return 0;
        }

        BlockInput blockInput = BlockStateArgument.getBlock(ctx, "block");
        BlockState state = blockInput.getState();
        ServerLevel level = source.getLevel();

        CurveDrawer.DrawResult result = CurveDrawer.draw(level, system, targets, domain, step, state);
        if (!result.changes().isEmpty()) {
            UndoRedoManager.INSTANCE.push(sourceKey(source), new EditRecord(system.getName(), result.changes()));
        }
        source.sendSuccess(() -> Component.literal("绘制完成，共放置 " + result.placed() + " 个方块"), false);
        for (String problem : result.problems()) {
            source.sendFailure(Component.literal(problem));
        }
        return 1;
    }

    private static int undoCommand(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        EditRecord record = UndoRedoManager.INSTANCE.undo(sourceKey(source), level);
        if (record == null) {
            source.sendFailure(Component.literal("没有可撤销的操作"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已撤销最近一次绘制" + formatLabel(record)
                + "，共 " + record.size() + " 个方块"), false);
        return 1;
    }

    private static int redoCommand(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!source.hasPermission(PERMISSION_LEVEL)) {
            source.sendFailure(Component.literal("权限不足"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        EditRecord record = UndoRedoManager.INSTANCE.redo(sourceKey(source), level);
        if (record == null) {
            source.sendFailure(Component.literal("没有可重做的操作"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已重做最近撤销的绘制" + formatLabel(record)
                + "，共 " + record.size() + " 个方块"), false);
        return 1;
    }

    /**
     * 解析历史隔离键：真人玩家取 UUID；控制台、命令方块等无玩家实体的来源归 {@link UndoRedoManager#CONSOLE_KEY}。
     */
    private static String sourceKey(CommandSourceStack source) {
        if (source.getEntity() instanceof Player player) {
            return player.getUUID().toString();
        }
        return UndoRedoManager.CONSOLE_KEY;
    }

    private static String formatLabel(EditRecord record) {
        String label = record.label();
        if (label == null || label.isEmpty()) {
            return "";
        }
        return "（" + label + "）";
    }

    private static String fmt(double v) {
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
