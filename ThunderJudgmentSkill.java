package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
import com.astrax.skillweapon.effect.Rot;
import com.astrax.skillweapon.skill.CastContext;
import com.astrax.skillweapon.skill.Skill;
import com.astrax.skillweapon.skill.SkillDefinition;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Thunder Judgment: vong phong an hien ra roi tia set khoi (zigzag 3D) giang xuong cung bon tia phu. Khong gay chay. */
public final class ThunderJudgmentSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public ThunderJudgmentSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "thunder_judgment";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location target = findTarget(ctx);
        if (target == null) {
            return false;
        }
        plugin.effects().run(new ThunderEffect(plugin, ctx, target));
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

    private static final class Bolt {
        final Vector ground;
        final double dmgScale;
        final double areaScale;
        final int strikeAge;
        final float thickness;
        Model model;
        final List<Part> parts = new ArrayList<>();
        final List<float[]> base = new ArrayList<>();
        Model ring;
        boolean struck;
        boolean gone;

        Bolt(Vector ground, double dmgScale, double areaScale, int strikeAge, float thickness) {
            this.ground = ground;
            this.dmgScale = dmgScale;
            this.areaScale = areaScale;
            this.strikeAge = strikeAge;
            this.thickness = thickness;
        }
    }

    private static final class ThunderEffect extends ActiveEffect {

        private static final int BOLT_LIFE = 8;
        private static final int RING_PARTS = 12;
        private static final int RING_TICKS = 9;

        private final SkillDefinition def;
        private final Location center;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final int telegraph;
        private final List<Bolt> bolts = new ArrayList<>();
        private Model marker;

        ThunderEffect(AstraxSkillWeapon plugin, CastContext ctx, Location center) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.center = center.clone();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.radius = ctx.radius();
            this.telegraph = Math.max(6, (int) Math.round(ctx.duration() * 20));
            bolts.add(new Bolt(center.toVector(), 1.0, 1.0, telegraph, 1.0f));
            ThreadLocalRandom r = ThreadLocalRandom.current();
            double base = r.nextDouble(Math.PI * 2);
            for (int i = 0; i < 4; i++) {
                double a = base + Math.PI / 2 * i + r.nextDouble(-0.3, 0.3);
                double d = radius * (1.1 + r.nextDouble(0.5));
                Location probe = center.clone().add(Math.cos(a) * d, 3.0, Math.sin(a) * d);
                Location g = Combat.ground(probe, 8);
                if (g != null) {
                    bolts.add(new Bolt(g.toVector(), 0.5, 0.55, telegraph + 4 + i * 2, 0.6f));
                }
            }
            buildMarker();
            Combat.sound(plugin, center, def.castSound(), 1.3f, 1.2f);
        }

        private void buildMarker() {
            marker = new Model(plugin, center.clone().add(0, 0.06, 0));
            float d = (float) (radius * 2.2);
            marker.block(def.block(3)).size(d, 0.04f, d).glow(def.glowColor());
            marker.block(def.block(0)).size(d * 0.75f, 0.05f, d * 0.75f).rot(Rot.euler(0, 45, 0));
            marker.block(def.block(1)).size(d * 0.25f, 0.06f, d * 0.25f);
            marker.flush(fx().interval());
        }

        @Override
        protected void tick(int dt) {
            boolean alive = false;
            for (Bolt b : bolts) {
                if (b.gone) {
                    continue;
                }
                alive = true;
                if (!b.struck && age >= b.strikeAge) {
                    strike(b);
                }
                if (b.struck) {
                    animate(b, dt);
                }
            }
            if (marker != null) {
                if (age >= telegraph) {
                    marker.remove();
                    marker = null;
                } else {
                    double p = (double) age / telegraph;
                    marker.scale((float) (1.15 - 0.3 * p + 0.05 * Math.sin(age * 0.9)));
                    marker.rotation(new org.joml.Quaternionf().rotationY((float) (age * 0.12)));
                    marker.flush(fx().interval());
                }
            }
            if (!alive) {
                finish();
            }
        }

        private void strike(Bolt b) {
            b.struck = true;
            Location at = b.ground.toLocation(world);
            Model m = new Model(plugin, at);
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Color glow = def.glowColor();
            int segs = b.dmgScale >= 1.0 ? 9 : 6;
            double height = 26;
            Vector prev = new Vector(0, height, 0);
            for (int k = 1; k <= segs; k++) {
                double t = k / (double) segs;
                double jitter = k == segs ? 0 : 1.1 * Math.sin(t * Math.PI);
                double jx = jitter > 0 ? r.nextDouble(-jitter, jitter) : 0.0;
                double jz = jitter > 0 ? r.nextDouble(-jitter, jitter) : 0.0;
                Vector cur = new Vector(jx, height * (1 - t), jz);
                Vector d = cur.clone().subtract(prev);
                float len = (float) d.length() + 0.25f;
                Vector mid = prev.clone().add(cur).multiply(0.5);
                org.joml.Quaternionf q = Rot.upTo(d);
                float th = 0.42f * b.thickness;
                Part shell = m.block(def.block(0)).size(th, len, th).at((float) mid.getX(), (float) mid.getY(), (float) mid.getZ()).rot(q).glow(glow);
                Part core = m.block(def.block(1)).size(th * 0.42f, len, th * 0.42f).at((float) mid.getX(), (float) mid.getY(), (float) mid.getZ()).rot(q);
                b.parts.add(shell);
                b.parts.add(core);
                b.base.add(new float[]{th, len, th});
                b.base.add(new float[]{th * 0.42f, len, th * 0.42f});
                prev = cur;
            }
            m.flush(fx().interval());
            b.model = m;

            Model ring = new Model(plugin, at.clone().add(0, 0.2, 0));
            for (int i = 0; i < RING_PARTS; i++) {
                ring.block(def.block(i)).size(0.1f).glow(glow);
            }
            b.ring = ring;

            Combat.sound(plugin, at, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.6f, b.dmgScale >= 1.0 ? 1.1f : 1.5f);
            double area = radius * b.areaScale;
            for (LivingEntity le : Combat.around(plugin, owner, at.clone().add(0, 0.5, 0), area)) {
                Vector away = le.getBoundingBox().getCenter().subtract(b.ground).setY(0);
                if (away.lengthSquared() > 1.0E-4) {
                    away.normalize().multiply(knockback * b.dmgScale);
                }
                away.setY(0.45 * b.dmgScale + 0.15);
                Combat.hit(plugin, owner, le, damage * b.dmgScale, away);
            }
        }

        private void animate(Bolt b, int dt) {
            int s = age - b.strikeAge;
            if (b.model != null) {
                double p = Math.min(1.0, (double) s / BOLT_LIFE);
                double flick = (s < 4 && s % 2 == 1) ? 0.5 : 1.0;
                float f = (float) (flick * (1.0 - p * p));
                for (int i = 0; i < b.parts.size(); i++) {
                    float[] base = b.base.get(i);
                    b.parts.get(i).size(Math.max(0.001f, base[0] * f), base[1], Math.max(0.001f, base[2] * f));
                }
                b.model.flush(dt);
                if (p >= 1.0) {
                    b.model.remove();
                    b.model = null;
                }
            }
            if (b.ring != null) {
                double p = Math.min(1.0, (double) s / RING_TICKS);
                double rr = radius * b.areaScale * (0.2 + 0.9 * (1 - Math.pow(1 - p, 2)));
                float size = (float) (0.8 * (1.0 - p) + 0.05);
                int i = 0;
                for (Part part : b.ring.parts()) {
                    double a = Math.PI * 2 * i / RING_PARTS + p;
                    part.at((float) (Math.cos(a) * rr), (float) (0.2 * Math.sin(p * Math.PI)), (float) (Math.sin(a) * rr))
                            .size(size * 1.2f, size * 0.6f, size * 1.2f)
                            .rot(Rot.euler(0, (float) Math.toDegrees(-a), 12));
                    i++;
                }
                b.ring.flush(dt);
                if (p >= 1.0) {
                    b.ring.remove();
                    b.ring = null;
                }
            }
            if (b.model == null && b.ring == null) {
                b.gone = true;
            }
        }

        @Override
        protected void onStop() {
            if (marker != null) {
                marker.remove();
                marker = null;
            }
            for (Bolt b : bolts) {
                if (b.model != null) {
                    b.model.remove();
                    b.model = null;
                }
                if (b.ring != null) {
                    b.ring.remove();
                    b.ring = null;
                }
            }
        }
    }
}
