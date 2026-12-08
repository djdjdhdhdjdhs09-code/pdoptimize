package rw.pdopt;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Hopper;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockRedstoneEvent;

import java.util.HashMap;
import java.util.Map;

/** Finds hoppers and redstone clocks that lag the server and tells the admins (click to teleport). */
final class Watch implements Listener {
    private final PDOptimize pl;
    private final Map<String, int[]> redstone = new HashMap<>();
    private final Map<String, Long> told = new HashMap<>();
    private int round;

    Watch(PDOptimize pl) {
        this.pl = pl;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRedstone(BlockRedstoneEvent e) {
        if (!pl.on("lag-fix")) return;
        var b = e.getBlock();
        redstone.computeIfAbsent(b.getWorld().getName() + " " + (b.getX() >> 4) + " " + (b.getZ() >> 4), k -> new int[1])[0]++;
    }

    private void alert(String key, String what) {
        long now = System.currentTimeMillis();
        Long last = told.get(key + what);
        if (last != null && now - last < 300_000) return;
        told.put(key + what, now);
        String[] p = key.split(" ");
        int x = Integer.parseInt(p[1]) * 16 + 8, z = Integer.parseInt(p[2]) * 16 + 8;
        pl.admins("<red>" + what + " <white>" + p[0] + " " + x + ", " + z + " <click:run_command:'/pdoptimize tp " + p[0] + " " + x + " " + z
                + "'><hover:show_text:'<aqua>Click to teleport'><aqua>[Teleport]</hover></click>");
    }

    /** called every few seconds while Auto Fix is ON */
    void check(int seconds) {
        var cfg = pl.getConfig();
        int limit = cfg.getInt("watch.redstone-per-second", 150) * Math.max(1, seconds);
        for (var en : redstone.entrySet()) {
            if (en.getValue()[0] > limit) alert(en.getKey(), "Redstone clock lag (" + en.getValue()[0] / Math.max(1, seconds) + "/s)");
        }
        redstone.clear();
        if (++round % 6 != 0) return;
        int maxHoppers = cfg.getInt("watch.hoppers-per-chunk", 40);
        for (World w : Bukkit.getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                int n = 0;
                for (BlockState s : c.getTileEntities(false)) if (s instanceof Hopper) n++;
                if (n > maxHoppers) alert(w.getName() + " " + c.getX() + " " + c.getZ(), "Too many hoppers (" + n + ")");
            }
        }
    }
            }
