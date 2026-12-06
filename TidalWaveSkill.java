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
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Tidal Wave (Hai Trieu): buc tuong song khong lo cuon ve phia truoc, dinh song co bot trang va nuoc bat tung. */
public final class TidalWaveSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public TidalWaveSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "tidal_wave";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new WaveEffect(plugin, ctx));
        return true;
    }

    private static final class WaveEffect extends ActiveEffect {

        private static final int COLS = 9;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double halfWidth;
        private final double range;
        private final double speed;
        private final Vector dir;
        private final Vector side;
        private final Part[] body = new Part[COLS];
        private final Part[] crest = new Part[COLS];
        private final Part[] spray = new Part[COLS];
        private final Set<UUID> hit = new HashSet<>();
        private Model model;
        private Vector pos;
        private double travelled;

        WaveEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = Math.max(0.6, ctx.knockback());
            this.halfWidth = Math.max(3.0, ctx.radius());
            this.range = ctx.range();
            this.speed = Math.max(0.2, ctx.num("speed", 0.8));
            this.dir = ctx.flatDirection();
            this.side = new Vector(-dir.getZ(), 0, dir.getX());
            Location start = owner.getLocation().add(dir.clone().multiply(1.8));
            Location g = Combat.ground(start.clone().add(0, 2, 0), 6);
            this.pos = (g != null ? g : start).toVector();
            model = new Model(plugin, pos.toLocation(world));
            Color glow = def.glowColor();
            for (int i = 0; i < COLS; i++) {
                body[i] = model.block(def.block(0)).glow(glow);
                crest[i] = model.block(def.block(3)).glow(Color.WHITE);
                spray[i] = model.block(def.block(1));
            }
            model.scale((float) def.scale());
            model.rotation(new Quaternionf().rotationY((float) Math.atan2(dir.getX(), dir.getZ())));
            animate(0);
            model.flush(fx().interval());
            Combat.sound(plugin, start, def.castSound(), 1.6f, 0.7f);
        }

        private void animate(int a) {
            float rise = (float) Math.min(1.0, 0.35 + a / 8.0);
            for (int i = 0; i < COLS; i++) {
                float u = (i - (COLS - 1) / 2f) / ((COLS - 1) / 2f);
                float x = (float) (u * halfWidth);
                float edge = 1f - 0.45f * Math.abs(u);
                float h = (3.4f * edge + 0.5f * (float) Math.sin(a * 0.35 + i * 0.9)) * rise;
                float w = (float) (2 * halfWidth / COLS) * 1.25f;
                body[i].at(x, h / 2f, 0).size(w, Math.max(0.1f, h), 1.5f).rot(new Quaternionf().rotationX(-0.12f));
                float cy = h + 0.15f;
                crest[i].at(x, cy, 0.55f + 0.2f * (float) Math.sin(a * 0.5 + i)).size(w * 0.95f, 0.6f, 1.1f)
                        .rot(new Quaternionf().rotationX(0.5f + 0.15f * (float) Math.sin(a * 0.4 + i)));
                spray[i].at(x + 0.3f * (float) Math.sin(a * 0.7 + i * 2), cy + 0.5f + 0.35f * (float) Math.sin(a * 0.6 + i),
                        0.9f).size(0.4f, 0.4f, 0.4f).rot(new Quaternionf().rotationXYZ(a * 0.3f, a * 0.2f, 0.6f));
            }
        }

        @Override
        protected void tick(int dt) {
            double step = speed * dt;
            boolean blocked = false;
            RayTraceResult rt = world.rayTraceBlocks(pos.clone().add(new Vector(0, 1.2, 0)).toLocation(world), dir,
                    step + 1.2, FluidCollisionMode.NEVER, true);
            if (rt != null) {
                blocked = true;
            } else {
                Vector next = pos.clone().add(dir.clone().multiply(step));
                Location g = Combat.ground(next.toLocation(world).add(0, 2.5, 0), 6);
                if (g != null) {
                    next.setY(pos.getY() + (g.getY() - pos.getY()) * 0.6);
                }
                travelled += pos.distance(next);
                pos = next;
            }
            model.moveTo(pos);
            animate(age);
            model.flush(dt);
            sweep();
            if (age % 4 == 0) {
                Combat.sound(plugin, pos.toLocation(world), def.impactSound(), 0.8f, 0.6f);
            }
            if (blocked || travelled >= range) {
                Location at = pos.toLocation(world);
                Flair.impact(plugin, owner, at, def, 5.0);
                Combat.sound(plugin, at, def.impactSound(), 1.6f, 0.5f);
                fx().run(new ShatterEffect(plugin, owner, model, pos.clone().add(new Vector(0, 1.5, 0)), 0.5, 24));
                model = null;
                finish();
            }
        }

        private void sweep() {
            Location mid = pos.clone().add(new Vector(0, 1.5, 0)).toLocation(world);
            for (LivingEntity le : Combat.around(plugin, owner, mid, halfWidth + 1.5)) {
                Vector rel = le.getLocation().toVector().subtract(pos);
                double lateral = Math.abs(rel.dot(side));
                double along = rel.dot(dir);
                if (lateral > halfWidth + 0.6 || along < -1.2 || along > 2.4) {
                    continue;
                }
                if (hit.add(le.getUniqueId())) {
                    Combat.hit(plugin, owner, le, damage, dir.clone().multiply(knockback).setY(0.5));
                } else {
                    le.setVelocity(le.getVelocity().add(dir.clone().multiply(0.25)));
                }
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
