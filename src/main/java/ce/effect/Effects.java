package ce.effect;

import ce.CE;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

/**
 * Effects - collection of safe, performant custom effects for Spigot 1.21
 */
public final class Effects {

    private Effects() {}

    private static final Map<String, String> NAME_TO_CODE = new HashMap<>();
    static {
        NAME_TO_CODE.put("fire","1");
        NAME_TO_CODE.put("fireaspect","1");
        NAME_TO_CODE.put("glow","2");
        NAME_TO_CODE.put("explode","3");
        NAME_TO_CODE.put("fly","4");
        NAME_TO_CODE.put("detain","5");
        NAME_TO_CODE.put("drop","6");
        NAME_TO_CODE.put("slow","7");
        NAME_TO_CODE.put("lag","8");
        NAME_TO_CODE.put("anvil","9");
        NAME_TO_CODE.put("shockwave","10");
        NAME_TO_CODE.put("lightning","11");
        NAME_TO_CODE.put("shield","12");
        NAME_TO_CODE.put("summon","13");
        NAME_TO_CODE.put("poisoncloud","14");
        NAME_TO_CODE.put("reflect","15");
        NAME_TO_CODE.put("root","16");
        NAME_TO_CODE.put("chain","17");
        NAME_TO_CODE.put("bleed","18");
    }

    public static Collection<String> allowedNames() {
        return NAME_TO_CODE.keySet();
    }

    public static String parseToCode(String raw) {
        if (raw == null) return null;
        raw = raw.trim();
        if (raw.isEmpty()) return null;
        String[] parts = raw.split(":",2);
        String name = parts[0].trim().toLowerCase(Locale.ROOT);
        String arg = parts.length>1?parts[1].trim():"";
        String base = NAME_TO_CODE.get(name);
        if (base == null) return null;

        if (base.equals("2")) { // glow: COLOR[:seconds] (color preserved but unused for safety)
            String sec = "";
            String[] a = arg.split(":",2);
            if (a.length > 1) sec = a[1];
            return "2:" + (a.length>0? a[0] : "WHITE") + (sec.isEmpty() ? "" : ":"+sec);
        } else if (base.equals("4")) {
            String h = arg.isEmpty() ? "4" : arg;
            return "4:" + h;
        } else if (base.equals("5") || base.equals("7") || base.equals("16")) {
            String s = arg.isEmpty() ? "3" : arg;
            return base + ":" + s;
        } else if (base.equals("17")) {
            String b = arg.isEmpty() ? "3:6" : arg;
            return "17:" + b;
        } else if (base.equals("18")) {
            String p = arg.isEmpty() ? "4:1" : arg;
            return "18:" + p;
        } else {
            return base + (arg.isEmpty() ? "" : ":"+arg);
        }
    }

    public static void applyByCode(String code, Player attacker, Entity targetEntity, int level) {
        if (code == null || code.isBlank()) return;
        String[] parts = code.split(":",3);
        int id;
        String param = parts.length>1?parts[1]:"";
        String param2 = parts.length>2?parts[2]:"";
        try { id = Integer.parseInt(parts[0]); } catch (NumberFormatException ex) { return; }

        final LivingEntity target = (targetEntity instanceof LivingEntity) ? (LivingEntity) targetEntity : null;

        switch (id) {
            case 1: // FireAspect
                if (targetEntity != null) targetEntity.setFireTicks(20 * Math.max(1, level));
                break;

            case 2: { // Glow (safe): potion + particles
                int dur = 4;
                try { dur = param2.isEmpty() ? 4 : Integer.parseInt(param2); } catch (Exception ignored) {}
                if (target instanceof Player p) {
                    applySafeGlow(p, dur);
                } else if (target != null) {
                    final LivingEntity t = target;
                    t.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 20 * dur, 0, false, false));
                    CE.get().getServer().getScheduler().runTask(CE.get(), () -> {
                        try { if (t.isValid()) t.getWorld().spawnParticle(Particle.END_ROD, t.getLocation().add(0,1,0), 6, 0.2, 0.5, 0.2, 0.01); } catch (Throwable ignored) {}
                    });
                }
                break;
            }

            case 3: // Explode visual + knockback
                if (targetEntity == null) break;
                try {
                    final Entity t = targetEntity;
                    Location loc = t.getLocation();
                    World w = loc.getWorld();
                    if (w != null) {
                        w.createExplosion(loc, 0F, false, false);
                        if (attacker != null) {
                            Vector dir = t.getLocation().toVector().subtract(attacker.getLocation().toVector()).normalize();
                            Vector vel = dir.multiply(0.6 + 0.1 * level);
                            vel.setY(0.5 + 0.1 * level);
                            t.setVelocity(vel);
                        } else {
                            Vector v = t.getVelocity().clone();
                            v.add(new Vector(0, 0.4 + 0.08 * level, 0));
                            t.setVelocity(v);
                        }
                    }
                } catch (Throwable ignored) {}
                break;

