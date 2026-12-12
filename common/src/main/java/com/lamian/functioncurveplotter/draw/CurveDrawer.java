package com.lamian.functioncurveplotter.draw;

import com.lamian.functioncurveplotter.coord.CoordinateSystem;
import com.lamian.functioncurveplotter.coord.Curve;
import com.lamian.functioncurveplotter.history.BlockChange;
import com.lamian.functioncurveplotter.math.Domain;
import com.lamian.functioncurveplotter.math.ExpressionParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 依据坐标系与曲线定义，在世界中逐点放置方块绘制函数曲线。
 *
 * <p>坐标换算：世界坐标 = 原点中心浮点 + round(x)·横轴向量 + round(y)·纵轴向量，
 * 其中 y = f(x)。默认只替换空气方块，不破坏已有方块；越界点跳过。
 *
 * <p>绘制前先按曲线预扫描：某条曲线在任一采样点得到 {@code NaN}、无穷大或求值异常，
 * 整条曲线跳过并记入报告，其余曲线照常绘制。
 */
public final class CurveDrawer {

    /** 单条曲线在报告中最多列出的坏点数量。 */
    private static final int MAX_BAD_POINTS = 10;

    private CurveDrawer() {
    }

    /**
     * 绘制结果。
     *
     * @param placed   实际放置的方块数量
     * @param problems 被跳过的曲线及其原因（含坏点位置）
     * @param changes  本次放置产生的方块变更记录，供撤销 / 重做使用
     */
    public record DrawResult(int placed, List<String> problems, List<BlockChange> changes) {
    }

    /**
     * 绘制指定曲线集合。
     *
     * @param level   目标世界
     * @param system  坐标系
     * @param targets 待绘制的曲线（为坐标系内曲线的子集）
     * @param domain  布尔定义域
     * @param step    采样步长（必须 &gt; 0）
     * @param state   用于绘制的方块状态
     */
    public static DrawResult draw(ServerLevel level, CoordinateSystem system, List<Curve> targets,
                                  Domain domain, double step, BlockState state) {
        List<String> problems = new ArrayList<>();
        Map<BlockPos, BlockChange> changeMap = new LinkedHashMap<>();
        int placed = 0;
        double ox = system.getOriginX();
        double oy = system.getOriginY();
        double oz = system.getOriginZ();
        Direction ax = system.getAxisX();
        Direction ay = system.getAxisY();

        for (Curve curve : targets) {
            ExpressionParser.Eval eval;
            try {
                eval = ExpressionParser.compile(curve.getExpression());
            } catch (IllegalArgumentException e) {
                problems.add("曲线 " + curve.getName() + " 表达式非法：" + e.getMessage());
                continue;
            }

            List<Double> xs = domain.samples(step);

            // 预扫描：收集坏点；存在坏点则整条曲线跳过
            List<Double> badPoints = new ArrayList<>();
            for (double x : xs) {
                double y;
                try {
                    y = eval.eval(x);
                } catch (ArithmeticException | IllegalArgumentException e) {
                    badPoints.add(x);
                    continue;
                }
                if (Double.isNaN(y) || Double.isInfinite(y)) {
                    badPoints.add(x);
                }
            }
            if (!badPoints.isEmpty()) {
                problems.add("曲线 " + curve.getName() + " 在下列位置结果为无穷或非数，已整条跳过："
                        + formatBadPoints(badPoints));
                continue;
            }

            // 预扫描通过，正式落块
            for (double x : xs) {
                double y = eval.eval(x);
                int ix = (int) Math.round(x);
                int iy = (int) Math.round(y);
                double wx = ox + ix * ax.getStepX() + iy * ay.getStepX();
                double wy = oy + ix * ax.getStepY() + iy * ay.getStepY();
                double wz = oz + ix * ax.getStepZ() + iy * ay.getStepZ();
                BlockPos pos = BlockPos.containing(wx, wy, wz);

                if (!level.isInWorldBounds(pos)) {
                    continue;
                }
                BlockState existing = level.getBlockState(pos);
                if (!existing.isAir()) {
                    continue;
                }
                if (level.setBlock(pos, state, 3)) {
                    placed++;
                    if (!existing.equals(state)) {
                        changeMap.put(pos, new BlockChange(pos, existing, state));
                    }
                }
            }
        }
        return new DrawResult(placed, problems, new ArrayList<>(changeMap.values()));
    }

    private static String formatBadPoints(List<Double> badPoints) {
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(badPoints.size(), MAX_BAD_POINTS);
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("x=").append(badPoints.get(i));
        }
        if (badPoints.size() > MAX_BAD_POINTS) {
            sb.append(" 等 ").append(badPoints.size()).append(" 处");
        }
        return sb.toString();
    }
}
