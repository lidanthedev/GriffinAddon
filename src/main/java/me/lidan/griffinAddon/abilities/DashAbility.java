package me.lidan.griffinAddon.abilities;

import com.google.gson.JsonObject;
import me.lidan.cavecrawlers.damage.FinalDamageCalculation;
import me.lidan.cavecrawlers.damage.PlayerDamageCalculation;
import me.lidan.cavecrawlers.items.abilities.ClickAbility;
import me.lidan.cavecrawlers.items.abilities.ItemAbility;
import me.lidan.griffinAddon.GriffinAddon;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Dashes the player forward; every mob the dash passes through takes one melee hit. */
public class DashAbility extends ClickAbility {
    private int dashTicks = 6;
    private double dashSpeed = 1.5;
    private double hitRadius = 2.0;
    private double damageMultiplier = 1.0;

    public DashAbility() {
        super("Swoop", "Dash forward §a%distance%§7 blocks, striking every enemy you pass for §c%multiplier%x§7 your melee damage.", 75, 3000);
    }

    @Override
    public String getDescription() {
        return super.getDescription()
                .replace("%distance%", String.valueOf(Math.round(dashTicks * dashSpeed)))
                .replace("%multiplier%", String.valueOf(damageMultiplier));
    }

    @Override
    protected boolean useAbility(PlayerEvent playerEvent) {
        Player player = playerEvent.getPlayer();
        Vector direction = player.getLocation().getDirection();
        // Keep it a dash, not a launch into the sky.
        direction.setY(Math.min(direction.getY(), 0.4)).normalize().multiply(dashSpeed);
        Set<UUID> hit = new HashSet<>();
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1, 1.4f);

        new BukkitRunnable() {
            private int elapsedTicks;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || elapsedTicks++ >= dashTicks) {
                    if (player.isOnline()) {
                        player.setVelocity(player.getVelocity().multiply(0.2));
                        player.setFallDistance(0);
                    }
                    cancel();
                    return;
                }
                player.setVelocity(direction);
                player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation().add(0, 0.5, 0), 4, 0.2, 0.2, 0.2, 0.01);
                for (Entity entity : player.getNearbyEntities(hitRadius, hitRadius, hitRadius)) {
                    if (entity instanceof Mob mob && !mob.isDead() && hit.add(mob.getUniqueId())) {
                        strike(player, mob);
                    }
                }
            }
        }.runTaskTimer(GriffinAddon.getInstance(), 0L, 1L);
        return true;
    }

    private void strike(Player player, Mob mob) {
        // Same hit a sword swing would deal, rolled per target.
        PlayerDamageCalculation swing = new PlayerDamageCalculation(player);
        new FinalDamageCalculation(swing.calculate() * damageMultiplier, swing.isCrit()).damage(player, mob);
        mob.getWorld().spawnParticle(Particle.SWEEP_ATTACK, mob.getLocation().add(0, 1, 0), 1);
        mob.getWorld().playSound(mob.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 1);
    }

    @Override
    public ItemAbility buildAbilityWithSettings(JsonObject map) {
        DashAbility ability = (DashAbility) super.buildAbilityWithSettings(map);
        if (map.has("dashTicks")) {
            ability.dashTicks = map.get("dashTicks").getAsInt();
        }
        if (map.has("dashSpeed")) {
            ability.dashSpeed = map.get("dashSpeed").getAsDouble();
        }
        if (map.has("hitRadius")) {
            ability.hitRadius = map.get("hitRadius").getAsDouble();
        }
        if (map.has("damageMultiplier")) {
            ability.damageMultiplier = map.get("damageMultiplier").getAsDouble();
        }
        return ability;
    }
}
