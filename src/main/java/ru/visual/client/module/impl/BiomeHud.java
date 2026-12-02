package ru.visual.client.module.impl;

import net.minecraft.core.BlockPos;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.Level;
import ru.visual.client.module.Config;
import ru.visual.client.module.HudModule;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.util.Draw;
import ru.visual.client.util.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Биом, измерение и высота в левом верхнем углу. Собственная функция: ванильные координаты
 * (F3) показывают положение, но не говорят, в каком биоме и на какой высоте ты находишься.
 */
public class BiomeHud extends HudModule implements Config.DefaultOn {
    private final BoolSetting biome = add(new BoolSetting("Биом", "Название биома под тобой.", true));
    private final BoolSetting dimension = add(new BoolSetting("Измерение", "Текущее измерение (Верхний мир, Незер, Конец).", true));
    private final BoolSetting height = add(new BoolSetting("Высота", "Высота над уровнем моря (Y).", true));
    private final BoolSetting seaLevel = add(new BoolSetting("Уровень моря", "Показывать уровень моря рядом с высотой.", false));

    public BiomeHud() {
        super("Biome", "Биом, измерение и высота в левом верхнем углу экрана.");
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker delta, Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        List<String> lines = new ArrayList<>();
        BlockPos pos = new BlockPos(mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
        if (biome.get()) lines.add(Lang.t("Биом: ") + shortName(mc.level.getBiome(pos).getRegisteredName()));
        if (dimension.get()) lines.add(Lang.t("Измерение: ") + dimensionName(mc.level));
        if (height.get()) {
            String h = String.format(Locale.ROOT, Lang.t("Высота: %.1f"), mc.player.getY());
            if (seaLevel.get()) h += String.format(Locale.ROOT, "  (%s %d)", Lang.t("ур. моря"), mc.level.getSeaLevel());
            lines.add(h);
        }
        if (lines.isEmpty()) return;

        int yy = left(22);
        int xx = 4 + ox();
        int w = 0;
        for (String s : lines) w = Math.max(w, Draw.width(s));
        int h = lines.size() * 10 + 5;
        Draw.panel(g, xx, yy, xx + w + 10, yy + h, Draw.bg());
        for (int i = 0; i < lines.size(); i++) {
            Draw.text(g, lines.get(i), xx + 5, yy + 3 + i * 10, Draw.WHITE);
        }
        bounds(xx, yy, xx + w + 10, yy + h);
    }

    /** "minecraft:plains" -> "plains". */
    private static String shortName(String registered) {
        int i = registered.indexOf(':');
        return i >= 0 ? registered.substring(i + 1) : registered;
    }

    private static String dimensionName(Level level) {
        if (level.dimension() == Level.OVERWORLD) return Lang.t("Верхний мир");
        if (level.dimension() == Level.NETHER) return Lang.t("Незер");
        if (level.dimension() == Level.END) return Lang.t("Конец");
        return level.dimension().identifier().toString();
    }
}
