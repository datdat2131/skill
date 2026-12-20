package com.astrax.skillweapon.skill;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.SigilEffect;
import com.astrax.skillweapon.effect.ThemedFinisherEffect;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Dung hai ky nang khac nhau lien tiep trong thoi gian ngan se kich hoat Combo: no xung kich, buff va tieu de. */
public final class ComboManager {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private static final class State {
        long last;
        int count;
        String lastSkill = "";
    }

    private final AstraxSkillWeapon plugin;
    private final Map<UUID, State> states = new HashMap<>();

    public ComboManager(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    public void forget(UUID id) {
        states.remove(id);
    }

    /** Goi sau moi lan nguoi choi ra chieu thanh cong. */
    public void onCast(Player p, SkillDefinition def) {
        if (!plugin.getConfig().getBoolean("combo.enabled", true)) {
            return;
        }
        long now = System.currentTimeMillis();
        long window = (long) (plugin.getConfig().getDouble("combo.window-seconds", 5.0) * 1000);
        State s = states.computeIfAbsent(p.getUniqueId(), k -> new State());
        if (now - s.last <= window && !def.id().equals(s.lastSkill)) {
            s.count++;
        } else {
            s.count = 1;
        }
        s.last = now;
        s.lastSkill = def.id();
        if (s.count < 2 || plugin.effects().serverBusy()) {
            return;
        }
        int n = Math.min(s.count, plugin.getConfig().getInt("combo.max-stack", 4));
        trigger(p, def, n);
        if (s.count >= plugin.getConfig().getInt("combo.max-stack", 4)) {
            s.count = 0;
        }
    }

    private void trigger(Player p, SkillDefinition def, int n) {
        Location at = p.getLocation();
        double radius = 4.0 + n * 1.5;
        double dmg = plugin.getConfig().getDouble("combo.damage-per-stack", 5.0) * n;
        for (LivingEntity le : Combat.around(plugin, p, at, radius)) {
            Vector push = le.getLocation().toVector().subtract(at.toVector()).setY(0);
            if (push.lengthSquared() < 1.0E-4) {
                push = new Vector(1, 0, 0);
            }
            Combat.hit(plugin, p, le, dmg, push.normalize().multiply(0.7 + 0.2 * n).setY(0.45));
        }
        Flair.impact(plugin, p, at, def, radius);
        plugin.effects().run(new SigilEffect(plugin, p, at, def.block(3), def.block(1), def.accentColor(),
                def.glowColor(), radius, 22, null));
        Flair.pillar(plugin, p, at, def, 10 + n * 3, 0.8 + n * 0.2);
        Combat.sound(plugin, at, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.8f, 1.5f);
        Combat.sound(plugin, at, Sound.BLOCK_BEACON_POWER_SELECT, 1.4f, 0.6f + 0.25f * n);
        if (n >= 3) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 1, false, false, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0, false, false, true));
        }
        if (n >= plugin.getConfig().getInt("combo.max-stack", 4)) {
            plugin.effects().run(new ThemedFinisherEffect(plugin, p, p, at.clone().add(p.getLocation().getDirection()
                    .setY(0).normalize().multiply(5)), def, ThemedFinisherEffect.Theme.VORTEX));
            Combat.sound(plugin, at, Sound.ENTITY_WITHER_SPAWN, 1.0f, 1.6f);
        }
    }
}
