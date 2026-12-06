package com.astrax.skillweapon.skill;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Thong tin mot lan kich hoat ky nang. Cac chi so da nhan he so do hiem. */
public final class CastContext {

    private final AstraxSkillWeapon plugin;
    private final LivingEntity player;
    private final SkillDefinition def;
    private final int level;
    private final TriggerType trigger;
    private double damageMul = 1.0;

    public CastContext(AstraxSkillWeapon plugin, LivingEntity player, SkillDefinition def, int level, TriggerType trigger) {
        this.plugin = plugin;
        this.player = player;
        this.def = def;
        this.level = level;
        this.trigger = trigger;
    }

    public AstraxSkillWeapon plugin() {
        return plugin;
    }

    public LivingEntity player() {
        return player;
    }

    public SkillDefinition def() {
        return def;
    }

    public int level() {
        return level;
    }

    public TriggerType trigger() {
        return trigger;
    }

    /** He so sat thuong them (dung cho boss). */
    public CastContext damageMultiplier(double m) {
        this.damageMul = m;
        return this;
    }

    public double damage() {
        return def.damage(level) * def.rarity().damageMultiplier() * damageMul;
    }

    public double range() {
        return def.range(level);
    }

    public double radius() {
        return def.radius(level);
    }

    public double duration() {
        return def.duration(level);
    }

    public double knockback() {
        return def.knockback(level) * plugin.getConfig().getDouble("combat.knockback-multiplier", 1.0);
    }

    public double num(String key, double fallback) {
        return def.num(key, level, fallback);
    }

    public int intNum(String key, int fallback) {
        return (int) Math.round(def.num(key, level, fallback));
    }

    public boolean flag(String key, boolean fallback) {
        return def.flag(key, fallback);
    }

    /** Vi tri mat nguoi choi. */
    public Location eye() {
        return player.getEyeLocation();
    }

    /** Huong nhin chuan hoa. */
    public Vector direction() {
        return player.getEyeLocation().getDirection().normalize();
    }

    /** Huong nhin nam ngang chuan hoa (yaw). */
    public Vector flatDirection() {
        Vector d = player.getEyeLocation().getDirection().setY(0);
        if (d.lengthSquared() < 1.0E-6) {
            d = new Vector(0, 0, 1);
        }
        return d.normalize();
    }
}
