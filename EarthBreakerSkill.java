package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.effect.ShatterEffect;
import com.astrax.skillweapon.skill.CastContext;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Earth Breaker: mot day cot da trao len tu mat dat theo huong nham, hat tung muc tieu len khong. */
public final class EarthBreakerSkill implements Skill {

    private static final int PARTS_PER_PILLAR = 6;

    private final AstraxSkillWeapon plugin;

    public EarthBreakerSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "earth_breaker";
    }

    @Override
    public boolean cast(CastContext ctx) {
        PillarEffect e = new PillarEffect(plugin, ctx);
        if (e.pillarCount() == 0) {
            return false;
        }
        plugin.effects().run(e);
        return true;
    }

    private static final class Pillar {
        final Location ground;
        final int delay;
        Model model;
        int startAge = -1;
        boolean erupted;
        boolean gone;

        Pillar(Location ground, int delay) {
            this.ground = ground;
            this.delay = delay;
        }
    }

    private static final class PillarEffect extends ActiveEffect {

        private static final int RISE_TICKS = 6;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double launch;
        private final double radius;
        private final double height;
        private final int holdTicks;
        private final List<Pillar> pillars = new ArrayList<>();

        PillarEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.launch = ctx.num("launch", 0.95);
            this.radius = ctx.radius();
            this.height = ctx.num("pillar-height", 3.2) * def.scale();
            this.holdTicks = Math.max(10, (int) Math.round(ctx.duration() * 20));

            int count = Math.max(1, ctx.intNum("pillar-count", 5));
            count = Math.min(count, Math.max(1, plugin.effects().maxPerEffect() / PARTS_PER_PILLAR));
            Vector flat = ctx.flatDirection();
            Vector side = new Vector(-flat.getZ(), 0, flat.getX());
            Location start = owner.getLocation();
            double span = Math.max(3.0, ctx.range() - 2.0);
            double spacing = span / count;
            for (int i = 0; i < count; i++) {
                double d = 2.0 + spacing * (i + 0.5);
                double zig = (i % 2 == 0 ? 1 : -1) * Math.min(0.9, 0.25 + 0.12 * i);
                Location probe = start.clone().add(flat.clone().multiply(d)).add(side.clone().multiply(zig));
                probe.setY(start.getY() + 2.0);
                Location g = Combat.ground(probe, 7);
                if (g != null) {
                    pillars.add(new Pillar(g, i * 3));
                }
            }
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.2f, 0.7f);
        }

        int pillarCount() {
            return pillars.size();
        }

        @Override
        protected void tick(int dt) {
            boolean active = false;
            for (Pillar p : pillars) {
                if (p.gone) {
                    continue;
                }
                active = true;
                if (p.model == null) {
                    if (age >= p.delay) {
                        erupt(p);
                    } else {
                        continue;
                    }
                }
                int local = age - p.startAge;
                double rise = Math.min(1.0, (double) local / RISE_TICKS);
                double eased = 1 - Math.pow(1 - rise, 3);
                p.model.moveTo(new Vector(p.ground.getX(), p.ground.getY() - height * (1 - eased) - 0.05, p.ground.getZ()));
                p.model.flush(dt);
                if (local >= holdTicks) {
                    Model m = p.model;
                    p.model = null;
                    p.gone = true;
                    fx().run(new ShatterEffect(plugin, owner, m, p.ground.toVector(), 0.28, 18));
                    Combat.sound(plugin, p.ground, def.impactSound(), 0.8f, 0.8f);
                }
            }
            if (!active) {
                finish();
            }
        }

        private void erupt(Pillar p) {
            p.startAge = age;
            Model m = new Model(plugin, p.ground.clone().subtract(0, height, 0));
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Color glow = def.glowColor();
            double w0 = Math.max(1.0, radius * 0.75);
            float segH = (float) (height / 4.0 * 1.08);
            for (int j = 0; j < 4; j++) {
                float w = (float) (w0 * (1.0 - 0.2 * j));
                float jx = (r.nextFloat() - 0.5f) * 0.25f;
                float jz = (r.nextFloat() - 0.5f) * 0.25f;
                float cy = (float) (height / 4.0 * (j + 0.5));
                Quaternionf q = new Quaternionf()
                        .rotationY((float) Math.toRadians(r.nextInt(360)))
                        .rotateX((float) Math.toRadians((r.nextFloat() - 0.5f) * 16))
                        .rotateZ((float) Math.toRadians((r.nextFloat() - 0.5f) * 16));
                if (j == 3) {
                    w *= 0.7f;
                    q = new Quaternionf().rotationY((float) Math.toRadians(45)).rotateZ((float) Math.toRadians(r.nextInt(-10, 11)));
                }
                Part seg = m.block(def.block(j)).size(w, segH, w).at(jx, cy, jz).rot(q);
                if (j == 0 || j == 3) {
                    seg.glow(glow);
                }
            }
            // vet nut mat dat (rat mong) va manh vun chan cot
            m.block(def.block(3)).size((float) (radius * 1.6), 0.06f, (float) (radius * 1.6))
                    .at(0, 0.04f, 0).rot(new Quaternionf().rotationY((float) Math.toRadians(r.nextInt(360))));
            m.block(def.block(1)).size(0.45f, 0.35f, 0.4f)
                    .at((float) (radius * 0.6), 0.17f, (float) (radius * 0.3))
                    .rot(new Quaternionf().rotationXYZ(0.3f, 0.7f, 0.2f));
            m.flush(fx().interval());
            p.model = m;

            Combat.sound(plugin, p.ground, def.impactSound(), 1.0f, 0.7f);
            Flair.pillar(plugin, owner, p.ground, def, height * 1.6, 0.7);
            if (p.delay == 0) {
                Flair.shockwave(plugin, owner, p.ground, def, radius * 1.4);
            }
            for (LivingEntity le : Combat.around(plugin, owner, p.ground.clone().add(0, 0.8, 0), radius)) {
                Vector away = le.getLocation().toVector().subtract(p.ground.toVector()).setY(0);
                if (away.lengthSquared() > 0.0001) {
                    away.normalize().multiply(knockback * 0.35);
                }
                away.setY(launch);
                Combat.hit(plugin, owner, le, damage, away);
            }
        }

        @Override
        protected void onStop() {
            for (Pillar p : pillars) {
                if (p.model != null) {
                    p.model.remove();
                    p.model = null;
                }
            }
        }
    }
}
