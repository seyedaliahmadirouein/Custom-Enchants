package ce;

import ce.anvil.AnvilListener;
import ce.cmd.CreateCmd;
import ce.cmd.CreateTab;
import ce.data.PDC;
import ce.hit.HitListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public final class CE extends JavaPlugin {

    private static CE inst;

    public static CE get() {
        return inst;
    }

    @Override
    public void onEnable() {
        inst = this;

        headerLog();

        // config defaults for visuals
        getConfig().addDefault("visual.enabled", true);
        getConfig().addDefault("visual.duration", 4); // seconds
        getConfig().options().copyDefaults(true);
        saveConfig();

        getLogger().info("Initializing helpers...");
        try {
            PDC.init(this);
        } catch (Exception ex) {
            getLogger().severe("Failed to init PDC: " + ex.getMessage());
        }

        // register command + tab
        if (getCommand("customenchants") != null) {
            CreateCmd cmd = new CreateCmd(this);
            CreateTab tab = new CreateTab();
            getCommand("customenchants").setExecutor(cmd);
            getCommand("customenchants").setTabCompleter(tab);
            getLogger().info("Command /customenchants registered with tab-completion");
        } else {
            getLogger().warning("Command 'customenchants' missing from plugin.yml!");
        }

        // listeners
        Bukkit.getPluginManager().registerEvents(new AnvilListener(), this);
        Bukkit.getPluginManager().registerEvents(new HitListener(), this);

        getLogger().info("Listeners registered");
        getLogger().info("Visuals enabled: " + isVisualEnabled() + " (duration: " + getVisualDuration() + "s)");
        footerLog(true);
    }

    @Override
    public void onDisable() {
        footerLog(false);
        inst = null;
    }

    private void headerLog() {
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bCustomEnchants&8] &aStarting CustomEnchants plugin..."));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bCustomEnchants&8] &7Spigot: &f" + Bukkit.getVersion()));
        Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                "&8[&bCustomEnchants&8] &7Java: &f" + System.getProperty("java.version")));
    }

    private void footerLog(boolean ok) {
        if (ok) {
            Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                    "&8[&bCustomEnchants&8] &aEnabled successfully ✔"));
        } else {
            Bukkit.getConsoleSender().sendMessage(ChatColor.translateAlternateColorCodes('&',
                    "&8[&bCustomEnchants&8] &cDisabled"));
        }
    }

    /** Convenience: is visual enabled in config */
    public boolean isVisualEnabled() {
        return getConfig().getBoolean("visual.enabled", true);
    }

    /** Convenience: visual duration seconds */
    public int getVisualDuration() {
        return Math.max(1, getConfig().getInt("visual.duration", 4));
    }
}
