package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/** Phat hien muc tieu va gay sat thuong (di qua su kien Bukkit de plugin bao ve van hoat dong). */
public final class Combat {

    private Combat() {
    }

    /** Nguoi dang xem thu ky nang (UUID -> thoi diem het an toan, ms): khong gay sat thuong cho ai. */
    private static final java.util.Map<java.util.UUID, Long> PREVIEW = new java.util.concurrent.ConcurrentHashMap<>();

    public static void markPreview(java.util.UUID owner, long millis) {
        PREVIEW.put(owner, System.currentTimeMillis() + millis);
    }

    public static boolean previewing(java.util.UUID owner) {
        Long until = PREVIEW.get(owner);
        if (until == null) {
            return false;
        }
        if (System.currentTimeMillis() > until) {
            PREVIEW.remove(owner);
            return false;
        }
        return true;
    }

    public static boolean canHit(AstraxSkillWeapon plugin, LivingEntity owner, Entity e) {
        if (!(e instanceof LivingEntity le) || e instanceof ArmorStand || le.isDead() || !le.isValid()) {
            return false;
        }
        if (e.getUniqueId().equals(owner.getUniqueId()) || le.isInvulnerable() || previewing(owner.getUniqueId())) {
            return false;
        }
        if (!(owner instanceof Player) && !(e instanceof Player)) {
            return false;
        }
        if (e instanceof Player p) {
            if (!plugin.getConfig().getBoolean("combat.damage-players", true)) {
                return false;
            }
            GameMode gm = p.getGameMode();
            if (gm == GameMode.SPECTATOR || gm == GameMode.CREATIVE) {
                return false;
            }
        }
        if (e instanceof Tameable t && t.isTamed() && !plugin.getConfig().getBoolean("combat.damage-tamed", false)) {
            return false;
        }
        return true;
    }

    /** Cac sinh vat co the danh trong ban kinh (hinh cau xap xi bang hop roi loc theo khoang cach). */
    public static List<LivingEntity> around(AstraxSkillWeapon plugin, LivingEntity owner, Location center, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        World w = center.getWorld();
        if (w == null) {
            return out;
        }
        double r2 = radius * radius;
        for (Entity e : w.getNearbyEntities(center, radius, radius, radius)) {
            if (canHit(plugin, owner, e) && distanceSqToBox(center.toVector(), e.getBoundingBox()) <= r2) {
                out.add((LivingEntity) e);
            }
        }
        return out;
    }

    /** Cac sinh vat cat nhau voi hop AABB. */
    public static List<LivingEntity> inBox(AstraxSkillWeapon plugin, LivingEntity owner, World w, BoundingBox box) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : w.getNearbyEntities(box)) {
            if (canHit(plugin, owner, e)) {
                out.add((LivingEntity) e);
            }
        }
        return out;
    }

    public static double distanceSqToBox(Vector p, BoundingBox b) {
        double dx = Math.max(Math.max(b.getMinX() - p.getX(), 0), p.getX() - b.getMaxX());
        double dy = Math.max(Math.max(b.getMinY() - p.getY(), 0), p.getY() - b.getMaxY());
        double dz = Math.max(Math.max(b.getMinZ() - p.getZ(), 0), p.getZ() - b.getMaxZ());
        return dx * dx + dy * dy + dz * dz;
    }

    /** Dang gay sat thuong bang ky nang (de he thong Combat VFX khong nham voi don danh thuong). */
    public static boolean skillDamage;

    /** Gay sat thuong kem knockback (neu co). */
    public static void hit(AstraxSkillWeapon plugin, LivingEntity owner, LivingEntity target, double damage, Vector knockback) {
        if (!canHit(plugin, owner, target)) {
            return;
        }
        if (damage > 0) {
            if (owner instanceof Player killer) {
                plugin.finisher().mark(killer, target);
            }
            skillDamage = true;
            try {
                target.damage(damage, owner);
            } finally {
                skillDamage = false;
            }
        }
        if (knockback != null && knockback.lengthSquared() > 1.0E-6 && target.isValid() && !target.isDead()) {
            Vector kb = knockback.clone();
            if (kb.length() > 3.0) {
                kb.normalize().multiply(3.0);
            }
            target.setVelocity(target.getVelocity().add(kb));
        }
    }

    public static boolean solid(Location l) {
        Block b = l.getBlock();
        return b.getType().isSolid() && !b.isPassable();
    }

    /** Mat dat ngay duoi vi tri (tim block ran gan nhat trong maxDrop). Tra ve null neu khong co. */
    public static Location ground(Location from, int maxDrop) {
        World w = from.getWorld();
        if (w == null) {
            return null;
        }
        int x = from.getBlockX();
        int z = from.getBlockZ();
        int y = Math.min(from.getBlockY(), w.getMaxHeight() - 1);
        for (int i = 0; i <= maxDrop; i++) {
            int cy = y - i;
            if (cy < w.getMinHeight()) {
                break;
            }
            Block b = w.getBlockAt(x, cy, z);
            if (b.getType().isSolid() && !b.isPassable()) {
                return new Location(w, from.getX(), cy + 1.0, from.getZ());
            }
        }
        return null;
    }

    public static void sound(AstraxSkillWeapon plugin, Location at, Sound sound, float volume, float pitch) {
        if (sound == null || at.getWorld() == null || !plugin.getConfig().getBoolean("effects.sounds", true)) {
            return;
        }
        at.getWorld().playSound(at, sound, SoundCategory.PLAYERS, volume, pitch);
    }
}
