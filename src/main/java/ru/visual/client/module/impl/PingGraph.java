package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.visual.client.module.Config;
import ru.visual.client.module.HudModule;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;
import ru.visual.client.util.PlayerUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * График пинг за последнее время: столбцы от зелёного (низкий пинг) к красному (высокий).
 * Собственная функция: пинг и TPS уже показывает Server Info, но график нагляднее показывает
 * всплески и стабильность связи.
 */
public class PingGraph extends HudModule implements Config.DefaultOn {
    private final BoolSetting showPing = add(new BoolSetting("Пинг", "График пинг.", true));
    private final NumSetting samples = add(new NumSetting("Точек", "Сколько точек на графике.", 60, 10, 200, 5));
    private final NumSetting interval = add(new NumSetting("Интервал", "Интервал между точками (мс).", 500, 100, 2000, 100));

    private final List<Integer> history = new ArrayList<>();
    private long next;

    public PingGraph() {
        super("PingGraph", "График пинг за последнее время: столбцы от зелёного к красному.");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.getCurrentServer() == null) return;
        long now = System.currentTimeMillis();
        if (now < next) return;
        next = now + interval.asInt();
        history.add(PlayerUtil.ping(mc));
        int cap = samples.asInt();
        while (history.size() > cap) history.remove(0);
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        history.clear();
        next = 0;
    }

    private static int color(int p) {
        return p <= 100 ? 0xFF6EE06E : p <= 200 ? 0xFFE0C04A : 0xFFE05A5A;
    }

    @Override protected int layoutWidth() { return 140; }
    @Override protected int layoutHeight() { return 44; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (!showPing.get() || mc.options.hideGui) return;
        boolean editor = mc.screen instanceof ru.visual.client.gui.HudEditorScreen;
        if (history.isEmpty() && !editor) return;
        int y = left(22), x = 4 + ox();
        int n = history.size(), cur = n == 0 ? 0 : history.get(n - 1);
        Draw.panel(g, x, y, x + 140, y + 44, Draw.bg());
        Draw.text(g, editor && n == 0 ? Lang.t("Ожидание данных") : Lang.t("Пинг: ") + cur + Lang.t(" мс"), x + 6, y + 5, color(cur));
        int max = 100;
        for (int p : history) max = Math.max(max, p);
        // Chronological order, evenly resampled to fit, including the most recent sample.
        int bars = Math.min(n, 128);
        for (int i = 0; i < bars; i++) {
            int sample = bars == 1 ? n - 1 : i * (n - 1) / (bars - 1);
            int p = history.get(sample);
            int h = Math.max(1, (int) (22.0 * p / max));
            Draw.rect(g, x + 6 + i, y + 38 - h, x + 7 + i, y + 39, color(p));
        }
        bounds(x, y, x + 140, y + 44);
    }
}
