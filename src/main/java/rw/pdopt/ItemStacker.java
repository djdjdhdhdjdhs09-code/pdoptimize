package rw.pdopt;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Item Stack: dropped items of the same kind that are close together merge into one big stack (Diamond x300). */
final class ItemStacker {
    private final PDOptimize pl;
    private final NamespacedKey key;

    ItemStacker(PDOptimize pl) {
        this.pl = pl;
        this.key = new NamespacedKey(pl, "istack");
    }

    private boolean ours(Item i) {
        return i.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    private void label(Item i) {
        int n = i.getItemStack().getAmount();
        if (n <= 1) {
            if (ours(i)) {
                i.getPersistentDataContainer().remove(key);
                i.customName(null);
                i.setCustomNameVisible(false);
            }
            return;
        }
        i.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        i.customName(PDOptimize.MM.deserialize(pl.getConfig().getString("item-stack.name", "<white><type> <yellow>x<n>"),
                Placeholder.component("type", i.getItemStack().effectiveName()),
                Placeholder.unparsed("n", String.valueOf(n))));
        i.setCustomNameVisible(true);
    }

    /** called every few seconds while Item Stack is ON */
    void tick() {
        var cfg = pl.getConfig();
        double r2 = Math.pow(cfg.getDouble("item-stack.radius", 6.0), 2);
        int max = Math.max(2, cfg.getInt("item-stack.max", 500));
        for (World w : Bukkit.getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                List<Item> items = new ArrayList<>();
                for (Entity e : c.getEntities()) {
                    if (e instanceof Item i && i.isValid() && i.getPickupDelay() < 1000
                            && (i.customName() == null || ours(i))) items.add(i);
                }
                for (int a = 0; a < items.size(); a++) {
                    Item lead = items.get(a);
                    if (!lead.isValid()) continue;
                    ItemStack ls = lead.getItemStack();
                    int n = ls.getAmount();
                    boolean grew = false;
                    for (int b = a + 1; b < items.size() && n < max; b++) {
                        Item o = items.get(b);
                        if (!o.isValid() || o.getLocation().distanceSquared(lead.getLocation()) > r2) continue;
                        ItemStack os = o.getItemStack();
                        if (!os.isSimilar(ls) || n + os.getAmount() > max) continue;
                        n += os.getAmount();
                        o.remove();
                        grew = true;
                    }
                    if (grew) {
                        ItemStack ns = ls.clone();
                        ns.setAmount(n);
                        lead.setItemStack(ns);
                    }
                    label(lead);
                }
            }
        }
    }
                      }
