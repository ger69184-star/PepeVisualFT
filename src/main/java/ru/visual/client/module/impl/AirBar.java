package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.visual.client.module.Config;
import ru.visual.client.module.HudModule;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.util.Draw;

import java.util.Locale;

/**
 * Полоса возврата воздуха (как дыхательные пузырьки) над хотбаром. Собственная функция:
 * ванильные пузырьки висят слева от хотбара и исчезают, когда воздух на максимуме; здесь
 * - длинная полоса вроде шкалы голода, плюс число.
 */
public class AirBar extends HudModule implements Config.DefaultOn {
    private final BoolSetting number = add(new BoolSetting("Число", "Значение воздуха числом рядом с полосой.", true));
    private final BoolSetting hideFull = add(new BoolSetting("Скрывать при полном воздухе", "Прятать, когда воздух на максимуме (ничего не происходит).", true));

    public AirBar() {
        super("AirBar", "Полоса возврата воздуха над хотбаром: сколько пузырьков осталось.");
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator() || mc.options.hideGui) return;
        int air = mc.player.getAirSupply();
        int max = mc.player.getMaxAirSupply();
        if (hideFull.get() && air >= max) return;

        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        // зеркально шкалой голода: шеллбару по центру, слева от него
        int x2 = w / 2 - 91 + ox(), x1 = x2 - 81;
        int y = h - 58 + oy();

        float fr = max > 0 ? Math.max(0f, Math.min(1f, air / (float) max)) : 0f;
        int col = fr < 0.25f ? 0xFFFF5A5A : 0xFF4A9BFF;
        Draw.rect(g, x1, y, x2, y + 2, 0x70000000);
        if (fr > 0) Draw.rect(g, x2 - Math.max(1, (int) (81 * fr)), y, x2, y + 2, col);
        if (number.get()) {
            String s = String.format(Locale.ROOT, "%d/%d", air, max);
            int tw = Draw.width(s);
            Draw.panel(g, x1, y - 4, x1 + tw + 8, y + 7, Draw.bg(), false);
            Draw.text(g, s, x1 + 4, y - 3, col);
        }
        bounds(x1, y - 4, x2, y + 7);
    }
}
