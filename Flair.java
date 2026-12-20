package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** Hieu ung bo tro dung chung cho diem va cham cua cac ky nang. */
public final class Flair {

    private Flair() {
    }

    private static boolean on(AstraxSkillWeapon plugin, String key) {
        return plugin.getConfig().getBoolean("effects.flair." + key + ".enabled", true);
    }

    private static double scale(AstraxSkillWeapon plugin, String key) {
        return Math.max(0.1, Math.min(5.0, plugin.getConfig().getDouble("effects.flair." + key + ".scale", 1.0)));
    }

    private static int life(AstraxSkillWeapon plugin, String key, int def) {
        return Math.max(6, plugin.getConfig().getInt("effects.flair." + key + ".life-ticks", def));
    }

    private static boolean allowed(AstraxSkillWeapon plugin) {
        return plugin.getConfig().getBoolean("effects.impact-flair", true) && !plugin.effects().serverBusy();
    }

    public static void shockwave(AstraxSkillWeapon plugin, LivingEntity owner, Location at, SkillDefinition def, double radius) {
        if (allowed(plugin) && on(plugin, "shockwave") && at.getWorld() != null) {
            plugin.effects().run(new ShockwaveEffect(plugin, owner, at, def, radius * scale(plugin, "shockwave")));
        }
    }

    public static void pillar(AstraxSkillWeapon plugin, LivingEntity owner, Location at, SkillDefinition def,
                              double height, double width) {
        if (allowed(plugin) && on(plugin, "pillar") && at.getWorld() != null) {
            double k = scale(plugin, "pillar");
            plugin.effects().run(new LightPillarEffect(plugin, owner, at, def, height * k, width * k));
        }
    }

    public static void starburst(AstraxSkillWeapon plugin, LivingEntity owner, Location at, SkillDefinition def, double reach) {
        if (allowed(plugin) && on(plugin, "starburst") && at.getWorld() != null) {
            plugin.effects().run(new StarBurstEffect(plugin, owner, at, def.block(1), def.block(3),
                    def.glowColor(), def.accentColor(), reach * scale(plugin, "starburst")));
        }
    }

    private static boolean castAllowed(AstraxSkillWeapon plugin) {
        return plugin.getConfig().getBoolean("effects.cast-flair", true) && !plugin.effects().serverBusy();
    }

    /** An chu duoi chan + xoan oc pha le bay quanh nguoi ra chieu. */
    public static void castFlair(AstraxSkillWeapon plugin, LivingEntity caster, SkillDefinition def) {
        if (!castAllowed(plugin)) {
            return;
        }
        if (on(plugin, "sigil")) {
            plugin.effects().run(new SigilEffect(plugin, caster, caster.getLocation(), def.block(0), def.block(3),
                    def.glowColor(), def.accentColor(), 3.2 * scale(plugin, "sigil"), life(plugin, "sigil", 18), null));
        }
        if (on(plugin, "helix")) {
            plugin.effects().run(new HelixEffect(plugin, caster, def.block(1), def.block(3), def.glowColor(),
                    def.accentColor(), (float) (caster.getHeight() + 0.6), life(plugin, "helix", 20)));
        }
        if (on(plugin, "gyro")) {
            plugin.effects().run(new GyroEffect(plugin, caster, def.block(2), def.block(3), def.glowColor(),
                    def.accentColor(), life(plugin, "gyro", 26)));
        }
    }

    /** Thuc tinh (cap toi da): an chu lon, cot sang cao va chum tia sao khong lo. */
    public static void awaken(AstraxSkillWeapon plugin, LivingEntity caster, SkillDefinition def) {
        if (!castAllowed(plugin) || !on(plugin, "awaken")) {
            return;
        }
        double k = scale(plugin, "awaken");
        Location at = caster.getLocation();
        plugin.effects().run(new SigilEffect(plugin, caster, at, def.block(3), def.block(1), def.accentColor(),
                def.glowColor(), 6.5 * k, 26, null));
        plugin.effects().run(new LightPillarEffect(plugin, caster, at, def, 16.0 * k, 1.1 * k));
        plugin.effects().run(new StarBurstEffect(plugin, caster, at, def.block(3), def.block(0), def.accentColor(),
                def.glowColor(), 7.0 * k));
    }

    /** Song xung kich kem cot sang nho. */
    public static void impact(AstraxSkillWeapon plugin, LivingEntity owner, Location at, SkillDefinition def, double radius) {
        shockwave(plugin, owner, at, def, radius);
        starburst(plugin, owner, at, def, Math.max(3.0, radius * 1.1));
        pillar(plugin, owner, at, def, 9.0 + radius * 1.3, Math.max(0.7, radius * 0.24));
        if (allowed(plugin) && on(plugin, "lotus") && at.getWorld() != null) {
            plugin.effects().run(new LotusEffect(plugin, owner, at, def.block(0), def.block(3), def.glowColor(),
                    def.accentColor(), Math.max(2.5, radius * 0.9) * scale(plugin, "lotus")));
        }
    }
}
