package com.lamian.functioncurveplotter.history;

import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * 一次绘制操作产生的整批方块变更，作为撤销 / 重做的最小单位。
 *
 * @param label   操作标签（坐标系 / 曲线名等，仅用于反馈展示）
 * @param changes 本次变更的单格记录集合
 */
public final class EditRecord {

    private final String label;
    private final List<BlockChange> changes;

    public EditRecord(String label, List<BlockChange> changes) {
        this.label = label;
        this.changes = new ArrayList<>(changes);
    }

    /** 撤销本次记录：逐格恢复为旧方块状态。 */
    public void undo(ServerLevel level) {
        for (BlockChange change : changes) {
            change.restore(level);
        }
    }

    /** 重做本次记录：逐格应用为新方块状态。 */
    public void redo(ServerLevel level) {
        for (BlockChange change : changes) {
            change.apply(level);
        }
    }

    public int size() {
        return changes.size();
    }

    public String label() {
        return label;
    }
}
