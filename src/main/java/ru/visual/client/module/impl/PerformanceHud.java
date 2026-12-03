package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.visual.client.module.HudModule;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;

import java.util.Arrays;

/** Bounded frame-time history. P95 is a frame-time percentile, not a fabricated network metric. */
public class PerformanceHud extends HudModule {
    private final double[] times = new double[120];
    private int size, index;
    private long last, refresh;
    private double average, p95;

    public PerformanceHud() {
        super("PerformanceHUD", "Время кадра и P95 за последние 120 кадров. Помогает отличить просадки FPS от сетевой задержки.");
    }

    @Override protected int layoutWidth() { return 152; }
    @Override protected int layoutHeight() { return 46; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        long now = System.nanoTime();
        double ms = (now - last) / 1_000_000.0;
        if (last != 0 && ms > 0 && ms < 500 && mc.screen == null) {
            times[index] = ms;
            index = (index + 1) % times.length;
            size = Math.min(times.length, size + 1);
        }
        last = now;
        if (now >= refresh && size > 0) {
            refresh = now + 500_000_000L;
            double[] sorted = Arrays.copyOf(times, size);
            Arrays.sort(sorted);
            average = Arrays.stream(sorted).average().orElse(0);
            p95 = sorted[Math.max(0, (int) Math.ceil(size * 0.95) - 1)];
        }
        int y = left(22), x = 4 + ox();
        Draw.panel(g, x, y, x + 152, y + 46, Draw.bg());
        Draw.text(g, Lang.f("%d FPS · кадр %.1f мс", mc.getFps(), average), x + 6, y + 5, Draw.WHITE);
        Draw.text(g, Lang.f("P95: %.1f мс", p95), x + 6, y + 16, p95 > 33.3 ? 0xFFFFB968 : Draw.GRAY);
        int count = Math.min(size, 70);
        for (int i = 0; i < count; i++) {
            double value = times[(index - count + i + times.length) % times.length];
            int h = (int) Math.clamp(value / 3, 1, 12);
            Draw.rect(g, x + 6 + i * 2, y + 41 - h, x + 7 + i * 2, y + 41, value > 33.3 ? 0xFFFFB968 : Draw.accent());
        }
    }

    @Override protected void onDisable() { last = refresh = 0; size = index = 0; average = p95 = 0; }

    @Override public void onWorldChange(Minecraft mc) { last = refresh = 0; size = index = 0; average = p95 = 0; }
}
