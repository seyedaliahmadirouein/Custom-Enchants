package ce.anvil;

import ce.CE;
import ce.data.PDC;
import ce.util.Roman;
import ce.visual.ParticleRing;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class AnvilListener implements Listener {

    // helper: is this our CE enchanted book?
    private boolean isCEBook(ItemStack it) {
        return it != null && PDC.hasKey(it, "ce_mark");
    }

    // build a visible preview for client (no PDC copying here)
    private ItemStack buildPreview(ItemStack target, ItemStack book) {
        if (target == null || book == null) return null;
        ItemStack preview = target.clone();
        try {
            ItemMeta meta = preview.getItemMeta();
            if (meta == null) meta = Bukkit.getItemFactory().getItemMeta(preview.getType());

            String visibleName = meta.hasDisplayName() ? meta.getDisplayName() : prettifyMaterialName(preview.getType());
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + visibleName);

            String ceName = PDC.getString(book, "ce_name", "");
            int lvl = PDC.getInt(book, "ce_level", 1);
            meta.setLore(java.util.List.of(ChatColor.GRAY + ceName + " " + Roman.toRoman(Math.max(1, lvl))));

            try {
                preview.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            } catch (Throwable ignored) {}
            preview.setItemMeta(meta);
        } catch (Throwable ignored) {}
        return preview;
    }

    // recalc result slot based on current inputs
    private void recalcAnvil(AnvilInventory inv) {
        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);

        ItemStack item = null;
        ItemStack book = null;

        if (isCEBook(left)) book = left;
        if (isCEBook(right)) book = right;
        if (left != null && !isCEBook(left)) item = left;
        if (right != null && !isCEBook(right)) item = right;

        if (item == null || book == null) {
            inv.setItem(2, null);
            return;
        }

        // anti-stack
        if (PDC.hasKey(item, "ce_mark")) {
            inv.setItem(2, null);
            return;
        }

        ItemStack preview = buildPreview(item, book);
        inv.setItem(2, preview);
    }

    @EventHandler
    public void onPrepare(PrepareAnvilEvent e) {
        if (!(e.getInventory() instanceof AnvilInventory inv)) return;

        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);

        ItemStack item = null;
        ItemStack book = null;

        if (isCEBook(left)) book = left;
        if (isCEBook(right)) book = right;
        if (left != null && !isCEBook(left)) item = left;
        if (right != null && !isCEBook(right)) item = right;

        if (item == null || book == null) {
            e.setResult(null);
            return;
        }

        if (PDC.hasKey(item, "ce_mark")) {
            e.setResult(null);
            return;
        }

        ItemStack preview = buildPreview(item, book);
        e.setResult(preview);

        // schedule 1-tick re-set to help client recalc (common PrepareAnvil UI quirk)
        Bukkit.getScheduler().runTask(CE.get(), () -> {
            try {
                if (inv.getItem(0) == null || inv.getItem(1) == null) return;
                inv.setItem(2, preview == null ? null : preview.clone());
            } catch (Throwable ignored) {}
        });
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getInventory() instanceof AnvilInventory inv)) return;

        int raw = e.getRawSlot();

        // schedule recalc on changes in input slots
        if (raw == 0 || raw == 1) {
            Bukkit.getScheduler().runTask(CE.get(), () -> recalcAnvil(inv));
        }

        // handle taking the result (slot 2)
        if (raw == 2) {
            HumanEntity who = e.getWhoClicked();
            if (!(who instanceof Player)) { e.setCancelled(true); return; }
            Player p = (Player) who;

            ItemStack result = inv.getItem(2);
            ItemStack left = inv.getItem(0);
            ItemStack right = inv.getItem(1);

            ItemStack item = null;
            ItemStack book = null;

            if (isCEBook(left)) book = left;
            if (isCEBook(right)) book = right;
            if (left != null && !isCEBook(left)) item = left;
            if (right != null && !isCEBook(right)) item = right;

            if (item == null || book == null || result == null) {
                e.setCancelled(true);
                return;
            }

            // final anti-stack
            if (PDC.hasKey(item, "ce_mark")) {
                e.setCancelled(true);
                p.sendMessage(ChatColor.RED + "این آیتم قبلاً اینچنت شده است.");
                return;
            }

            // apply hidden data (PDC) from book -> result
            try {
                PDC.copy(book, result);

                // update visible meta properly
                ItemMeta meta = result.getItemMeta();
                if (meta == null) meta = Bukkit.getItemFactory().getItemMeta(result.getType());
                String visibleName = meta.hasDisplayName() ? meta.getDisplayName() : prettifyMaterialName(result.getType());
                meta.setDisplayName(ChatColor.LIGHT_PURPLE + visibleName);

                String ceName = PDC.getString(book, "ce_name", "");
                int lvl = PDC.getInt(book, "ce_level", 1);
                meta.setLore(java.util.List.of(ChatColor.GRAY + ceName + " " + Roman.toRoman(Math.max(1, lvl))));

                try {
                    result.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);
                    meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                } catch (Throwable ignored) {}

                result.setItemMeta(meta);

                // put final result into result slot (vanilla will handle removal of inputs)
                inv.setItem(2, result);

                // VISUAL: spawn particle around player if enabled in config
                if (CE.get().isVisualEnabled()) {
                    int secs = CE.get().getVisualDuration();
                    try {
                        ParticleRing.spawnAroundPlayer(p, secs);
                    } catch (Throwable ignored) {}
                }

            } catch (Throwable ex) {
                CE.get().getLogger().warning("Failed applying CE book: " + ex.getMessage());
                e.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        if (!(e.getInventory() instanceof AnvilInventory inv)) return;
        // schedule recalc next tick to allow client changes
        Bukkit.getScheduler().runTask(CE.get(), () -> recalcAnvil(inv));
    }

    // prettify material name for display
    private String prettifyMaterialName(Material m) {
        String raw = m.name().toLowerCase().replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String s : raw.split(" ")) {
            if (s.isEmpty()) continue;
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }
}
