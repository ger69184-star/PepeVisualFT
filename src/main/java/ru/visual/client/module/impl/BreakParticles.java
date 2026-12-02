package ru.visual.client.module.impl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.setting.ModeSetting;
import ru.visual.client.setting.NumSetting;

import java.util.Random;

/**
 * Вспышка частиц в блоке, который ты ломаешь. Собственная функция: напоминает, где ты
 * откалываешь руду/землю, видно только тебе. Вызов идёт из VisualClient (поток разрушения).
 */
public class BreakParticles extends Module {
    private final ModeSetting type = add(new ModeSetting("Частицы", "Какие частицы при разрушении блока.", "Крахмал",
            "Крахмал", "Огонь", "Свет", "Души", "Звёзды", "Ноты", "Портал"));
    private final NumSetting count = add(new NumSetting("Количество", "Сколько частиц за разрушение.", 10, 2, 30, 1));

    private final Random rnd = new Random();
    private static BreakParticles instance;

    public BreakParticles() {
        super("BreakParticles", "Вспышка частиц в блоке, который ты ломаешь (только визуально).", Category.VISUAL);
        instance = this;
    }

    private ParticleOptions particle() {
        return switch (type.get()) {
            case "Огонь" -> ParticleTypes.FLAME;
            case "Свет" -> ParticleTypes.GLOW;
            case "Души" -> ParticleTypes.SOUL;
            case "Звёзды" -> ParticleTypes.END_ROD;
            case "Ноты" -> ParticleTypes.NOTE;
            case "Портал" -> ParticleTypes.PORTAL;
            default -> ParticleTypes.ENCHANTED_HIT;
        };
    }

    /** Вызывается из VisualClient при разрушении блока (даже если модуль выключен - сам проверит). */
    public static void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state) {
        BreakParticles m = instance;
        if (m == null || !m.isEnabled() || level == null) return;
        ParticleOptions opt = m.particle();
        int n = m.count.asInt();
        double cx = pos.getX() + 0.5, cy = pos.getY() + 0.5, cz = pos.getZ() + 0.5;
        for (int i = 0; i < n; i++) {
            level.addParticle(opt,
                    cx + (m.rnd.nextDouble() - 0.5) * 0.7,
                    cy + (m.rnd.nextDouble() - 0.5) * 0.7,
                    cz + (m.rnd.nextDouble() - 0.5) * 0.7,
                    (m.rnd.nextDouble() - 0.5) * 0.3,
                    m.rnd.nextDouble() * 0.3,
                    (m.rnd.nextDouble() - 0.5) * 0.3);
        }
    }
}
