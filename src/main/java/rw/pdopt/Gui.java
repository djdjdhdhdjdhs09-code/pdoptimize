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
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/** The /pdoptimize menu (Dialog screen, same style as RWLogin): stats on top, toggle buttons, Close. */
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

    private static DialogBody line(String s) {
        return DialogBody.plainMessage(c(s));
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

    /** A button that shows ON / OFF on itself and flips when clicked. */
    private ActionButton toggle(Player p, String name, String feature) {
        String state = pl.on(feature) ? "<green><bold>ON" : "<red><bold>OFF";
        return ActionButton.create(c("<white>" + name + "  " + state), null, 200,
                DialogAction.customClick((view, audience) -> Bukkit.getScheduler().runTask(pl, () -> {
                    pl.toggle(feature);
                    open(p);
                }), ONCE));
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
        ActionButton auto = toggle(p, "Auto Fix", "lag-fix");
        ActionButton stack = toggle(p, "Mob Stack", "mob-stack");
        ActionButton items = toggle(p, "Item Stack", "item-stack");
        ActionButton close = ActionButton.create(c("<gray>Close"), null, 200, null);
        p.showDialog(Dialog.create(f -> f.empty()
                .base(DialogBase.builder(c(TITLE)).canCloseWithEscape(true).body(body).build())
                .type(DialogType.multiAction(List.of(auto, stack, items), close, 1))));
    }
}
