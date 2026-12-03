package ru.visual.client.util;

import java.util.ArrayDeque;

/** Счётчик кликов в секунду. Клики ловятся прямо из обработчика мыши (MouseHandlerMixin), а не раз в тик. */
public final class Cps {
    private static final int MAX_CLICKS = 1024;
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();

    private Cps() {}

    public static synchronized void click(int button) {
        long now = System.nanoTime();
        if (button == 0) {
            if (LEFT.size() >= MAX_CLICKS) LEFT.pollFirst();
            LEFT.addLast(now);
            count(LEFT); // старые клики выбрасываем сразу: если HUD с CPS выключен, очередь иначе росла бы всю игру
        } else if (button == 1) {
            if (RIGHT.size() >= MAX_CLICKS) RIGHT.pollFirst();
            RIGHT.addLast(now);
            count(RIGHT);
        }
    }

    private static int count(ArrayDeque<Long> q) {
        long now = System.nanoTime();
        while (!q.isEmpty() && now - q.peekFirst() >= 1_000_000_000L) q.pollFirst();
        return q.size();
    }

    public static synchronized void reset() {
        LEFT.clear();
        RIGHT.clear();
    }

    public static synchronized int left() {
        return count(LEFT);
    }

    public static synchronized int right() {
        return count(RIGHT);
    }
}
