package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.visual.client.module.Category;
import ru.visual.client.module.Config;
import ru.visual.client.module.Module;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.setting.ColorSetting;
import ru.visual.client.setting.NumSetting;

/**
 * Подсветка цели свечением - но ТОЛЬКО когда цель видна (по линии обзода, без сквозной подсветки).
 * Это не ESP сквозь стены: если цель за стеной или за блоком - она не светится. Свечение стоит,
 * пока ты её видишь после удара (или до истечения времени выделения).
 */
public class TargetHighlight extends Module implements Config.DefaultOn {
    private final BoolSetting players = add(new BoolSetting("Игроки", "Подсвечивать игроков, которых ударил.", true));
    private final BoolSetting mobs = add(new BoolSetting("Мобы", "Подсвечивать мобов, которых ударил.", false));
    private final NumSetting hold = add(new NumSetting("Время выделения", "Сколько секунд цель остаётся подсвеченной после удара.", 4, 0, 20, 0.5));
    private final BoolSetting glow = add(new BoolSetting("Свечение", "Свечение вокруг цели (только когда она видна).", true));
    private final ColorSetting color = add(new ColorSetting("Цвет", "Цвет свечения цели.", 0xFFFF5555));

    private static TargetHighlight instance;
    private LivingEntity target;
    private long until;
    private Player me;
    private Level level;

    public TargetHighlight() {
        super("TargetHighlight", "Подсветка цели свечением, когда она видна (не сквозь стены).", Category.VISUAL);
        instance = this;
    }

    @Override
    public void onTick(Minecraft mc) {
        me = mc.player;
        level = mc.level;
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof LivingEntity le)) return;
        boolean isPlayer = target instanceof Player;
        if (isPlayer ? !players.get() : !mobs.get()) return;
        this.target = le;
        this.until = System.currentTimeMillis() + (long) (hold.get() * 1000);
    }

    @Override
    public void onDisable() {
        target = null;
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        target = null;
        me = null;
        level = null;
    }

    /** Миксин MinecraftMixin: свечение только для видимой цели (быстрая проверка - только для цели). */
    public static boolean shouldGlow(Entity e) {
        TargetHighlight m = instance;
        if (m == null || !m.isEnabled() || !m.glow.get()) return false;
        if (m.target != e) return false;
        if (System.currentTimeMillis() > m.until) return false;
        Player p = m.me;
        Level lv = m.level;
        if (p == null || lv == null) return false;
        return visible(lv, p, e);
    }

    /** Миксин EntityMixin: цвет контура цели. */
    public static Integer glowColor(Entity e) {
        TargetHighlight m = instance;
        if (m == null || !m.isEnabled() || !m.glow.get()) return null;
        if (m.target != e) return null;
        if (System.currentTimeMillis() > m.until) return null;
        return m.color.get();
    }

    /** Цель видна, если между взглядом игрока и существом нет блока. */
    private static boolean visible(Level level, Player me, Entity e) {
        Vec3 eye = me.getEyePosition();
        Vec3 to = new Vec3(e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ());
        Vec3 dir = to.subtract(eye);
        double distSq = dir.lengthSqr();
        if (distSq < 1e-6) return true;
        BlockHitResult r = level.clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, me));
        if (r.getType() != HitResult.Type.BLOCK) return true;
        return r.getLocation().distanceToSqr(eye) > distSq;
    }
}
