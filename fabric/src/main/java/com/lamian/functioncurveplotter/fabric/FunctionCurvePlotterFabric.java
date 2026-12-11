package com.lamian.functioncurveplotter.fabric;

import com.lamian.functioncurveplotter.FunctionCurvePlotterMod;
import net.fabricmc.api.ModInitializer;

public class FunctionCurvePlotterFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		FunctionCurvePlotterMod.init();
	}
}
