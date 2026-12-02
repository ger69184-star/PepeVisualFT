package ru.visual.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import ru.visual.client.module.Category;
import ru.visual.client.module.Module;

/**
 * Убирает ванильное покачивание рук и предметов в руках при ходьбе и беге.
 * Ванильный bob - это плавное "отставание" поворота рук от поворота камеры (поле LocalPlayer.xBob/yBob,
 * которое применяется при отрисовке рук в ItemInHandRenderer). Каждым тиком подставляем в bob текущие
 * повороты камеры, так что разность становится нулём - руки и предмет в руке стоят ровно, как при
 * стоянии на месте. Не трогает камеру и настройки игры, эффекта зелья не снимает.
 */
public class NoBob extends Module {
    private static NoBob instance;

    public NoBob() {
        super("NoBob", "Убирает покачивание рук и предметов в руках при ходьбе и беге.", Category.VISUAL);
        instance = this;
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        // bob = текущий поворот камеры -> в форму рук попадает (viewRot - bob) = 0
        p.xBob = p.getXRot();
        p.xBobO = p.getXRot();
        p.yBob = p.getYRot();
        p.yBobO = p.getYRot();
    }
}
