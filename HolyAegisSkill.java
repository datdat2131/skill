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
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

/** Holy Aegis (Thanh Thuan): vong thuan thanh xoay quanh nguoi dung, hap thu sat thuong va doi ke dich ra xa. */
public final class HolyAegisSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public HolyAegisSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "holy_aegis";
    }

    @Override
    public boolean cast(CastContext ctx) {
        int ticks = (int) Math.round(ctx.duration() * 20);
        int amp = Math.max(0, ctx.intNum("absorption", 1));
        ctx.player().addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, ticks, amp, false, true, true));
        ctx.player().addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, ticks, 0, false, false, false));
        plugin.effects().run(new AegisEffect(plugin, ctx, ticks));
        return true;
    }

    private static final class AegisEffect extends ActiveEffect {

        private static final int PLATES = 6;
        private static final int SWORDS = 6;
        private static final int RING = 10;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double radius;
        private final int life;
        private final Part[] plates = new Part[PLATES];
        private final Part[] swords = new Part[SWORDS];
        private final Part[] ring = new Part[RING];
        private final Part crown;
        private Model model;

        AegisEffect(AstraxSkillWeapon plugin, CastContext ctx, int life) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = Math.max(0.8, ctx.knockback());
            this.radius = Math.max(2.5, ctx.radius());
            this.life = Math.max(20, life);
            Color glow = def.glowColor();
            model = new Model(plugin, owner.getLocation());
            for (int i = 0; i < PLATES; i++) {
                plates[i] = model.block(def.block(i % 2)).glow(glow);
            }
            for (int i = 0; i < SWORDS; i++) {
                swords[i] = model.block(def.block(3)).glow(Color.WHITE);
            }
            for (int i = 0; i < RING; i++) {
                ring[i] = model.block(def.block(1)).glow(glow);
            }
            crown = model.block(def.block(3)).glow(glow);
            model.scale((float) def.scale());
            animate(0);
            model.flush(fx().interval());
            Combat.sound(plugin, owner.getLocation(), def.castSound(), 1.5f, 1.2f);
            Flair.shockwave(plugin, owner, owner.getLocation(), def, radius);
        }

        private void animate(int a) {
            float open = (float) Math.min(1.0, a / 8.0);
            float r = 2.3f * open;
            for (int i = 0; i < PLATES; i++) {
                double ang = Math.PI * 2 * i / PLATES + a * 0.09;
                plates[i].at((float) Math.cos(ang) * r, 1.1f + 0.12f * (float) Math.sin(a * 0.2 + i), (float) Math.sin(ang) * r)
                        .size(1.5f * open, 2.2f * open, 0.14f).rot(new Quaternionf().rotationY((float) (-ang + Math.PI / 2)));
            }
            for (int i = 0; i < SWORDS; i++) {
                double ang = Math.PI * 2 * i / SWORDS - a * 0.16 + 0.5;
                float y = 1.0f + 0.8f * (float) Math.sin(a * 0.12 + i * 1.3);
                Vector tang = new Vector(-Math.sin(ang), 0.15, Math.cos(ang));
                swords[i].at((float) Math.cos(ang) * (r + 0.7f), y, (float) Math.sin(ang) * (r + 0.7f))
                        .size(0.1f * open, 1.3f * open, 0.1f * open).rot(Rot.upTo(tang));
            }
            for (int i = 0; i < RING; i++) {
                double ang = Math.PI * 2 * i / RING + a * 0.2;
                ring[i].at((float) Math.cos(ang) * 0.6f, 2.55f + 0.08f * (float) Math.sin(a * 0.3 + i), (float) Math.sin(ang) * 0.6f)
                        .size(0.2f * open, 0.07f, 0.2f * open).rot(new Quaternionf().rotationY((float) -ang));
            }
            crown.at(0, 3.0f, 0).size(0.35f * open).rot(new Quaternionf().rotationXYZ(a * 0.2f, a * 0.3f, 0.785f));
        }

        @Override
        protected void tick(int dt) {
            if (!owner.isValid() || owner.isDead()) {
                end(false);
                return;
            }
            model.moveTo(owner.getLocation());
            animate(age);
            model.flush(dt);
            if (age % 10 == 0) {
                Location c = owner.getLocation().add(0, 1, 0);
                for (LivingEntity le : Combat.around(plugin, owner, c, radius)) {
                    Vector push = le.getLocation().toVector().subtract(owner.getLocation().toVector()).setY(0);
                    if (push.lengthSquared() < 1.0E-4) {
                        push = new Vector(1, 0, 0);
                    }
                    Combat.hit(plugin, owner, le, damage * 0.25, push.normalize().multiply(knockback * 0.6).setY(0.3));
                }
                Combat.sound(plugin, c, def.impactSound(), 0.5f, 1.8f);
            }
            if (age >= life) {
                end(true);
            }
        }

        private void end(boolean blast) {
            Location c = owner.getLocation();
            if (blast && model != null) {
                for (LivingEntity le : Combat.around(plugin, owner, c, radius + 1.5)) {
                    Vector push = le.getLocation().toVector().subtract(c.toVector()).setY(0);
                    if (push.lengthSquared() < 1.0E-4) {
                        push = new Vector(1, 0, 0);
                    }
                    Combat.hit(plugin, owner, le, damage, push.normalize().multiply(knockback * 1.6).setY(0.6));
                }
                Flair.impact(plugin, owner, c, def, radius + 1.5);
                Combat.sound(plugin, c, def.impactSound(), 1.5f, 0.9f);
                fx().run(new ShatterEffect(plugin, owner, model, c.toVector().add(new Vector(0, 1, 0)), 0.5, 22));
                model = null;
            }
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
