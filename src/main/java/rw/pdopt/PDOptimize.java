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
        getServer().getScheduler().runTaskTimer(this, () -> {
            sec++;
            if (!on("lag-fix") || sec % Math.max(5, getConfig().getInt("lag-fix.interval-seconds", 30)) != 0) return;
            int r = scan.fix();
            if (r > 0 && getConfig().getBoolean("lag-fix.notify-admins", true)) {
                admins("<green>Auto fix removed <white>" + r + "<green> extra dropped items.");
            }
        }, 200L, 20L);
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
