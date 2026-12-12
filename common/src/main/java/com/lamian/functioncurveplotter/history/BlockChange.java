package com.lamian.functioncurveplotter.history;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 单个方块在一次绘制中的状态变更：旧方块状态与新方块状态。
 *
 * <p>记录只保存在内存中，随服务端会话结束清空，不写入存档。
 */
public record BlockChange(BlockPos pos, BlockState oldState, BlockState newState) {

    /** 恢复为旧方块状态（撤销时调用）。 */
    public void restore(ServerLevel level) {
        level.setBlock(pos, oldState, 3);
    }

    /** 应用为新方块状态（重做时调用）。 */
    public void apply(ServerLevel level) {
        level.setBlock(pos, newState, 3);
    }
}
