package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.AbstractOption;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Undo/redo for one open screen. Quick changes of the same option (dragging, typing) merge into one
 * step.
 */
@ApiStatus.Internal
public final class EditSession {
    private static final long MERGE_NANOS = 900_000_000L;
    private static final int MAX_STEPS = 200;

    private record Change(AbstractOption<?, ?> option, Object before, Object after) {
    }

    private static final class Step {
        final List<Change> changes = new ArrayList<>();
        long time = System.nanoTime();
    }

    private final Deque<Step> undo = new ArrayDeque<>();
    private final Deque<Step> redo = new ArrayDeque<>();
    private Step batch;
    private boolean replaying;
    private boolean sealed = true;

    public void record(AbstractOption<?, ?> option, Object before, Object after) {
        if (replaying) return;
        redo.clear();
        if (batch != null) {
            add(batch, option, before, after);
            return;
        }
        Step last = undo.peek();
        long now = System.nanoTime();
        if (!sealed && last != null && last.changes.size() == 1 && last.changes.getFirst().option() == option
                && now - last.time < MERGE_NANOS) {
            add(last, option, before, after);
            last.time = now;
            if (Objects.equals(last.changes.getFirst().before(), last.changes.getFirst().after())) undo.pop();
            return;
        }
        Step step = new Step();
        add(step, option, before, after);
        push(step);
        sealed = false;
    }

    public void batch(Runnable edits) {
        if (batch != null) {
            edits.run();
            return;
        }
        batch = new Step();
        try {
            edits.run();
        } finally {
            Step done = batch;
            batch = null;
            done.changes.removeIf(change -> Objects.equals(change.before(), change.after()));
            if (!done.changes.isEmpty()) push(done);
            sealed = true;
        }
    }

    public void seal() {
        sealed = true;
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    public boolean canRedo() {
        return !redo.isEmpty();
    }

    public List<AbstractOption<?, ?>> undo() {
        return move(undo, redo, true);
    }

    public List<AbstractOption<?, ?>> redo() {
        return move(redo, undo, false);
    }

    public void clear() {
        undo.clear();
        redo.clear();
        sealed = true;
    }

    private List<AbstractOption<?, ?>> move(Deque<Step> from, Deque<Step> to, boolean back) {
        Step step = from.poll();
        if (step == null) return List.of();
        List<AbstractOption<?, ?>> touched = new ArrayList<>();
        replaying = true;
        try {
            List<Change> changes = new ArrayList<>(step.changes);
            if (back) changes = changes.reversed();
            for (Change change : changes) {
                change.option().restorePending(back ? change.before() : change.after());
                touched.add(change.option());
            }
        } finally {
            replaying = false;
        }
        to.push(step);
        sealed = true;
        return touched;
    }

    private void push(Step step) {
        undo.push(step);
        while (undo.size() > MAX_STEPS) undo.removeLast();
    }

    private static void add(Step step, AbstractOption<?, ?> option, Object before, Object after) {
        for (int i = 0; i < step.changes.size(); i++) {
            Change change = step.changes.get(i);
            if (change.option() == option) {
                step.changes.set(i, new Change(option, change.before(), after));
                return;
            }
        }
        step.changes.add(new Change(option, before, after));
    }
}
