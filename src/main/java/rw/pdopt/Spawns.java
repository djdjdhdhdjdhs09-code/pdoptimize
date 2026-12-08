package rw.pdopt;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.HashSet;
import java.util.Set;

/** Auto Fix ON = mobs do not spawn by themselves. Spawn eggs, commands and plugins still work. */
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
            reasons = new HashSet<>(pl.getConfig().getStringList("lag-fix.block-spawn-reasons"));
        }
        return reasons;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (pl.on("lag-fix") && reasons().contains(e.getSpawnReason().name())) e.setCancelled(true);
    }
}
