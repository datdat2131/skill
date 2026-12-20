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
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Blade Storm: vong kiem nang luong khong lo xoay quanh nguoi dung nhu bao tap, roi bung ra khi ket thuc. */
public final class BladeStormSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public BladeStormSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "blade_storm";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new StormEffect(plugin, ctx));
        return true;
    }

    private static final class Sword {
        final Part blade;
        final Part core;
        final Part guard;
        final Part tip;

        Sword(Part blade, Part core, Part guard, Part tip) {
            this.blade = blade;
            this.core = core;
            this.guard = guard;
            this.tip = tip;
        }
    }

    private static final class StormEffect extends ActiveEffect {

        private static final int GROW_TICKS = 10;
        private static final int PULSE_TICKS = 4;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final int life;
        private final int count;
        private final List<Sword> swords = new ArrayList<>();
        private final Map<UUID, Integer> nextHit = new HashMap<>();
        private Model model;
        private float spin;

        StormEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.radius = ctx.radius();
            this.life = Math.max(20, (int) Math.round(ctx.duration() * 20));
            int max = Math.max(3, plugin.effects().maxPerEffect() / 4);
            this.count = Math.max(3, Math.min(ctx.intNum("sword-count", 8), max));
            build();
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.3f, 0.7f);
        }

        private Vector center() {
            return owner.getLocation().toVector().add(new Vector(0, 1.0, 0));
        }

        private void build() {
            model = new Model(plugin, center().toLocation(world));
            Color glow = def.glowColor();
            for (int i = 0; i < count; i++) {
                Part blade = model.block(def.block(0)).size(0.34f, 3.0f, 0.1f).glow(glow);
                Part core = model.block(def.block(1)).size(0.15f, 2.9f, 0.14f);
                Part guard = model.block(def.block(2)).size(0.95f, 0.14f, 0.22f).glow(glow);
                Part tip = model.block(def.block(3)).size(0.28f, 0.28f, 0.1f).glow(glow);
                swords.add(new Sword(blade, core, guard, tip));
            }
            model.scale((float) def.scale());
            place(0.2);
            model.flush(fx().interval());
        }

        /** Sap xep cac kiem tren vong tron ban kinh r, luoi kiem huong theo tiep tuyen. */
        private void place(double r) {
            for (int i = 0; i < swords.size(); i++) {
                double a = Math.PI * 2 * i / swords.size();
                float y = (float) (0.35 * Math.sin(a * 2 + age * 0.15));
                Vector3f c = new Vector3f((float) (Math.cos(a) * r), y, (float) (Math.sin(a) * r));
                Vector tangent = new Vector(-Math.sin(a), 0.22 * Math.sin(a * 3), Math.cos(a));
                Quaternionf q = Rot.upTo(tangent).rotateY((float) a);
                Sword s = swords.get(i);
                Vector3f axis = new Vector3f(0, 1, 0);
                q.transform(axis);
                s.blade.at(c).rot(q);
                s.core.at(c).rot(q);
                s.guard.at(new Vector3f(c).sub(new Vector3f(axis).mul(1.5f))).rot(q);
                s.tip.at(new Vector3f(c).add(new Vector3f(axis).mul(1.55f))).rot(new Quaternionf(q).rotateZ(0.785f));
            }
        }

        @Override
        protected void tick(int dt) {
            if (model == null) {
                finish();
                return;
            }
            double grow = Math.min(1.0, (double) age / GROW_TICKS);
            double r = 0.8 + (radius - 0.8) * (1 - Math.pow(1 - grow, 3));
            float speed = (float) (0.12 + 0.38 * Math.min(1.0, (double) age / (life * 0.6)));
            spin += speed * dt;
            if (grow < 1.0 || age % 4 == 0) {
                place(r);
            }
            model.rotation(new Quaternionf().rotationY(spin));
            model.moveTo(center());
            model.flush(dt);

            if (age % PULSE_TICKS == 0 && age > 4) {
                pulse(r);
            }
            if (age >= life) {
                finale();
            }
        }

        private void pulse(double r) {
            Vector c = center();
            for (LivingEntity le : Combat.around(plugin, owner, c.toLocation(world), r + 0.8)) {
                if (Math.abs(le.getBoundingBox().getCenterY() - c.getY()) > 2.4) {
                    continue;
                }
                Integer next = nextHit.get(le.getUniqueId());
                if (next != null && next > age) {
                    continue;
                }
                nextHit.put(le.getUniqueId(), age + 8);
                Vector away = le.getBoundingBox().getCenter().subtract(c).setY(0);
                if (away.lengthSquared() > 1.0E-4) {
                    away.normalize().multiply(knockback * 0.35);
                }
                away.setY(0.22);
                Combat.hit(plugin, owner, le, damage * 0.4, away);
                Combat.sound(plugin, le.getLocation(), def.impactSound(), 0.7f, 1.4f);
            }
        }

        private void finale() {
            Vector c = center();
            Combat.sound(plugin, c.toLocation(world), def.impactSound(), 1.5f, 0.8f);
            Flair.impact(plugin, owner, c.toLocation(world).subtract(0, 1.0, 0), def, radius + 1.5);
            for (LivingEntity le : Combat.around(plugin, owner, c.toLocation(world), radius + 1.5)) {
                Vector away = le.getBoundingBox().getCenter().subtract(c).setY(0);
                if (away.lengthSquared() > 1.0E-4) {
                    away.normalize().multiply(knockback);
                }
                away.setY(0.5);
                Combat.hit(plugin, owner, le, damage * 1.2, away);
            }
            Model m = model;
            model = null;
            fx().run(new ShatterEffect(plugin, owner, m, c, 0.6, 22));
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
