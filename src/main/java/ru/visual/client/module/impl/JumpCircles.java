package ru.visual.client.module.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.setting.ColorSetting;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Projection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JumpCircles extends Module {
    private record Circle(double x, double y, double z, long t) {}

    private final ColorSetting color = add(new ColorSetting("Цвет", "Цвет круга. ПКМ - радужный.", 0x8A63FF));
    private final NumSetting radius = add(new NumSetting("Радиус", "Максимальный радиус круга в блоках.", 1.6, 0.8, 4.0, 0.1));
    private final NumSetting duration = add(new NumSetting("Длительность (сек)", "Сколько секунд круг расходится и гаснет.", 1.0, 0.4, 3.0, 0.1));

    private final List<Circle> circles = new ArrayList<>();
    /** id игрока -> {был на земле (1/0), прошлая высота}. */
    private boolean wasGrounded;
    private boolean sampled;

    public JumpCircles() {
        super("JumpCircles", "Косметический круг только от собственного прыжка, с проверкой глубины.", Category.VISUAL);
    }

    @Override
    protected void onDisable() {
        circles.clear();
        sampled = false;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null) return;
        long now = System.currentTimeMillis();
        var p = mc.player;
        if (p == null) return;
        boolean on = p.onGround();
        if (sampled && wasGrounded && !on && p.getDeltaMovement().y > 0.05)
            circles.add(new Circle(p.getX(), p.getY() + 0.03, p.getZ(), now));
        sampled = true;
        wasGrounded = on;
        long life = (long) (duration.get() * 1000);
        circles.removeIf(c -> now - c.t > life);
        while (circles.size() > 40) circles.remove(0);
    }

    @Override
    public void onWorld(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext ctx, float pt, Minecraft mc) {
        long now = System.currentTimeMillis();
        for (Circle c : circles) {
            double age = Math.clamp((now - c.t) / (duration.get() * 1000.0), 0.0, 1.0);
            ru.visual.client.util.R3D.circle(c.x, c.y, c.z, 0.3 + age * radius.get(), 32,
                    Draw.withAlpha(color.argb(), (int) ((1 - age) * 230)), 2f);
        }
    }

    @Override
    public void onWorldChange(Minecraft mc) {
        circles.clear();
        sampled = false;
    }
}
