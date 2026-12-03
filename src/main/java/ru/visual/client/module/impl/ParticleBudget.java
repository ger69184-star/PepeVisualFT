package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.util.WorkBudget;

import java.util.Random;

/** Reduces work inside mass particle packets; no game-state packets are dropped, delayed or reordered. */
public class ParticleBudget extends Module {
    private static ParticleBudget instance;
    private final NumSetting perPacket = add(new NumSetting("Частиц на пакет", "Максимум обычных частиц из одного массового эффекта сервера.", 48, 8, 256, 8));
    private final NumSetting perTick = add(new NumSetting("Частиц за 50 мс", "Общий бюджет массовых эффектов. Важные принудительные частицы не ограничиваются.", 128, 16, 512, 16));
    private final WorkBudget budget = new WorkBudget();
    private boolean errorLogged;
    private final Random random = new Random();

    public ParticleBudget() {
        super("Particle Budget", "Уменьшает работу массовых пакетов частиц. Не ускоряет интернет и не меняет игровые пакеты. Может скрыть часть обычных эффектов сервера.", Category.OPTIMIZATION);
        instance = this;
    }

    public static boolean handle(Minecraft mc, ClientboundLevelParticlesPacket packet) {
        var noRender = ru.visual.client.module.ModuleManager.noRender;
        if (noRender != null && ru.visual.client.module.impl.NoRender.hides(noRender.particles)) return true;
        ParticleBudget m = instance;
        if (m == null || !m.isEnabled() || mc.level == null || packet.getCount() <= 0
                || packet.alwaysShow() || packet.isOverrideLimiter()) return false;
        int count = m.budget.take(System.nanoTime(), packet.getCount(), m.perTick.asInt(), m.perPacket.asInt());
        // If unmodified, let vanilla perform the exact original processing.
        if (count == packet.getCount()) return false;
        try {
            for (int i = 0; i < count; i++) {
                mc.level.addParticle(packet.getParticle(), false, false,
                        packet.getX() + m.random.nextGaussian() * packet.getXDist(),
                        packet.getY() + m.random.nextGaussian() * packet.getYDist(),
                        packet.getZ() + m.random.nextGaussian() * packet.getZDist(),
                        m.random.nextGaussian() * packet.getMaxSpeed(),
                        m.random.nextGaussian() * packet.getMaxSpeed(),
                        m.random.nextGaussian() * packet.getMaxSpeed());
            }
        } catch (RuntimeException e) {
            if (!m.errorLogged) {
                m.errorLogged = true;
                ru.visual.client.VisualClient.LOGGER.warn("Invalid particle effect", e);
            }
        }
        return true;
    }

    @Override protected void onEnable() { budget.reset(); }
    @Override protected void onDisable() { budget.reset(); }
    @Override public void onWorldChange(Minecraft mc) { budget.reset(); errorLogged = false; }
}
