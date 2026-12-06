package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.SigilEffect;
import com.astrax.skillweapon.effect.ThemedFinisherEffect;
import com.astrax.skillweapon.skill.CastContext;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Dread Roar (Tieng Gam Kinh Hoang) - ky nang cua boss: ba lan song xung kich lan rong, gai tinh the trong len, lam cham. */
public final class DreadRoarSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public DreadRoarSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "dread_roar";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new RoarEffect(plugin, ctx));
        return true;
    }

    private static final class RoarEffect extends ActiveEffect {

        private final SkillDefinition def;
        private final double damage;
        private final double radius;
        private final int slowTicks;
        private final Location origin;
        private int wave;

        RoarEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.radius = Math.max(6.0, ctx.radius());
            this.slowTicks = (int) Math.round(ctx.duration() * 20);
            this.origin = owner.getLocation().clone();
            Combat.sound(plugin, origin, def.castSound(), 2.0f, 0.6f);
            fx().run(new SigilEffect(plugin, owner, origin, def.block(1), def.block(3), def.glowColor(),
                    def.accentColor(), radius, 30, owner));
            fx().run(new ThemedFinisherEffect(plugin, owner, owner, origin, def, ThemedFinisherEffect.Theme.SPIRES));
        }

        @Override
        protected void tick(int dt) {
            if (age >= (wave + 1) * 8) {
                wave++;
                double inner = radius * (wave - 1) / 3.0;
                double outer = radius * wave / 3.0;
                Flair.shockwave(plugin, owner, origin, def, outer);
                Combat.sound(plugin, origin, def.impactSound(), 1.8f, 0.5f + 0.2f * wave);
                for (LivingEntity le : Combat.around(plugin, owner, origin, outer + 0.8)) {
                    double d = le.getLocation().distance(origin);
                    if (d < inner - 0.5) {
                        continue;
                    }
                    Vector push = le.getLocation().toVector().subtract(origin.toVector()).setY(0);
                    if (push.lengthSquared() < 1.0E-4) {
                        push = new Vector(1, 0, 0);
                    }
                    Combat.hit(plugin, owner, le, damage * (wave == 3 ? 1.0 : 0.6), push.normalize().multiply(1.0 + 0.3 * wave).setY(0.5));
                    le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowTicks, 1, false, true, true));
                    le.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, slowTicks, 0, false, true, true));
                }
                if (wave >= 3) {
                    Flair.impact(plugin, owner, origin, def, radius);
                    finish();
                }
            }
        }

        @Override
        protected void onStop() {
            // khong giu Display Entity
        }
    }
}
