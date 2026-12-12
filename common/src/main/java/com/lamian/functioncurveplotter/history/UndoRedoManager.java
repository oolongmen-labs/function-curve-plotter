package com.lamian.functioncurveplotter.history;

import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 撤销 / 重做历史栈管理器（服务端会话级，重启清空）。
 *
 * <p>历史记录按执行身份隔离：每个真人玩家以 UUID 为键各持一对栈；控制台、命令方块等
 * 无玩家实体的来源共用 {@link #CONSOLE_KEY} 键。新操作压入本人撤销栈并清空本人重做栈；
 * 撤销时把记录移入本人重做栈，重做时移回本人撤销栈。
 *
 * <p>每个键独立保留 {@link #MAX_DEPTH} 条记录，超出丢弃最旧记录，避免内存膨胀。
 */
public final class UndoRedoManager {

    /** 控制台 / 命令方块等非玩家来源使用的固定键。 */
    public static final String CONSOLE_KEY = "console";

    /** 撤销 / 重做栈每个键最大保留记录数。 */
    private static final int MAX_DEPTH = 64;

    public static final UndoRedoManager INSTANCE = new UndoRedoManager();

    private final Map<String, UndoState> states = new ConcurrentHashMap<>();

    private UndoRedoManager() {
    }

    private UndoState state(String key) {
        return states.computeIfAbsent(key, k -> new UndoState());
    }

    /** 记录一次新的绘制操作；同时清空该身份的重做栈。 */
    public void push(String key, EditRecord record) {
        if (key == null || record == null || record.size() == 0) {
            return;
        }
        state(key).push(record);
    }

    public boolean canUndo(String key) {
        UndoState s = states.get(key);
        return s != null && s.canUndo();
    }

    public boolean canRedo(String key) {
        UndoState s = states.get(key);
        return s != null && s.canRedo();
    }

    /**
     * 撤销指定身份最近一次绘制。
     *
     * @return 被撤销的记录；撤销栈为空时返回 {@code null}
     */
    public EditRecord undo(String key, ServerLevel level) {
        UndoState s = states.get(key);
        if (s == null) {
            return null;
        }
        return s.undo(level);
    }

    /**
     * 重做指定身份最近撤销的绘制。
     *
     * @return 被重做的记录；重做栈为空时返回 {@code null}
     */
    public EditRecord redo(String key, ServerLevel level) {
        UndoState s = states.get(key);
        if (s == null) {
            return null;
        }
        return s.redo(level);
    }

    /** 单个身份的一对撤销 / 重做栈。 */
    private static final class UndoState {
        private final Deque<EditRecord> undoStack = new ArrayDeque<>();
        private final Deque<EditRecord> redoStack = new ArrayDeque<>();

        private void push(EditRecord record) {
            undoStack.push(record);
            if (undoStack.size() > MAX_DEPTH) {
                undoStack.removeLast();
            }
            redoStack.clear();
        }

        private boolean canUndo() {
            return !undoStack.isEmpty();
        }

        private boolean canRedo() {
            return !redoStack.isEmpty();
        }

        private EditRecord undo(ServerLevel level) {
            if (undoStack.isEmpty()) {
                return null;
            }
            EditRecord record = undoStack.pop();
            record.undo(level);
            redoStack.push(record);
            return record;
        }

        private EditRecord redo(ServerLevel level) {
            if (redoStack.isEmpty()) {
                return null;
            }
            EditRecord record = redoStack.pop();
            record.redo(level);
            undoStack.push(record);
            return record;
        }
    }
}
