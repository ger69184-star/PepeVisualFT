package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;
import ru.visual.client.setting.BoolSetting;
import ru.visual.client.util.Clipboard;
import ru.visual.client.util.Lang;

import java.util.Locale;

/**
 * Копирует текущие координаты игрока в системный буфер обмена по клавише
 * (по умолчанию K - см. key.pepevisual.coordcopy). Удобно, чтобы быстро перекинуть координаты
 * в чат, на сервер или в другой клиент.
 */
public class CoordCopy extends Module {
    private static CoordCopy instance;

    private final BoolSetting exact = add(new BoolSetting("Точные координаты", "Копировать координаты с двумя знаками после запятой (иначе - целые, как в F3).", false));
    private final BoolSetting feedback = add(new BoolSetting("Сообщение в чат", "Показывать над хотбаром скопированные координаты.", true));

    public CoordCopy() {
        super("CoordCopy", "Копирует текущие координаты в буфер обмена по клавише (по умолчанию K).", Category.UTILITY);
        instance = this;
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    /** Вызывается из VisualClient при нажатии клавиши копирования. */
    public static void copy(Minecraft mc) {
        CoordCopy m = instance;
        if (m == null || !m.isEnabled() || mc.player == null) return;
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        String s = m.exact.get()
                ? String.format(Locale.ROOT, "%.2f %.2f %.2f", x, y, z)
                : String.format(Locale.ROOT, "%d %d %d", (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        if (!Clipboard.copy(s)) return;
        if (m.feedback.get()) {
            mc.player.displayClientMessage(Component.literal(Lang.t("§a[PV] Копировано: ") + s), true);
        }
    }
}
