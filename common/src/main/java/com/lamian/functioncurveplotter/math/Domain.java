package com.lamian.functioncurveplotter.math;

import java.util.ArrayList;
import java.util.List;

/**
 * 布尔组合定义域。
 *
 * <p>整体用一对括号包裹，内部支持括号分组、逻辑与 {@code &&}、逻辑或 {@code ||}，
 * 优先级遵循 C++ 惯例：{@code &&} 高于 {@code ||}。每个由 {@code &&} 连接的部分合成一个区间，
 * 多个 {@code ||} 部分取区间并集。
 *
 * <p>叶子约束形如 {@code x OP c}，比较符支持 {@code >= <= > < == !=}。
 * 示例：
 * <ul>
 *   <li>{@code (x>=-5 && x<=5 && x!=0)}</li>
 *   <li>{@code ((x>=0 && x<=5) || (x<=-5 && x>=-10))}</li>
 * </ul>
 */
public final class Domain {

    private static final double EPS = 1e-9;

    private final List<Clause> clauses;

    private Domain(List<Clause> clauses) {
        this.clauses = clauses;
    }

    /** 解析布尔定义域；语法非法时抛出 {@link IllegalArgumentException}。 */
    public static Domain parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("定义域为空，应为 (x>=a && x<=b) 的形式");
        }
        String s = raw.trim();
        if (!s.startsWith("(") || !s.endsWith(")")) {
            throw new IllegalArgumentException("定义域必须用括号包裹，如 (x>=1 && x<=10)");
        }
        Parser parser = new Parser(tokenize(s));
        List<Clause> clauses = parser.parseEntry();
        clauses.addAll(parser.extra);
        if (parser.pos != parser.tokens.size()) {
            throw new IllegalArgumentException("定义域存在无法解析的剩余内容");
        }
        if (clauses.isEmpty()) {
            throw new IllegalArgumentException("定义域没有可用约束");
        }
        return new Domain(clauses);
    }

    /** 判断给定 x 是否落在定义域内（属于任一区间并集）。 */
    public boolean contains(double x) {
        for (Clause c : clauses) {
            if (c.contains(x)) {
                return true;
            }
        }
        return false;
    }

    /** 按步长生成全部采样点（区间并集，已去重）。 */
    public List<Double> samples(double step) {
        List<Double> out = new ArrayList<>();
        for (Clause c : clauses) {
            for (double x : c.samples(step)) {
                boolean dup = false;
                for (double existing : out) {
                    if (Math.abs(existing - x) <= EPS) {
                        dup = true;
                        break;
                    }
                }
                if (!dup) {
                    out.add(x);
                }
            }
        }
        return out;
    }

    // ---- 单个 AND 子句（一个区间） ----

    private static final class Clause {
        private Double low;
        private boolean lowInclusive = true;
        private Double high;
        private boolean highInclusive = true;
        private final List<Double> excluded = new ArrayList<>();
        private final List<Double> required = new ArrayList<>();

        private void add(String op, double value) {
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

        /** 把另一个 AND 区间的约束并入本区间（边界取更紧的一侧）。 */
        private void absorb(Clause o) {
            excluded.addAll(o.excluded);
            required.addAll(o.required);
            if (o.low != null) {
                if (low == null) {
                    low = o.low;
                    lowInclusive = o.lowInclusive;
                } else if (o.low > low + EPS) {
                    low = o.low;
                    lowInclusive = o.lowInclusive;
                } else if (Math.abs(o.low - low) <= EPS) {
                    lowInclusive = lowInclusive && o.lowInclusive;
                }
            }
            if (o.high != null) {
                if (high == null) {
                    high = o.high;
                    highInclusive = o.highInclusive;
                } else if (o.high < high - EPS) {
                    high = o.high;
                    highInclusive = o.highInclusive;
                } else if (Math.abs(o.high - high) <= EPS) {
                    highInclusive = highInclusive && o.highInclusive;
                }
            }
        }

        private void validate() {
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
        }

        private boolean contains(double x) {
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

        private List<Double> samples(double step) {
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
                boolean skipped = false;
                for (double e : this.excluded) {
                    if (Math.abs(x - e) <= EPS) {
                        skipped = true;
                        break;
                    }
                }
                if (!skipped) {
                    out.add(x);
                }
            }
            return out;
        }
    }

    // ---- 词法与语法分析 ----

    private enum TokType {
        NUM, ID, OP, AND, OR, LPAREN, RPAREN
    }

    private record Token(TokType type, String text, double num) {
        static Token num(double v) {
            return new Token(TokType.NUM, null, v);
        }

        static Token op(String s) {
            return new Token(TokType.OP, s, 0);
        }
    }

    private static List<Token> tokenize(String expression) {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int n = expression.length();
        while (i < n) {
            char c = expression.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (expression.startsWith("||", i)) {
                tokens.add(new Token(TokType.OR, "||", 0));
                i += 2;
            } else if (expression.startsWith("&&", i)) {
                tokens.add(new Token(TokType.AND, "&&", 0));
                i += 2;
            } else if (expression.startsWith(">=", i) || expression.startsWith("<=", i)
                    || expression.startsWith("==", i) || expression.startsWith("!=", i)) {
                tokens.add(Token.op(expression.substring(i, i + 2)));
                i += 2;
            } else if (c == '>' || c == '<') {
                tokens.add(Token.op(String.valueOf(c)));
                i++;
            } else if (c == '(') {
                tokens.add(new Token(TokType.LPAREN, "(", 0));
                i++;
            } else if (c == ')') {
                tokens.add(new Token(TokType.RPAREN, ")", 0));
                i++;
            } else if (c == 'x' || c == 'X') {
                tokens.add(new Token(TokType.ID, "x", 0));
                i++;
            } else if (Character.isDigit(c) || c == '.' || (c == '-' && i + 1 < n && Character.isDigit(expression.charAt(i + 1)))) {
                int start = i;
                if (c == '-') {
                    i++;
                }
                while (i < n && (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) {
                    i++;
                }
                double v;
                try {
                    v = Double.parseDouble(expression.substring(start, i));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("数字格式错误：" + expression.substring(start, i));
                }
                tokens.add(Token.num(v));
            } else {
                throw new IllegalArgumentException("无法识别的字符：'" + c + "'");
            }
        }
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("定义域为空");
        }
        return tokens;
    }

    private static final class Parser {
        private final List<Token> tokens;
        private final List<Clause> extra = new ArrayList<>();
        private int pos;

        private Parser(List<Token> tokens) {
            this.tokens = tokens;
        }

        private Token peek() {
            return pos < tokens.size() ? tokens.get(pos) : null;
        }

        private Token next() {
            return tokens.get(pos++);
        }

        /** 解析 OR 层：返回本层包含的全部 AND 区间。 */
        private List<Clause> parseEntry() {
            List<Clause> out = new ArrayList<>();
            out.add(parseAnd());
            while (peek() != null && peek().type() == TokType.OR) {
                next();
                out.add(parseAnd());
            }
            return out;
        }

        private Clause parseAnd() {
            Clause clause = new Clause();
            parsePrimary(clause);
            while (peek() != null && peek().type() == TokType.AND) {
                next();
                parsePrimary(clause);
            }
            clause.validate();
            return clause;
        }

        private void parsePrimary(Clause clause) {
            Token t = peek();
            if (t == null) {
                throw new IllegalArgumentException("定义域表达式不完整");
            }
            if (t.type() == TokType.LPAREN) {
                next();
                List<Clause> inner = parseEntry();
                if (peek() == null || peek().type() != TokType.RPAREN) {
                    throw new IllegalArgumentException("缺少右括号");
                }
                next();
                if (!inner.isEmpty()) {
                    clause.absorb(inner.get(0));
                    for (int k = 1; k < inner.size(); k++) {
                        extra.add(inner.get(k));
                    }
                }
            } else {
                parseComparison(clause);
            }
        }

        private void parseComparison(Clause clause) {
            Token id = peek();
            if (id == null || id.type() != TokType.ID) {
                throw new IllegalArgumentException("约束左侧必须是变量 x");
            }
            next();
            Token op = peek();
            if (op == null || op.type() != TokType.OP) {
                throw new IllegalArgumentException("约束缺少比较符（>= <= > < == !=）");
            }
            next();
            Token num = peek();
            if (num == null || num.type() != TokType.NUM) {
                throw new IllegalArgumentException("约束右侧不是有效数字");
            }
            next();
            clause.add(op.text(), num.num());
        }
    }
}