            case 4: // Fly / knockup
                if (targetEntity == null) break;
                try {
                    double h = 0.6 + 0.18 * level;
                    try { if (!param.isBlank()) h = Double.parseDouble(param) * 0.1; } catch (Exception ignored) {}
                    final Entity t = targetEntity;
                    Vector v4 = t.getVelocity().clone();
                    v4.setY(h);
                    t.setVelocity(v4);
                } catch (Throwable ignored) {}
                break;

            case 5: // Detain / root
                if (target == null) break;
                try {
                    int sec = 3;
                    try { sec = Integer.parseInt(param); } catch (Exception ignored) {}
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*sec, 10, false, false));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20*sec, 200, false, false));
                } catch (Throwable ignored) {}
                break;

            case 6: // DropItems (first non-air)
                if (!(target instanceof Player p6)) break;
                try {
                    for (ItemStack it : p6.getInventory().getContents()) {
                        if (it != null && it.getType() != Material.AIR) {
                            p6.getWorld().dropItemNaturally(p6.getLocation(), it);
                            p6.getInventory().removeItem(it);
                            break;
                        }
                    }
                } catch (Throwable ignored) {}
                break;

            case 7: // Slow
                if (!(target instanceof Player p7)) break;
                try {
                    int d = 3;
                    try { d = Integer.parseInt(param); } catch (Exception ignored) {}
                    p7.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*d, Math.max(1, level), false, false));
                } catch (Throwable ignored) {}
                break;

            case 8: // Lag-like (teleport back)
                if (target == null) break;
                try {
                    final LivingEntity t = target;
                    final Location from = t.getLocation().clone();
                    t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 2, 4, false, false));
                    CE.get().getServer().getScheduler().runTaskLater(CE.get(), () -> {
                        try { if (t.isValid()) t.teleport(from); } catch (Throwable ignored) {}
                    }, 10L);
                } catch (Throwable ignored) {}
                break;

            case 9: // Anvil drop
                if (targetEntity == null) break;
                try {
                    final Location above = targetEntity.getLocation().add(0, 8 + Math.min(8, level), 0);
                    World w = above.getWorld();
                    if (w != null) {
                        final FallingBlock fb = w.spawnFallingBlock(above, Material.ANVIL.createBlockData());
                        fb.setDropItem(false);
                        CE.get().getServer().getScheduler().runTaskLater(CE.get(), () -> {
                            try { if (!fb.isDead()) fb.remove(); } catch (Throwable ignored) {}
                        }, 20L * 8);
                    }
                } catch (Throwable ignored) {}
                break;

            case 10: // Shockwave
                if (targetEntity == null) break;
                try {
                    Location c = targetEntity.getLocation();
                    double radius = 3.0 + 0.5 * level;
                    Collection<Entity> near = c.getWorld().getNearbyEntities(c, radius, radius, radius);
                    for (Entity ent : near) {
                        if (ent instanceof LivingEntity le && le != targetEntity) {
                            Vector dir = le.getLocation().toVector().subtract(c.toVector()).normalize();
                            Vector out = dir.multiply(0.6 + 0.2*level);
                            out.setY(0.4 + 0.1*level);
                            le.setVelocity(out);
                        }
                    }
                } catch (Throwable ignored) {}
                break;

            case 11: // Lightning visual
                if (targetEntity == null) break;
                try {
                    targetEntity.getWorld().strikeLightningEffect(targetEntity.getLocation());
                    if (target instanceof LivingEntity) try { target.damage(Math.max(1, level), attacker!=null?attacker:target); } catch (Throwable ignored) {}
                } catch (Throwable ignored) {}
                break;

            case 12: // Shield (temporary absorption)
                if (!(target instanceof Player p12)) break;
                try {
                    p12.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * Math.max(3, level*2), Math.max(0, level-1), false, false));
                } catch (Throwable ignored) {}
                break;

            case 13: // Summon minions (zombie)
                if (targetEntity == null || attacker == null) break;
                try {
                    Location spawn = targetEntity.getLocation().add(1,0,0);
                    World w = spawn.getWorld();
                    if (w != null) {
                        final Zombie z = (Zombie) w.spawnEntity(spawn, EntityType.ZOMBIE);
                        z.setBaby(false);
                        z.setCustomName(ChatColor.RED + "Minion");
                        if (targetEntity instanceof LivingEntity leTarget) {
                            z.setTarget(leTarget);
                        }
                        CE.get().getServer().getScheduler().runTaskLater(CE.get(), () -> { try { if (!z.isDead()) z.remove(); } catch(Throwable ignored){} }, 20L * Math.max(10, level*5));
                    }
                } catch (Throwable ignored) {}
                break;

            case 14: // Poison cloud
                if (targetEntity == null) break;
                try {
                    final Location loc = targetEntity.getLocation();
                    AreaEffectCloud cloud = (AreaEffectCloud) loc.getWorld().spawn(loc, AreaEffectCloud.class);
                    cloud.setDuration(20 * Math.max(3, level*2));
                    cloud.setRadius(1.0f + 0.2f * level);
                    cloud.addCustomEffect(new PotionEffect(PotionEffectType.POISON, 20 * Math.max(2, level), 0), true);
                    cloud.setWaitTime(0);
                    cloud.setReapplicationDelay(20);
                    final AreaEffectCloud toRemove = cloud;
                    CE.get().getServer().getScheduler().runTaskLater(CE.get(), () -> { try { toRemove.remove(); } catch(Throwable ignored){} }, 20L * Math.max(3, level*2));
                } catch (Throwable ignored) {}
                break;

            case 15: // Reflect marker
                if (target instanceof Player p15) {
                    p15.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 20 * Math.max(2, level), Math.max(0, level-1), false, false));
                }
                break;

            case 16: // Root heavy slow
                if (target == null) break;
                try {
                    int seconds = 2;
                    try { seconds = Integer.parseInt(param); } catch (Exception ignored) {}
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*seconds, 10, false, false));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20*seconds, 250, false, false));
                } catch (Throwable ignored) {}
                break;

            case 17: // Chain lightning
                if (targetEntity == null) break;
                try {
                    int bounces = 3;
                    double radius = 6.0;
                    if (!param.isBlank()) {
                        String[] sp = param.split(":");
                        try { bounces = Integer.parseInt(sp[0]); } catch (Exception ignored) {}
                        if (sp.length > 1) try { radius = Double.parseDouble(sp[1]); } catch (Exception ignored) {}
                    }
                    List<LivingEntity> chain = new ArrayList<>();
                    if (target != null) chain.add(target);
                    for (int i=0;i<bounces;i++) {
                        LivingEntity last = chain.get(chain.size()-1);
                        LivingEntity next = findNearestLiving(last.getLocation(), radius, chain);
                        if (next == null) break;
                        last.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, next.getLocation().add(0,1,0), 15, 0.2, 0.5, 0.2);
                        try { next.damage(1 + level, attacker!=null?attacker:next); } catch (Throwable ignored) {}
                        chain.add(next);
                    }
                } catch (Throwable ignored) {}
                break;

            case 18: // Bleed DOT (runs on scheduler) -- FIXED: use final runsFinal
                if (target == null) break;
                try {
                    int seconds = 4;
                    double dmg = 1.0;
                    if (!param.isBlank()) {
                        String[] sp = param.split(":");
                        try { seconds = Integer.parseInt(sp[0]); } catch (Exception ignored) {}
                        if (sp.length > 1) try { dmg = Double.parseDouble(sp[1]); } catch (Exception ignored) {}
                    }

                    final LivingEntity t = target;
                    final double dmgFinal = dmg;
                    final Player attackerFinal = attacker;
                    final int runsFinal = Math.max(0, seconds);

                    new BukkitRunnable() {
                        int runs = runsFinal;
                        @Override
                        public void run() {
                            if (runs <= 0 || t.isDead()) { cancel(); return; }
                            try { t.damage(dmgFinal, attackerFinal!=null?attackerFinal:t); } catch (Throwable ignored) {}
                            runs--;
                        }
                    }.runTaskTimer(CE.get(), 0L, 20L);
                } catch (Throwable ignored) {}
                break;

            default:
                break;
        }
    }

    // ---------- Helpers ----------
    private static LivingEntity findNearestLiving(Location loc, double radius, List<LivingEntity> exclude) {
        Collection<Entity> near = loc.getWorld().getNearbyEntities(loc, radius, radius, radius);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : near) {
            if (!(e instanceof LivingEntity le)) continue;
            if (exclude.contains(le)) continue;
            double d = le.getLocation().distanceSquared(loc);
            if (d < bestDist) { bestDist = d; best = le; }
        }
        return best;
    }

    /**
     * applySafeGlow:
     * - only use PotionEffect.GLOWING + light particles
     * - avoid unregistering teams (safe on 1.21)
     */
    private static void applySafeGlow(Player p, int seconds) {
        if (p == null || !p.isValid()) return;
        try {
            p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 20 * seconds, 0, false, false));

            final Player pl = p;
            final int runs = Math.max(1, seconds * 2); // updates every 10 ticks
            new BukkitRunnable() {
                int remain = runs;
                @Override
                public void run() {
                    if (remain <= 0 || !pl.isValid()) { cancel(); return; }
                    try {
                        Location loc = pl.getLocation().add(0, 1.0, 0);
                        pl.getWorld().spawnParticle(Particle.END_ROD, loc, 6, 0.2, 0.2, 0.2, 0.01);
                    } catch (Throwable ignored) {}
                    remain--;
                }
            }.runTaskTimer(CE.get(), 0L, 10L);
        } catch (Throwable ignored) {}
    }
}
