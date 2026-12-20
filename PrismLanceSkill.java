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

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Prism Lance (Tinh Thach Thuong): ngon thuong pha le khong lo xuyen thung, no thanh mua gai tinh the khi cham dich. */
public final class PrismLanceSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public PrismLanceSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "prism_lance";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new LanceEffect(plugin, ctx));
        return true;
    }

    private static final class LanceEffect extends ActiveEffect {

        private static final int FINS = 6;
        private static final int ORBS = 4;

        private final SkillDefinition def;
        private final double damage;
        private final double radius;
        private final double range;
        private final double speed;
        private final Vector dir;
        private final Part shaft;
        private final Part core;
        private final Part head;
        private final Part tip;
        private final Part[] fins = new Part[FINS];
        private final Part[] orbs = new Part[ORBS];
        private final Set<UUID> pierced = new HashSet<>();
        private Model model;
        private Vector pos;
        private double travelled;

        LanceEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.radius = ctx.radius();
            this.range = ctx.range();
            this.speed = Math.max(0.5, ctx.num("speed", 1.6));
            this.dir = ctx.direction();
            this.pos = ctx.eye().toVector().add(dir.clone().multiply(1.6)).add(new Vector(0, -0.35, 0));
            Color glow = def.glowColor();
            model = new Model(plugin, pos.toLocation(world));
            shaft = model.block(def.block(0)).glow(glow);
            core = model.block(def.block(1));
            head = model.block(def.block(3)).glow(glow);
            tip = model.block(def.block(1)).glow(Color.WHITE);
            for (int i = 0; i < FINS; i++) {
                fins[i] = model.block(def.block(i % 3)).glow(glow);
            }
            for (int i = 0; i < ORBS; i++) {
                orbs[i] = model.block(def.block(3)).glow(Color.WHITE);
            }
            model.scale((float) def.scale());
            model.rotation(Rot.facing(dir));
            animate();
            model.flush(fx().interval());
            Combat.sound(plugin, ctx.eye(), def.castSound(), 1.5f, 1.3f);
        }

        /** Mo hinh huong ve +Z cuc bo (Rot.facing xoay +Z toi huong ban). */
        private void animate() {
            shaft.at(0, 0, -1.0f).size(0.22f, 0.22f, 4.2f).rot(new Quaternionf().rotationZ(age * 0.3f));
            core.at(0, 0, -1.0f).size(0.1f, 0.1f, 4.3f).rot(new Quaternionf().rotationZ(age * 0.3f));
            head.at(0, 0, 1.5f).size(0.55f, 0.55f, 1.3f).rot(new Quaternionf().rotationZ(age * 0.3f + 0.785f));
            tip.at(0, 0, 2.3f).size(0.28f, 0.28f, 0.8f).rot(new Quaternionf().rotationZ(age * -0.4f));
            for (int i = 0; i < FINS; i++) {
                double a = Math.PI * 2 * i / FINS + age * 0.15;
                fins[i].at((float) Math.cos(a) * 0.42f, (float) Math.sin(a) * 0.42f, -2.4f + (i % 2) * 0.5f)
                        .size(0.12f, 0.12f, 1.4f)
                        .rot(new Quaternionf().rotationZ((float) a).rotateX((i % 2 == 0 ? 0.25f : -0.25f)));
            }
            for (int i = 0; i < ORBS; i++) {
                double a = Math.PI * 2 * i / ORBS - age * 0.35;
                orbs[i].at((float) Math.cos(a) * 0.95f, (float) Math.sin(a) * 0.95f, 0.4f * (float) Math.sin(age * 0.2 + i))
                        .size(0.26f).rot(new Quaternionf().rotationXYZ(age * 0.4f, age * 0.3f, 0.7f));
            }
        }

        @Override
        protected void tick(int dt) {
            double step = speed * dt;
            Location here = pos.toLocation(world);
            RayTraceResult rt = world.rayTraceBlocks(here, dir, step + 1.5, FluidCollisionMode.NEVER, true);
            boolean blocked = rt != null;
            Vector next = blocked ? rt.getHitPosition() : pos.clone().add(dir.clone().multiply(step));
            travelled += pos.distance(next);
            pos = next;
            model.moveTo(pos);
            animate();
            model.flush(dt);
            for (LivingEntity le : Combat.around(plugin, owner, pos.toLocation(world), 1.8)) {
                if (pierced.add(le.getUniqueId())) {
                    Combat.hit(plugin, owner, le, damage, dir.clone().multiply(0.6).setY(0.25));
                }
            }
            if (blocked || travelled >= range || (!pierced.isEmpty() && pierced.size() >= (int) ctxPierce())) {
                burst();
            }
        }

        private double ctxPierce() {
            return 5;
        }

        private void burst() {
            Location at = pos.toLocation(world);
            Combat.sound(plugin, at, def.impactSound(), 1.6f, 1.1f);
            for (LivingEntity le : Combat.around(plugin, owner, at, radius)) {
                Combat.hit(plugin, owner, le, damage * 0.6, le.getLocation().toVector().subtract(pos).normalize().multiply(0.9).setY(0.5));
            }
            Flair.impact(plugin, owner, at, def, radius);
            fx().run(new ShatterEffect(plugin, owner, model, pos.clone(), 0.6, 26));
            model = null;
            finish();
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
