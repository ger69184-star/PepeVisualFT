package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.visual.client.module.HudModule;
import ru.visual.client.util.Cps;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;

/** One compact widget, independent from inventory placement when moved in the editor. */
public class Keystrokes extends HudModule {
    private final float[] pressed = new float[7];
    private long lastFrame;

    public Keystrokes() {
        super("Keystrokes", "Компактные клавиши движения и CPS. Показывает реальные назначенные кнопки.");
    }

    @Override protected int layoutWidth() { return 78; }
    @Override protected int layoutHeight() { return 100; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        int y = left(mc.getWindow().getGuiScaledHeight() / 2 + 12), x = 4 + ox();
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 1f : Math.min(1f, (now - lastFrame) / 1.0e9f * 18);
        lastFrame = now;
        Draw.panel(g, x, y, x + 78, y + 100, Draw.bg());
        Draw.text(g, Lang.t("Клавиши"), x + 6, y + 5, Draw.GRAY);
        key(g, mc.options.keyUp.getTranslatedKeyMessage().getString(), x + 28, y + 18, 22, mc.options.keyUp.isDown(), 0, dt);
        key(g, mc.options.keyLeft.getTranslatedKeyMessage().getString(), x + 4, y + 42, 22, mc.options.keyLeft.isDown(), 1, dt);
        key(g, mc.options.keyDown.getTranslatedKeyMessage().getString(), x + 28, y + 42, 22, mc.options.keyDown.isDown(), 2, dt);
        key(g, mc.options.keyRight.getTranslatedKeyMessage().getString(), x + 52, y + 42, 22, mc.options.keyRight.isDown(), 3, dt);
        key(g, Lang.t("ПРЫЖОК"), x + 4, y + 66, 70, mc.options.keyJump.isDown(), 4, dt);
        key(g, Lang.t("ЛКМ") + " " + Cps.left(), x + 4, y + 82, 34, mc.options.keyAttack.isDown(), 5, dt);
        key(g, Lang.t("ПКМ") + " " + Cps.right(), x + 40, y + 82, 34, mc.options.keyUse.isDown(), 6, dt);
        bounds(x, y, x + 78, y + 100);
    }

    private void key(GuiGraphics g, String text, int x, int y, int w, boolean down, int i, float dt) {
        pressed[i] += ((down ? 1 : 0) - pressed[i]) * dt;
        int h = i >= 4 ? 14 : 22;
        Draw.round(g, x, y, x + w, y + h, 4, Draw.mix(0x283F4554, Draw.withAlpha(Draw.accent(), 210), pressed[i]));
        Draw.textCentered(g, Draw.trim(text, w - 4), x + w / 2, y + (h - 8) / 2, Draw.WHITE);
    }
}
