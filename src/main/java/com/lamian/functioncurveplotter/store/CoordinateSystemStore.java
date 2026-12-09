package com.lamian.functioncurveplotter.store;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.lamian.functioncurveplotter.coord.CoordinateSystem;
import com.lamian.functioncurveplotter.coord.Curve;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 坐标系注册表：内存中持有当前世界的全部坐标系，并将每个坐标系持久化为
 * 存档目录下的一个 JSON 文件：{@code data/function_curve_plotter/<name>.json}。
 */
public class CoordinateSystemStore {

    private static final Logger LOGGER = LoggerFactory.getLogger("function_curve_plotter");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** 全局单例，命令与生命周期事件共用。 */
    public static final CoordinateSystemStore INSTANCE = new CoordinateSystemStore();

    private final Map<String, CoordinateSystem> systems = new LinkedHashMap<>();
    private Path directory;

    private CoordinateSystemStore() {
    }

    /** 从指定存档目录加载全部坐标系。 */
    public void load(Path dir) {
        this.directory = dir;
        systems.clear();
        try {
            Files.createDirectories(dir);
            List<Path> files = new ArrayList<>();
            Files.list(dir).filter(p -> p.getFileName().toString().endsWith(".json")).forEach(files::add);
            for (Path file : files) {
                try {
                    String json = Files.readString(file);
                    SystemDto dto = GSON.fromJson(json, SystemDto.class);
                    if (dto == null || dto.name == null) {
                        LOGGER.warn("跳过无效的坐标系文件：{}", file);
                        continue;
                    }
                    CoordinateSystem system = toDomain(dto);
                    systems.put(system.getName(), system);
                } catch (IOException | JsonSyntaxException e) {
                    LOGGER.warn("读取坐标系文件失败：{}", file, e);
                }
            }
            LOGGER.info("已加载 {} 个函数坐标系", systems.size());
        } catch (IOException e) {
            LOGGER.warn("创建坐标系存档目录失败：{}", dir, e);
        }
    }

    /** 将当前全部坐标系写回磁盘。 */
    public void saveAll() {
        if (directory == null) {
            return;
        }
        for (CoordinateSystem system : systems.values()) {
            persist(system);
        }
    }

    public CoordinateSystem get(String name) {
        return systems.get(name);
    }

    public boolean exists(String name) {
        return systems.containsKey(name);
    }

    public Collection<CoordinateSystem> all() {
        return systems.values();
    }

    public void add(CoordinateSystem system) {
        systems.put(system.getName(), system);
        persist(system);
    }

    /** 删除坐标系并删除其存档文件，返回被删除的坐标系（不存在则返回 null）。 */
    public CoordinateSystem remove(String name) {
        CoordinateSystem removed = systems.remove(name);
        if (removed != null && directory != null) {
            try {
                Files.deleteIfExists(fileName(name));
            } catch (IOException e) {
                LOGGER.warn("删除坐标系存档文件失败：{}", name, e);
            }
        }
        return removed;
    }

    /** 把单个坐标系写入磁盘。 */
    public void persist(CoordinateSystem system) {
        if (directory == null) {
            return;
        }
        try {
            Files.createDirectories(directory);
            Files.writeString(fileName(system.getName()), GSON.toJson(toDto(system)));
        } catch (IOException e) {
            LOGGER.warn("写入坐标系存档失败：{}", system.getName(), e);
        }
    }

    private Path fileName(String name) {
        return directory.resolve(name + ".json");
    }

    // ---- DTO 映射（避免直接依赖 BlockPos / Direction 的 Gson 序列化行为） ----

    private static SystemDto toDto(CoordinateSystem system) {
        SystemDto dto = new SystemDto();
        dto.name = system.getName();
        dto.origin = new OriginDto(system.getOrigin().getX(), system.getOrigin().getY(), system.getOrigin().getZ());
        dto.axisX = system.getAxisX().getName();
        dto.axisY = system.getAxisY().getName();
        dto.curves = new ArrayList<>();
        for (Curve c : system.getCurves()) {
            dto.curves.add(new CurveDto(c.getName(), c.getExpression()));
        }
        return dto;
    }

    private static CoordinateSystem toDomain(SystemDto dto) {
        Direction axisX = CoordinateSystem.parseDirection(dto.axisX);
        Direction axisY = CoordinateSystem.parseDirection(dto.axisY);
        if (axisX == null) {
            axisX = Direction.EAST;
        }
        if (axisY == null) {
            axisY = Direction.UP;
        }
        OriginDto o = dto.origin != null ? dto.origin : new OriginDto(0, 0, 0);
        BlockPos origin = new BlockPos(o.x, o.y, o.z);
        CoordinateSystem system = new CoordinateSystem(dto.name, origin, axisX, axisY);
        if (dto.curves != null) {
            for (CurveDto c : dto.curves) {
                if (c != null && c.name != null && c.expression != null) {
                    system.addCurve(new Curve(c.name, c.expression));
                }
            }
        }
        return system;
    }

    private static final class SystemDto {
        String name;
        OriginDto origin;
        String axisX;
        String axisY;
        List<CurveDto> curves;
    }

    private static final class OriginDto {
        int x;
        int y;
        int z;

        OriginDto() {
        }

        OriginDto(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final class CurveDto {
        String name;
        String expression;

        CurveDto() {
        }

        CurveDto(String name, String expression) {
            this.name = name;
            this.expression = expression;
        }
    }
}
