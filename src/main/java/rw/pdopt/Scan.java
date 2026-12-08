package rw.pdopt;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Finds the chunks that cost the most and trims them. */
final class Scan {
    record Spot(World w, int cx, int cz, int items, int mobs, int tiles, int score) {
    }

    private final PDOptimize pl;

    Scan(PDOptimize pl) {
        this.pl = pl;
    }

    private static boolean mob(Entity e) {
        return e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof ArmorStand);
    }

    List<Spot> top(int n) {
        List<Spot> all = new ArrayList<>();
        for (World w : Bukkit.getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                int items = 0, mobs = 0;
                for (Entity e : c.getEntities()) {
                    if (e instanceof Item) items++;
                    else if (mob(e)) mobs++;
                }
                int tiles = c.getTileEntities(false).length;
                int score = items + mobs * 2 + tiles / 3;
                if (score > 0) all.add(new Spot(w, c.getX(), c.getZ(), items, mobs, tiles, score));
            }
        }
        all.sort(Comparator.comparingInt(Spot::score).reversed());
        return all.size() > n ? new ArrayList<>(all.subList(0, n)) : all;
    }

    /** Removes the oldest dropped items when a chunk has too many. Returns how many were removed. */
    int fix() {
        var cfg = pl.getConfig();
        double div = Bukkit.getTPS()[0] < cfg.getDouble("lag-fix.low-tps", 17.0) ? 2.0 : 1.0;
        int maxItems = (int) Math.max(5, cfg.getInt("lag-fix.max-items-per-chunk", 60) / div);
        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                List<Item> items = new ArrayList<>();
                for (Entity e : c.getEntities()) if (e instanceof Item i) items.add(i);
                if (items.size() <= maxItems) continue;
                items.sort(Comparator.comparingInt(Item::getTicksLived).reversed());
                for (int i = 0; i < items.size() - maxItems; i++) {
                    items.get(i).remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    /** Removes every dropped item on the server. Returns how many were removed. */
    int clearAll() {
        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Item i : w.getEntitiesByClass(Item.class)) {
                i.remove();
                removed++;
            }
        }
        return removed;
    }
}
