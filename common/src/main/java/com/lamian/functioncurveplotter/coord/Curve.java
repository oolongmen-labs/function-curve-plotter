package com.lamian.functioncurveplotter.coord;

/**
 * 一条显式曲线 y = f(x)。曲线只保存名称与表达式文本，
 * 定义域、步长、方块类型等绘制参数由绘制命令临时指定，不写入曲线定义。
 */
public class Curve {
    private String name;
    private String expression;

    public Curve(String name, String expression) {
        this.name = name;
        this.expression = expression;
    }

    public String getName() {
        return name;
    }

    public String getExpression() {
        return expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }
}
