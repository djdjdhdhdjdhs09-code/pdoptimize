package rw.pdopt;

import org.bukkit.Bukkit;
import org.bukkit.World;

/** Lowers the view distance while the server is slow and raises it again when it recovers. */
final class SmartView {
    private final PDOptimize pl;
    private int def = -1;
    private boolean changed;

    SmartView(PDOptimize pl) {
        this.pl = pl;
    }

    private int max() {
        if (def < 0) def = Bukkit.getViewDistance();
        int m = pl.getConfig().getInt("smart-view.max", 0);
        return m > 0 ? m : def;
    }

    void tick() {
        var cfg = pl.getConfig();
        int max = max();
        int min = Math.min(max, Math.max(2, cfg.getInt("smart-view.min", 6)));
        double mspt = Bukkit.getAverageTickTime();
        boolean slow = mspt > cfg.getDouble("smart-view.low-mspt", 40.0);
        boolean fast = mspt < cfg.getDouble("smart-view.high-mspt", 30.0);
        for (World w : Bukkit.getWorlds()) {
            int cur = w.getViewDistance();
            int next = cur;
            if (slow && cur > min) next = Math.max(min, cur - 2);
            else if (fast && cur < max) next = Math.min(max, cur + 1);
            if (next != cur) {
                w.setViewDistance(next);
                changed = true;
            }
        }
    }

    /** Auto Fix turned OFF (or server stopping): give the normal view distance back. */
    void restore() {
        if (!changed) return;
        int max = max();
        for (World w : Bukkit.getWorlds()) w.setViewDistance(max);
        changed = false;
    }
}
