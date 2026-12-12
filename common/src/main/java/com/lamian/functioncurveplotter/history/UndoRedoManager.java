package com.lamian.functioncurveplotter.history;

import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 撤销 / 重做历史栈管理器（服务端全局单例，会话级，重启清空）。
 *
 * <p>新操作压入撤销栈并清空重做栈；撤销时把记录移入重做栈，重做时移回撤销栈。
 * 栈深上限 {@link #MAX_DEPTH}，超出丢弃最旧记录，避免内存膨胀。
 */
public final class UndoRedoManager {

    /** 撤销 / 重做栈最大保留记录数。 */
    private static final int MAX_DEPTH = 64;

    public static final UndoRedoManager INSTANCE = new UndoRedoManager();

    private final Deque<EditRecord> undoStack = new ArrayDeque<>();
    private final Deque<EditRecord> redoStack = new ArrayDeque<>();

    private UndoRedoManager() {
    }

    /** 记录一次新的绘制操作；同时清空重做栈。 */
    public void push(EditRecord record) {
        if (record == null || record.size() == 0) {
            return;
        }
        undoStack.push(record);
        if (undoStack.size() > MAX_DEPTH) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /**
     * 撤销最近一次绘制。
     *
     * @return 被撤销的记录；撤销栈为空时返回 {@code null}
     */
    public EditRecord undo(ServerLevel level) {
        if (undoStack.isEmpty()) {
            return null;
        }
        EditRecord record = undoStack.pop();
        record.undo(level);
        redoStack.push(record);
        return record;
    }

    /**
     * 重做最近撤销的绘制。
     *
     * @return 被重做的记录；重做栈为空时返回 {@code null}
     */
    public EditRecord redo(ServerLevel level) {
        if (redoStack.isEmpty()) {
            return null;
        }
        EditRecord record = redoStack.pop();
        record.redo(level);
        undoStack.push(record);
        return record;
    }
}
