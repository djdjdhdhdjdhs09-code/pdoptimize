package rw.pdopt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PDOptimize extends JavaPlugin implements CommandExecutor {
    static final MiniMessage MM = MiniMessage.miniMessage();
    private Scan scan;
    private Gui gui;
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
        getServer().getPluginManager().registerEvents(new Spawns(this), this);
        getCommand("pdoptimize").setExecutor(this);
        getServer().getScheduler().runTaskTimer(this, this::everySecond, 200L, 20L);
    }

    private void everySecond() {
        var cfg = getConfig();
        int every = Math.max(30, cfg.getInt("item-clear.interval-seconds", 300));
        if (!on("lag-fix")) {
            clearLeft = every;
            return;
        }
        sec++;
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
        } else if (s instanceof Player p) {
            gui.open(p);
        } else {
            s.sendMessage(Component.text("Players only."));
        }
        return true;
    }
}
