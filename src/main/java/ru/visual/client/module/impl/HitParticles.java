package ru.visual.client.module.impl;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.module.ModuleManager;
import ru.visual.client.setting.ModeSetting;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.util.R3D;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Brief cosmetic feedback, never a target marker. No entity references or recurring emission. */
public class HitParticles extends Module {
    private static final long LIFE_NS = 250_000_000L;
    private static final int MAX_SPARKS = 48;
    private record Spark(Vec3 origin, Vec3 velocity, long born, int rgb) {}

    private final ModeSetting type = add(new ModeSetting("Частицы", "Стиль короткой вспышки в точке удара.",
            "Крит", "Крит", "Магический крит", "Звёзды"));
    private final NumSetting count = add(new NumSetting("Количество", "Искр за удар. Не более 48 одновременно.", 8, 2, 16, 1));
    private final Random rnd = new Random();
    private final List<Spark> sparks = new ArrayList<>();
    private long lastBurst;
    private boolean emitted;

    public HitParticles() {
        super("HitParticles", "Короткая вспышка в точке собственного удара: 0,25 с, без метки и сопровождения цели.", Category.VISUAL);
    }

    private boolean hidden() {
        var noRender = ModuleManager.noRender;
        return noRender != null && NoRender.hides(noRender.particles);
    }

    @Override
    public void onAttack(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || hidden()
                || !(target instanceof LivingEntity) || target == mc.player
                || target.isRemoved() || !target.isAlive() || target.isInvisible()
                || !mc.player.hasLineOfSight(target)) return;
        // Require the actual crosshair contact, not a remote entity centre or its bounding box.
        if (!(mc.hitResult instanceof EntityHitResult hit) || hit.getEntity() != target) return;
        long now = System.nanoTime();
        if (emitted && now - lastBurst < 100_000_000L) return;
        sparks.removeIf(s -> now - s.born >= LIFE_NS);
        int amount = Math.min(count.asInt(), MAX_SPARKS - sparks.size());
        if (amount <= 0) return;
        emitted = true;
        lastBurst = now;
        int rgb = switch (type.get()) {
            case "Магический крит" -> 0xAA77FF;
            case "Звёзды" -> 0xFFF1A8;
            default -> 0xF5B76B;
        };
        // Copy only a position. Moving/despawning targets can never move or renew this burst.
        Vec3 point = hit.getLocation();
        for (int i = 0; i < amount; i++) {
            Vec3 velocity = new Vec3((rnd.nextDouble() - 0.5) * 1.2,
                    rnd.nextDouble() * 0.8, (rnd.nextDouble() - 0.5) * 1.2);
            sparks.add(new Spark(point, velocity, now, rgb));
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        if (hidden()) { sparks.clear(); return; }
        long now = System.nanoTime();
        sparks.removeIf(s -> now - s.born >= LIFE_NS);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float pt, Minecraft mc) {
        if (hidden() || !R3D.ready()) return;
        long now = System.nanoTime();
        for (Spark spark : sparks) {
            long age = now - spark.born;
            if (age < 0 || age >= LIFE_NS) continue;
            double progress = age / (double) LIFE_NS;
            double seconds = age / 1_000_000_000.0;
            Vec3 p = spark.origin.add(spark.velocity.scale(seconds)).add(0, -seconds * seconds, 0);
            Vec3 view = R3D.camera().subtract(p).normalize();
            Vec3 right = view.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1.0e-8) right = new Vec3(1, 0, 0);
            right = right.normalize().scale(0.025 * (1 - progress));
            Vec3 up = right.cross(view).normalize().scale(0.025 * (1 - progress));
            int color = ((int) (220 * (1 - progress)) << 24) | spark.rgb;
            // World-space diamond, depth-tested by R3D.quad; never a screen-space overlay.
            R3D.quad(p.add(up), p.add(right), p.subtract(up), p.subtract(right), color);
        }
    }

    @Override protected void onDisable() { reset(); }
    @Override public void onWorldChange(Minecraft mc) { reset(); }
    private void reset() {
        sparks.clear();
        emitted = false;
        lastBurst = 0;
    }
}
