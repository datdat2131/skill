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
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Doom Meteor Storm (Thien Thach Lien Hoan) - ky nang cua boss: nhieu vong canh bao do roi thien thach giang xuong. */
public final class DoomMeteorStormSkill implements Skill {

    private static final int FALL = 16;

    private final AstraxSkillWeapon plugin;

    public DoomMeteorStormSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "doom_meteor_storm";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location eye = ctx.eye();
        RayTraceResult rt = eye.getWorld().rayTraceBlocks(eye, ctx.direction(), ctx.range(), FluidCollisionMode.NEVER, true);
        Vector at = rt != null ? rt.getHitPosition() : eye.toVector().add(ctx.direction().multiply(ctx.range()));
        Location base = at.toLocation(eye.getWorld());
        List<Location> strikes = new ArrayList<>();
        int n = Math.max(4, ctx.intNum("strikes", 8));
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble(Math.PI * 2);
            double d = i == 0 ? 0 : r.nextDouble(2.0, ctx.radius() * 2.2);
            Location l = base.clone().add(Math.cos(a) * d, 2, Math.sin(a) * d);
            Location g = Combat.ground(l, 14);
            strikes.add(g != null ? g : base.clone());
        }
        plugin.effects().run(new StormEffect(plugin, ctx, strikes));
        return true;
    }

    private static final class StormEffect extends ActiveEffect {

        private final SkillDefinition def;
        private final double damage;
        private final double radius;
        private final List<Location> strikes;
        private final boolean[] started;
        private final boolean[] landed;

        StormEffect(AstraxSkillWeapon plugin, CastContext ctx, List<Location> strikes) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.radius = Math.max(2.5, ctx.radius());
            this.strikes = strikes;
            this.started = new boolean[strikes.size()];
            this.landed = new boolean[strikes.size()];
            Combat.sound(plugin, ctx.eye(), def.castSound(), 1.8f, 0.6f);
        }

        @Override
        protected void tick(int dt) {
            boolean all = true;
            for (int i = 0; i < strikes.size(); i++) {
                int start = i * 5;
                Location at = strikes.get(i);
                if (!started[i] && age >= start) {
                    started[i] = true;
                    fx().run(new SigilEffect(plugin, owner, at, org.bukkit.Material.RED_STAINED_GLASS,
                            def.block(1), org.bukkit.Color.RED, def.accentColor(), radius, FALL + 4, null));
                    fx().run(new ThemedFinisherEffect(plugin, owner, owner, at, def, ThemedFinisherEffect.Theme.METEOR));
                }
                if (started[i] && !landed[i] && age >= start + FALL) {
                    landed[i] = true;
                    for (LivingEntity le : Combat.around(plugin, owner, at, radius)) {
                        Vector push = le.getLocation().toVector().subtract(at.toVector()).setY(0);
                        if (push.lengthSquared() < 1.0E-4) {
                            push = new Vector(0, 0, 1);
                        }
                        Combat.hit(plugin, owner, le, damage, push.normalize().multiply(1.1).setY(0.6));
                    }
                    Flair.shockwave(plugin, owner, at, def, radius);
                }
                if (!landed[i]) {
                    all = false;
                }
            }
            if (all) {
                finish();
            }
        }

        @Override
        protected void onStop() {
            // cac thien thach la hieu ung rieng
        }
    }
}
