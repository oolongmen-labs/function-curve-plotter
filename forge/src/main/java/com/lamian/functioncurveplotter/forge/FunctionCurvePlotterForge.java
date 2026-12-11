package com.lamian.functioncurveplotter.forge;

import com.lamian.functioncurveplotter.FunctionCurvePlotterMod;
import dev.architectury.platform.forge.EventBuses;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(FunctionCurvePlotterMod.MOD_ID)
public class FunctionCurvePlotterForge {
	public FunctionCurvePlotterForge() {
		// 把 mod 事件总线交给 Architectury，使其在正确的时机注册内容
		EventBuses.registerModEventBus(FunctionCurvePlotterMod.MOD_ID,
				FMLJavaModLoadingContext.get().getModEventBus());
		FunctionCurvePlotterMod.init();
	}
}
