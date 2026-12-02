package ru.visual.client.module.impl;

import ru.visual.client.util.Lang;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.visual.client.module.Category;
import ru.visual.client.module.Config;
import ru.visual.client.module.Module;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.R3D;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

import java.util.ArrayList;
import java.util.List;

public class Trajectories extends Module implements Config.DefaultOn {
    private final BoolSetting mine = add(new BoolSetting("Мои броски", "Траектория предмета в твоей руке: жемчуг эндера, снежок, яйцо, зелье, лук, арбалет, трезубец.", true));
    private final BoolSetting landing = add(new BoolSetting("Точка падения", "Кольцо в точке приземления своего броска.", true));

    private record Params(double speed, double gravity, double pitchOffset, String label) {}

    private static class Sim {
        final List<Vec3> pts = new ArrayList<>();
        Vec3 end;
        boolean hit;
        int steps;
    }

    private Sim cached;

    public Trajectories() {
        super("Trajectories", "Траектория только своего броска. Без чужих снарядов и отрисовки сквозь стены.", Category.VISUAL);
    }

    @Override
    public void onTick(Minecraft mc) {
        cached = null;
        float pt = 1f;
        LocalPlayer p = mc.player;

        if (mine.get()) {
            Params prm = paramsFor(mc, p.getMainHandItem());
            if (prm == null) prm = paramsFor(mc, p.getOffhandItem());
            if (prm != null) {
                double yaw = Math.toRadians(p.getViewYRot(pt));
                double pitch = Math.toRadians(p.getViewXRot(pt));
                Vec3 dir = new Vec3(-Math.sin(yaw) * Math.cos(pitch),
                        -Math.sin(pitch + Math.toRadians(prm.pitchOffset)),
                        Math.cos(yaw) * Math.cos(pitch)).normalize();
                Vec3 mv = p.getDeltaMovement();
                Vec3 vel = dir.scale(prm.speed).add(mv.x, p.onGround() ? 0 : mv.y, mv.z);
                Vec3 start = p.getEyePosition(pt).subtract(0, 0.1, 0);
                Sim sim = simulate(mc, start, vel, prm.gravity, p);
                cached = sim;
            }
        }

    }

    private Params paramsFor(Minecraft mc, ItemStack st) {
        if (st.isEmpty()) return null;
        if (st.is(Items.ENDER_PEARL)) return new Params(1.5, 0.03, 0, Lang.t("Жемчуг"));
        if (st.is(Items.SNOWBALL)) return new Params(1.5, 0.03, 0, Lang.t("Снежок"));
        if (st.is(Items.EGG)) return new Params(1.5, 0.03, 0, Lang.t("Яйцо"));
        if (st.is(Items.SPLASH_POTION) || st.is(Items.LINGERING_POTION)) return new Params(0.5, 0.05, -20, Lang.t("Зелье"));
        if (st.is(Items.EXPERIENCE_BOTTLE)) return new Params(0.7, 0.07, -20, Lang.t("Опыт"));
        if (st.is(Items.TRIDENT) && mc.player.isUsingItem()) return new Params(2.5, 0.05, 0, Lang.t("Трезубец"));
        if (st.is(Items.BOW) && mc.player.isUsingItem()) {
            float f = mc.player.getTicksUsingItem() / 20.0f;
            f = (f * f + f * 2.0f) / 3.0f;
            if (f < 0.1f) return null;
            if (f > 1f) f = 1f;
            return new Params(f * 3.0, 0.05, 0, Lang.t("Стрела"));
        }
        if (st.is(Items.CROSSBOW) && CrossbowItem.isCharged(st)) return new Params(3.15, 0.05, 0, Lang.t("Арбалет"));
        return null;
    }

    private Sim simulate(Minecraft mc, Vec3 pos, Vec3 vel, double gravity, Entity owner) {
        Sim s = new Sim();
        s.pts.add(pos);
        for (int i = 0; i < 200; i++) {
            Vec3 next = pos.add(vel);
            if (!mc.level.hasChunkAt(BlockPos.containing(next))) break;
            BlockHitResult r = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            s.steps = i + 1;
            if (r.getType() != HitResult.Type.MISS) {
                s.pts.add(r.getLocation());
                s.hit = true;
                break;
            }
            pos = next;
            s.pts.add(pos);
            boolean water = mc.level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
            vel = vel.scale(water ? 0.8 : 0.99).add(0, -gravity, 0);
            if (pos.y < mc.level.getMinY() - 8) break;
        }
        s.end = s.pts.get(s.pts.size() - 1);
        return s;
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float pt, Minecraft mc) {
        if (cached == null || !R3D.ready()) return;
        for (int i = 1; i < cached.pts.size(); i++) R3D.line(cached.pts.get(i - 1), cached.pts.get(i), 0xD07CFFB0, 1.5f);
        if (landing.get() && cached.hit) {
            Vec3 e = cached.end;
            R3D.circle(e.x, e.y + 0.02, e.z, 0.25, 16, 0xFF7CFFB0, 2f);
        }
    }

    @Override protected void onDisable() { cached = null; }
    @Override public void onWorldChange(Minecraft mc) { cached = null; }
}
