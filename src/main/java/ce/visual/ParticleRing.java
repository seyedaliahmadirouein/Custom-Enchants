package ce.visual;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import ce.CE;

/**
 * ParticleRing - spawns a circular wave-like particle effect around a player for X seconds,
 * plus a short sound at start.
 */
public final class ParticleRing {

    private ParticleRing() {}

    /**
     * Spawn a wave-like particle ring around player for `seconds` seconds.
     * Plays a short sound once at start.
     */
    public static void spawnAroundPlayer(Player player, int seconds) {
        if (player == null || !player.isValid() || seconds <= 0) return;

        final World w = player.getWorld();
        final double RADIUS = 1.1;
        final int U_PER_WAVE = 4;
        final double MAX_HEIGHT_DIFF = 0.5;
        final double HEIGHT_DIFF_STEP = 0.05;

        // play short sound once
        try {
            w.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.6f, 1.2f);
        } catch (Throwable ignored) {}

        // run repeating task to draw waves
        new BukkitRunnable() {
            double heightFactor = MAX_HEIGHT_DIFF;
            boolean up = false;
            int ticksLeft = seconds * 20;
            int step = 0;

            @Override
            public void run() {
                if (ticksLeft <= 0 || !player.isValid()) { cancel(); return; }

                // update heightFactor oscillation
                if (up) {
                    heightFactor += HEIGHT_DIFF_STEP;
                    if (heightFactor >= MAX_HEIGHT_DIFF) up = false;
                } else {
                    heightFactor -= HEIGHT_DIFF_STEP;
                    if (heightFactor <= -MAX_HEIGHT_DIFF) up = true;
                }

                // draw one wave "frame"
                Location base = player.getLocation().add(0, 0.3, 0);
                Vector v = new Vector();

                // produce ~40 particles per frame
                double stepAngle = (2 * Math.PI / 40);
                for (double angle = 0; angle < 2*Math.PI; angle += stepAngle) {
                    v.setX(Math.cos(angle) * RADIUS);
                    v.setZ(Math.sin(angle) * RADIUS);
                    v.setY(0.5 + Math.sin(angle * U_PER_WAVE + step*0.3) * heightFactor);

                    Location loc = base.clone().add(v);
                    try {
                        // primary particle
                        w.spawnParticle(Particle.FLAME, loc, 0, 0, 0, 0, 0.01);
                        // accent particle: use CLOUD (compatible)
                        w.spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.6, 0), 0, 0, 0, 0, 0.01);
                    } catch (Throwable ignored) {}
                }

                // small pulse sound every ~10 ticks
                if (ticksLeft % 10 == 0) {
                    try { w.playSound(base, Sound.BLOCK_FIRE_AMBIENT, 0.3f, 1.0f); } catch (Throwable ignored) {}
                }

                ticksLeft--;
                step++;
            }
        }.runTaskTimer(CE.get(), 0L, 2L); // run every 2 ticks (adjust if needed)
    }
}
