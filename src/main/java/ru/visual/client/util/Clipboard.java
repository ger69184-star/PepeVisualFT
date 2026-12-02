package ru.visual.client.util;

import com.mojang.blaze3d.platform.ClipboardManager;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/** Системный буфер обмена (clipboard) через ванильный ClipboardManager. */
public final class Clipboard {
    private static final ClipboardManager MANAGER = new ClipboardManager();

    private Clipboard() {}

    /**
     * Скопировать текст в системный буфер обмена.
     *
     * @return true, если копирование прошло (окно есть и не упало); false - если буфер недоступен.
     */
    public static boolean copy(String text) {
        if (text == null || text.isEmpty()) return false;
        try {
            Window win = Minecraft.getInstance().getWindow();
            if (win == null) return false;
            MANAGER.setClipboard(win, text);
            return true;
        } catch (Throwable t) {
            ru.visual.client.VisualClient.LOGGER.warn("Не удалось скопировать текст в буфер обмена", t);
            return false;
        }
    }
}
