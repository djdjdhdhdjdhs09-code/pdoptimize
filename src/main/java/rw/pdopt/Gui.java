package rw.pdopt;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/** The /pdoptimize menu (Dialog screens, same style as RWLogin). */
final class Gui {
    private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).build();
    private static final String TITLE = "<gradient:#ff5555:#ffaa00><bold>PD.Optimize</bold></gradient>";
    private final PDOptimize pl;

    Gui(PDOptimize pl) {
        this.pl = pl;
    }

    private static Component c(String mini) {
        return PDOptimize.MM.deserialize(mini);
    }

    private ActionButton btn(String label, Runnable r) {
        return ActionButton.create(c(label), null, 200,
                DialogAction.customClick((view, audience) -> Bukkit.getScheduler().runTask(pl, r), ONCE));
    }

    private void show(Player p, String title, List<DialogBody> body, List<ActionButton> actions) {
        ActionButton close = ActionButton.create(c("<gray>Close"), null, 200, null);
        p.showDialog(Dialog.create(f -> f.empty()
                .base(DialogBase.builder(c(title)).canCloseWithEscape(true).body(body).build())
                .type(DialogType.multiAction(actions, close, 1))));
    }

    private static String cpu() {
        try {
            var os = (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            double v = os.getProcessCpuLoad();
            if (v < 0) return "<gray>...";
            int pct = (int) Math.round(v * 100);
            return (pct < 60 ? "<green>" : pct < 85 ? "<yellow>" : "<red>") + pct + "%";
        } catch (RuntimeException | LinkageError e) {
            return "<gray>n/a";
        }
    }

    private static DialogBody line(String s) {
        return DialogBody.plainMessage(c(s));
    }

    void open(Player p) {
        double tps = Math.min(20, Bukkit.getTPS()[0]);
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        int pct = (int) (used * 100 / Math.max(1, max));
        int ents = 0, chunks = 0;
        for (World w : Bukkit.getWorlds()) {
            ents += w.getEntityCount();
            chunks += w.getLoadedChunks().length;
        }
        String tc = tps >= 19 ? "<green>" : tps >= 15 ? "<yellow>" : "<red>";
        String rc = pct < 70 ? "<green>" : pct < 90 ? "<yellow>" : "<red>";
        List<DialogBody> body = new ArrayList<>();
        body.add(line("<gold>TPS " + tc + String.format("%.1f", tps) + " <dark_gray>|</dark_gray> <gold>MSPT <white>" + String.format("%.1f", Bukkit.getAverageTickTime())));
        body.add(line("<gold>RAM " + rc + used + "/" + max + " MB (" + pct + "%) <dark_gray>|</dark_gray> <gold>CPU " + cpu()));
        body.add(line("<gold>Players <white>" + Bukkit.getOnlinePlayers().size() + " <dark_gray>|</dark_gray> <gold>Entities <white>" + ents + " <dark_gray>|</dark_gray> <gold>Chunks <white>" + chunks));
        List<ActionButton> a = new ArrayList<>();
        boolean fix = pl.on("lag-fix");
        a.add(btn("<white>Lag Finder + Auto Fix  " + (fix ? "<green><bold>ON" : "<red><bold>OFF"), () -> {
            pl.toggle("lag-fix");
            p.sendActionBar(c(pl.on("lag-fix") ? "<green><bold>ON" : "<red><bold>OFF"));
            pl.tell(p, "Lag Finder + Auto Fix: " + (pl.on("lag-fix") ? "<green><bold>ON" : "<red><bold>OFF"));
            open(p);
        }));
        a.add(btn("<aqua>Lag Spots (teleport)", () -> spots(p)));
        a.add(btn("<gold>Fix Now", () -> {
            int[] r = pl.scan().fix();
            pl.tell(p, "<green>Removed <white>" + r[0] + "<green> items and <white>" + r[1] + "<green> extra mobs.");
            open(p);
        }));
        a.add(btn("<yellow>Refresh", () -> open(p)));
        show(p, TITLE, body, a);
    }

    private void spots(Player p) {
        List<Scan.Spot> top = pl.scan().top(6);
        List<DialogBody> body = new ArrayList<>();
        List<ActionButton> a = new ArrayList<>();
        if (top.isEmpty()) body.add(line("<green>No heavy chunks found."));
        else body.add(line("<gray>Heaviest chunks. Press a button to go there."));
        int n = 1;
        for (Scan.Spot s : top) {
            String col = s.score() > 150 ? "<red>" : s.score() > 60 ? "<yellow>" : "<green>";
            int x = s.cx() * 16 + 8, z = s.cz() * 16 + 8;
            a.add(btn(col + "#" + n++ + " <white>" + s.w().getName() + " " + x + ", " + z + " <gray>(items " + s.items() + ", mobs " + s.mobs() + ", blocks " + s.tiles() + ")", () -> {
                Location at = new Location(s.w(), x + 0.5, s.w().getHighestBlockYAt(x, z) + 1, z + 0.5);
                p.teleportAsync(at);
            }));
        }
        a.add(btn("<gray>Back", () -> open(p)));
        show(p, TITLE, body, a);
    }
          }
