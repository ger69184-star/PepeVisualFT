package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.visual.client.module.HudModule;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;
import ru.visual.client.util.PlayerUtil;

/** Uses vanilla latency and smoothed packet counters; never sends probes or modifies transport options. */
public class ConnectionHud extends HudModule {
    private int ping, previous = -1;
    private double jitter;
    private long next;

    public ConnectionHud() {
        super("ConnectionHUD", "Диагностика своего соединения: пинг, колебания задержки и пакеты в секунду. Без обещаний ускорить интернет.");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (System.nanoTime() < next || mc.getCurrentServer() == null) return;
        next = System.nanoTime() + 1_000_000_000L;
        ping = PlayerUtil.ping(mc);
        if (previous >= 0) jitter += (Math.abs(ping - previous) - jitter) * 0.25;
        previous = ping;
    }

    @Override protected int layoutHeight() { return 42; }
    @Override protected int layoutWidth() { return 174; }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        int y = left(22), x = 4 + ox();
        Draw.panel(g, x, y, x + 174, y + 42, Draw.bg());
        Draw.text(g, Lang.t("Соединение"), x + 6, y + 5, Draw.accent());
        if (mc.getCurrentServer() == null || mc.getConnection() == null) {
            Draw.text(g, Lang.t("Одиночная игра"), x + 6, y + 20, Draw.GRAY);
            return;
        }
        String label = previous < 0 ? Lang.t("Ожидание данных") : Lang.f("Пинг %d мс · колебания %.0f мс", ping, jitter);
        Draw.text(g, Draw.trim(label, 162), x + 6, y + 17, ping > 200 ? 0xFFFFB968 : Draw.WHITE);
        var connection = mc.getConnection().getConnection();
        String packets = Lang.f("Пакетов/с: вход %.0f · выход %.0f", connection.getAverageReceivedPackets(), connection.getAverageSentPackets());
        Draw.text(g, Draw.trim(packets, 162), x + 6, y + 29, Draw.GRAY);
    }

    @Override
    public void onWorldChange(Minecraft mc) { previous = -1; ping = 0; jitter = 0; next = 0; }
}
