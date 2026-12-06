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
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Sky Slash: kiem nang luong khong lo hien ra, chem xuong va phong ra song kiem hinh luoi liem. */
public final class SkySlashSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public SkySlashSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "sky_slash";
    }

    @Override
    public boolean cast(CastContext ctx) {
        SlashEffect e = new SlashEffect(plugin, ctx);
        plugin.effects().run(e);
        return true;
    }

    private static final class SlashEffect extends ActiveEffect {

        private static final float START_ANGLE = (float) Math.toRadians(-50);
        private static final float END_ANGLE = (float) Math.toRadians(120);

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double range;
        private final double waveSpeed;
        private final boolean pierce;
        private final double crescentRadius;
        private final double bladeLen;
        private final int windup;
        private final int slashTicks;
        private final int fadeTicks = 6;
        private final Vector dir;
        private final Vector flat;
        private final Vector3f f3;
        private final Vector3f u3 = new Vector3f(0, 1, 0);
        private final Vector3f r3;
        private final Quaternionf q0;
        private final Set<UUID> hit = new HashSet<>();

        private Model sword;
        private Model wave;
        private int phase;
        private int phaseStart;
        private boolean meleeDone;
        private Vector pivot;
        private Vector wavePos;
        private double travelled;

        SlashEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.range = ctx.range();
            this.waveSpeed = Math.max(0.2, ctx.num("wave-speed", 0.9));
            this.pierce = ctx.flag("wave-pierce", true);
            this.crescentRadius = ctx.radius() * 1.6;
            this.bladeLen = 4.0 * def.scale() * (1.0 + 0.08 * (ctx.level() - 1));
            this.windup = Math.max(2, (int) Math.round(ctx.num("windup", 0.35) * 20));
            this.slashTicks = 6;
            this.dir = ctx.direction();
            this.flat = ctx.flatDirection();
            this.f3 = Rot.v(flat);
            this.r3 = new Vector3f(f3).cross(u3).normalize();
            this.q0 = Rot.basis(f3, u3, r3);
            this.pivot = anchor();

            Location at = pivot.toLocation(world);
            this.sword = buildSword(at);
            applyAngle(START_ANGLE, 0.15f);
            sword.flush(fx().interval());
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.2f, 0.8f);
        }

        private Vector anchor() {
            Location l = owner.isValid() ? owner.getLocation() : (pivot != null ? pivot.toLocation(world) : owner.getLocation());
            return l.toVector().add(new Vector(0, 1.1, 0)).add(flat.clone().multiply(0.4));
        }

        private Model buildSword(Location at) {
            Model m = new Model(plugin, at);
            Color glow = def.glowColor();
            float len = (float) bladeLen;
            float baseY = 0.7f;
            m.block(def.block(2)).size(0.12f, 0.55f, 0.12f).at(0, 0.3f, 0);
            m.block(def.block(3)).size(0.24f).at(0, -0.05f, 0).glow(glow);
            m.block(def.block(2)).size(1.0f, 0.14f, 0.22f).at(0, 0.62f, 0).glow(glow);
            m.block(def.block(0)).size(0.5f, len, 0.1f).at(0, baseY + len / 2f, 0).glow(glow);
            m.block(def.block(1)).size(0.22f, len * 0.98f, 0.14f).at(0, baseY + len / 2f, 0);
            m.block(def.block(0)).size(0.35f, 0.35f, 0.1f).at(0, baseY + len + 0.08f, 0)
                    .rot(Rot.euler(0, 0, 45)).glow(glow);
            Part ghost = m.item(new ItemStack(def.item()), ItemDisplay.ItemDisplayTransform.FIXED);
            ghost.size(len / 1.15f).at(0, baseY + len / 2f, 0).rot(Rot.euler(0, 0, -45));
            return m;
        }

        private void applyAngle(float angle, float scale) {
            Quaternionf q = new Quaternionf().fromAxisAngleRad(r3, -angle).mul(q0);
            sword.rotation(q);
            sword.scale(scale);
            sword.moveTo(pivot);
        }

        @Override
        protected void tick(int dt) {
            pivot = anchor();
            if (sword != null) {
                tickSword(dt);
            }
            if (wave != null) {
                tickWave(dt);
            }
            if (sword == null && wave == null && phase >= 2) {
                finish();
            }
        }

        private void tickSword(int dt) {
            int interp = dt;
            switch (phase) {
                case 0 -> {
                    double p = Math.min(1.0, (double) age / windup);
                    float scale = (float) (0.15 + 0.85 * (1 - Math.pow(1 - p, 2)));
                    float ang = (float) (START_ANGLE - Math.toRadians(14) * p);
                    applyAngle(ang, scale);
                    sword.flush(interp);
                    if (age >= windup) {
                        phase = 1;
                        phaseStart = age;
                    }
                }
                case 1 -> {
                    double p = Math.min(1.0, (double) (age - phaseStart) / slashTicks);
                    float start = (float) (START_ANGLE - Math.toRadians(14));
                    float ang = (float) (start + (END_ANGLE - start) * Math.pow(p, 1.4));
                    applyAngle(ang, 1f);
                    sword.flush(interp);
                    if (p >= 0.5 && !meleeDone) {
                        meleeDone = true;
                        melee();
                        spawnWave();
                    }
                    if (p >= 1.0) {
                        phase = 2;
                        phaseStart = age;
                    }
                }
                default -> {
                    double p = Math.min(1.0, (double) (age - phaseStart) / fadeTicks);
                    applyAngle(END_ANGLE, (float) Math.max(0.01, 1.0 - p));
                    sword.flush(interp);
                    if (p >= 1.0) {
                        sword.remove();
                        sword = null;
                    }
                }
            }
        }

        /** Nhat chem can chien trong tam kiem. */
        private void melee() {
            Location center = pivot.toLocation(world).add(flat.clone().multiply(bladeLen * 0.5));
            for (LivingEntity le : Combat.around(plugin, owner, center, bladeLen * 0.7 + 1.0)) {
                Vector to = le.getLocation().toVector().subtract(pivot);
                if (to.lengthSquared() > 0.01 && to.clone().normalize().dot(flat) > 0.0 && hit.add(le.getUniqueId())) {
                    Combat.hit(plugin, owner, le, damage * 0.6, flat.clone().multiply(knockback * 0.6).setY(0.25));
                }
            }
            Combat.sound(plugin, center, def.impactSound(), 1.0f, 0.9f);
        }

        private void spawnWave() {
            wavePos = pivot.clone().add(flat.clone().multiply(bladeLen * 0.75)).add(new Vector(0, 0.2, 0));
            Model m = new Model(plugin, wavePos.toLocation(world));
            Color glow = def.glowColor();
            int n = 9;
            double span = Math.toRadians(70);
            double r = crescentRadius;
            for (int i = 0; i < n; i++) {
                double phi = -span + 2 * span * i / (n - 1);
                float y = (float) (Math.sin(phi) * r);
                float z = (float) (-(1 - Math.cos(phi)) * r * 1.4);
                float seg = (float) (r * 2 * span / (n - 1) * 1.35);
                float taper = (float) (1.0 - 0.55 * Math.abs(phi) / span);
                Quaternionf rot = new Quaternionf().rotationX((float) -phi);
                m.block(def.block(0)).size(0.22f * taper + 0.05f, seg, 0.5f * taper + 0.1f).at(0, y, z).rot(rot).glow(glow);
                m.block(def.block(1)).size(0.1f * taper + 0.03f, seg * 0.95f, 0.26f * taper + 0.05f).at(0, y, z).rot(rot);
            }
            for (int e = 1; e <= 2; e++) {
                double rr = r * (1 - 0.18 * e);
                double zOff = -1.7 * e;
                double span2 = span * (1 - 0.15 * e);
                for (int i = 0; i < 5; i++) {
                    double phi = -span2 + 2 * span2 * i / 4.0;
                    float y = (float) (Math.sin(phi) * rr);
                    float z = (float) (-(1 - Math.cos(phi)) * rr * 1.4 + zOff);
                    float seg = (float) (rr * 2 * span2 / 4.0 * 1.35);
                    m.block(def.block(0)).size(0.12f, seg, 0.3f).at(0, y, z).rot(new Quaternionf().rotationX((float) -phi)).glow(glow);
                }
            }
            m.rotation(Rot.facing(dir));
            m.scale(0.6f);
            m.flush(fx().interval());
            wave = m;
            Combat.sound(plugin, wavePos.toLocation(world), def.castSound(), 1.4f, 1.4f);
        }

        private void tickWave(int dt) {
            double step = waveSpeed * dt;
            Vector from = wavePos.clone();
            Vector to = from.clone().add(dir.clone().multiply(step));
            boolean blocked = false;
            RayTraceResult rt = world.rayTraceBlocks(from.toLocation(world), dir, step + 0.6,
                    FluidCollisionMode.NEVER, true);
            if (rt != null) {
                blocked = true;
                to = rt.getHitPosition().subtract(dir.clone().multiply(0.4));
            }
            BoundingBox box = BoundingBox.of(from, to).expand(0.9, crescentRadius * 0.8, 0.9);
            boolean struck = false;
            for (LivingEntity le : Combat.inBox(plugin, owner, world, box)) {
                if (hit.add(le.getUniqueId())) {
                    Combat.hit(plugin, owner, le, damage, dir.clone().multiply(knockback).setY(0.3));
                    Combat.sound(plugin, le.getLocation(), def.impactSound(), 1.0f, 1.1f);
                    struck = true;
                }
            }
            travelled += from.distance(to);
            wavePos = to;
            wave.moveTo(to);
            double grow = Math.min(1.0, travelled / Math.max(1.0, range));
            wave.scale((float) (0.8 + 0.5 * grow));
            wave.flush(dt);

            if (blocked || travelled >= range || (struck && !pierce)) {
                Flair.impact(plugin, owner, to.toLocation(world), def, 3.0);
                fx().run(new ShatterEffect(plugin, owner, wave, to, 0.3, 16));
                wave = null;
            }
        }

        @Override
        protected void onStop() {
            if (sword != null) {
                sword.remove();
                sword = null;
            }
            if (wave != null) {
                wave.remove();
                wave = null;
            }
        }
    }
}
