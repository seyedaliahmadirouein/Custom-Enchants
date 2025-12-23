package ce.hit;

import ce.data.PDC;
import ce.effect.Effects;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class HitListener implements Listener {

    @EventHandler
    public void onHit(EntityDamageByEntityEvent e) {
        try {
            if (!(e.getDamager() instanceof Player)) return;
            Player attacker = (Player) e.getDamager();
            Entity victim = e.getEntity();

            var item = attacker.getInventory().getItemInMainHand();
            if (item == null) return;
            if (!PDC.hasKey(item, "ce_mark")) return;

            int lvl = PDC.getInt(item, "ce_level", 1);
            String effects = PDC.getString(item, "ce_effects", "");
            if (effects.isBlank()) return;

            String[] parts = effects.split(";");
            for (String code : parts) {
                if (code == null || code.isBlank()) continue;
                Effects.applyByCode(code, attacker, victim, lvl);
            }
        } catch (Throwable ex) {
            org.bukkit.Bukkit.getConsoleSender().sendMessage(org.bukkit.ChatColor.RED + "[CustomEnchants] HitListener error: " + ex.getMessage());
        }
    }
}
