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
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Titan Fist: nam dam bang khong lo giang tu troi xuong, dap nat mat dat va trao gai bang lan toa. */
public final class TitanFistSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public TitanFistSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "titan_fist";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location target = findTarget(ctx);
        if (target == null) {
            return false;
        }
        plugin.effects().run(new FistEffect(plugin, ctx, target));
        return true;
    }

    private Location findTarget(CastContext ctx) {
        Location eye = ctx.eye();
        Vector dir = ctx.direction();
        RayTraceResult er = eye.getWorld().rayTraceEntities(eye, dir, ctx.range(), 0.7,
                e -> Combat.canHit(plugin, ctx.player(), e));
        if (er != null && er.getHitEntity() != null) {
            Entity t = er.getHitEntity();
            Location g = Combat.ground(t.getLocation().add(0, 1.0, 0), 5);
            return g != null ? g : t.getLocation();
        }
        RayTraceResult br = eye.getWorld().rayTraceBlocks(eye, dir, ctx.range(), FluidCollisionMode.NEVER, true);
        Location probe = br != null ? br.getHitPosition().toLocation(eye.getWorld()).add(0, 0.5, 0)
                : eye.clone().add(dir.clone().multiply(ctx.range()));
        return Combat.ground(probe, 24);
    }

    private static final class FistEffect extends ActiveEffect {

        private static final int FALL = 12;
        private static final int HOLD = 16;
        private static final float DROP = 26f;

        private final SkillDefinition def;
        private final Location center;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final float scale;
        private final float yaw;
        private final List<Part> spikes = new ArrayList<>();
        private final List<float[]> spikeData = new ArrayList<>();
        private Model fist;
        private Model spikeModel;
        private int impactAge = -1;

        FistEffect(AstraxSkillWeapon plugin, CastContext ctx, Location center) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.center = center.clone();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.radius = ctx.radius();
            this.scale = (float) def.scale() * 1.8f;
            Vector f = ctx.flatDirection();
            this.yaw = (float) Math.atan2(f.getX(), f.getZ());
            buildFist();
            Combat.sound(plugin, center, def.castSound(), 1.5f, 0.6f);
        }

        private void buildFist() {
            Color glow = def.glowColor();
            fist = new Model(plugin, center.clone().add(0, DROP * scale, 0));
            for (int i = 0; i < 4; i++) {
                fist.block(def.block(i % 2 == 0 ? 0 : 1)).size(0.58f, 0.95f, 0.6f).at(-0.93f + 0.62f * i, 0.475f, 0.55f)
                        .glow(i % 2 == 0 ? glow : Color.WHITE);
            }
            fist.block(def.block(2)).size(2.5f, 1.15f, 1.9f).at(0, 1.5f, 0.1f);
            fist.block(def.block(0)).size(2.62f, 0.22f, 2.02f).at(0, 1.62f, 0.1f).glow(glow);
            fist.block(def.block(1)).size(0.6f, 0.95f, 0.62f).at(1.45f, 1.1f, 0.55f).rot(Rot.euler(0, 0, -20));
            fist.block(def.block(2)).size(1.6f, 6.5f, 1.5f).at(0, 5.3f, -0.1f);
            fist.block(def.block(0)).size(1.72f, 6.6f, 1.62f).at(0, 5.3f, -0.1f).glow(glow);
            fist.block(def.block(3)).size(0.4f, 1.6f, 0.4f).at(0.95f, 5.6f, 0.3f).rot(Rot.euler(0, 0, 20)).glow(glow);
            fist.block(def.block(3)).size(0.4f, 1.6f, 0.4f).at(-0.95f, 5.2f, 0.3f).rot(Rot.euler(0, 0, -20)).glow(glow);
            fist.rotation(new Quaternionf().rotationY(yaw));
            fist.scale(scale * 0.35f);
            fist.flush(fx().interval());
        }

        private void buildSpikes() {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            spikeModel = new Model(plugin, center);
            Color glow = def.glowColor();
            int ringA = 6;
            int ringB = 10;
            for (int i = 0; i < ringA + ringB; i++) {
                boolean a = i < ringA;
                int idx = a ? i : i - ringA;
                int n = a ? ringA : ringB;
                double ang = Math.PI * 2 * idx / n + (a ? 0.3 : 0.1) + r.nextDouble(-0.1, 0.1);
                double rad = radius * (a ? 0.45 : 0.95);
                float h = (float) ((a ? 2.6 : 1.7) + r.nextDouble(1.0));
                float w = 0.35f + r.nextFloat() * 0.3f;
                Part p = spikeModel.block(def.block(i % 3)).size(w, 0.01f, w).glow(glow);
                spikes.add(p);
                spikeData.add(new float[]{(float) (Math.cos(ang) * rad), (float) (Math.sin(ang) * rad), h,
                        a ? 0 : 3 + r.nextInt(3), (float) ang, w, r.nextFloat() * 6f});
            }
            placeSpikes(0);
            spikeModel.flush(fx().interval());
        }

        private void placeSpikes(int s) {
            for (int i = 0; i < spikes.size(); i++) {
                float[] d = spikeData.get(i);
                double p = Math.max(0.0, Math.min(1.0, (s - d[3]) / 4.0));
                float g = (float) (1 - Math.pow(1 - p, 3));
                float h = Math.max(0.01f, d[2] * g);
                Vector dir = new Vector(Math.cos(d[4]) * 0.22, 1.0, Math.sin(d[4]) * 0.22).normalize();
                Quaternionf q = Rot.upTo(dir).rotateY(d[6]);
                spikes.get(i).at(d[0] + (float) dir.getX() * h / 2f, (float) dir.getY() * h / 2f - 0.1f,
                        d[1] + (float) dir.getZ() * h / 2f).size(d[5], h, d[5]).rot(q);
            }
        }

        @Override
        protected void tick(int dt) {
            if (impactAge < 0) {
                double p = Math.min(1.0, (double) age / FALL);
                double e = Math.pow(p, 2.2);
                fist.moveTo(center.toVector().add(new Vector(0, DROP * scale * (1 - e), 0)));
                fist.scale(scale * (float) Math.min(1.0, 0.35 + age / 6.0 * 0.65));
                fist.flush(dt);
                if (p >= 1.0) {
                    impact();
                }
                return;
            }
            int s = age - impactAge;
            placeSpikes(s);
            spikeModel.flush(dt);
            if (s >= HOLD) {
                Combat.sound(plugin, center, def.impactSound(), 1.2f, 1.4f);
                fx().run(new ShatterEffect(plugin, owner, fist, center.toVector().add(new Vector(0, 1.5, 0)), 0.45, 24));
                fx().run(new ShatterEffect(plugin, owner, spikeModel, center.toVector(), 0.3, 20));
                fist = null;
                spikeModel = null;
                finish();
            }
        }

        private void impact() {
            impactAge = age;
            fist.moveTo(center.toVector());
            fist.flush(fx().interval());
            Combat.sound(plugin, center, def.impactSound(), 2.0f, 0.5f);
            Combat.sound(plugin, center, def.castSound(), 1.4f, 0.4f);
            Flair.impact(plugin, owner, center, def, radius * 1.3);
            for (LivingEntity le : Combat.around(plugin, owner, center.clone().add(0, 0.5, 0), radius * 1.15)) {
                Vector away = le.getBoundingBox().getCenter().subtract(center.toVector()).setY(0);
                if (away.lengthSquared() > 1.0E-4) {
                    away.normalize().multiply(knockback * 0.6);
                }
                away.setY(0.7);
                Combat.hit(plugin, owner, le, damage, away);
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 2, false, true, true));
                le.setFreezeTicks(le.getMaxFreezeTicks());
            }
            buildSpikes();
        }

        @Override
        protected void onStop() {
            if (fist != null) {
                fist.remove();
                fist = null;
            }
            if (spikeModel != null) {
                spikeModel.remove();
                spikeModel = null;
            }
        }
    }
}
