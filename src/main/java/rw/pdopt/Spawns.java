package rw.pdopt;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Auto Fix ON = only spawn-percent % of the natural mob spawns are allowed. Spawners, eggs, commands and plugins are not touched. */
final class Spawns implements Listener {
    private final PDOptimize pl;
    private Set<String> reasons = new HashSet<>();
    private long loaded;

    Spawns(PDOptimize pl) {
        this.pl = pl;
    }

    private Set<String> reasons() {
        long now = System.currentTimeMillis();
        if (now - loaded > 5000) {
            loaded = now;
            reasons = new HashSet<>(pl.getConfig().getStringList("lag-fix.reduce-spawn-reasons"));
        }
        return reasons;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (!pl.on("lag-fix") || !reasons().contains(e.getSpawnReason().name())) return;
        double keep = Math.max(0, Math.min(100, pl.getConfig().getDouble("lag-fix.spawn-percent", 25)));
        if (ThreadLocalRandom.current().nextDouble() * 100 >= keep) e.setCancelled(true);
    }
}
