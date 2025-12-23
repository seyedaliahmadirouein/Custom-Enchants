package ce.cmd;

import ce.CE;
import ce.data.PDC;
import ce.effect.Effects;
import ce.util.Roman;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class CreateCmd implements CommandExecutor {

    private final CE plugin;

    public CreateCmd(CE plugin) { this.plugin = plugin; }

    private void sendUsage(CommandSender s) {
        s.sendMessage(ChatColor.YELLOW + "Usage: /customenchants create <name> lvl <level> effects <e1,e2,..> apply <A,B,..>");
        s.sendMessage(ChatColor.GRAY + "Example: /customenchants create Chaos lvl 3 effects Explode,Glow:RED:4 apply SWORD");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("CustomEnchants.create") && !sender.isOp()) {
            sender.sendMessage(ChatColor.RED + "You don't have permission.");
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Only players may run this command.");
            return true;
        }
        if (args.length < 2) {
            sendUsage(sender);
            return true;
        }
        if (!args[0].equalsIgnoreCase("create")) {
            sendUsage(sender);
            return true;
        }

        // flexible parsing but require at least name and effects or shorthand
        String name = args.length > 1 ? args[1] : null;
        if (name == null || name.isBlank()) {
            sendUsage(sender);
            return true;
        }
        name = cleanName(name);

        // default values
        int lvl = 1;
        List<String> effectTokens = new ArrayList<>();
        List<String> applyList = new ArrayList<>();
        applyList.add("ALL");

        // simple keyword-aware parse (order-insensitive)
        List<String> rest = new ArrayList<>();
        for (int i = 2; i < args.length; i++) rest.add(args[i]);

        for (int i = 0; i < rest.size(); i++) {
            String t = rest.get(i);
            if (t.equalsIgnoreCase("lvl") && i+1 < rest.size()) {
                try { lvl = Math.max(1, Integer.parseInt(rest.get(i+1))); } catch (NumberFormatException ignored) {}
                i++; continue;
            }
            if (t.equalsIgnoreCase("effects") && i+1 < rest.size()) {
                String raw = rest.get(i+1);
                // effects may be comma separated or space separated until next keyword
                StringBuilder sb = new StringBuilder(raw);
                int j = i+2;
                while (j < rest.size() && !rest.get(j).equalsIgnoreCase("apply") && !rest.get(j).equalsIgnoreCase("lvl")) {
                    sb.append(' ').append(rest.get(j));
                    j++;
                }
                String combined = sb.toString();
                effectTokens.addAll(splitComma(combined));
                i = j-1;
                continue;
            }
            if (t.equalsIgnoreCase("apply") && i+1 < rest.size()) {
                String raw = rest.get(i+1);
                applyList = splitComma(raw);
                int j = i+2;
                while (j < rest.size() && !rest.get(j).equalsIgnoreCase("effects") && !rest.get(j).equalsIgnoreCase("lvl")) {
                    applyList.addAll(splitComma(rest.get(j)));
                    j++;
                }
                i = j-1;
                continue;
            }

            // fallback: if token looks like effect (name or name:arg)
            if (Effects.allowedNames().contains(t.toLowerCase(Locale.ROOT)) || t.contains(":")) {
                effectTokens.add(t);
                continue;
            }

            // if numeric and we don't have lvl yet
            if (t.matches("\\d+") && lvl == 1) {
                try { lvl = Math.max(1, Integer.parseInt(t)); } catch (NumberFormatException ignored) {}
                continue;
            }
        }

        if (effectTokens.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "No effects specified. Use 'effects' keyword or provide effect names.");
            sendUsage(sender);
            return true;
        }

        // validate and convert tokens to canonical codes
        List<String> canonical = new ArrayList<>();
        for (String tok : effectTokens) {
            String code = Effects.parseToCode(tok);
            if (code == null) {
                sender.sendMessage(ChatColor.RED + "Unknown effect token: " + tok);
                sender.sendMessage(ChatColor.GRAY + "Allowed: " + String.join(", ", Effects.allowedNames()));
                return true;
            }
            canonical.add(code);
        }

        // Build enchanted book
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = book.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.YELLOW + "Enchant Book");
            meta.setLore(java.util.List.of(ChatColor.GRAY + name + " " + Roman.toRoman(Math.max(1, lvl))));
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            book.setItemMeta(meta);
        }

        // Hidden data to PDC
        PDC.setString(book, "ce_name", name);
        PDC.setInt(book, "ce_level", Math.max(1, lvl));
        PDC.setString(book, "ce_apply", String.join(",", applyList));
        PDC.setString(book, "ce_effects", String.join(";", canonical));
        PDC.setString(book, "ce_mark", "1");

        Map<Integer, ItemStack> leftover = p.getInventory().addItem(book);
        if (!leftover.isEmpty()) p.getWorld().dropItemNaturally(p.getLocation(), book);

        sender.sendMessage(ChatColor.GREEN + "Custom Enchant Book created: " + name + " (lvl " + lvl + ")");
        return true;
    }

    private static List<String> splitComma(String raw) {
        if (raw == null || raw.isBlank()) return new ArrayList<>();
        String[] parts = raw.split(",");
        List<String> out = new ArrayList<>();
        for (String s : parts) {
            String t = s.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private static String cleanName(String n) {
        n = n.trim();
        if (n.isEmpty()) return "Enchant";
        String first = n.substring(0,1).toUpperCase(Locale.ROOT);
        String rest = n.length() > 1 ? n.substring(1).toLowerCase(Locale.ROOT) : "";
        return first + rest;
    }
}
