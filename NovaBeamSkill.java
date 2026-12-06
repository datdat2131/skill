package com.astrax.skillweapon.skill.impl;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Combat;
import com.astrax.skillweapon.effect.Flair;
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
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Nova Beam: tich tu mot ngoi sao ba vong quay roi ban tia nang luong khong lo xuyen thang ve phia truoc;
 * tia bam theo huong nhin cua nguoi dung. Khong pha block.
 */
public final class NovaBeamSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public NovaBeamSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "nova_beam";
    }

    @Override
    public boolean cast(CastContext ctx) {
        plugin.effects().run(new NovaEffect(plugin, ctx));
        return true;
    }

    private static final class NovaEffect extends ActiveEffect {

        private static final int CHARGE = 22;
        private static final int CLOSE = 8;
        private static final int RINGS = 3;
        private static final int PER_RING = 6;
        private static final int BANDS = 6;

        private final SkillDefinition def;
        private final double damage;
        private final double knockback;
        private final double range;
        private final float baseWidth;
        private final int fire;
        private final Part[] core = new Part[4];
        private final Part[][] rings = new Part[RINGS][PER_RING];
        private final Part[] bands = new Part[BANDS];
        private Part shell;
        private Part beamCore;
        private final Part[] flash = new Part[3];
        private Model orb;
        private Model beam;
        private Vector aim;
        private Vector orbPos;
        private double length;
        private boolean flashed;

        NovaEffect(AstraxSkillWeapon plugin, CastContext ctx) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.knockback = ctx.knockback();
            this.range = ctx.range();
            this.baseWidth = (float) Math.max(0.5, Math.min(1.6, ctx.radius() * 0.35)) * (float) def.scale();
            this.fire = Math.max(10, (int) Math.round(ctx.duration() * 20));
            this.aim = ctx.direction();
            this.orbPos = orbPosition();
            buildOrb();
            Combat.sound(plugin, owner.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.7f);
        }

        private Vector orbPosition() {
            return owner.getEyeLocation().toVector().add(aim.clone().multiply(2.4)).add(new Vector(0, -0.15, 0));
        }

        private void buildOrb() {
            Color glow = def.glowColor();
            orb = new Model(plugin, orbPos.toLocation(world));
            core[0] = orb.block(def.block(1)).size(0.7f);
            core[1] = orb.block(def.block(1)).size(0.7f);
            core[2] = orb.block(def.block(3)).size(0.9f).glow(glow);
            core[3] = orb.block(def.block(0)).size(1.2f).glow(glow);
            for (int k = 0; k < RINGS; k++) {
                for (int i = 0; i < PER_RING; i++) {
                    rings[k][i] = orb.block(def.block(k % 2 == 0 ? 0 : 3)).size(0.3f, 0.1f, 0.3f).glow(glow);
                }
            }
            animateOrb(0.4f);
            orb.flush(fx().interval());
        }

        private void animateOrb(float sizeScale) {
            float t = age;
            core[0].rot(new Quaternionf().rotationXYZ(t * 0.3f, t * 0.2f, 0));
            core[1].rot(new Quaternionf().rotationXYZ(0.785f, t * 0.35f, 0.785f));
            core[2].rot(new Quaternionf().rotationXYZ(-t * 0.25f, 0.785f, t * 0.15f));
            core[3].rot(new Quaternionf().rotationXYZ(t * 0.1f, t * 0.12f, 0.4f));
            float rad = 0.7f + 1.0f * sizeScale;
            for (int k = 0; k < RINGS; k++) {
                Quaternionf tilt = new Quaternionf().rotationXYZ(k * 1.05f, k * 0.7f, 0.2f * k);
                for (int i = 0; i < PER_RING; i++) {
                    float a = (float) (Math.PI * 2 * i / PER_RING) + t * (0.28f + 0.09f * k);
                    Vector3f p = new Vector3f((float) Math.cos(a) * rad, 0, (float) Math.sin(a) * rad);
                    tilt.transform(p);
                    rings[k][i].at(p).rot(new Quaternionf(tilt).rotateY(-a));
                }
            }
        }

        private void buildBeam() {
            Color glow = def.glowColor();
            beam = new Model(plugin, orbPos.toLocation(world));
            shell = beam.block(def.block(0)).glow(glow);
            beamCore = beam.block(def.block(1));
            for (int i = 0; i < BANDS; i++) {
                bands[i] = beam.block(def.block(3)).glow(glow);
            }
            for (int i = 0; i < flash.length; i++) {
                flash[i] = beam.block(def.block(i % 2 == 0 ? 1 : 0)).glow(glow);
            }
            Combat.sound(plugin, orbPos.toLocation(world), def.castSound(), 1.8f, 1.2f);
        }

        @Override
        protected void tick(int dt) {
            if (!owner.isValid()) {
                finish();
                return;
            }
            Vector target = owner.getEyeLocation().getDirection().normalize();
            double follow = age < CHARGE ? 0.5 : Math.min(1.0, 0.14 * dt);
            aim = aim.clone().multiply(1 - follow).add(target.multiply(follow)).normalize();
            orbPos = orbPosition();

            if (age < CHARGE) {
                float p = (float) age / CHARGE;
                animateOrb(0.4f + 1.1f * p);
                float s = 0.5f + 1.1f * p;
                orb.scale(s);
                orb.moveTo(orbPos);
                orb.flush(dt);
                return;
            }
            if (beam == null) {
                buildBeam();
            }
            int f = age - CHARGE;
            boolean closing = f >= fire;
            if (closing && !flashed) {
                flashed = true;
                Flair.impact(plugin, owner, orbPos.clone().add(aim.clone().multiply(length)).toLocation(world), def, 5.0);
            }
            double fadeIn = Math.min(1.0, f / 3.0);
            double fadeOut = closing ? Math.max(0.0, 1.0 - (double) (f - fire) / CLOSE) : 1.0;
            animateOrb(1.5f);
            orb.scale((float) (1.6 * (closing ? fadeOut : 1.0) + 0.05) * (1f + 0.08f * (float) Math.sin(age * 0.9)));
            orb.moveTo(orbPos);
            orb.flush(dt);

            updateBeam(fadeIn * fadeOut, dt);
            if (!closing && f % 4 == 0) {
                pulse();
            }
            if (f >= fire + CLOSE) {
                finish();
            }
        }

        private void updateBeam(double w, int dt) {
            RayTraceResult rt = world.rayTraceBlocks(orbPos.toLocation(world), aim, range, FluidCollisionMode.NEVER, true);
            length = rt != null ? Math.max(1.0, rt.getHitPosition().distance(orbPos)) : range;
            float L = (float) length;
            float width = (float) (baseWidth * w);
            beam.moveTo(orbPos);
            beam.rotation(Rot.facing(aim));
            shell.size(width * 1.5f, width * 1.5f, L).at(0, 0, L / 2f);
            beamCore.size(width * 0.62f, width * 0.62f, L).at(0, 0, L / 2f).rot(new Quaternionf().rotationZ(age * 0.35f));
            for (int i = 0; i < BANDS; i++) {
                float z = (float) (((double) i / BANDS + age * 0.06) % 1.0) * L;
                bands[i].size(width * 2.3f, width * 2.3f, 0.18f).at(0, 0, z)
                        .rot(new Quaternionf().rotationZ(age * 0.2f + i));
            }
            float fl = width * (1.6f + 0.35f * (float) Math.sin(age * 1.1));
            for (int i = 0; i < flash.length; i++) {
                flash[i].size(fl * (1f - 0.22f * i)).at(0, 0, L)
                        .rot(new Quaternionf().rotationXYZ(age * (0.3f + 0.1f * i), age * 0.2f, 0.785f * i));
            }
            beam.flush(dt);
        }

        private void pulse() {
            Set<UUID> hit = new HashSet<>();
            double reach = baseWidth + 0.9;
            for (double d = 1.0; d <= length; d += 1.6) {
                Location p = orbPos.clone().add(aim.clone().multiply(d)).toLocation(world);
                for (LivingEntity le : Combat.around(plugin, owner, p, reach)) {
                    if (hit.add(le.getUniqueId())) {
                        Combat.hit(plugin, owner, le, damage * 0.22, aim.clone().multiply(knockback * 0.3).setY(0.08));
                    }
                }
            }
            Combat.sound(plugin, orbPos.clone().add(aim.clone().multiply(Math.min(length, 6.0))).toLocation(world),
                    Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.7f + 0.4f * (float) Math.random());
            if (!hit.isEmpty()) {
                Combat.sound(plugin, orbPos.toLocation(world), def.impactSound(), 0.8f, 1.2f);
            }
        }

        @Override
        protected void onStop() {
            if (orb != null) {
                orb.remove();
                orb = null;
            }
            if (beam != null) {
                beam.remove();
                beam = null;
            }
        }
    }
}
