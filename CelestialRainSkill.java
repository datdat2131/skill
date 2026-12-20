package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Rot;
import com.astrax.skillweapon.effect.ShatterEffect;
import com.astrax.skillweapon.skill.CastContext;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Celestial Rain: mua giao nang luong tu troi dam xuong vung dat, ket thuc bang mot thanh kiem khong lo. */
public final class CelestialRainSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public CelestialRainSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "celestial_rain";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location target = findTarget(ctx);
        if (target == null) {
            return false;
        }
        plugin.effects().run(new RainEffect(plugin, ctx, target));
        return true;
    }

    private Location findTarget(CastContext ctx) {
        Location eye = ctx.eye();
        Vector dir = ctx.direction();
        RayTraceResult rt = eye.getWorld().rayTraceBlocks(eye, dir, ctx.range(), FluidCollisionMode.NEVER, true);
        Location probe = rt != null ? rt.getHitPosition().toLocation(eye.getWorld()).add(0, 0.5, 0)
                : eye.clone().add(dir.clone().multiply(ctx.range()));
        return Combat.ground(probe, 24);
    }

    private static final class Spear {
        final Vector end;
        final Vector start;
        final Vector dir;
        final int spawnAge;
        Model model;
        int landedAge = -1;
        boolean done;

        Spear(Vector end, Vector start, int spawnAge) {
            this.end = end;
            this.start = start;
            this.dir = end.clone().subtract(start).normalize();
            this.spawnAge = spawnAge;
        }
    }

    private static final class RainEffect extends ActiveEffect {

        private static final int FALL = 8;
        private static final int HOLD = 22;
        private static final int GIANT_FALL = 9;

        private final SkillDefinition def;
        private final Location center;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final int life;
        private final List<Spear> spears = new ArrayList<>();
        private Model marker;
        private Model giant;
        private int giantAge = -1;
        private boolean finished;

        RainEffect(AstraxSkillWeapon plugin, CastContext ctx, Location center) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.center = center.clone();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.radius = ctx.radius();
            this.life = Math.max(20, (int) Math.round(ctx.duration() * 20));
            int count = Math.max(4, Math.min(ctx.intNum("spear-count", 12), 40));
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Vector flat = ctx.flatDirection();
            for (int i = 0; i < count; i++) {
                double a = r.nextDouble(Math.PI * 2);
                double d = radius * Math.sqrt(r.nextDouble());
                Location probe = center.clone().add(Math.cos(a) * d, 3.0, Math.sin(a) * d);
                Location g = Combat.ground(probe, 8);
                Vector end = g != null ? g.toVector() : center.toVector().add(new Vector(Math.cos(a) * d, 0, Math.sin(a) * d));
                Vector start = end.clone().add(flat.clone().multiply(-5.0)).add(new Vector(r.nextDouble(-1, 1), 22, r.nextDouble(-1, 1)));
                int spawn = (int) Math.round(i * (life * 0.85 / count));
                spears.add(new Spear(end, start, spawn));
            }
            buildMarker();
            Combat.sound(plugin, center, def.castSound(), 1.4f, 0.9f);
        }

        private void buildMarker() {
            marker = new Model(plugin, center.clone().add(0, 0.06, 0));
            float d = (float) (radius * 2.0);
            marker.block(def.block(3)).size(d, 0.04f, d).glow(def.glowColor());
            marker.block(def.block(0)).size(d * 0.7f, 0.05f, d * 0.7f).rot(Rot.euler(0, 45, 0));
            marker.block(def.block(1)).size(d * 0.3f, 0.06f, d * 0.3f).rot(Rot.euler(0, 22, 0));
            marker.flush(fx().interval());
        }

        private Model buildSpear(Vector at) {
            Model m = new Model(plugin, at.toLocation(world));
            Color glow = def.glowColor();
            m.block(def.block(0)).size(0.22f, 3.6f, 0.22f).glow(glow);
            m.block(def.block(1)).size(0.1f, 3.5f, 0.1f);
            m.block(def.block(3)).size(0.36f, 0.36f, 0.36f).at(0, 1.95f, 0).rot(Rot.euler(45, 0, 45)).glow(glow);
            return m;
        }

        private Model buildGiant(Vector at) {
            Model m = new Model(plugin, at.toLocation(world));
            Color glow = def.glowColor();
            float len = 7.0f;
            m.block(def.block(0)).size(1.0f, len, 0.24f).at(0, len / 2f + 1.1f, 0).glow(glow);
            m.block(def.block(1)).size(0.46f, len * 0.98f, 0.3f).at(0, len / 2f + 1.1f, 0);
            m.block(def.block(3)).size(0.7f, 0.7f, 0.24f).at(0, len + 1.1f, 0).rot(Rot.euler(0, 0, 45)).glow(glow);
            m.block(def.block(2)).size(2.4f, 0.3f, 0.5f).at(0, 1.0f, 0).glow(glow);
            m.block(def.block(2)).size(0.26f, 1.1f, 0.26f).at(0, 0.3f, 0);
            m.block(def.block(3)).size(0.5f).at(0, -0.3f, 0).glow(glow);
            return m;
        }

        @Override
        protected void tick(int dt) {
            boolean active = false;
            for (Spear s : spears) {
                if (s.done) {
                    continue;
                }
                active = true;
                if (age < s.spawnAge) {
                    continue;
                }
                if (s.landedAge < 0) {
                    fall(s, dt);
                } else if (age - s.landedAge >= HOLD) {
                    shatterSpear(s);
                }
            }
            if (marker != null) {
                marker.scale(0.93f + 0.09f * (float) Math.sin(age * 0.5));
                marker.flush(fx().interval());
            }
            if (age >= life && giantAge < 0) {
                startGiant();
            }
            if (giantAge >= 0) {
                tickGiant(dt);
            } else if (!active && age >= life) {
                finish();
            }
        }

        private void fall(Spear s, int dt) {
            double p = Math.min(1.0, (double) (age - s.spawnAge) / FALL);
            double e = Math.pow(p, 1.4);
            Vector tip = s.start.clone().add(s.end.clone().subtract(s.start).multiply(e));
            Vector centerPos = tip.clone().subtract(s.dir.clone().multiply(1.9));
            if (s.model == null) {
                s.model = buildSpear(centerPos);
                Combat.sound(plugin, s.end.toLocation(world), def.castSound(), 0.5f, 1.8f);
            }
            s.model.rotation(Rot.upTo(s.dir));
            s.model.moveTo(centerPos);
            s.model.flush(dt);
            if (p >= 1.0) {
                s.landedAge = age;
                s.model.moveTo(s.end.clone().subtract(s.dir.clone().multiply(1.0)));
                s.model.flush(dt);
                Location at = s.end.toLocation(world);
                Combat.sound(plugin, at, def.impactSound(), 0.9f, 1.3f);
                for (LivingEntity le : Combat.around(plugin, owner, at.clone().add(0, 0.5, 0), 1.9)) {
                    Vector away = le.getBoundingBox().getCenter().subtract(s.end).setY(0);
                    if (away.lengthSquared() > 1.0E-4) {
                        away.normalize().multiply(knockback * 0.25);
                    }
                    away.setY(0.3);
                    Combat.hit(plugin, owner, le, damage * 0.35, away);
                }
            }
        }

        private void shatterSpear(Spear s) {
            s.done = true;
            Model m = s.model;
            s.model = null;
            fx().run(new ShatterEffect(plugin, owner, m, s.end, 0.22, 14));
        }

        private void startGiant() {
            giantAge = age;
            giant = buildGiant(center.toVector().add(new Vector(0, 30.5, 0)));
            giant.rotation(new Quaternionf().rotationX((float) Math.PI).rotateY(0.6f));
            giant.scale(0.2f);
            giant.flush(fx().interval());
            Combat.sound(plugin, center, def.castSound(), 1.8f, 0.5f);
        }

        private void tickGiant(int dt) {
            if (giant == null) {
                if (!finished) {
                    finished = true;
                    finish();
                }
                return;
            }
            double p = Math.min(1.0, (double) (age - giantAge) / GIANT_FALL);
            double e = p * p;
            giant.moveTo(center.toVector().add(new Vector(0, 8.5 + 22 * (1 - e), 0)));
            giant.scale((float) (0.2 + 0.9 * Math.min(1.0, p * 1.5)));
            giant.flush(dt);
            if (p >= 1.0) {
                Combat.sound(plugin, center, def.impactSound(), 2.0f, 0.6f);
                Flair.impact(plugin, owner, center, def, radius * 1.2);
                Flair.pillar(plugin, owner, center, def, 22, 2.0);
                for (LivingEntity le : Combat.around(plugin, owner, center.clone().add(0, 0.5, 0), radius)) {
                    Vector away = le.getBoundingBox().getCenter().subtract(center.toVector()).setY(0);
                    if (away.lengthSquared() > 1.0E-4) {
                        away.normalize().multiply(knockback);
                    }
                    away.setY(0.6);
                    Combat.hit(plugin, owner, le, damage * 1.2, away);
                }
                for (Spear s : spears) {
                    if (!s.done && s.model != null) {
                        shatterSpear(s);
                    }
                }
                Model g = giant;
                giant = null;
                fx().run(new ShatterEffect(plugin, owner, g, center.toVector().add(new Vector(0, 0.5, 0)), 0.55, 26));
                if (marker != null) {
                    marker.remove();
                    marker = null;
                }
            }
        }

        @Override
        protected void onStop() {
            if (marker != null) {
                marker.remove();
                marker = null;
            }
            if (giant != null) {
                giant.remove();
                giant = null;
            }
            for (Spear s : spears) {
                if (s.model != null) {
                    s.model.remove();
                    s.model = null;
                }
            }
        }
    }
}
