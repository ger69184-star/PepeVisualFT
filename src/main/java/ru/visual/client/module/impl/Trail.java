package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.setting.ModeSetting;
import ru.visual.client.setting.NumSetting;

import java.util.Random;

/**
 * След из частиц позади игрока, когда он движется. Собственная функция: просто косметика,
 * видна только тебе, ничего про сервер или других игроков не показывает.
 */
public class Trail extends Module {
    private final ModeSetting type = add(new ModeSetting("Частицы", "Какие частицы в следе.", "Огонь",
            "Огонь", "Свет", "Души", "Звёзды", "Ноты", "Портал"));
    private final NumSetting density = add(new NumSetting("Плотность", "Сколько частиц в секунду.", 12, 2, 40, 1));

    private final Random rnd = new Random();
    private double lastX, lastZ;
    private double emitted;
    private boolean positioned;

    public Trail() {
        super("Trail", "След из частиц позади игрока, когда он движется (только визуально).", Category.VISUAL);
    }

    private ParticleOptions particle() {
        return switch (type.get()) {
            case "Свет" -> ParticleTypes.GLOW;
            case "Души" -> ParticleTypes.SOUL;
            case "Звёзды" -> ParticleTypes.END_ROD;
            case "Ноты" -> ParticleTypes.NOTE;
            case "Портал" -> ParticleTypes.PORTAL;
            default -> ParticleTypes.FLAME;
        };
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        double x = mc.player.getX(), z = mc.player.getZ();
        double dx = x - lastX, dz = z - lastZ;
        lastX = x;
        lastZ = z;
        if (!positioned) { positioned = true; return; }
        if (dx * dx + dz * dz < 0.0001 || dx * dx + dz * dz > 100) { emitted = 0; return; }
        emitted += density.get() / 20.0;
        int count = (int) emitted;
        emitted -= count;
        ParticleOptions opt = particle();
        double y = mc.player.getY() - 0.3;
        for (int i = 0; i < count; i++) {
            mc.level.addParticle(opt,
                    x + (rnd.nextDouble() - 0.5) * 0.4,
                    y + rnd.nextDouble() * 0.2,
                    z + (rnd.nextDouble() - 0.5) * 0.4,
                    (rnd.nextDouble() - 0.5) * 0.05, -0.04, (rnd.nextDouble() - 0.5) * 0.05);
        }
        lastX = x;
        lastZ = z;
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        lastX = 0;
        lastZ = 0;
        emitted = 0;
        positioned = false;
    }
}
