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
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Thunder Chain (Loi Lien): tia set nhay tu muc tieu nay sang muc tieu khac, moi nhay la mot tia loi gap khuc 3D. */
public final class ThunderChainSkill implements Skill {

    private final AstraxSkillWeapon plugin;

    public ThunderChainSkill(AstraxSkillWeapon plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "thunder_chain";
    }

    @Override
    public boolean cast(CastContext ctx) {
        Location eye = ctx.eye();
        LivingEntity first = null;
        RayTraceResult rt = ctx.player().getWorld().rayTraceEntities(eye, ctx.direction(), ctx.range(), 1.6,
                e -> Combat.canHit(plugin, ctx.player(), e));
        if (rt != null && rt.getHitEntity() instanceof LivingEntity le) {
            first = le;
        }
        if (first == null) {
            double best = Double.MAX_VALUE;
            for (LivingEntity le : Combat.around(plugin, ctx.player(), eye, Math.min(ctx.range(), 14))) {
                double d = le.getLocation().distanceSquared(eye);
                if (d < best && ctx.direction().dot(le.getLocation().toVector().subtract(eye.toVector()).normalize()) > 0.4) {
                    best = d;
                    first = le;
                }
            }
        }
        if (first == null) {
            return false;
        }
        List<LivingEntity> chain = new ArrayList<>();
        chain.add(first);
        int max = Math.max(2, ctx.intNum("chains", 4));
        LivingEntity cur = first;
        while (chain.size() < max) {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity le : Combat.around(plugin, ctx.player(), cur.getLocation(), ctx.radius())) {
                if (chain.contains(le)) {
                    continue;
                }
                double d = le.getLocation().distanceSquared(cur.getLocation());
                if (d < best) {
                    best = d;
                    next = le;
                }
            }
            if (next == null) {
                break;
            }
            chain.add(next);
            cur = next;
        }
        plugin.effects().run(new ChainEffect(plugin, ctx, chain));
        return true;
    }

    private static final class ChainEffect extends ActiveEffect {

        private final SkillDefinition def;
        private final double damage;
        private final double falloff;
        private final List<LivingEntity> chain;
        private int index;
        private Vector from;

        ChainEffect(AstraxSkillWeapon plugin, CastContext ctx, List<LivingEntity> chain) {
            super(plugin, ctx.player());
            this.def = ctx.def();
            this.damage = ctx.damage();
            this.falloff = Math.max(0.3, Math.min(1.0, ctx.num("falloff", 0.85)));
            this.chain = chain;
            this.from = ctx.eye().toVector().add(ctx.direction().multiply(0.8)).add(new Vector(0, -0.3, 0));
            Combat.sound(plugin, ctx.eye(), def.castSound(), 1.3f, 1.4f);
        }

        @Override
        protected void tick(int dt) {
            if (age % 4 >= dt && age > dt) {
                return;
            }
            if (index >= chain.size()) {
                finish();
                return;
            }
            LivingEntity t = chain.get(index);
            if (t.isValid() && !t.isDead()) {
                Vector to = t.getBoundingBox().getCenter();
                fx().run(new BoltEffect(plugin, owner, def, from.clone(), to.clone(), index));
                Combat.hit(plugin, owner, t, damage * Math.pow(falloff, index), null);
                Combat.sound(plugin, t.getLocation(), def.impactSound(), 1.2f, 1.2f + index * 0.1f);
                Flair.shockwave(plugin, owner, t.getLocation(), def, 2.2);
                from = to;
            }
            index++;
            if (index >= chain.size()) {
                Location end = from.toLocation(world);
                Flair.impact(plugin, owner, end, def, 3.5);
                finish();
            }
        }

        @Override
        protected void onStop() {
            // khong giu Display Entity; moi tia loi la mot hieu ung rieng
        }
    }

    /** Mot tia loi gap khuc tu a den b, ton tai vai tick roi tat dan. Trang tri. */
    public static final class BoltEffect extends ActiveEffect {

        private static final int SEGS = 9;
        private static final int LIFE = 9;

        private final Model model;
        private final Part[] core = new Part[SEGS];
        private final Part[] glow = new Part[SEGS];
        private final Vector[] pts = new Vector[SEGS + 1];
        private final Vector origin;

        public BoltEffect(AstraxSkillWeapon plugin, LivingEntity owner, SkillDefinition def, Vector a, Vector b, int n) {
            super(plugin, owner);
            origin = a.clone();
            model = new Model(plugin, a.toLocation(owner.getWorld()));
            Vector line = b.clone().subtract(a);
            Vector side = new Vector(-line.getZ(), 0, line.getX());
            if (side.lengthSquared() < 1.0E-6) {
                side = new Vector(1, 0, 0);
            }
            side.normalize();
            Vector up = line.clone().crossProduct(side);
            if (up.lengthSquared() > 1.0E-6) {
                up.normalize();
            } else {
                up = new Vector(0, 1, 0);
            }
            ThreadLocalRandom r = ThreadLocalRandom.current();
            double len = line.length();
            for (int i = 0; i <= SEGS; i++) {
                double t = i / (double) SEGS;
                double amp = (i == 0 || i == SEGS) ? 0 : Math.min(0.9, len * 0.09);
                pts[i] = a.clone().add(line.clone().multiply(t))
                        .add(side.clone().multiply((r.nextDouble() - 0.5) * 2 * amp))
                        .add(up.clone().multiply((r.nextDouble() - 0.5) * 2 * amp));
            }
            for (int i = 0; i < SEGS; i++) {
                glow[i] = model.block(def.block(0)).glow(def.glowColor());
                core[i] = model.block(def.block(3)).glow(Color.WHITE);
            }
            place(0);
            model.flush(fx().interval());
        }

        @Override
        public boolean isCounted() {
            return false;
        }

        private void place(int a) {
            float fade = (float) Math.max(0.05, 1.0 - a / (double) LIFE);
            for (int i = 0; i < SEGS; i++) {
                Vector d = pts[i + 1].clone().subtract(pts[i]);
                float len = (float) d.length() + 0.08f;
                Vector mid = pts[i].clone().add(pts[i + 1]).multiply(0.5).subtract(origin);
                Quaternionf q = Rot.upTo(d.lengthSquared() < 1.0E-8 ? new Vector(0, 1, 0) : d);
                glow[i].at((float) mid.getX(), (float) mid.getY(), (float) mid.getZ()).size(0.34f * fade, len, 0.34f * fade).rot(q);
                core[i].at((float) mid.getX(), (float) mid.getY(), (float) mid.getZ()).size(0.12f * fade, len, 0.12f * fade).rot(q);
            }
        }

        @Override
        protected void tick(int dt) {
            place(age);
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
}
