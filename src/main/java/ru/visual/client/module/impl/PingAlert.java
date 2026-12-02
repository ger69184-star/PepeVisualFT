package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import ru.visual.client.module.Config;
import ru.visual.client.module.HudModule;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;
import ru.visual.client.util.PlayerUtil;

/**
 * Предупреждение, когда пинг до сервера резко вырос. Собственная функция: пинг и TPS уже
 * показывает Server Info, но всплывающее предупреждение бросается в глаза сразу.
 */
public class PingAlert extends HudModule implements Config.DefaultOn {
    private final NumSetting threshold = add(new NumSetting("Порог пинг", "При каком пинге начинать предупреждение (мс).", 200, 100, 1000, 10));
    private final BoolSetting sound = add(new BoolSetting("Звук", "Звук при превышении пинг.", true));
    private final NumSetting duration = add(new NumSetting("Длительность", "Сколько миллисекунд показывать предупреждение.", 1500, 500, 5000, 100));

    private long alertUntil;
    private int lastPing;
    private boolean wasOver;

    public PingAlert() {
        super("PingAlert", "Всплывающее предупреждение, когда пинг до сервера резко вырос.");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        int p = PlayerUtil.ping(mc);
        lastPing = p;
        boolean over = p > threshold.asInt();
        if (over && !wasOver) {
            alertUntil = System.currentTimeMillis() + duration.asInt();
            if (sound.get()) {
                mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, 1.0f, false);
            }
        }
        wasOver = over;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.options.hideGui || System.currentTimeMillis() > alertUntil) return;
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 120.0);
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        String s = Lang.t("Пинг: ") + lastPing + Lang.t(" мс");
        int tw = Draw.width(s) + 16;
        int x = w / 2 - tw / 2 + ox();
        int y = h - 62 + oy();
        Draw.panel(g, x, y, x + tw, y + 14, Draw.withAlpha(0xFFFF4040, (int) (140 + 115 * pulse)));
        Draw.textCentered(g, s, w / 2 + ox(), y + 3, Draw.WHITE);
        bounds(x, y, x + tw, y + 14);
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        alertUntil = 0;
        wasOver = false;
        lastPing = 0;
    }
}
