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
import org.joml.Vector3f;

/** Abyss Maw (Vuc Tham Nuot Chung) - ky nang cua boss: ho den 3 vong quay hut moi thu roi no tung. */
public final class AbyssMawSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public AbyssMawSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "abyss_maw";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location eye = ctx.eye();
        RayTraceResult rt = eye.getWorld().rayTraceBlocks(eye, ctx.direction(), ctx.range(), FluidCollisionMode.NEVER, true);
        Vector at = rt != null ? rt.getHitPosition() : eye.toVector().add(ctx.direction().multiply(ctx.range()));
        Location g = Combat.ground(at.toLocation(eye.getWorld()).add(0, 3, 0), 12);
        Vector center = (g != null ? g.toVector() : at).add(new Vector(0, 2.8, 0));
        plugin.effects().run(new MawEffect(plugin, ctx, center));
        return true;
    }

    private static final class MawEffect extends ActiveEffect {

        private static final int RINGS = 3;
        private static final int PER = 8;

        private final SkillDefinition def;
        private final double damage;
        private final double radius;
        private final int life;
        private final Vector center;
        private final Part core;
        private final Part[][] rings = new Part[RINGS][PER];
        private Model model;

        MawEffect(AstraxSkillWeapon plugin, CastContext ctx, Vector center) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.radius = Math.max(4.0, ctx.radius());
            this.life = Math.max(30, (int) Math.round(ctx.duration() * 20));
            this.center = center;
            model = new Model(plugin, center.toLocation(world));
            core = model.block(def.block(0)).glow(def.accentColor());
            for (int r = 0; r < RINGS; r++) {
                for (int i = 0; i < PER; i++) {
                    rings[r][i] = model.block(def.block(r % 2 == 0 ? 1 : 3)).glow(r == 1 ? def.accentColor() : def.glowColor());
                }
            }
            model.scale((float) def.scale());
            animate();
            model.flush(fx().interval());
            Combat.sound(plugin, center.toLocation(world), def.castSound(), 1.8f, 0.5f);
            plugin.effects().run(new com.astrax.skillweapon.effect.SigilEffect(plugin, owner, center.toLocation(world).subtract(0, 2.7, 0),
                    def.block(1), def.block(3), def.glowColor(), def.accentColor(), radius, life, null));
        }

        private void animate() {
            double grow = Math.min(1.0, age / 10.0);
            double collapse = age > life - 8 ? Math.max(0.0, (life - age) / 8.0) : 1.0;
            float cs = (float) ((1.6 + 0.4 * Math.sin(age * 0.4)) * grow * collapse + 0.01);
            core.at(0, 0, 0).size(cs).rot(new Quaternionf().rotationXYZ(age * 0.2f, age * 0.3f, 0.6f));
            for (int r = 0; r < RINGS; r++) {
                Quaternionf tilt = new Quaternionf().rotationXYZ(0.5f * (r - 1) + age * 0.02f * r, 0, 0.6f * (r - 1));
                double rad = (1.8 + r * 1.4) * grow * collapse;
                for (int i = 0; i < PER; i++) {
                    double a = Math.PI * 2 * i / PER + age * (0.22 - r * 0.12);
                    Vector3f v = new Vector3f((float) (Math.cos(a) * rad), 0, (float) (Math.sin(a) * rad));
                    tilt.transform(v);
                    rings[r][i].at(v.x, v.y, v.z).size((float) (0.9 * grow * collapse) + 0.01f, 0.18f, 0.5f)
                            .rot(new Quaternionf(tilt).rotateY((float) -a));
                }
            }
        }

        @Override
        protected void tick(int dt) {
            animate();
            model.flush(dt);
            Location c = center.toLocation(world);
            for (LivingEntity le : Combat.around(plugin, owner, c, radius * 1.6)) {
                Vector to = center.clone().subtract(le.getBoundingBox().getCenter());
                double d = Math.max(0.5, to.length());
                Vector v = le.getVelocity().multiply(0.7).add(to.normalize().multiply(Math.min(0.55, 1.8 / d + 0.1)));
                le.setVelocity(v);
                le.setFallDistance(0f);
                if (age % 10 == 0) {
                    Combat.hit(plugin, owner, le, damage * 0.12, null);
                }
            }
            if (age % 8 == 0) {
                Combat.sound(plugin, c, def.impactSound(), 0.8f, 0.5f);
            }
            if (age >= life) {
                for (LivingEntity le : Combat.around(plugin, owner, c, radius)) {
                    Vector push = le.getBoundingBox().getCenter().subtract(center).normalize().multiply(1.6).setY(0.7);
                    Combat.hit(plugin, owner, le, damage, push);
                }
                Flair.impact(plugin, owner, c, def, radius);
                Combat.sound(plugin, c, def.impactSound(), 2.0f, 0.6f);
                fx().run(new ShatterEffect(plugin, owner, model, center.clone(), 0.7, 28));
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
