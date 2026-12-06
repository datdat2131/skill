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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Dragon Wrath: dau rong nang luong ngoe nguay than lao ve phia truoc, nghien nat moi thu tren duong di. */
public final class DragonWrathSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public DragonWrathSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "dragon_wrath";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new DragonEffect(plugin, ctx));
        return true;
    }

    private static final class DragonEffect extends ActiveEffect {

        private static final float SPACING = 0.85f;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double range;
        private final double radius;
        private final double speed;
        private final boolean pierce;
        private final double amplitude;
        private final int maxAge;
        private final Vector dir;
        private final Set<UUID> hit = new HashSet<>();
        private final List<Part> shell = new ArrayList<>();
        private final List<Part> core = new ArrayList<>();
        private final List<Part> spine = new ArrayList<>();
        private final int segments;

        private Model model;
        private Part jaw;
        private Vector pos;
        private double travelled;
        private float phase;

        DragonEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.range = ctx.range();
            this.radius = ctx.radius();
            this.speed = Math.max(0.2, ctx.num("speed", 0.85));
            this.pierce = ctx.flag("pierce", true);
            this.amplitude = ctx.num("wave-amplitude", 0.55);
            this.maxAge = Math.max(20, (int) Math.round(ctx.duration() * 20));
            this.dir = ctx.direction();
            int maxSeg = Math.max(2, (plugin.effects().maxPerEffect() - 10) / 3);
            this.segments = Math.max(2, Math.min(ctx.intNum("body-segments", 7), maxSeg));
            this.pos = ctx.eye().toVector().add(dir.clone().multiply(1.2)).add(new Vector(0, -0.35, 0));
            build();
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.5f, 1.2f);
        }

        private void build() {
            float sc = (float) def.scale();
            model = new Model(plugin, pos.toLocation(world));
            Color glow = def.glowColor();
            model.block(def.block(0)).size(0.95f, 0.7f, 1.0f).at(0, 0, 0).glow(glow);
            model.block(def.block(0)).size(0.62f, 0.4f, 0.75f).at(0, -0.1f, 0.82f);
            jaw = model.block(def.block(1)).size(0.55f, 0.14f, 0.72f).at(0, -0.4f, 0.72f).rot(Rot.euler(14, 0, 0));
            model.block(def.block(2)).size(0.16f).at(0.31f, 0.2f, 0.42f).glow(glow);
            model.block(def.block(2)).size(0.16f).at(-0.31f, 0.2f, 0.42f).glow(glow);
            model.block(def.block(1)).size(0.13f, 0.13f, 0.8f).at(0.3f, 0.5f, -0.35f).rot(Rot.euler(-38, 8, 0));
            model.block(def.block(1)).size(0.13f, 0.13f, 0.8f).at(-0.3f, 0.5f, -0.35f).rot(Rot.euler(-38, -8, 0));
            model.block(def.block(3)).size(0.2f, 0.2f, 0.5f).at(0.5f, -0.05f, 0.1f).rot(Rot.euler(0, 25, 0));
            model.block(def.block(3)).size(0.2f, 0.2f, 0.5f).at(-0.5f, -0.05f, 0.1f).rot(Rot.euler(0, -25, 0));
            for (int k = 0; k < segments; k++) {
                float w = Math.max(0.3f, 0.95f - 0.07f * k);
                shell.add(model.block(def.block(3)).size(w, w * 0.9f, SPACING * 1.15f).glow(glow));
                core.add(model.block(def.block(2)).size(w * 0.55f, w * 0.5f, SPACING * 1.2f));
                spine.add(model.block(def.block(3)).size(0.14f, 0.55f + 0.04f * (segments - k), 0.34f).glow(glow));
            }
            model.scale(sc * 0.4f);
            animate();
            model.rotation(Rot.facing(dir));
            model.flush(fx().interval());
        }

        /** Dat lai vi tri than rong theo pha uon luon hien tai. */
        private void animate() {
            for (int k = 0; k < shell.size(); k++) {
                float a = phase - k * 0.85f;
                float x = (float) (amplitude * Math.sin(a)) * (0.4f + 0.6f * k / Math.max(1, segments));
                float y = (float) (0.18 * Math.sin(a * 1.3 + 1.0));
                float z = -(0.95f + k * SPACING);
                float roll = (float) Math.toRadians(k * 18);
                shell.get(k).at(x, y, z).rot(new Quaternionf().rotationZ(roll));
                core.get(k).at(x, y, z).rot(new Quaternionf().rotationZ(roll));
                float sh = 0.55f + 0.04f * (segments - k);
                spine.get(k).at(x, y + shell.get(k).size().y * 0.5f + sh * 0.35f, z).rot(new Quaternionf().rotationX(-0.35f))
                        .size(0.14f, sh, 0.34f);
            }
            if (jaw != null) {
                jaw.rot(Rot.euler((float) (14 + 10 * Math.sin(phase * 1.6)), 0, 0));
            }
        }

        @Override
        protected void tick(int dt) {
            phase += 0.55f * dt;
            double step = speed * dt;
            Vector from = pos.clone();
            Vector to = from.clone().add(dir.clone().multiply(step));
            boolean blocked = false;
            RayTraceResult rt = world.rayTraceBlocks(from.toLocation(world), dir, step + 0.8,
                    FluidCollisionMode.NEVER, true);
            if (rt != null) {
                blocked = true;
                to = rt.getHitPosition().subtract(dir.clone().multiply(0.5));
            }
            BoundingBox box = BoundingBox.of(from, to).expand(radius, radius * 0.8, radius);
            boolean struck = false;
            for (LivingEntity le : Combat.inBox(plugin, owner, world, box)) {
                if (hit.add(le.getUniqueId())) {
                    Combat.hit(plugin, owner, le, damage, dir.clone().multiply(knockback).setY(0.4));
                    Combat.sound(plugin, le.getLocation(), def.impactSound(), 0.9f, 1.3f);
                    struck = true;
                }
            }
            travelled += from.distance(to);
            pos = to;
            model.moveTo(to);
            float grow = (float) Math.min(1.0, 0.4 + age / 8.0);
            model.scale((float) def.scale() * grow);
            animate();
            model.flush(dt);

            if (blocked || travelled >= range || age >= maxAge || (struck && !pierce)) {
                Combat.sound(plugin, to.toLocation(world), def.impactSound(), 1.4f, 0.8f);
                Flair.impact(plugin, owner, to.toLocation(world), def, 4.0);
                fx().run(new ShatterEffect(plugin, owner, model, to, 0.35, 20));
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
