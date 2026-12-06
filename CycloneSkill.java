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

/** Cyclone: loc xoay khong lo (nhieu tang vong quay nguoc nhau) cuon ke dich len khong va tien ve phia truoc. */
public final class CycloneSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public CycloneSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "cyclone";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new CycloneEffect(plugin, ctx));
        return true;
    }

    private static final class CycloneEffect extends ActiveEffect {

        private static final int LAYERS = 6;
        private static final int PER_LAYER = 6;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final double range;
        private final double speed;
        private final int life;
        private final Vector dir;
        private final Part[][] parts = new Part[LAYERS][PER_LAYER];
        private Model model;
        private Vector pos;
        private double travelled;
        private float spin;

        CycloneEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.radius = ctx.radius();
            this.range = ctx.range();
            this.speed = Math.max(0.1, ctx.num("speed", 0.45));
            this.life = Math.max(20, (int) Math.round(ctx.duration() * 20));
            this.dir = ctx.flatDirection();
            Location start = owner.getLocation().add(dir.clone().multiply(2.2));
            Location g = Combat.ground(start.clone().add(0, 2, 0), 6);
            this.pos = (g != null ? g : start).toVector();
            build();
            Combat.sound(plugin, start, def.castSound(), 1.4f, 0.8f);
        }

        private void build() {
            Color glow = def.glowColor();
            model = new Model(plugin, pos.toLocation(world));
            for (int l = 0; l < LAYERS; l++) {
                for (int i = 0; i < PER_LAYER; i++) {
                    parts[l][i] = model.block(def.block((l + i) % 2 == 0 ? 0 : 1)).glow(i % 2 == 0 ? glow : Color.WHITE);
                }
            }
            model.scale((float) def.scale() * 0.4f);
            animate();
            model.flush(fx().interval());
        }

        /** Phinh to dan len cao (hinh phieu): moi tang xoay mot toc do va pha khac nhau. */
        private void animate() {
            double r0 = radius * 0.28;
            for (int l = 0; l < LAYERS; l++) {
                double rad = r0 + (radius * 0.95 - r0) * Math.pow(l / (double) (LAYERS - 1), 0.9);
                float y = 0.45f + l * 1.15f;
                float dirSign = (l % 2 == 0) ? 1f : -0.6f;
                double base = spin * dirSign * (1.4 - l * 0.12) + l * 0.55;
                float wobble = (float) (0.25 * Math.sin(age * 0.2 + l) * l * 0.4);
                for (int i = 0; i < PER_LAYER; i++) {
                    double a = base + Math.PI * 2 * i / PER_LAYER;
                    float w = 0.75f + 0.25f * l;
                    parts[l][i].at((float) Math.cos(a) * (float) rad + wobble, y, (float) Math.sin(a) * (float) rad)
                            .size(w * 1.25f, 0.55f, 0.42f)
                            .rot(new Quaternionf().rotationY((float) -a + 1.57f).rotateZ(0.18f * (i % 2 == 0 ? 1 : -1)));
                }
            }
        }

        @Override
        protected void tick(int dt) {
            spin += 0.38f * dt;
            double step = speed * dt;
            Vector wobble = new Vector(-dir.getZ(), 0, dir.getX()).multiply(0.12 * Math.sin(age * 0.25));
            Vector next = pos.clone().add(dir.clone().multiply(step)).add(wobble);
            boolean blocked = false;
            RayTraceResult rt = world.rayTraceBlocks(pos.clone().add(new Vector(0, 1.0, 0)).toLocation(world), dir,
                    step + radius * 0.5, FluidCollisionMode.NEVER, true);
            if (rt != null) {
                blocked = true;
            } else {
                Location probe = next.toLocation(world).add(0, 2.0, 0);
                Location g = Combat.ground(probe, 5);
                if (g != null) {
                    next.setY(pos.getY() + (g.getY() - pos.getY()) * 0.6);
                }
            }
            if (!blocked) {
                travelled += pos.distance(next);
                pos = next;
            }
            float grow = (float) Math.min(1.0, 0.4 + age / 10.0);
            model.scale((float) def.scale() * grow);
            model.moveTo(pos);
            animate();
            model.flush(dt);
            suck(dt);

            if (blocked || travelled >= range || age >= life) {
                Combat.sound(plugin, pos.toLocation(world), def.impactSound(), 1.3f, 1.2f);
                Flair.impact(plugin, owner, pos.toLocation(world), def, 3.5);
                fx().run(new ShatterEffect(plugin, owner, model, pos.clone().add(new Vector(0, 1, 0)), 0.5, 22));
                model = null;
                finish();
            }
        }

        private void suck(int dt) {
            boolean pulse = age % 6 == 0;
            Location mid = pos.clone().add(new Vector(0, 3.2, 0)).toLocation(world);
            for (LivingEntity le : Combat.around(plugin, owner, mid, radius + 1.2)) {
                Vector c = le.getBoundingBox().getCenter();
                double dy = c.getY() - pos.getY();
                if (dy < -0.5 || dy > 8.0) {
                    continue;
                }
                Vector toAxis = new Vector(pos.getX() - c.getX(), 0, pos.getZ() - c.getZ());
                double dist = toAxis.length();
                Vector swirl = dist > 1.0E-3 ? new Vector(-toAxis.getZ(), 0, toAxis.getX()).normalize().multiply(0.22) : new Vector();
                Vector inward = dist > 1.0E-3 ? toAxis.normalize().multiply(Math.min(0.22, dist * 0.12)) : new Vector();
                Vector v = le.getVelocity().multiply(0.6).add(swirl).add(inward).add(new Vector(0, 0.2, 0));
                if (v.getY() > 0.55) {
                    v.setY(0.55);
                }
                le.setVelocity(v);
                le.setFallDistance(0f);
                if (pulse) {
                    Combat.hit(plugin, owner, le, damage * 0.3, null);
                }
            }
            if (pulse) {
                Combat.sound(plugin, mid, def.impactSound(), 0.5f, 1.6f);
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
