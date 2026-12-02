package ru.visual.client.module;

import ru.visual.client.setting.NumSetting;

/**
 * База для HUD-элементов: у каждого можно сдвинуть положение на экране
 * (ползунками в меню или мышью в редакторе HUD).
 */
public abstract class HudModule extends Module {
    protected final NumSetting offX = add(new NumSetting("Смещение X", "Сдвиг элемента по горизонтали в пикселях (минус - влево). Удобнее двигать мышью в редакторе HUD.", 0, -10000, 10000, 1));
    protected final NumSetting offY = add(new NumSetting("Смещение Y", "Сдвиг элемента по вертикали в пикселях (минус - вверх). Удобнее двигать мышью в редакторе HUD.", 0, -10000, 10000, 1));

    /** Прямоугольник, который элемент занял в последнем кадре (для редактора HUD). */
    private int bx1, by1, bx2, by2;
    private long boundsFrame = -1;

    /**
     * Автораскладка: несдвинутые элементы у левого/правого края встают друг под другом и не налезают
     * (раньше InventoryHud, Keystrokes и SessionStats рисовались один поверх другого, а длинный ModuleList закрывал ItemCounter).
     * Общий упаковщик учитывает реальные прямоугольники и свободное место над хотбаром.
     */
    private static final ru.visual.client.util.HudLayout LAYOUT = new ru.visual.client.util.HudLayout();
    private int flowCol;
    /** На сколько автораскладка опустила элемент (чтобы при перетаскивании он не прыгал). */
    private int flowShift, layoutX;

    protected HudModule(String name, String description) {
        super(name, description, Category.HUD);
        // позиция двигается мышью в редакторе HUD - ползунки -1000..1000 в меню только мешали
        offX.hidden = true;
        offY.hidden = true;
    }

    protected int ox() {
        return offX.asInt() + layoutX;
    }

    protected int oy() {
        return offY.asInt();
    }

    /** Y для элемента в левой колонке (defY - место по умолчанию). */
    protected int left(int defY) {
        return place(1, defY);
    }

    /** Y для элемента в правой колонке. */
    protected int right(int defY) {
        return place(2, defY);
    }

    protected int layoutWidth() { return boundsFrame < 0 ? 160 : Math.max(1, bx2 - bx1); }
    protected int layoutHeight() { return boundsFrame < 0 ? 24 : Math.max(1, by2 - by1); }

    private int place(int col, int defY) {
        layoutX = 0;
        flowCol = 0;
        if (offX.asInt() != 0 || offY.asInt() != 0) {
            flowShift = 0;
            return defY + oy();
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int bottom = Math.max(28, ru.visual.client.util.Draw.hudTop(mc) - 4);
        int width = layoutWidth(), height = layoutHeight();
        int baseX = col == 1 ? 4 : sw - width - 4;
        var r = LAYOUT.place(baseX, defY, width, height, sw, bottom);
        layoutX = r.x() - baseX;
        flowShift = r.y() - defY;
        flowCol = col;
        return r.y();
    }

    public static void beginFrame() { LAYOUT.clear(); }

    public void afterHud() {
        if (flowCol != 0 && boundsFrame == ModuleManager.frame()) {
            LAYOUT.reserve(new ru.visual.client.util.HudLayout.Rect(bx1, by1, bx2 - bx1, by2 - by1));
        }
        flowCol = 0;
    }

    /** Запомнить занятую область (вызывай из onHud). Несколько вызовов за кадр объединяются. */
    protected void bounds(int x1, int y1, int x2, int y2) {
        long frame = ModuleManager.frame();
        if (boundsFrame != frame) {
            boundsFrame = frame;
            bx1 = x1;
            by1 = y1;
            bx2 = x2;
            by2 = y2;
        } else {
            bx1 = Math.min(bx1, x1);
            by1 = Math.min(by1, y1);
            bx2 = Math.max(bx2, x2);
            by2 = Math.max(by2, y2);
        }
    }

    /** Вызывается из Draw автоматически. */
    public void track(int x1, int y1, int x2, int y2) {
        bounds(x1, y1, x2, y2);
    }

    /** {x1, y1, x2, y2} или null, если элемент ничего не нарисовал недавно. */
    public int[] lastBounds() {
        if (boundsFrame < 0 || ModuleManager.frame() - boundsFrame > 5) return null;
        return new int[]{bx1, by1, bx2, by2};
    }

    /** Сдвинуть элемент на dx/dy пикселей (из редактора HUD). */
    public void moveBy(int dx, int dy) {
        if (offX.asInt() == 0 && offY.asInt() == 0) {
            offY.set((double) flowShift);
            offX.set((double) layoutX);
        }
        var win = net.minecraft.client.Minecraft.getInstance().getWindow();
        if (lastBounds() != null) {
            dx = Math.max(4 - bx1, Math.min(dx, win.getGuiScaledWidth() - 4 - bx2));
            dy = Math.max(4 - by1, Math.min(dy, win.getGuiScaledHeight() - 4 - by2));
        }
        layoutX = flowShift = 0;
        offX.set(offX.get() + dx);
        offY.set(offY.get() + dy);
    }

    /** Snap on release only, so slow dragging cannot get stuck to a guide. */
    public void snapToGuides() {
        if (lastBounds() == null) return;
        var win = net.minecraft.client.Minecraft.getInstance().getWindow();
        int dx = 0, dy = 0;
        int center = (bx1 + bx2) / 2;
        if (Math.abs(center - win.getGuiScaledWidth() / 2) <= 4) dx = win.getGuiScaledWidth() / 2 - center;
        else if (Math.abs(bx1 - 4) <= 4) dx = 4 - bx1;
        else if (Math.abs(bx2 - (win.getGuiScaledWidth() - 4)) <= 4) dx = win.getGuiScaledWidth() - 4 - bx2;
        if (Math.abs(by1 - 4) <= 4) dy = 4 - by1;
        else if (Math.abs(by2 - (win.getGuiScaledHeight() - 4)) <= 4) dy = win.getGuiScaledHeight() - 4 - by2;
        if (dx != 0 || dy != 0) moveBy(dx, dy);
    }

    public void resetPosition() {
        layoutX = flowShift = 0;
        offX.set(0);
        offY.set(0);
    }
}
