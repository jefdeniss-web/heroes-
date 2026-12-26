package me.hero;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;

final class Abilities {
    private Abilities() {}

    static List<LivingEntity> targets(Player p, Location center, double radius) {
        return center.getWorld().getNearbyEntities(center, radius, radius, radius).stream()
                .filter(e -> e instanceof LivingEntity && !(e instanceof ArmorStand) && !e.equals(p))
                .filter(e -> !e.isInvulnerable())
                .filter(e -> !(e instanceof Player o) || o.getGameMode() == GameMode.SURVIVAL
                        || o.getGameMode() == GameMode.ADVENTURE)
                .filter(e -> !(e instanceof Tameable t && p.equals(t.getOwner())))
                .map(e -> (LivingEntity) e)
                .toList();
    }

    private static void effect(LivingEntity e, PotionEffectType type, int seconds, int level) {
        e.addPotionEffect(new PotionEffect(type, seconds * 20, level));
    }

    private static void fx(Location at, Particle particle, int count, double spread, Sound sound) {
        at.getWorld().spawnParticle(particle, at, count, spread, spread, spread, 0.05);
        at.getWorld().playSound(at, sound, 1f, 1f);
    }

    private static void push(Player p, LivingEntity t, double power, double up) {
        Vector v = t.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
        if (v.lengthSquared() < 0.01) v = p.getLocation().getDirection().setY(0);
        if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
        t.setVelocity(v.normalize().multiply(power).setY(up));
    }

    // ---------- Вольт ----------
    static boolean dash(HeroPlugin pl, Player p) {
        p.setVelocity(p.getLocation().getDirection().multiply(2.0).setY(0.3));
        fx(p.getLocation(), Particle.ELECTRIC_SPARK, 40, 0.5, Sound.ENTITY_BREEZE_SHOOT);
        return true;
    }

    private static void strike(Player p, LivingEntity t, double damage) {
        t.getWorld().strikeLightningEffect(t.getLocation());
        t.damage(damage, p);
    }

    static boolean lightning(HeroPlugin pl, Player p) {
        Entity e = p.getTargetEntity(30);
        if (!(e instanceof LivingEntity t) || !targets(p, t.getLocation(), 1).contains(t)) return false;
        strike(p, t, 10);
        return true;
    }

    static boolean storm(HeroPlugin pl, Player p) {
        List<LivingEntity> list = targets(p, p.getLocation(), 12);
        if (list.isEmpty()) return false;
        list.forEach(t -> strike(p, t, 14));
        return true;
    }

    // ---------- Титан ----------
    static boolean slam(HeroPlugin pl, Player p) {
        fx(p.getLocation(), Particle.EXPLOSION, 8, 2, Sound.ENTITY_GENERIC_EXPLODE);
        targets(p, p.getLocation(), 5).forEach(t -> { t.damage(8, p); push(p, t, 1.0, 0.8); });
        return true;
    }

    static boolean leap(HeroPlugin pl, Player p) {
        p.setVelocity(p.getLocation().getDirection().multiply(1.2).setY(1.2));
        fx(p.getLocation(), Particle.CLOUD, 30, 0.6, Sound.ENTITY_IRON_GOLEM_ATTACK);
        return true;
    }

    static boolean unbreakable(HeroPlugin pl, Player p) {
        effect(p, PotionEffectType.RESISTANCE, 12, 2);
        effect(p, PotionEffectType.STRENGTH, 12, 2);
        effect(p, PotionEffectType.ABSORPTION, 20, 3);
        fx(p.getLocation(), Particle.CRIT, 80, 1, Sound.ENTITY_IRON_GOLEM_REPAIR);
        return true;
    }

