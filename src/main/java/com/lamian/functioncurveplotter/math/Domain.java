package com.lamian.functioncurveplotter.math;

import java.util.ArrayList;
import java.util.List;

/**
 * 约束式定义域。
 *
 * <p>语法形如 {@code (x>=1,x<=10,x!=2)}：外层一对括号，内部用逗号分隔若干关于 x 的约束条件。
 * 支持比较符 {@code >= <= > < == !=}：
 * <ul>
 *   <li>{@code >= / >} 合成下界（{@code >=} 含边界，{@code >} 不含）</li>
 *   <li>{@code <= / <} 合成上界（{@code <=} 含边界，{@code <} 不含）</li>
 *   <li>{@code !=} 加入排除点集合</li>
 *   <li>{@code ==} 加入等值点集合（存在等值约束时只绘制这些点）</li>
 * </ul>
 * 除等值约束场景外，必须同时给出下界与上界。
 */
public final class Domain {

    private static final double EPS = 1e-9;

    private final Double low;
    private final boolean lowInclusive;
    private final Double high;
    private final boolean highInclusive;
    private final List<Double> excluded;
    private final List<Double> required;

    private Domain(Double low, boolean lowInclusive, Double high, boolean highInclusive,
                   List<Double> excluded, List<Double> required) {
        this.low = low;
        this.lowInclusive = lowInclusive;
        this.high = high;
        this.highInclusive = highInclusive;
        this.excluded = excluded;
        this.required = required;
    }

    /**
     * 解析约束式定义域；语法非法时抛出 {@link IllegalArgumentException}。
     *
     * @param raw 原始字符串，例如 {@code (x>=a,x<=b)}
     */
    public static Domain parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("定义域为空，应为 (x>=a,x<=b) 的形式");
        }
        String s = raw.trim();
        if (!s.startsWith("(") || !s.endsWith(")")) {
            throw new IllegalArgumentException("定义域必须用括号包裹，如 (x>=1,x<=10)");
        }
        String inner = s.substring(1, s.length() - 1).trim();
        if (inner.isEmpty()) {
            throw new IllegalArgumentException("定义域括号内没有约束条件");
        }

        Double low = null;
        boolean lowInclusive = true;
        Double high = null;
        boolean highInclusive = true;
        List<Double> excluded = new ArrayList<>();
        List<Double> required = new ArrayList<>();

        String[] parts = inner.split(",");
        for (String part : parts) {
            String cond = part.trim();
            if (cond.isEmpty()) {
                throw new IllegalArgumentException("存在空的约束条件（检查多余的逗号）");
            }
            String[] tri = splitCondition(cond);
            String left = tri[0];
            String op = tri[1];
            String right = tri[2];
            if (!left.equalsIgnoreCase("x")) {
                throw new IllegalArgumentException("约束左侧必须是变量 x：" + cond);
            }
            double value;
            try {
                value = Double.parseDouble(right);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("约束右侧不是有效数字：" + right);
            }
            switch (op) {
                case ">=" -> {
                    if (low == null || value > low) {
                        low = value;
                    }
                    lowInclusive = true;
                }
                case ">" -> {
                    if (low == null || value > low) {
                        low = value;
                    }
                    lowInclusive = false;
                }
                case "<=" -> {
                    if (high == null || value < high) {
                        high = value;
                    }
                    highInclusive = true;
                }
                case "<" -> {
                    if (high == null || value < high) {
                        high = value;
                    }
                    highInclusive = false;
                }
                case "!=" -> excluded.add(value);
                case "==" -> required.add(value);
                default -> throw new IllegalArgumentException("不支持的比较符：" + op);
            }
        }

        if (required.isEmpty()) {
            if (low == null) {
                throw new IllegalArgumentException("缺少下界约束（如 x>=1）");
            }
            if (high == null) {
                throw new IllegalArgumentException("缺少上界约束（如 x<=10）");
            }
            if (low - high > EPS) {
                throw new IllegalArgumentException("下界不能大于上界");
            }
        }

        return new Domain(low, lowInclusive, high, highInclusive, excluded, required);
    }

    /** 把单条条件拆成 [左操作数, 比较符, 右操作数]。 */
    private static String[] splitCondition(String cond) {
        String[] ops = {">=", "<=", "!=", "==", ">", "<"};
        for (String op : ops) {
            int idx = cond.indexOf(op);
            if (idx >= 0) {
                String left = cond.substring(0, idx).trim();
                String right = cond.substring(idx + op.length()).trim();
                return new String[]{left, op, right};
            }
        }
        throw new IllegalArgumentException("约束缺少比较符（>= <= > < == !=）：" + cond);
    }

    /** 判断给定 x 是否满足本定义域约束（不含步长采样逻辑）。 */
    public boolean contains(double x) {
        if (low != null) {
            if (x < low - EPS) {
                return false;
            }
            if (!lowInclusive && Math.abs(x - low) <= EPS) {
                return false;
            }
        }
        if (high != null) {
            if (x > high + EPS) {
                return false;
            }
            if (!highInclusive && Math.abs(x - high) <= EPS) {
                return false;
            }
        }
        for (double e : excluded) {
            if (Math.abs(x - e) <= EPS) {
                return false;
            }
        }
        return true;
    }

    /**
     * 按步长生成采样点。
     *
     * @param step 采样步长（必须 &gt; 0）
     */
    public List<Double> samples(double step) {
        List<Double> out = new ArrayList<>();
        if (!required.isEmpty()) {
            for (double r : required) {
                if (contains(r)) {
                    out.add(r);
                }
            }
            return out;
        }
        int count = (int) Math.round((high - low) / step);
        for (int i = 0; i <= count; i++) {
            double x = low + i * step;
            if (!lowInclusive && Math.abs(x - low) <= EPS) {
                continue;
            }
            if (!highInclusive && Math.abs(x - high) <= EPS) {
                continue;
            }
            if (isExcluded(x)) {
                continue;
            }
            out.add(x);
        }
        return out;
    }

    private boolean isExcluded(double x) {
        for (double e : excluded) {
            if (Math.abs(x - e) <= EPS) {
                return true;
            }
        }
        return false;
    }
}
