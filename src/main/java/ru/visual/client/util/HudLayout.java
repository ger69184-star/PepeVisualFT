package ru.visual.client.util;

import java.util.ArrayList;
import java.util.List;

/** Pure, bounded rectangle packing. Manually positioned widgets never enter this allocator. */
public final class HudLayout {
    public record Rect(int x, int y, int w, int h) {
        public boolean overlaps(Rect b) {
            return x < b.x + b.w + 4 && x + w + 4 > b.x
                    && y < b.y + b.h + 4 && y + h + 4 > b.y;
        }
    }

    private final List<Rect> occupied = new ArrayList<>();

    public void clear() { occupied.clear(); }
    public void reserve(Rect r) { occupied.add(r); }

    public Rect place(int preferredX, int preferredY, int width, int height, int screenWidth, int bottom) {
        int w = Math.max(1, Math.min(width, Math.max(1, screenWidth - 8)));
        int h = Math.max(1, Math.min(height, Math.max(1, bottom - 4)));
        int maxX = Math.max(4, screenWidth - w - 4), maxY = Math.max(4, bottom - h);
        int startX = Math.clamp(preferredX, 4, maxX), startY = Math.clamp(preferredY, 4, maxY);
        // First the preferred position; then other vertical gaps; finally another column.
        for (int pass = 0; pass < 2; pass++) {
            for (int x = pass == 0 ? startX : 4; x <= maxX; x += w + 8) {
                Rect preferred = new Rect(x, startY, w, h);
                if (free(preferred)) return preferred;
                for (int y = 4; y <= maxY; ) {
                    Rect r = new Rect(x, y, w, h);
                    int next = y;
                    for (Rect b : occupied) if (r.overlaps(b)) next = Math.max(next, b.y + b.h + 4);
                    if (next == y) return r;
                    y = next;
                }
                if (pass == 0) break;
            }
        }
        // Screen is genuinely full: remain visible rather than escape below the hotbar.
        return new Rect(startX, startY, w, h);
    }

    private boolean free(Rect r) {
        for (Rect b : occupied) if (r.overlaps(b)) return false;
        return true;
    }
}
