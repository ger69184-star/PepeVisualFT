package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.visual.client.module.Config;
import ru.visual.client.module.HudModule;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Фаза суток и отсчёт до рассвета/заката. Собственная функция: полезно для ферм и планирования -
 * показывает, сколько осталось до смены дня/ночи (в ванильной игре нет такого счётчика).
 */
public class DayPhase extends HudModule implements Config.DefaultOn {
    private final BoolSetting phase = add(new BoolSetting("Фаза", "День/ночь.", true));
    private final BoolSetting countdown = add(new BoolSetting("Отсчёт", "Сколько осталось до смены дня/ночи.", true));

    public DayPhase() {
        super("DayPhase", "Фаза суток и отсчёт до рассвета/заката.");
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.level == null || mc.options.hideGui) return;
        long t = mc.level.getDayTime() % 24000;
        boolean day = t < 12000;
        long leftTicks = (day ? 12000 : 24000) - t;
        long sec = leftTicks / 20;

        List<String> lines = new ArrayList<>();
        if (phase.get()) lines.add(Lang.t("Сутки: ") + (day ? Lang.t("День") : Lang.t("Ночь")));
        if (countdown.get()) {
            lines.add(String.format(Locale.ROOT, Lang.t("До %s: %d:%02d"),
                    day ? Lang.t("заката") : Lang.t("рассвета"), sec / 60, sec % 60));
        }
        if (lines.isEmpty()) return;

        int y = left(22);
        int x = 4 + ox();
        int w = 0;
        for (String s : lines) w = Math.max(w, Draw.width(s));
        int h = lines.size() * 10 + 5;
        Draw.panel(g, x, y, x + w + 10, y + h, Draw.bg());
        for (int i = 0; i < lines.size(); i++) Draw.text(g, lines.get(i), x + 5, y + 3 + i * 10, Draw.WHITE);
        bounds(x, y, x + w + 10, y + h);
    }
}
