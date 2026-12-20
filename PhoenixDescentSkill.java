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
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Phoenix Descent: phuong hoang sai canh khong lo vo canh lao vut qua chien truong theo cung vong. */
public final class PhoenixDescentSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public PhoenixDescentSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "phoenix_descent";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new PhoenixEffect(plugin, ctx));
        return true;
    }

    private static final class PhoenixEffect extends ActiveEffect {

        private static final int FEATHERS = 5;
        private static final int TAIL = 5;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double range;
        private final double radius;
        private final double speed;
        private final int maxAge;
        private final Vector dir;
        private final Vector start;
        private final Set<UUID> hit = new HashSet<>();
        private final Part[] right = new Part[FEATHERS];
        private final Part[] left = new Part[FEATHERS];
        private final float[] featherLen = new float[FEATHERS];
        private Model model;
        private Vector pos;
        private Vector heading;
        private double travelled;
        private float phase;

        PhoenixEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.range = ctx.range();
            this.radius = ctx.radius();
            this.speed = Math.max(0.2, ctx.num("speed", 0.8));
            this.maxAge = Math.max(20, (int) Math.round(ctx.duration() * 20));
            this.dir = ctx.direction();
            this.start = ctx.eye().toVector().add(dir.clone().multiply(1.5)).add(new Vector(0, -0.6, 0));
            this.pos = start.clone();
            this.heading = dir.clone();
            build();
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.4f, 1.6f);
        }

        private void build() {
            Color glow = def.glowColor();
            model = new Model(plugin, pos.toLocation(world));
            model.block(def.block(1)).size(0.7f, 0.6f, 2.2f).glow(glow);
            model.block(def.block(2)).size(0.55f, 0.5f, 0.9f).at(0, 0.05f, 0.9f);
            model.block(def.block(1)).size(0.4f, 0.4f, 0.5f).at(0, 0.32f, 1.45f);
            model.block(def.block(3)).size(0.14f, 0.14f, 0.5f).at(0, 0.26f, 1.9f);
            model.block(def.block(0)).size(0.1f, 0.1f, 0.8f).at(0, 0.68f, 1.25f).rot(Rot.euler(-30, 0, 0)).glow(glow);
            model.block(def.block(0)).size(0.1f, 0.1f, 0.8f).at(0, 0.62f, 0.95f).rot(Rot.euler(-48, 0, 0)).glow(glow);
            for (int i = 0; i < TAIL; i++) {
                float ang = (float) Math.toRadians(-40 + i * 20);
                float len = 2.8f - Math.abs(i - 2) * 0.35f;
                Vector3f off = new Vector3f(0, 0, -len / 2f);
                Quaternionf q = new Quaternionf().rotationY(ang).rotateX(0.12f);
                q.transform(off);
                model.block(def.block(i % 2 == 0 ? 0 : 2)).size(0.16f, 0.06f, len)
                        .at(off.x, off.y, off.z - 1.1f).rot(q).glow(i % 2 == 0 ? glow : Color.WHITE);
            }
            for (int j = 0; j < FEATHERS; j++) {
                featherLen[j] = 2.1f - 0.27f * j;
                right[j] = model.block(def.block(j % 2 == 0 ? 0 : 1)).size(0.95f, 0.06f, featherLen[j]);
                left[j] = model.block(def.block(j % 2 == 0 ? 0 : 1)).size(0.95f, 0.06f, featherLen[j]);
                if (j >= FEATHERS - 2) {
                    right[j].glow(glow);
                    left[j].glow(glow);
                }
            }
            model.scale((float) def.scale() * 1.7f);
            animate();
            model.rotation(Rot.facing(heading));
            model.flush(fx().interval());
        }

        private void animate() {
            for (int j = 0; j < FEATHERS; j++) {
                float ang = (float) (0.7 * Math.sin(phase - 0.3 * j) + 0.12);
                float x = 0.55f + 0.95f * j + 0.45f;
                float z = -featherLen[j] / 2f + 0.5f - 0.12f * j;
                for (int side = 1; side >= -1; side -= 2) {
                    Part p = side == 1 ? right[j] : left[j];
                    Vector3f v = new Vector3f(side * x, 0, z);
                    Quaternionf q = new Quaternionf().rotationZ(side * ang);
                    q.transform(v);
                    p.at(v.x, v.y + 0.25f, v.z + 0.3f).rot(q);
                }
            }
        }

        @Override
        protected void tick(int dt) {
            phase += 0.45f * dt;
            double step = speed * dt;
            double prog = Math.min(1.0, travelled / Math.max(1.0, range));
            double arcNow = 2.4 * Math.sin(prog * Math.PI);
            Vector flatMove = dir.clone().multiply(step);
            double nextProg = Math.min(1.0, (travelled + step) / Math.max(1.0, range));
            double arcNext = 2.4 * Math.sin(nextProg * Math.PI);
            Vector from = pos.clone();
            Vector to = from.clone().add(flatMove).add(new Vector(0, arcNext - arcNow, 0));
            Vector seg = to.clone().subtract(from);
            boolean blocked = false;
            if (seg.lengthSquared() > 1.0E-6) {
                RayTraceResult rt = world.rayTraceBlocks(from.toLocation(world), seg.clone().normalize(),
                        seg.length() + 0.8, FluidCollisionMode.NEVER, true);
                if (rt != null) {
                    blocked = true;
                    to = rt.getHitPosition().subtract(seg.clone().normalize().multiply(0.6));
                }
                heading = seg.clone().normalize();
            }
            BoundingBox box = BoundingBox.of(from, to).expand(radius * 1.3, radius * 0.9, radius * 1.3);
            for (LivingEntity le : Combat.inBox(plugin, owner, world, box)) {
                if (hit.add(le.getUniqueId())) {
                    Combat.hit(plugin, owner, le, damage, heading.clone().multiply(knockback).setY(0.45));
                    Combat.sound(plugin, le.getLocation(), def.impactSound(), 1.0f, 1.5f);
                }
            }
            travelled += step;
            pos = to;
            model.moveTo(to);
            model.rotation(Rot.facing(heading).rotateZ((float) (0.25 * Math.sin(phase * 0.5))));
            model.scale((float) def.scale() * 1.7f * (float) Math.min(1.0, 0.5 + age / 6.0));
            animate();
            model.flush(dt);

            if (blocked || travelled >= range || age >= maxAge) {
                Combat.sound(plugin, to.toLocation(world), def.impactSound(), 1.6f, 1.0f);
                Flair.impact(plugin, owner, to.toLocation(world), def, 4.0);
                fx().run(new ShatterEffect(plugin, owner, model, to, 0.4, 24));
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