    // ---------- Пламя и Иней ----------
    static boolean fireball(HeroPlugin pl, Player p) {
        pl.shoot(p, "fire", Material.FIRE_CHARGE);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 1f);
        return true;
    }

    static boolean fireRing(HeroPlugin pl, Player p) {
        fx(p.getLocation(), Particle.FLAME, 200, 2.5, Sound.ITEM_FIRECHARGE_USE);
        targets(p, p.getLocation(), 5).forEach(t -> { t.damage(5, p); t.setFireTicks(100); push(p, t, 0.6, 0.3); });
        return true;
    }

    static boolean nova(HeroPlugin pl, Player p) {
        fx(p.getLocation(), Particle.FLAME, 600, 5, Sound.ENTITY_GENERIC_EXPLODE);
        fx(p.getLocation(), Particle.EXPLOSION, 20, 4, Sound.ENTITY_WITHER_SHOOT);
        targets(p, p.getLocation(), 10).forEach(t -> { t.damage(16, p); t.setFireTicks(160); push(p, t, 1.4, 0.6); });
        return true;
    }

    static boolean iceShot(HeroPlugin pl, Player p) {
        pl.shoot(p, "ice", Material.PACKED_ICE);
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 1.5f);
        return true;
    }

    static void freeze(LivingEntity t, int seconds) {
        effect(t, PotionEffectType.SLOWNESS, seconds, 4);
        t.setFreezeTicks(t.getMaxFreezeTicks() + seconds * 20);
    }

    static boolean freezeAround(HeroPlugin pl, Player p) {
        fx(p.getLocation(), Particle.SNOWFLAKE, 200, 3, Sound.BLOCK_GLASS_BREAK);
        targets(p, p.getLocation(), 6).forEach(t -> { t.damage(4, p); freeze(t, 5); });
        return true;
    }

    static boolean blizzard(HeroPlugin pl, Player p) {
        fx(p.getLocation(), Particle.SNOWFLAKE, 800, 6, Sound.ENTITY_ELDER_GUARDIAN_CURSE);
        targets(p, p.getLocation(), 12).forEach(t -> { t.damage(12, p); freeze(t, 10); });
        return true;
    }

    // ---------- Шквал ----------
    static boolean gust(HeroPlugin pl, Player p) {
        fx(p.getEyeLocation().add(p.getLocation().getDirection().multiply(3)),
                Particle.CLOUD, 80, 1.5, Sound.ENTITY_BREEZE_SHOOT);
        targets(p, p.getLocation(), 7).forEach(t -> { t.damage(3, p); push(p, t, 2.0, 0.6); });
        return true;
    }

    static boolean updraft(HeroPlugin pl, Player p) {
        p.setVelocity(new Vector(0, 1.6, 0));
        effect(p, PotionEffectType.SLOW_FALLING, 8, 0);
        fx(p.getLocation(), Particle.CLOUD, 50, 0.7, Sound.ENTITY_BREEZE_JUMP);
        return true;
    }

    static boolean flight(HeroPlugin pl, Player p) {
        pl.startFlight(p, 15);
        fx(p.getLocation(), Particle.CLOUD, 80, 1, Sound.ITEM_ELYTRA_FLYING);
        return true;
    }

    // ---------- Тень ----------
    static boolean blink(HeroPlugin pl, Player p) {
        Location from = p.getLocation();
        Vector dir = from.getDirection();
        Location best = null;
        for (int i = 1; i <= 12; i++) {
            Location step = from.clone().add(dir.clone().multiply(i));
            if (!step.getBlock().isPassable() || !step.clone().add(0, 1, 0).getBlock().isPassable()) break;
            best = step;
        }
        if (best == null) return false;
        fx(from, Particle.PORTAL, 50, 0.5, Sound.ENTITY_ENDERMAN_TELEPORT);
        p.teleport(best);
        p.setFallDistance(0);
        fx(best, Particle.PORTAL, 50, 0.5, Sound.ENTITY_ENDERMAN_TELEPORT);
        return true;
    }

    static boolean vanish(HeroPlugin pl, Player p) {
        effect(p, PotionEffectType.INVISIBILITY, 10, 0);
        effect(p, PotionEffectType.SPEED, 10, 1);
        fx(p.getLocation(), Particle.SMOKE, 80, 0.7, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE);
        return true;
    }

    static boolean darkness(HeroPlugin pl, Player p) {
        fx(p.getLocation(), Particle.LARGE_SMOKE, 500, 5, Sound.ENTITY_WARDEN_HEARTBEAT);
        targets(p, p.getLocation(), 10).forEach(t -> {
            effect(t, PotionEffectType.BLINDNESS, 8, 0);
            effect(t, PotionEffectType.SLOWNESS, 8, 1);
            effect(t, PotionEffectType.WITHER, 8, 1);
            t.damage(6, p);
        });
        effect(p, PotionEffectType.INVISIBILITY, 8, 0);
        return true;
    }
}
