package rw.pdopt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Mob Stack: mobs of the same kind that are close together merge into one mob with a number (Zombie x5). */
final class MobStack implements Listener {
    private final PDOptimize pl;
    private final NamespacedKey key;

    MobStack(PDOptimize pl) {
        this.pl = pl;
        this.key = new NamespacedKey(pl, "stack");
    }

    private int count(Entity e) {
        Integer n = e.getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        return n == null ? 1 : n;
    }

    private boolean stackable(Entity e) {
        if (!(e instanceof LivingEntity l) || e instanceof Boss || e.isInsideVehicle() || !e.getPassengers().isEmpty()) return false;
        if (e.customName() != null && !e.getPersistentDataContainer().has(key, PersistentDataType.INTEGER)) return false;
        if (e instanceof Tameable t && t.isTamed() || l.isLeashed() || e.getType() == EntityType.WITHER) return false;
        boolean animals = pl.getConfig().getBoolean("mob-stack.include-animals", false);
        return e instanceof Monster || (animals && e instanceof Animals);
    }

    private void label(Entity e, int n) {
        e.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, n);
        e.customName(PDOptimize.MM.deserialize(pl.getConfig().getString("mob-stack.name", "<white><type> <yellow>x<n>"),
                Placeholder.component("type", Component.translatable(e.getType().translationKey())),
                Placeholder.unparsed("n", String.valueOf(n))));
        e.setCustomNameVisible(true);
    }

    /** called every few seconds while Mob Stack is ON */
    void tick() {
        var cfg = pl.getConfig();
        double r2 = Math.pow(cfg.getDouble("mob-stack.radius", 6.0), 2);
        int max = Math.max(2, cfg.getInt("mob-stack.max", 20));
        for (World w : Bukkit.getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                Map<String, List<Entity>> groups = new java.util.HashMap<>();
                for (Entity e : c.getEntities()) {
                    if (!stackable(e)) continue;
                    String age = e instanceof Ageable a && !a.isAdult() ? "baby" : "adult";
                    groups.computeIfAbsent(e.getType().name() + age, k -> new ArrayList<>()).add(e);
                }
                for (List<Entity> list : groups.values()) {
                    if (list.size() < 2) continue;
                    for (int i = 0; i < list.size(); i++) {
                        Entity lead = list.get(i);
                        if (!lead.isValid()) continue;
                        int n = count(lead);
                        boolean grew = false;
                        for (int j = i + 1; j < list.size() && n < max; j++) {
                            Entity o = list.get(j);
                            if (!o.isValid() || o.getLocation().distanceSquared(lead.getLocation()) > r2) continue;
                            int add = count(o);
                            if (n + add > max) continue;
                            n += add;
                            o.remove();
                            grew = true;
                        }
                        if (grew) label(lead, n);
                    }
                }
            }
        }
    }

    /** A stacked mob dies: every drop and the experience are multiplied by the stack size. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent e) {
        int n = count(e.getEntity());
        if (n <= 1) return;
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack it : e.getDrops()) {
            int total = it.getAmount() * n, size = Math.max(1, it.getMaxStackSize());
            while (total > 0) {
                ItemStack c = it.clone();
                c.setAmount(Math.min(size, total));
                out.add(c);
                total -= c.getAmount();
            }
        }
        e.getDrops().clear();
        e.getDrops().addAll(out);
        e.setDroppedExp(e.getDroppedExp() * n);
    }
            }
