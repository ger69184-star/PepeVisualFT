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
        if (mc.player == null) return;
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

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (!showPing.get() || history.isEmpty() || mc.options.hideGui) return;
        int n = history.size();
        int pw = 140, ph = 42;
        int x = 4 + ox(), y = left(22);
        Draw.panel(g, x, y, x + pw, y + ph, Draw.bg());

        int max = 100;
        for (int p : history) max = Math.max(max, p);
        // не больше столбцов, чем ширина панели (иначе при большом числе точек столбцы уйдут за рамку)
        int maxBars = pw - 2;
        int step = Math.max(1, n / maxBars);
        int count = 0;
        for (int i = n - 1; i >= 0 && count < maxBars; i -= step, count++) {
            int p = history.get(i);
            int h = (int) Math.max(1, (double) ph * p / max);
            Draw.rect(g, x + 1 + count, y + ph - h, x + 2 + count, y + ph - 1, color(p));
        }
        int cur = history.get(n - 1);
        Draw.text(g, Lang.t("Пинг: ") + cur + Lang.t(" мс"), x + 4, y + ph + 3, color(cur));
        bounds(x, y, x + pw, y + ph + 12);
    }
}
