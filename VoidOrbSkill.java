package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.skill.CastContext;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Void Orb: qua cau bong toi bay ra, dung lai giua khong trung va hut moi thu vao tam de nghien nat. */
public final class VoidOrbSkill implements Skill {

    private static final int CORE_PARTS = 3;
    private static final int RING_PARTS = 8;
    private static final int DEBRIS_PARTS = 6;

    private final AstraxSkillWeapon plugin;

    public VoidOrbSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "void_orb";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new OrbEffect(plugin, ctx));
        return true;
    }

    private static final class OrbEffect extends ActiveEffect {

        private static final int COLLAPSE_TICKS = 8;

        private final SkillDefinition def;
        private final double damage;
        private final double range;
        private final double radius;
        private final double pull;
        private final int life;
        private final int pulseTicks;
        private final double orbSpeed;
        private final Vector dir;
        private final float scale;
        private final List<Part> core = new ArrayList<>();
        private final List<Part> ring = new ArrayList<>();
        private final List<Part> debris = new ArrayList<>();
        private final float[] debrisPhase = new float[DEBRIS_PARTS];
        private final float[] debrisAngle = new float[DEBRIS_PARTS];

        private Model model;
        private Vector pos;
        private double travelled;
        private boolean planted;
        private int plantedAt;
        private int lastPulse;
        private boolean collapsing;
        private int collapseAt;

        OrbEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.range = ctx.range();
            this.radius = ctx.radius();
            this.pull = ctx.num("pull-strength", 0.28);
            this.life = Math.max(20, (int) Math.round(ctx.duration() * 20));
            this.pulseTicks = Math.max(4, (int) Math.round(ctx.num("pulse-interval", 0.5) * 20));
            this.orbSpeed = Math.max(0.2, ctx.num("orb-speed", 0.7));
            this.dir = ctx.direction();
            this.scale = (float) def.scale();
            this.pos = ctx.eye().toVector().add(dir.clone().multiply(1.5)).add(new Vector(0, -0.3, 0));
            build();
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.2f, 0.5f);
        }

        private void build() {
            model = new Model(plugin, pos.toLocation(world));
            Color glow = def.glowColor();
            for (int i = 0; i < CORE_PARTS; i++) {
                core.add(model.block(def.block(0)).size(1.0f));
            }
            core.add(model.block(def.block(3)).size(1.45f).glow(glow));
            core.add(model.block(def.block(3)).size(1.3f));
            for (int i = 0; i < RING_PARTS; i++) {
                ring.add(model.block(def.block(i % 2 == 0 ? 1 : 2)).size(0.5f, 0.12f, 0.5f).glow(glow));
            }
            for (int i = 0; i < DEBRIS_PARTS; i++) {
                debris.add(model.block(def.block(2)).size(0.25f).glow(glow));
                debrisPhase[i] = i / (float) DEBRIS_PARTS;
                debrisAngle[i] = i * 1.047f;
            }
            model.scale(scale * 0.4f);
            animate(0);
            model.flush(fx().interval());
        }

        private void animate(int dt) {
            float t = age * 0.12f;
            Quaternionf tilt = new Quaternionf().rotationX((float) Math.toRadians(68)).rotateZ((float) Math.toRadians(15));
            for (int i = 0; i < CORE_PARTS; i++) {
                Quaternionf q = switch (i) {
                    case 0 -> new Quaternionf().rotationY(t * 1.3f);
                    case 1 -> new Quaternionf().rotationXYZ(0.785f, t, 0.785f);
                    default -> new Quaternionf().rotationXYZ(t * 0.8f, 0.785f, -t);
                };
                core.get(i).rot(q);
            }
            core.get(CORE_PARTS).rot(new Quaternionf().rotationXYZ(t * 0.5f, t * 0.9f, 0.4f));
            core.get(CORE_PARTS + 1).rot(new Quaternionf().rotationXYZ(-t * 0.6f, 0.785f + t * 0.3f, 0.785f));

            float ringR = 1.55f;
            for (int i = 0; i < RING_PARTS; i++) {
                float a = (float) (Math.PI * 2 * i / RING_PARTS) + age * 0.22f;
                Vector3f p = new Vector3f((float) Math.cos(a) * ringR, 0, (float) Math.sin(a) * ringR);
                tilt.transform(p);
                ring.get(i).at(p).rot(new Quaternionf(tilt).rotateY(-a));
            }

            for (int i = 0; i < DEBRIS_PARTS; i++) {
                debrisPhase[i] = (debrisPhase[i] + 0.035f * Math.max(1, dt)) % 1f;
                float u = debrisPhase[i];
                float r = 2.7f * (1f - u) + 0.35f;
                float a = debrisAngle[i] + u * 7f;
                float y = (float) Math.sin(a * 0.7 + i) * 0.5f * (1f - u);
                float s = 0.32f * (1f - u * 0.8f);
                debris.get(i).at((float) Math.cos(a) * r, y, (float) Math.sin(a) * r)
                        .size(s)
                        .rot(new Quaternionf().rotationXYZ(a, a * 0.5f, 0));
            }
        }

        @Override
        protected void tick(int dt) {
            if (model == null) {
                finish();
                return;
            }
            if (!planted) {
                travel(dt);
            } else if (!collapsing) {
                activeTick(dt);
            } else {
                collapseTick(dt);
            }
            if (model != null) {
                animate(dt);
                model.moveTo(pos.clone().add(new Vector(0, planted ? 0.12 * Math.sin(age * 0.2) : 0, 0)));
                model.flush(dt);
            }
        }

        private void travel(int dt) {
            double step = orbSpeed * dt;
            Vector next = pos.clone().add(dir.clone().multiply(step));
            RayTraceResult rt = world.rayTraceBlocks(pos.toLocation(world), dir, step + 0.9,
                    FluidCollisionMode.NEVER, true);
            boolean stop = false;
            if (rt != null) {
                next = rt.getHitPosition().subtract(dir.clone().multiply(0.9));
                stop = true;
            }
            if (!stop && !Combat.around(plugin, owner, next.toLocation(world), 1.2).isEmpty()) {
                stop = true;
            }
            travelled += pos.distance(next);
            pos = next;
            model.scale(scale * (float) Math.min(1.0, 0.4 + age / 10.0));
            if (stop || travelled >= range) {
                planted = true;
                plantedAt = age;
                lastPulse = age;
                Combat.sound(plugin, pos.toLocation(world), def.impactSound(), 1.3f, 0.6f);
            }
        }

        private void activeTick(int dt) {
            model.scale(scale * (float) Math.min(1.25, 1.0 + (age - plantedAt) * 0.01));
            Vector center = pos.clone();
            boolean pulse = age - lastPulse >= pulseTicks;
            if (pulse) {
                lastPulse = age;
            }
            double pullPerTick = pull;
            for (LivingEntity le : Combat.around(plugin, owner, center.toLocation(world), radius)) {
                Vector to = center.clone().subtract(le.getBoundingBox().getCenter());
                double dist = to.length();
                Vector v = le.getVelocity();
                if (dist < 0.9) {
                    v = to.multiply(0.25);
                } else {
                    double strength = pullPerTick * (1.0 + (1.0 - Math.min(1.0, dist / radius))) * Math.max(1, dt) / 2.0;
                    v = v.multiply(0.5).add(to.normalize().multiply(strength));
                    if (v.length() > 1.0) {
                        v.normalize();
                    }
                }
                le.setVelocity(v);
                le.setFallDistance(0f);
                if (pulse) {
                    double inner = dist < radius * 0.35 ? 1.5 : 1.0;
                    Combat.hit(plugin, owner, le, damage * inner, null);
                }
            }
            if (pulse) {
                Combat.sound(plugin, center.toLocation(world), def.impactSound(), 0.6f, 0.5f);
            }
            if (age - plantedAt >= life) {
                collapsing = true;
                collapseAt = age;
            }
        }

        private void collapseTick(int dt) {
            double p = Math.min(1.0, (double) (age - collapseAt) / COLLAPSE_TICKS);
            float s = (float) (p < 0.35 ? 1.25 + 0.5 * (p / 0.35) : 1.75 * Math.max(0.01, 1.0 - (p - 0.35) / 0.65));
            model.scale(scale * s);
            if (collapseAt == age) {
                Combat.sound(plugin, pos.toLocation(world), def.impactSound(), 1.6f, 0.4f);
            }
            if (p >= 1.0) {
                Vector center = pos.clone();
                for (LivingEntity le : Combat.around(plugin, owner, center.toLocation(world), radius * 0.6)) {
                    Vector away = le.getBoundingBox().getCenter().subtract(center);
                    if (away.lengthSquared() > 1.0E-4) {
                        away.normalize().multiply(0.9);
                    }
                    away.setY(0.4);
                    Combat.hit(plugin, owner, le, damage * 2.0, away);
                }
                Combat.sound(plugin, center.toLocation(world), def.castSound(), 1.5f, 0.7f);
                Flair.impact(plugin, owner, center.toLocation(world), def, radius * 0.9);
                model.remove();
                model = null;
                finish();
            }
        }

        @Override
        protected void onStop() {
            if (model != null) {
                model.remove();
                model = null;
            }
        }
    }
}
