package rw.pdopt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PDOptimize extends JavaPlugin implements CommandExecutor {
    static final MiniMessage MM = MiniMessage.miniMessage();
    private Scan scan;
    private Gui gui;
    private SmartView view;
    private Watch watch;
    private MobStack stack;
    private ItemStacker items;
    private int stackSec;
    private int itemSec;
    private int sec;
    private int clearLeft = 300;

    Scan scan() {
        return scan;
    }

    boolean on(String feature) {
        return getConfig().getBoolean("features." + feature, true);
    }

    void toggle(String feature) {
        getConfig().set("features." + feature, !on(feature));
        saveConfig();
    }

    void tell(CommandSender s, String mini) {
        s.sendMessage(MM.deserialize("<gradient:#ff5555:#ffaa00><bold>PD.Optimize</bold></gradient> <dark_gray>┃</dark_gray> <white>" + mini));
    }

    void admins(String mini) {
        for (Player p : Bukkit.getOnlinePlayers()) if (p.hasPermission("pdoptimize.admin")) tell(p, mini);
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        scan = new Scan(this);
        gui = new Gui(this);
        view = new SmartView(this);
        watch = new Watch(this);
        stack = new MobStack(this);
        items = new ItemStacker(this);
        getServer().getPluginManager().registerEvents(new Spawns(this), this);
        getServer().getPluginManager().registerEvents(watch, this);
        getServer().getPluginManager().registerEvents(stack, this);
        getCommand("pdoptimize").setExecutor(this);
        getServer().getScheduler().runTaskTimer(this, this::everySecond, 200L, 20L);
    }

    @Override
    public void onDisable() {
        if (view != null) view.restore();
    }

    private void everySecond() {
        var cfg = getConfig();
        int every = Math.max(30, cfg.getInt("item-clear.interval-seconds", 300));
        if (on("mob-stack") && ++stackSec % Math.max(1, cfg.getInt("mob-stack.interval-seconds", 3)) == 0) stack.tick();
        if (on("item-stack") && ++itemSec % Math.max(1, cfg.getInt("item-stack.interval-seconds", 3)) == 0) items.tick();
        if (!on("lag-fix")) {
            clearLeft = every;
            view.restore();
            return;
        }
        sec++;
        int vi = Math.max(5, cfg.getInt("smart-view.interval-seconds", 15));
        if (cfg.getBoolean("smart-view.enabled", true) && sec % vi == 0) view.tick();
        int wi = Math.max(5, cfg.getInt("watch.interval-seconds", 10));
        if (cfg.getBoolean("watch.enabled", true) && sec % wi == 0) watch.check(wi);
        if (sec % Math.max(5, cfg.getInt("lag-fix.interval-seconds", 30)) == 0) {
            int r = scan.fix();
            if (r > 0 && cfg.getBoolean("lag-fix.notify-admins", true)) {
                admins("<green>Auto fix removed <white>" + r + "<green> extra dropped items.");
            }
        }
        if (!cfg.getBoolean("item-clear.enabled", true)) return;
        if (clearLeft <= 0) clearLeft = every;
        clearLeft--;
        if (clearLeft >= 1 && clearLeft <= cfg.getInt("item-clear.countdown-from", 10)) {
            broadcast(cfg.getString("item-clear.warning", "<gold>Items will be cleared in <red><n></red> seconds!")
                    .replace("<n>", String.valueOf(clearLeft)));
        } else if (clearLeft == 0) {
            int n = scan.clearAll();
            broadcast(cfg.getString("item-clear.done", "<green>Cleared <white><n></white> items.").replace("<n>", String.valueOf(n)));
        }
    }

    void broadcast(String mini) {
        Bukkit.broadcast(MM.deserialize(mini));
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!s.hasPermission("pdoptimize.admin")) {
            s.sendMessage(Component.text("No permission."));
            return true;
        }
        String sub = a.length == 0 ? "" : a[0].toLowerCase();
        if (sub.equals("spots")) {
            spots(s);
        } else if (sub.equals("tp") && a.length == 4 && s instanceof Player p) {
            World w = Bukkit.getWorld(a[1]);
            try {
                int x = Integer.parseInt(a[2]), z = Integer.parseInt(a[3]);
                if (w != null) p.teleportAsync(new Location(w, x + 0.5, w.getHighestBlockYAt(x, z) + 1, z + 0.5));
            } catch (NumberFormatException ignored) {
            }
        } else if (s instanceof Player p) {
            gui.open(p);
        } else {
            s.sendMessage(Component.text("Players only."));
        }
        return true;
    }

    /** /pdoptimize spots: the heaviest chunks, click one to teleport. */
    private void spots(CommandSender s) {
        var top = scan.top(8);
        tell(s, top.isEmpty() ? "<green>No heavy chunks found." : "<gold>Heaviest chunks <gray>(click to teleport):");
        int n = 1;
        for (Scan.Spot sp : top) {
            int x = sp.cx() * 16 + 8, z = sp.cz() * 16 + 8;
            String col = sp.score() > 150 ? "<red>" : sp.score() > 60 ? "<yellow>" : "<green>";
            s.sendMessage(MM.deserialize(col + "#" + n++ + " <click:run_command:'/pdoptimize tp " + sp.w().getName() + " " + x + " " + z
                    + "'><hover:show_text:'<aqua>Click to teleport'><white>" + sp.w().getName() + " " + x + ", " + z
                    + " <gray>(items " + sp.items() + ", mobs " + sp.mobs() + ", blocks " + sp.tiles() + ") <aqua>[Teleport]</hover></click>"));
        }
    }
}
