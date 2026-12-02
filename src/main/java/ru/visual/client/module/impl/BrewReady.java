package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import ru.visual.client.module.Category;
import ru.visual.client.module.Config;
import ru.visual.client.module.Module;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.setting.ColorSetting;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.R3D;

import java.util.HashMap;
import java.util.Map;

/**
 * Помощник по зельеварению: подсветка зельеварни, когда она варится или уже готова.
 * Клиент не получает прогресс варения в мире (только при открытии зельеварни), поэтому
 * данные считываются при открытии, а зельеварня подсвечивается: зелёным - готово, оранжевым - варится.
 * Сквозь стены не светится (можно убрать галочкой "Только видимые").
 */
public class BrewReady extends Module implements Config.DefaultOn {
    private final BoolSetting visible = add(new BoolSetting("Только видимые", "Подсветить зельеварню только если она видна (не сквозь стены).", true));
    private final NumSetting width = add(new NumSetting("Толщина", "Толщина контура.", 2, 1, 6, 1));
    private final NumSetting keep = add(new NumSetting("Держать готовность", "Сколько секунд готовая зельеварня остаётся подсвеченной.", 30, 5, 120, 5));
    private final ColorSetting readyColor = add(new ColorSetting("Готово", "Цвет готовой зельеварни.", 0xFF6EE06E));
    private final ColorSetting brewColor = add(new ColorSetting("Варится", "Цвет варящейся зельеварни.", 0xFFE0A04A));

    /** зельеварня -> момент, когда станет готова (epoch ms). */
    private final Map<BlockPos, Long> tracked = new HashMap<>();
    private long lastRead;

    public BrewReady() {
        super("BrewReady", "Подсветка зельеварни: зелёная - готово, оранжевая - варится (после открытия).", Category.VISUAL);
    }

    @Override
    public void onTick(Minecraft mc) {
        Player p = mc.player;
        Level level = mc.level;
        if (p == null || level == null) return;

        // открыта зельеварня - считываем прогресс и запоминаем, когда будет готово
        if (mc.screen instanceof BrewingStandScreen bs) {
            long now = System.currentTimeMillis();
            if (now - lastRead > 200) {
                lastRead = now;
                BlockPos pos = nearestBrewingStand(level, p);
                if (pos != null) {
                    int ticks = ((BrewingStandMenu) bs.getMenu()).getBrewingTicks();
                    tracked.put(pos, now + ticks * 50L);
                }
            }
        }

        // убрать зельеварни, которых больше нет и которые давно готовы и отключились
        long now = System.currentTimeMillis();
        tracked.entrySet().removeIf(e -> !isBrew(level, e.getKey())
                || now > e.getValue() + keep.get() * 1000L);
    }

    @Override
    public void onWorld(WorldRenderContext ctx, float pt, Minecraft mc) {
        if (!R3D.ready()) return;
        Player p = mc.player;
        Level level = mc.level;
        if (p == null || level == null) return;
        long now = System.currentTimeMillis();
        Vec3 eye = p.getEyePosition(pt);
        float w = width.asFloat();
        for (Map.Entry<BlockPos, Long> e : tracked.entrySet()) {
            BlockPos pos = e.getKey();
            if (visible.get() && !los(level, eye, pos, p)) continue;
            boolean ready = now >= e.getValue();
            int col = ready ? readyColor.get() : brewColor.get();
            R3D.blockOutline(pos, Draw.withAlpha(col, ready ? 220 : 180), w);
        }
    }

    @Override
    public void onDisable() {
        tracked.clear();
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        tracked.clear();
        lastRead = 0;
    }

    private static boolean isBrew(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() == Blocks.BREWING_STAND;
    }

    /** Ближайшая зельеварня к игроку (он стоит рядом, когда открывает). */
    private BlockPos nearestBrewingStand(Level level, Player p) {
        BlockPos pb = p.getOnPos();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++)
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos pos = pb.offset(dx, dy, dz);
                    if (isBrew(level, pos)) {
                        double dx2 = pos.getX() + 0.5 - p.getX(), dz2 = pos.getZ() + 0.5 - p.getZ();
                        double d = dx2 * dx2 + dz2 * dz2;
                        if (d < bestD) { bestD = d; best = pos; }
                    }
                }
        return best;
    }

    /** Есть ли прямая линия обзода до блока (без блока посредине). */
    private static boolean los(Level level, Vec3 eye, BlockPos pos, Player p) {
        Vec3 to = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        Vec3 dir = to.subtract(eye);
        double distSq = dir.lengthSqr();
        if (distSq < 1e-6) return true;
        BlockHitResult r = level.clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (r.getType() != HitResult.Type.BLOCK) return true;
        return r.getLocation().distanceToSqr(eye) > distSq;
    }
}
