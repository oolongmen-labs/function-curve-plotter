package com.lamian.functioncurveplotter.coord;

import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 一个函数坐标系。
 *
 * <p>坐标系由原点（世界中心浮点坐标）、横轴方向、纵轴方向与若干曲线组成。
 * 函数中的 x 沿横轴方向映射，y = f(x) 沿纵轴方向映射。原点以方块中心为基准存储，
 * 即方块格点坐标各分量加 0.5。
 */
public class CoordinateSystem {
    private final String name;
    private double originX;
    private double originY;
    private double originZ;
    private Direction axisX;
    private Direction axisY;
    private final List<Curve> curves = new ArrayList<>();

    public CoordinateSystem(String name, double originX, double originY, double originZ,
                            Direction axisX, Direction axisY) {
        this.name = name;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.axisX = axisX;
        this.axisY = axisY;
    }

    public String getName() {
        return name;
    }

    public double getOriginX() {
        return originX;
    }

    public double getOriginY() {
        return originY;
    }

    public double getOriginZ() {
        return originZ;
    }

    public void setOrigin(double originX, double originY, double originZ) {
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    public Direction getAxisX() {
        return axisX;
    }

    public Direction getAxisY() {
        return axisY;
    }

    public void setAxes(Direction axisX, Direction axisY) {
        this.axisX = axisX;
        this.axisY = axisY;
    }

    public List<Curve> getCurves() {
        return Collections.unmodifiableList(curves);
    }

    public Curve findCurve(String curveName) {
        for (Curve c : curves) {
            if (c.getName().equals(curveName)) {
                return c;
            }
        }
        return null;
    }

    public boolean hasCurve(String curveName) {
        return findCurve(curveName) != null;
    }

    public void addCurve(Curve curve) {
        curves.add(curve);
    }

    public boolean removeCurve(String curveName) {
        return curves.removeIf(c -> c.getName().equals(curveName));
    }

    /** 校验两个方向是否可作为两轴：均不为空且不共线（不在同一根轴上）。 */
    public static boolean areValidAxes(Direction axisX, Direction axisY) {
        return axisX != null && axisY != null && axisX.getAxis() != axisY.getAxis();
    }

    /** 校验坐标系 / 曲线名称是否合法：小写字母、数字、下划线。 */
    public static boolean isValidName(String name) {
        if (name == null || name.isEmpty() || name.length() > 32) {
            return false;
        }
        return name.matches("[a-z0-9_]+");
    }

    /** 解析方向名；非法返回 null。 */
    public static Direction parseDirection(String name) {
        if (name == null) {
            return null;
        }
        return Direction.byName(name.toLowerCase(Locale.ROOT));
    }
}
