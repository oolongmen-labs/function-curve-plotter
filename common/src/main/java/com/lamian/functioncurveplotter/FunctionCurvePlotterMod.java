package com.lamian.functioncurveplotter;

import com.lamian.functioncurveplotter.command.FcpCommands;
import com.lamian.functioncurveplotter.store.CoordinateSystemStore;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FunctionCurvePlotterMod {
	public static final String MOD_ID = "function_curve_plotter";

	// 坐标系存档目录（相对世界存档根目录）。
	private static final String SAVE_DIR = "data/function_curve_plotter";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/**
	 * 公共初始化入口，由 Fabric / Forge 平台薄壳在各自加载阶段调用。
	 * 命令注册与生命周期事件通过 Architectury 事件总线绑定，common 层不引用任何 loader 专有类。
	 */
	public static void init() {
		LOGGER.info("Function Curve Plotter 已加载");

		// 命令注册：/fcp 坐标系 / 曲线 / 绘制。
		CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) ->
				FcpCommands.register(dispatcher, registry));

		// 服务器启动后从存档加载坐标系，停止前写回磁盘。
		LifecycleEvent.SERVER_STARTED.register(server ->
				CoordinateSystemStore.INSTANCE.load(
						server.getWorldPath(LevelResource.ROOT).resolve(SAVE_DIR)));
		LifecycleEvent.SERVER_STOPPING.register(server ->
				CoordinateSystemStore.INSTANCE.saveAll());
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
