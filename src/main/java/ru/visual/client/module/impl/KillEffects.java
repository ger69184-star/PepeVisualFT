package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.setting.ModeSetting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Эффект убийства: когда умирает тот, кого ты бил последние 3 секунды, на его месте бьёт молния
 * (только у тебя на экране, без урона и пожара), вылетает облако частиц или прилетает дрон-шахед,
 * снижающийся к цели и взрывающийся. Плюс звук.
 */
public class KillEffects extends Module {
    private final ModeSetting effect = add(new ModeSetting("Эффект", "Что показать на месте убитого.",
            "Молния", "Молния", "Души", "Тотем", "Кровь", "Взрыв", "Дрон", "Нет"));
    private final BoolSetting playersOnly = add(new BoolSetting("Только игроки", "Эффект только за убийство игроков (не мобов).", true));
    private final BoolSetting sound = add(new BoolSetting("Звук", "Звук при убийстве (у молнии - свой гром, у дрона - грохот).", true));

    private final Map<Entity, Long> recent = new HashMap<>();
    private final List<Drone> drones = new ArrayList<>();
    private final Random random = new Random();
    private static int fakeId = -1_000_000;

    public KillEffects() {
        super("KillEffects", "Молния, души, облако частиц или дрон-шахед на месте убитого тобой игрока. Видно только тебе.", Category.VISUAL);
    }

    @Override
    public void onAttack(Entity target) {
        if (target instanceof LivingEntity && (!playersOnly.get() || target instanceof Player)) recent.put(target, System.currentTimeMillis());
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null) return;
        long now = System.currentTimeMillis();

        // Определение смертей среди тех, кого били последние 3 секунды
        if (!recent.isEmpty()) {
            List<Entity> gone = new ArrayList<>();
            for (Map.Entry<Entity, Long> e : recent.entrySet()) {
                Entity en = e.getKey();
                if (en instanceof LivingEntity le && le.isDeadOrDying()) {
                    play(mc, le);
                    gone.add(en);
                } else if (now - e.getValue() > 3000 || en.isRemoved()) {
                    gone.add(en);
                }
            }
            for (Entity en : gone) recent.remove(en);
        }

        // Анимация полёта дрона-шахеда
        for (int i = drones.size() - 1; i >= 0; i--) {
            Drone d = drones.get(i);
            if (now - d.start > DRONE_MS) {
                explodeDrone(mc, d);
                drones.remove(i);
            } else {
                Vec3 p = d.pos(now);
                // корпус: плотный кластер темных частиц
                for (int k = 0; k < 4; k++) {
                    mc.level.addParticle(ParticleTypes.SMOKE,
                            p.x + (random.nextDouble() - 0.5) * 0.6,
                            p.y + (random.nextDouble() - 0.5) * 0.4,
                            p.z + (random.nextDouble() - 0.5) * 0.6,
                            0, -0.02, 0);
                }
                // красное «сердце» дрона (опасный)
                mc.level.addParticle(ParticleTypes.FLAME, p.x, p.y, p.z, 0, -0.02, 0);
                // шлейф дыма выше по траектории
                mc.level.addParticle(ParticleTypes.LARGE_SMOKE, p.x, p.y + 0.6, p.z, 0, -0.05, 0);
            }
        }
    }

    private static final long DRONE_MS = 900;

    @Override
    protected void onDisable() {
        recent.clear();
        drones.clear();
    }

    private void play(Minecraft mc, LivingEntity le) {
        Vec3 p = le.position();
        double h = le.getBbHeight();
        switch (effect.get()) {
            case "Молния" -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(mc.level, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    bolt.setId(fakeId--); // отрицательный id - не пересечётся с сущностями сервера
                    bolt.snapTo(p.x, p.y, p.z);
                    mc.level.addEntity(bolt);
                }
                return; // гром молния играет сама
            }
            case "Души" -> burst(mc, ParticleTypes.SOUL, p, h, 30, 0.08, 0.12);
            case "Тотем" -> burst(mc, ParticleTypes.TOTEM_OF_UNDYING, p, h, 60, 0.4, 0.5);
            case "Кровь" -> burst(mc, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()), p, h, 50, 0.2, 0.3);
            case "Взрыв" -> {
                mc.level.addParticle(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + h / 2, p.z, 0, 0, 0);
                burst(mc, ParticleTypes.FLAME, p, h, 30, 0.15, 0.15);
            }
            case "Дрон" -> {
                // запуск дрона: старт сверху с лёгким смещением, полёт к цели
                double ox = (random.nextDouble() - 0.5) * 3.0;
                double oz = (random.nextDouble() - 0.5) * 3.0;
                Vec3 from = new Vec3(p.x + ox, p.y + h + 7.0, p.z + oz);
                drones.add(new Drone(from, p));
                if (sound.get()) {
                    mc.level.playLocalSound(p.x, p.y + 5.0, p.z, SoundEvents.FIREWORK_ROCKET_LAUNCH,
                            SoundSource.PLAYERS, 0.4f, 0.8f, false);
                }
                return; // звуки дрона играют в его анимации
            }
            default -> {
                return;
            }
        }
        if (sound.get()) {
            mc.level.playLocalSound(p.x, p.y, p.z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.6f, false);
        }
    }

    private void explodeDrone(Minecraft mc, Drone d) {
        Vec3 p = d.to;
        mc.level.addParticle(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + 0.6, p.z, 0, 0, 0);
        burst(mc, ParticleTypes.FLAME, p, 1.4, 45, 0.4, 0.45);
        burst(mc, ParticleTypes.LARGE_SMOKE, p, 1.4, 25, 0.3, 0.35);
        burst(mc, ParticleTypes.SMOKE, p, 1.4, 18, 0.25, 0.3);
        if (sound.get()) {
            mc.level.playLocalSound(p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 0.8f, false);
        }
    }

    private void burst(Minecraft mc, ParticleOptions type, Vec3 p, double h, int n, double spread, double up) {
        for (int i = 0; i < n; i++) {
            double vx = (random.nextDouble() - 0.5) * spread * 2, vz = (random.nextDouble() - 0.5) * spread * 2;
            double vy = random.nextDouble() * up;
            mc.level.addParticle(type, p.x + (random.nextDouble() - 0.5) * 0.6, p.y + random.nextDouble() * h, p.z + (random.nextDouble() - 0.5) * 0.6, vx, vy, vz);
        }
    }

    /** Полёт дрона: от старта до цели (минимум). */
    private static final class Drone {
        final Vec3 from, to;
        final long start;

        Drone(Vec3 from, Vec3 to) {
            this.from = from;
            this.to = to;
            this.start = System.currentTimeMillis();
        }

        Vec3 pos(long now) {
            double t = Math.min(1.0, (now - start) / (double) DRONE_MS);
            double ease = t * t; // с ускорением вниз
            return from.lerp(to, ease);
        }
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        recent.clear();
        drones.clear();
    }
}
