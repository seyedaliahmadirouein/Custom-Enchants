package ce.data;

import ce.CE;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class PDC {

    private static CE plugin;

    public static void init(CE pl) {
        plugin = pl;
    }

    private static NamespacedKey key(String k) {
        return new NamespacedKey(plugin, k);
    }

    public static boolean hasKey(ItemStack item, String k) {
        if (item == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        try {
            return meta.getPersistentDataContainer().has(key(k), PersistentDataType.STRING);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setString(ItemStack item, String k, String value) {
        if (item == null) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        try {
            meta.getPersistentDataContainer().set(key(k), PersistentDataType.STRING, value == null ? "" : value);
            item.setItemMeta(meta);
        } catch (Throwable ignored) {}
    }

    public static String getString(ItemStack item, String k, String def) {
        if (item == null) return def;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return def;
        try {
            return meta.getPersistentDataContainer().getOrDefault(key(k), PersistentDataType.STRING, def);
        } catch (Throwable t) {
            return def;
        }
    }

    public static String getString(ItemStack item, String k) {
        return getString(item, k, "");
    }

    public static void setInt(ItemStack item, String k, int value) {
        setString(item, k, Integer.toString(value));
    }

    public static int getInt(ItemStack item, String k, int def) {
        String s = getString(item, k, null);
        if (s == null || s.isEmpty()) return def;
        try { return Integer.parseInt(s); } catch (NumberFormatException ex) { return def; }
    }

    public static int getInt(ItemStack item, String k) {
        return getInt(item, k, 0);
    }

    // copy ce_* keys from from->to
    public static void copy(ItemStack from, ItemStack to) {
        if (from == null || to == null) return;
        try {
            if (hasKey(from, "ce_name")) setString(to, "ce_name", getString(from, "ce_name", ""));
            if (hasKey(from, "ce_level")) setInt(to, "ce_level", getInt(from, "ce_level", 1));
            if (hasKey(from, "ce_apply")) setString(to, "ce_apply", getString(from, "ce_apply", "ALL"));
            if (hasKey(from, "ce_effects")) setString(to, "ce_effects", getString(from, "ce_effects", ""));
            setString(to, "ce_mark", "1");
        } catch (Throwable ignored) {}
    }
}
