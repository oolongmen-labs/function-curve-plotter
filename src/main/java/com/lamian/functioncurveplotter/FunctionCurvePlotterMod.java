package com.lamian.functioncurveplotter;

import com.lamian.functioncurveplotter.command.FcpCommands;
import com.lamian.functioncurveplotter.store.CoordinateSystemStore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FunctionCurvePlotterMod implements ModInitializer {
	public static final String MOD_ID = "function_curve_plotter";

	// 坐标系存档目录（相对世界存档根目录）。
	private static final String SAVE_DIR = "data/function_curve_plotter";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Function Curve Plotter 已加载");

		// 命令注册：/fcp 坐标系 / 曲线 / 绘制。
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
				FcpCommands.register(dispatcher, context));

		// 服务器启动后从存档加载坐标系，停止前写回磁盘。
		ServerLifecycleEvents.SERVER_STARTED.register(server ->
				CoordinateSystemStore.INSTANCE.load(
						server.getWorldPath(LevelResource.ROOT).resolve(SAVE_DIR)));
		ServerLifecycleEvents.SERVER_STOPPING.register(server ->
				CoordinateSystemStore.INSTANCE.saveAll());
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
