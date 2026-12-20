package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Meteor Fall: thien thach bang da va bang roi tu tren cao xuong diem nham, nghien nat vung dat. */
public final class MeteorFallSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public MeteorFallSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "meteor_fall";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location target = findTarget(ctx);
        if (target == null) {
            return false;
        }
        plugin.effects().run(new MeteorEffect(plugin, ctx, target));
        return true;
    }

    private Location findTarget(CastContext ctx) {
        Location eye = ctx.eye();
        Vector dir = ctx.direction();
        RayTraceResult rt = eye.getWorld().rayTraceBlocks(eye, dir, ctx.range(), FluidCollisionMode.NEVER, true);
        Location probe;
        if (rt != null) {
            probe = rt.getHitPosition().toLocation(eye.getWorld());
            if (rt.getHitBlockFace() != null) {
                probe.add(rt.getHitBlockFace().getDirection().multiply(0.1));
            }
            probe.add(0, 0.5, 0);
        } else {
            probe = eye.clone().add(dir.clone().multiply(ctx.range()));
        }
        Location g = Combat.ground(probe, 24);
        return g;
    }

    private static final class Meteor {
        final Vector end;
        final Vector start;
        final Vector velocityDir;
        final int startAge;
        final float spinSeed;
        Model rock;
        Model trail;
        Model ring;
        int impactAge = -1;
        boolean done;

        Meteor(Vector end, Vector start, int startAge, float spinSeed) {
            this.end = end;
            this.start = start;
            this.velocityDir = end.clone().subtract(start).normalize();
            this.startAge = startAge;
            this.spinSeed = spinSeed;
        }
    }

    private static final class MeteorEffect extends ActiveEffect {

        private static final int RING_PARTS = 10;
        private static final int RING_TICKS = 10;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final int fallTicks;
        private final Location center;
        private final List<Meteor> meteors = new ArrayList<>();
        private Model marker;

        MeteorEffect(AstraxSkillWeapon plugin, CastContext ctx, Location target) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.center = target.clone();
            int count = Math.max(1, Math.min(4, (int) Math.floor(ctx.num("meteor-count", 1.0) + 1.0E-6)));
            this.damage = ctx.damage() / (1.0 + 0.5 * (count - 1));
            this.knockback = ctx.knockback();
            this.radius = ctx.radius();
            this.fallTicks = Math.max(10, (int) Math.round(ctx.num("fall-time", 1.6) * 20));
            double height = Math.max(8.0, ctx.num("fall-height", 22.0));
            Vector flat = ctx.flatDirection();
            ThreadLocalRandom r = ThreadLocalRandom.current();
            for (int i = 0; i < count; i++) {
                Vector end = center.toVector();
                if (i > 0) {
                    double a = r.nextDouble(Math.PI * 2);
                    double d = radius * (0.35 + r.nextDouble(0.45));
                    Location probe = center.clone().add(Math.cos(a) * d, 2.0, Math.sin(a) * d);
                    Location g = Combat.ground(probe, 6);
                    end = g != null ? g.toVector() : end.add(new Vector(Math.cos(a) * d, 0, Math.sin(a) * d));
                }
                Vector start = end.clone().add(flat.clone().multiply(-height * 0.35)).add(new Vector(0, height, 0));
                meteors.add(new Meteor(end, start, i * 5, r.nextFloat() * 6f));
            }
            buildMarker();
            Combat.sound(plugin, center, def.castSound(), 1.5f, 0.6f);
        }

        private void buildMarker() {
            marker = new Model(plugin, center.clone().add(0, 0.06, 0));
            float d = (float) (radius * 2.0);
            marker.block(def.block(3)).size(d, 0.04f, d).glow(def.glowColor());
            marker.block(def.block(0)).size(d * 0.72f, 0.05f, d * 0.72f).rot(Rot.euler(0, 45, 0));
            marker.block(def.block(4)).size(d * 0.18f, 0.06f, d * 0.18f);
            marker.flush(fx().interval());
        }

        private Model buildRock(Location at, Meteor m) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Model rock = new Model(plugin, at);
            Color glow = def.glowColor();
            float s = (float) def.scale();
            rock.block(def.block(2)).size(1.8f * s).rot(Rot.euler(r.nextInt(360), r.nextInt(360), r.nextInt(360)));
            rock.block(def.block(4)).size(1.15f * s).rot(Rot.euler(30, 20, 40)).glow(glow);
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i + r.nextDouble(0.5);
                float cs = (0.8f + r.nextFloat() * 0.45f) * s;
                rock.block(def.block(i % 2 == 0 ? 1 : 0)).size(cs)
                        .at((float) Math.cos(a) * 0.95f * s, (r.nextFloat() - 0.5f) * 1.2f * s, (float) Math.sin(a) * 0.95f * s)
                        .rot(Rot.euler(r.nextInt(360), r.nextInt(360), r.nextInt(360)))
                        .glow(glow);
            }
            return rock;
        }

        private Model buildTrail(Location at) {
            Model t = new Model(plugin, at);
            float s = (float) def.scale();
            t.block(def.block(0)).size(1.2f * s, 1.2f * s, 5.0f * s).at(0, 0, -3.0f * s).glow(def.glowColor());
            t.block(def.block(3)).size(0.8f * s, 0.8f * s, 7.5f * s).at(0, 0, -4.5f * s);
            t.block(def.block(4)).size(0.4f * s, 0.4f * s, 10.0f * s).at(0, 0, -6.0f * s);
            return t;
        }

        @Override
        protected void tick(int dt) {
            boolean alive = false;
            for (Meteor m : meteors) {
                if (m.done) {
                    continue;
                }
                alive = true;
                if (age < m.startAge) {
                    continue;
                }
                if (m.impactAge < 0) {
                    fall(m, dt);
                } else {
                    expand(m, dt);
                }
            }
            tickMarker();
            if (!alive) {
                finish();
            }
        }

        private void tickMarker() {
            if (marker == null) {
                return;
            }
            boolean pending = false;
            for (Meteor m : meteors) {
                if (m.impactAge < 0) {
                    pending = true;
                    break;
                }
            }
            if (!pending) {
                marker.remove();
                marker = null;
                return;
            }
            float pulse = 0.92f + 0.1f * (float) Math.sin(age * 0.5);
            marker.scale(pulse);
            marker.flush(fx().interval());
        }

        private void fall(Meteor m, int dt) {
            double p = Math.min(1.0, (double) (age - m.startAge) / fallTicks);
            double e = Math.pow(p, 1.6);
            Vector pos = m.start.clone().add(m.end.clone().subtract(m.start).multiply(e));
            Location at = pos.toLocation(world);
            if (m.rock == null) {
                m.rock = buildRock(at, m);
                m.trail = buildTrail(at);
            }
            float spin = m.spinSeed + (age - m.startAge) * 0.28f;
            m.rock.rotation(new Quaternionf().fromAxisAngleRad(new Vector3f(0.6f, 0.8f, 0.3f).normalize(), spin));
            m.rock.moveTo(pos);
            m.rock.scale((float) Math.min(1.0, 0.3 + p * 2.0));
            m.rock.flush(dt);
            m.trail.rotation(Rot.facing(m.velocityDir));
            m.trail.moveTo(pos);
            m.trail.scale((float) Math.min(1.0, 0.2 + p * 3.0));
            m.trail.flush(dt);
            if (p >= 1.0) {
                impact(m);
            }
        }

        private void impact(Meteor m) {
            m.impactAge = age;
            Location at = m.end.toLocation(world);
            Combat.sound(plugin, at, def.impactSound(), 2.0f, 0.7f);
            Flair.impact(plugin, owner, at, def, radius * 1.3);
            Flair.pillar(plugin, owner, at, def, 18, 1.8);
            for (LivingEntity le : Combat.around(plugin, owner, at.clone().add(0, 0.5, 0), radius)) {
                Vector away = le.getLocation().toVector().subtract(m.end).setY(0);
                double dist = away.length();
                if (dist > 1.0E-4) {
                    away.normalize();
                } else {
                    away = new Vector(0, 0, 0);
                }
                double falloff = 1.0 - 0.4 * Math.min(1.0, dist / radius);
                Vector kb = away.multiply(knockback * falloff).setY(0.55 * falloff + 0.2);
                Combat.hit(plugin, owner, le, damage * falloff, kb);
            }
            fx().run(new ShatterEffect(plugin, owner, m.rock, m.end.clone().add(new Vector(0, -0.5, 0)), 0.5, 22));
            m.rock = null;
            m.trail.remove();
            m.trail = null;

            Model ring = new Model(plugin, at.clone().add(0, 0.2, 0));
            for (int i = 0; i < RING_PARTS; i++) {
                ring.block(def.block(i)).size(0.1f).glow(def.glowColor());
            }
            m.ring = ring;
        }

        /** Song xung kich: vong manh khoi lan toa ra ngoai roi thu nho. */
        private void expand(Meteor m, int dt) {
            double p = Math.min(1.0, (double) (age - m.impactAge) / RING_TICKS);
            double r = radius * (0.2 + 0.9 * (1 - Math.pow(1 - p, 2)));
            float size = (float) (0.9 * (1.0 - p) + 0.05);
            int i = 0;
            for (Part part : m.ring.parts()) {
                double a = Math.PI * 2 * i / RING_PARTS + p * 0.8;
                part.at((float) (Math.cos(a) * r), (float) (0.25 * Math.sin(p * Math.PI)), (float) (Math.sin(a) * r))
                        .size(size * 1.3f, size * 0.7f, size * 1.3f)
                        .rot(Rot.euler(0, (float) Math.toDegrees(-a), 15));
                i++;
            }
            m.ring.flush(dt);
            if (p >= 1.0) {
                m.ring.remove();
                m.ring = null;
                m.done = true;
            }
        }

        @Override
        protected void onStop() {
            if (marker != null) {
                marker.remove();
                marker = null;
            }
            for (Meteor m : meteors) {
                if (m.rock != null) {
                    m.rock.remove();
                }
                if (m.trail != null) {
                    m.trail.remove();
                }
                if (m.ring != null) {
                    m.ring.remove();
                }
            }
        }
    }
}
