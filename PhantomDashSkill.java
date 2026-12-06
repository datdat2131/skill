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
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Phantom Dash (Anh Bo): lao ve phia truoc de lai cac bong mo hinh nguoi, ket thuc bang nhat chem chu X. */
public final class PhantomDashSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public PhantomDashSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "phantom_dash";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new DashEffect(plugin, ctx));
        return true;
    }

    private static final class DashEffect extends ActiveEffect {

        private final SkillDefinition def;
        private final double damage;
        private final double radius;
        private final double dashSpeed;
        private final int dashTicks;
        private final Vector dir;
        private final Set<UUID> hit = new HashSet<>();
        private boolean slashed;

        DashEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.radius = ctx.radius();
            this.dir = ctx.flatDirection();
            this.dashTicks = Math.max(4, (int) Math.round(ctx.duration() * 20));
            this.dashSpeed = Math.max(0.5, ctx.range() / dashTicks);
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.4f, 1.5f);
            fx().run(new Afterimage(plugin, owner, def, owner.getLocation(), dir));
        }

        @Override
        protected void tick(int dt) {
            if (age <= dashTicks) {
                Vector v = dir.clone().multiply(Math.min(2.2, dashSpeed)).setY(Math.max(-0.1, Math.min(0.1, owner.getVelocity().getY())));
                owner.setVelocity(v);
                owner.setFallDistance(0f);
                if (age % 2 == 0) {
                    fx().run(new Afterimage(plugin, owner, def, owner.getLocation(), dir));
                }
                for (LivingEntity le : Combat.around(plugin, owner, owner.getLocation().add(0, 1, 0), 2.2)) {
                    if (hit.add(le.getUniqueId())) {
                        Combat.hit(plugin, owner, le, damage * 0.5, dir.clone().multiply(0.5).setY(0.3));
                    }
                }
                return;
            }
            if (!slashed) {
                slashed = true;
                owner.setVelocity(owner.getVelocity().multiply(0.2));
                Location at = owner.getLocation().add(dir.clone().multiply(1.5));
                for (LivingEntity le : Combat.around(plugin, owner, at, radius)) {
                    Combat.hit(plugin, owner, le, damage, le.getLocation().toVector().subtract(at.toVector()).normalize().multiply(0.9).setY(0.5));
                }
                fx().run(new CrossSlash(plugin, owner, def, at, dir));
                Flair.impact(plugin, owner, at, def, radius);
                Combat.sound(plugin, at, def.impactSound(), 1.5f, 1.4f);
            }
            finish();
        }

        @Override
        protected void onStop() {
            // cac hieu ung con tu quan ly Display Entity cua minh
        }
    }

    /** Bong mo hinh nguoi (dau, than, tay, chan) mo dan. Trang tri. */
    public static final class Afterimage extends ActiveEffect {

        private static final int LIFE = 14;

        private final Model model;
        private final Part[] ps = new Part[6];

        public Afterimage(AstraxSkillWeapon plugin, LivingEntity owner, SkillDefinition def, Location at, Vector dir) {
            super(plugin, owner);
            model = new Model(plugin, at);
            Color glow = def.glowColor();
            for (int i = 0; i < ps.length; i++) {
                ps[i] = model.block(def.block(i % 2)).glow(i == 0 ? Color.WHITE : glow);
            }
            model.rotation(new Quaternionf().rotationY((float) Math.atan2(dir.getX(), dir.getZ())));
            place();
            model.flush(fx().interval());
        }

        @Override
        public boolean isCounted() {
            return false;
        }

        private void place() {
            float f = (float) Math.max(0.02, 1.0 - age / (double) LIFE);
            ps[0].at(0, 1.72f, 0).size(0.5f * f);
            ps[1].at(0, 1.15f, 0).size(0.6f * f, 0.8f * f, 0.3f * f).rot(new Quaternionf().rotationX(0.35f));
            ps[2].at(-0.42f, 1.15f, -0.2f).size(0.2f * f, 0.75f * f, 0.2f * f).rot(new Quaternionf().rotationX(0.9f));
            ps[3].at(0.42f, 1.15f, 0.25f).size(0.2f * f, 0.75f * f, 0.2f * f).rot(new Quaternionf().rotationX(-0.9f));
            ps[4].at(-0.15f, 0.4f, -0.3f).size(0.24f * f, 0.8f * f, 0.24f * f).rot(new Quaternionf().rotationX(0.8f));
            ps[5].at(0.15f, 0.4f, 0.3f).size(0.24f * f, 0.8f * f, 0.24f * f).rot(new Quaternionf().rotationX(-0.8f));
        }

        @Override
        protected void tick(int dt) {
            place();
            model.flush(dt);
            if (age >= LIFE) {
                finish();
            }
        }

        @Override
        protected void onStop() {
            model.remove();
        }
    }

    /** Hai nhat chem cheo hinh chu X xe toac khong khi roi vo. Trang tri. */
    private static final class CrossSlash extends ActiveEffect {

        private static final int LIFE = 12;

        private final Model model;
        private final Part a;
        private final Part b;
        private final Part c;
        private final Part d;
        private final Location at;

        CrossSlash(AstraxSkillWeapon plugin, LivingEntity owner, SkillDefinition def, Location at, Vector dir) {
            super(plugin, owner);
            this.at = at.clone();
            model = new Model(plugin, at.clone().add(0, 1.2, 0));
            a = model.block(def.block(0)).glow(def.glowColor());
            b = model.block(def.block(0)).glow(def.glowColor());
            c = model.block(def.block(3)).glow(Color.WHITE);
            d = model.block(def.block(3)).glow(Color.WHITE);
            model.rotation(new Quaternionf().rotationY((float) Math.atan2(dir.getX(), dir.getZ())));
            place();
            model.flush(fx().interval());
        }

        @Override
        public boolean isCounted() {
            return false;
        }

        private void place() {
            double p = Math.min(1.0, age / (double) LIFE);
            float grow = (float) (1 - Math.pow(1 - Math.min(1.0, p * 2.2), 3));
            float fade = (float) Math.max(0.02, 1.0 - Math.max(0, p - 0.4) / 0.6);
            float len = 6.5f * grow;
            float t = 0.22f * fade;
            a.size(t, len, 0.12f).rot(new Quaternionf().rotationZ(0.75f));
            b.size(t, len, 0.12f).rot(new Quaternionf().rotationZ(-0.75f));
            c.size(t * 0.4f, len, 0.14f).rot(new Quaternionf().rotationZ(0.75f));
            d.size(t * 0.4f, len, 0.14f).rot(new Quaternionf().rotationZ(-0.75f));
        }

        @Override
        protected void tick(int dt) {
            place();
            model.flush(dt);
            if (age >= LIFE) {
                fx().run(new ShatterEffect(plugin, owner, model, at.toVector().add(new Vector(0, 1.2, 0)), 0.3, 14));
                kept = true;
                finish();
            }
        }

        private boolean kept;

        @Override
        protected void onStop() {
            if (!kept) {
                model.remove();
            }
        }
    }
}
