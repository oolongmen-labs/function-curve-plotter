package com.lamian.functioncurveplotter.math;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 一个不依赖外部库的小型数学表达式解析器（递归下降）。
 *
 * <p>支持：
 * <ul>
 *   <li>四则运算 + - * / 与幂运算 ^（右结合）</li>
 *   <li>括号、一元负号</li>
 *   <li>变量 x</li>
 *   <li>常量 pi、e</li>
 *   <li>函数：sin cos tan asin acos atan sqrt abs exp ln log min max</li>
 * </ul>
 * 表达式在绘制前先 {@link #compile(String)} 编译一次，之后可对不同的 x 反复求值。
 */
public final class ExpressionParser {

    private ExpressionParser() {
    }

    /** 可对给定变量 x 求值的编译结果。 */
    public interface Eval {
        double eval(double x);
    }

    private enum TokenType {
        NUM, ID, OP, COMMA, LPAREN, RPAREN
    }

    private record Token(TokenType type, String text, double num) {
        static Token num(double v) {
            return new Token(TokenType.NUM, null, v);
        }

        static Token id(String s) {
            return new Token(TokenType.ID, s, 0);
        }

        static Token op(String s) {
            return new Token(TokenType.OP, s, 0);
        }
    }

    /** 编译表达式；语法非法时抛出 {@link IllegalArgumentException}。 */
    public static Eval compile(String expression) {
        List<Token> tokens = tokenize(expression);
        Parser parser = new Parser(tokens);
        Eval eval = parser.parseExpr();
        if (parser.pos != tokens.size()) {
            throw new IllegalArgumentException("表达式存在无法解析的剩余内容");
        }
        return eval;
    }

    /** 编译并在给定 x 上求值的便捷方法。 */
    public static double evaluate(String expression, double x) {
        return compile(expression).eval(x);
    }

    private static List<Token> tokenize(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("表达式为空");
        }
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int n = expression.length();
        while (i < n) {
            char c = expression.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (Character.isDigit(c) || c == '.') {
                int start = i;
                boolean dot = false;
                while (i < n && (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) {
                    if (expression.charAt(i) == '.') {
                        if (dot) {
                            throw new IllegalArgumentException("数字格式错误：" + expression.substring(start, i + 1));
                        }
                        dot = true;
                    }
                    i++;
                }
                double v;
                try {
                    v = Double.parseDouble(expression.substring(start, i));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("数字格式错误：" + expression.substring(start, i));
                }
                tokens.add(Token.num(v));
            } else if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < n && (Character.isLetterOrDigit(expression.charAt(i)) || expression.charAt(i) == '_')) {
                    i++;
                }
                tokens.add(Token.id(expression.substring(start, i)));
            } else if (c == ',') {
                tokens.add(new Token(TokenType.COMMA, ",", 0));
                i++;
            } else if (c == '(') {
                tokens.add(new Token(TokenType.LPAREN, "(", 0));
                i++;
            } else if (c == ')') {
                tokens.add(new Token(TokenType.RPAREN, ")", 0));
                i++;
            } else if ("+-*/^".indexOf(c) >= 0) {
                tokens.add(Token.op(String.valueOf(c)));
                i++;
            } else {
                throw new IllegalArgumentException("无法识别的字符：'" + c + "'");
            }
        }
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("表达式为空");
        }
        return tokens;
    }

    private static final class Parser {
        private final List<Token> tokens;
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

        private Eval parseExpr() {
            Eval left = parseTerm();
            while (peek() != null && peek().type() == TokenType.OP
                    && (peek().text().equals("+") || peek().text().equals("-"))) {
                String op = next().text();
                Eval right = parseTerm();
                Eval finalLeft = left;
                left = op.equals("+") ? (x -> finalLeft.eval(x) + right.eval(x))
                        : (x -> finalLeft.eval(x) - right.eval(x));
            }
            return left;
        }

        private Eval parseTerm() {
            Eval left = parseFactor();
            while (peek() != null && peek().type() == TokenType.OP
                    && (peek().text().equals("*") || peek().text().equals("/"))) {
                String op = next().text();
                Eval right = parseFactor();
                Eval finalLeft = left;
                left = op.equals("*") ? (x -> finalLeft.eval(x) * right.eval(x))
                        : (x -> finalLeft.eval(x) / right.eval(x));
            }
            return left;
        }

        private Eval parseFactor() {
            Eval base = parseUnary();
            if (peek() != null && peek().type() == TokenType.OP && peek().text().equals("^")) {
                next();
                Eval exponent = parseFactor(); // 右结合
                return x -> Math.pow(base.eval(x), exponent.eval(x));
            }
            return base;
        }

        private Eval parseUnary() {
            if (peek() != null && peek().type() == TokenType.OP && peek().text().equals("-")) {
                next();
                Eval operand = parseUnary();
                return x -> -operand.eval(x);
            }
            return parsePrimary();
        }

        private Eval parsePrimary() {
            Token t = peek();
            if (t == null) {
                throw new IllegalArgumentException("表达式不完整");
            }
            if (t.type() == TokenType.NUM) {
                next();
                double v = t.num();
                return x -> v;
            }
            if (t.type() == TokenType.LPAREN) {
                next();
                Eval inner = parseExpr();
                if (peek() == null || peek().type() != TokenType.RPAREN) {
                    throw new IllegalArgumentException("缺少右括号");
                }
                next();
                return inner;
            }
            if (t.type() == TokenType.ID) {
                next();
                String name = t.text().toLowerCase(Locale.ROOT);
                if (name.equals("x")) {
                    return x -> x;
                }
                if (name.equals("pi")) {
                    return x -> Math.PI;
                }
                if (name.equals("e")) {
                    return x -> Math.E;
                }
                // 函数调用
                if (peek() == null || peek().type() != TokenType.LPAREN) {
                    throw new IllegalArgumentException("未知标识符：" + t.text());
                }
                next(); // (
                Eval arg = parseExpr();
                List<Eval> extra = new ArrayList<>();
                while (peek() != null && peek().type() == TokenType.COMMA) {
                    next();
                    extra.add(parseExpr());
                }
                if (peek() == null || peek().type() != TokenType.RPAREN) {
                    throw new IllegalArgumentException("缺少右括号");
                }
                next();
                return applyFunction(name, arg, extra);
            }
            throw new IllegalArgumentException("表达式语法错误");
        }

        private Eval applyFunction(String name, Eval arg, List<Eval> extra) {
            return switch (name) {
                case "sin" -> x -> Math.sin(arg.eval(x));
                case "cos" -> x -> Math.cos(arg.eval(x));
                case "tan" -> x -> Math.tan(arg.eval(x));
                case "asin" -> x -> Math.asin(arg.eval(x));
                case "acos" -> x -> Math.acos(arg.eval(x));
                case "atan" -> x -> Math.atan(arg.eval(x));
                case "sqrt" -> x -> Math.sqrt(arg.eval(x));
                case "abs" -> x -> Math.abs(arg.eval(x));
                case "exp" -> x -> Math.exp(arg.eval(x));
                case "ln" -> x -> Math.log(arg.eval(x));
                case "log" -> x -> Math.log10(arg.eval(x));
                case "min" -> {
                    requireTwo(name, extra);
                    yield x -> Math.min(arg.eval(x), extra.get(0).eval(x));
                }
                case "max" -> {
                    requireTwo(name, extra);
                    yield x -> Math.max(arg.eval(x), extra.get(0).eval(x));
                }
                default -> throw new IllegalArgumentException("未知函数：" + name);
            };
        }

        private void requireTwo(String name, List<Eval> extra) {
            if (extra.size() != 1) {
                throw new IllegalArgumentException(name + " 需要两个参数");
            }
        }
    }
}
