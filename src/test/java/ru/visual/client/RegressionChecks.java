package ru.visual.client;

import ru.visual.client.util.HudLayout;
import ru.visual.client.util.WorkBudget;
import ru.visual.client.util.Cps;
import ru.visual.client.setting.NumSetting;
import ru.visual.client.setting.ModeSetting;

/** Dependency-free regression checks run by Gradle check, including in GitHub Actions. */
public final class RegressionChecks {
    private static int checks;
    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        HudLayout layout = new HudLayout();
        var keyboard = layout.place(4, 130, 78, 100, 480, 220);
        layout.reserve(keyboard);
        var inventory = layout.place(4, 110, 168, 60, 480, 220);
        require(!inventory.overlaps(keyboard), "Inventory must not be pushed under the keyboard");
        require(inventory.y() + inventory.h() <= 220, "Inventory must remain above the safe bottom");
        layout.clear();
        var before = layout.place(4, 100, 168, 60, 480, 220);
        // A manually moved keyboard is intentionally NOT reserved.
        var after = layout.place(4, 100, 168, 60, 480, 220);
        require(before.equals(after), "Manual widget position must not change automatic placement");
        for (int width : new int[]{240, 320, 640, 1280}) {
            for (int height : new int[]{100, 180, 360}) {
                layout.clear();
                for (int i = 0; i < 20; i++) {
                    var r = layout.place(4, i * 45, 150, 50, width, height);
                    require(r.x() >= 4 && r.x() + r.w() <= width - 4, "HUD horizontal bounds");
                    require(r.y() >= 4 && r.y() + r.h() <= height, "HUD vertical bounds even when full");
                    layout.reserve(r);
                }
            }
        }
        WorkBudget budget = new WorkBudget();
        require(budget.take(100, 1000, 128, 48) == 48, "Mass effect cap");
        require(budget.take(101, 1000, 128, 48) == 48, "Second effect cap");
        require(budget.take(102, 1000, 128, 48) == 32, "Total work cap");
        require(budget.take(103, 1, 128, 48) == 0, "Exhausted budget");
        require(budget.take(50_000_100L, 9, 128, 48) == 9, "Next time window");
        budget.reset();
        require(budget.take(104, 200, 128, 48) == 48, "Reset on world change");
        require(budget.take(105, -1, 128, 48) == 0, "Malformed count never creates negative work");
        require(budget.take(90, 1, 128, 48) == 1, "Clock rollback resets window");
        NumSetting n = new NumSetting("test", "test", 2, 0, 10, 0.5);
        n.set(Double.NaN); require(n.get() == 2, "NaN must not poison config");
        n.set(Double.POSITIVE_INFINITY); require(n.get() == 2, "Infinity must not poison config");
        n.set(50); require(n.get() == 10, "Clamp maximum");
        n.set(-10); require(n.get() == 0, "Clamp minimum");
        n.set(1.3); require(n.get() == 1.5, "Step rounding");
        n.reset(); require(n.get() == 2, "Default reset");
        ModeSetting mode = new ModeSetting("test", "test", "a", "a", "b");
        mode.set("bad"); require(mode.is("a"), "Unknown config mode must preserve default");
        mode.cycle(-1); require(mode.is("b"), "Reverse cycling wraps");
        Cps.reset();
        require(Cps.left() == 0 && Cps.right() == 0, "New world has no old clicks");
        Cps.click(0); Cps.click(1);
        require(Cps.left() == 1 && Cps.right() == 1, "Count both mouse buttons independently");
        Cps.click(2);
        require(Cps.left() == 1 && Cps.right() == 1, "Ignore unrelated mouse buttons");
        for (int i = 0; i < 2000; i++) { Cps.click(0); Cps.click(1); }
        require(Cps.left() <= 1024 && Cps.right() <= 1024, "Click queues have a hard capacity");
        Cps.reset();
        require(Cps.left() == 0 && Cps.right() == 0, "Reset drops all click history");
        System.out.println("Regression checks passed: " + checks);
    }
}
