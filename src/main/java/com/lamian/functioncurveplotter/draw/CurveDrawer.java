package com.lamian.functioncurveplotter.draw;

import com.lamian.functioncurveplotter.coord.CoordinateSystem;
import com.lamian.functioncurveplotter.coord.Curve;
import com.lamian.functioncurveplotter.math.ExpressionParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 依据坐标系与曲线定义，在世界中逐点放置方块绘制函数曲线。
 *
 * <p>坐标换算：世界坐标 = 原点 + round(x)·横轴向量 + round(y)·纵轴向量，
 * 其中 y = f(x)。默认只替换空气方块，不破坏已有方块；越界点跳过。
 */
public final class CurveDrawer {

    private CurveDrawer() {
    }

    /**
     * 绘制指定曲线集合。
     *
     * @param level    目标世界
     * @param system   坐标系
     * @param targets  待绘制的曲线（为坐标系内曲线的子集）
     * @param from     定义域起点（含）
     * @param to       定义域终点（含）
     * @param step     采样步长（必须 > 0）
     * @param state    用于绘制的方块状态
     * @return 实际放置的方块数量
     */
    public static int draw(ServerLevel level, CoordinateSystem system, List<Curve> targets,
                           double from, double to, double step, BlockState state) {
        if (step <= 0) {
            return 0;
        }
        BlockPos origin = system.getOrigin();
        Direction ax = system.getAxisX();
        Direction ay = system.getAxisY();
        int placed = 0;

        for (Curve curve : targets) {
            ExpressionParser.Eval eval;
            try {
                eval = ExpressionParser.compile(curve.getExpression());
            } catch (IllegalArgumentException e) {
                // 表达式非法的曲线跳过，其余曲线继续绘制
                continue;
            }

            for (double x = from; x <= to + 1e-9; x += step) {
                double y;
                try {
                    y = eval.eval(x);
                } catch (ArithmeticException | IllegalArgumentException e) {
                    continue;
                }
                if (Double.isNaN(y) || Double.isInfinite(y)) {
                    continue;
                }

                int ix = (int) Math.round(x);
                int iy = (int) Math.round(y);
                int wx = origin.getX() + ix * ax.getStepX() + iy * ay.getStepX();
                int wy = origin.getY() + ix * ax.getStepY() + iy * ay.getStepY();
                int wz = origin.getZ() + ix * ax.getStepZ() + iy * ay.getStepZ();
                BlockPos pos = new BlockPos(wx, wy, wz);

                if (!level.isInWorldBounds(pos)) {
                    continue;
                }
                BlockState existing = level.getBlockState(pos);
                if (!existing.isAir()) {
                    continue;
                }
                if (level.setBlock(pos, state, 3)) {
                    placed++;
                }
            }
        }
        return placed;
    }
}
