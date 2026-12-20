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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Frost Prison: vong tinh the bang moc len quanh muc tieu, giu chan va vo tung manh khi het gio. */
public final class FrostPrisonSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public FrostPrisonSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "frost_prison";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location center = findCenter(ctx);
        if (center == null) {
            return false;
        }
        plugin.effects().run(new PrisonEffect(plugin, ctx, center));
        return true;
    }

    private Location findCenter(CastContext ctx) {
        Location eye = ctx.eye();
        Vector dir = ctx.direction();
        RayTraceResult er = eye.getWorld().rayTraceEntities(eye, dir, ctx.range(), 0.7,
                e -> Combat.canHit(plugin, ctx.player(), e));
        RayTraceResult br = eye.getWorld().rayTraceBlocks(eye, dir, ctx.range(), FluidCollisionMode.NEVER, true);
        if (er != null && er.getHitEntity() != null) {
            boolean blockCloser = br != null && br.getHitPosition().distanceSquared(eye.toVector())
                    < er.getHitPosition().distanceSquared(eye.toVector());
            if (!blockCloser) {
                Entity target = er.getHitEntity();
                Location g = Combat.ground(target.getLocation().add(0, 1.0, 0), 4);
                return g != null ? g : target.getLocation();
            }
        }
        if (ctx.flag("hit-self-if-no-target", false) && br != null) {
            Location at = br.getHitPosition().toLocation(eye.getWorld());
            Location g = Combat.ground(at.add(0, 1.0, 0), 5);
            return g != null ? g : at;
        }
        return null;
    }

    private static final class PrisonEffect extends ActiveEffect {

        private static final int GROW_TICKS = 6;

        private final SkillDefinition def;
        private final Location center;
        private final double cageRadius;
        private final double damage;
        private final double shatterMultiplier;
        private final int life;
        private final int slowAmp;
        private final int count;
        private final List<LivingEntity> caught = new ArrayList<>();

        private Model model;
        private final List<Part> outer = new ArrayList<>();
        private final List<Part> inner = new ArrayList<>();
        private final List<Vector3f> ringPos = new ArrayList<>();
        private final List<Vector3f> dirs = new ArrayList<>();
        private final List<Float> heights = new ArrayList<>();
        private float spin;

        PrisonEffect(AstraxSkillWeapon plugin, CastContext ctx, Location center) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.center = center.clone();
            this.cageRadius = Math.max(1.5, Math.min(ctx.radius() * 0.6, 3.5));
            this.damage = ctx.damage();
            this.shatterMultiplier = ctx.num("shatter-damage-multiplier", 1.5);
            this.life = Math.max(20, (int) Math.round(ctx.duration() * 20));
            this.slowAmp = Math.max(0, ctx.intNum("slow-level", 4) - 1);
            int maxCrystals = Math.max(4, (plugin.effects().maxPerEffect() - 2) / 2);
            this.count = Math.max(4, Math.min(ctx.intNum("crystal-count", 10), maxCrystals));

            for (LivingEntity le : Combat.around(plugin, owner, center.clone().add(0, 1, 0), cageRadius * 1.15)) {
                caught.add(le);
                le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, life + 10, slowAmp, false, false, true));
                Combat.hit(plugin, owner, le, damage, null);
            }
            build(ctx.num("crystal-height", 2.6) * def.scale());
            Combat.sound(plugin, center, def.castSound(), 1.3f, 0.6f);
        }

        private void build(double baseHeight) {
            model = new Model(plugin, center);
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Color glow = def.glowColor();
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2 * i / count + r.nextDouble(-0.08, 0.08);
                double rad = cageRadius * (0.92 + r.nextDouble(0.16));
                Vector3f pos = new Vector3f((float) (Math.cos(a) * rad), 0f, (float) (Math.sin(a) * rad));
                float tilt = (float) Math.toRadians(10 + r.nextInt(10));
                Vector3f radial = new Vector3f(pos).normalize();
                Vector3f dir = new Vector3f(0, 1, 0).mul((float) Math.cos(tilt)).sub(new Vector3f(radial).mul((float) Math.sin(tilt)));
                float h = (float) (baseHeight * (0.7 + r.nextDouble(0.55)));
                float w = 0.34f + r.nextFloat() * 0.2f;
                Quaternionf q = Rot.upTo(new Vector(dir.x, dir.y, dir.z)).rotateY((float) Math.toRadians(r.nextInt(90)));
                Part o = model.block(def.block(r.nextInt(3) == 0 ? 1 : 0)).size(w, 0.01f, w).rot(q).glow(glow);
                Part in = model.block(def.block(2)).size(w * 0.55f, 0.01f, w * 0.55f).rot(q);
                outer.add(o);
                inner.add(in);
                ringPos.add(pos);
                dirs.add(dir);
                heights.add(h);
            }
            float floor = (float) (cageRadius * 2.4);
            model.block(def.block(3)).size(floor, 0.03f, floor).at(0, 0.03f, 0)
                    .rot(new Quaternionf().rotationY((float) Math.toRadians(8)));
            model.block(def.block(3)).size(floor * 0.8f, 0.035f, floor * 0.8f).at(0, 0.045f, 0)
                    .rot(new Quaternionf().rotationY((float) Math.toRadians(53)));
            place(0);
            model.flush(fx().interval());
        }

        /** Dat vi tri / kich thuoc tung tinh the theo tien do moc len (stagger moi tinh the 1 tick). */
        private void place(int ageTicks) {
            for (int i = 0; i < outer.size(); i++) {
                double p = Math.max(0.0, Math.min(1.0, (ageTicks - i) / (double) GROW_TICKS));
                float g = (float) (1 - Math.pow(1 - p, 3));
                float h = Math.max(0.01f, heights.get(i) * g);
                Vector3f c = new Vector3f(ringPos.get(i)).add(new Vector3f(dirs.get(i)).mul(h / 2f - 0.12f));
                Part o = outer.get(i);
                Part in = inner.get(i);
                o.size().y = h;
                in.size().y = h * 0.92f;
                o.at(c);
                in.at(c);
            }
        }

        @Override
        protected void tick(int dt) {
            if (model == null) {
                finish();
                return;
            }
            place(age);
            spin += 0.05f * dt;
            model.rotation(new Quaternionf().rotationY(spin));
            model.flush(dt);

            Iterator<LivingEntity> it = caught.iterator();
            while (it.hasNext()) {
                LivingEntity le = it.next();
                if (!le.isValid() || le.isDead() || !le.getWorld().equals(world)) {
                    it.remove();
                    continue;
                }
                le.setFreezeTicks(Math.min(le.getMaxFreezeTicks(), le.getFreezeTicks() + 4 * dt));
                Vector off = le.getLocation().toVector().subtract(center.toVector()).setY(0);
                if (off.length() > cageRadius - 0.35) {
                    Vector back = off.clone().normalize().multiply(-0.3);
                    back.setY(Math.min(0.0, le.getVelocity().getY()));
                    le.setVelocity(back);
                }
            }
            if (age >= life) {
                shatter();
                finish();
            }
        }

        private void shatter() {
            Combat.sound(plugin, center, def.impactSound(), 1.4f, 1.0f);
            Flair.impact(plugin, owner, center, def, cageRadius * 1.5);
            for (LivingEntity le : Combat.around(plugin, owner, center.clone().add(0, 1, 0), cageRadius * 1.3)) {
                Vector away = le.getLocation().toVector().subtract(center.toVector()).setY(0);
                if (away.lengthSquared() > 1.0E-4) {
                    away.normalize().multiply(0.5);
                }
                away.setY(0.35);
                Combat.hit(plugin, owner, le, damage * shatterMultiplier, away);
                le.removePotionEffect(PotionEffectType.SLOWNESS);
            }
            for (LivingEntity le : caught) {
                le.removePotionEffect(PotionEffectType.SLOWNESS);
            }
            Model m = model;
            model = null;
            fx().run(new ShatterEffect(plugin, owner, m, center.toVector(), 0.32, 20));
        }

        @Override
        protected void onStop() {
            for (LivingEntity le : caught) {
                if (le.isValid()) {
                    le.removePotionEffect(PotionEffectType.SLOWNESS);
                }
            }
            if (model != null) {
                model.remove();
                model = null;
            }
        }
    }
}
