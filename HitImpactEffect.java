package com.astrax.skillweapon.vfx;

import com.astrax.skillweapon.AstraxSkillWeapon;
import com.astrax.skillweapon.effect.ActiveEffect;
import com.astrax.skillweapon.effect.Model;
import com.astrax.skillweapon.effect.Part;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Hieu ung va cham khi chem trung: vet chem cat tren muc tieu (theo goc vung), choi sang, manh vun bay ra,
 * vong song lan toa. Chi mang: them tia sao, vong lon va choi manh.
 */
public final class HitImpactEffect extends ActiveEffect {

    private final Model model;
    private final VfxElement pal;
    private final boolean crit;
    private final double scale;
    private final int life;
    private final Vector3f a = new Vector3f();
    private final Vector3f b = new Vector3f();
    private final Vector3f dir = new Vector3f();
    private final List<Part> marks = new ArrayList<>();
    private final List<Double> markAng = new ArrayList<>();
    private final List<Part> shards = new ArrayList<>();
    private final List<Vector3f> shardVel = new ArrayList<>();
    private final List<Part> ring = new ArrayList<>();
    private final List<Part> ring2 = new ArrayList<>();
    private final List<Part> rays = new ArrayList<>();
    private Part flash;
    private final String motif;

    public HitImpactEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, Vector attackDir, VfxElement pal,
                           VfxQuality q, double scale, boolean crit, double roll) {
        super(plugin, owner);
        this.pal = pal;
        this.crit = crit;
        this.scale = scale * (crit ? 1.35 : 1.0);
        this.life = crit ? 14 : 10;
        this.motif = pal.motif() == null ? "" : pal.motif();
        this.model = new Model(plugin, at);
        Vector d = attackDir.clone();
        if (d.lengthSquared() < 1.0E-6) {
            d = new Vector(0, 0, 1);
        }
        d.normalize();
        dir.set((float) d.getX(), (float) d.getY(), (float) d.getZ());
        Vector av = d.clone().crossProduct(new Vector(0, 1, 0));
        if (av.lengthSquared() < 1.0E-4) {
            av = new Vector(1, 0, 0);
        }
        av.normalize();
        Vector bv = d.clone().crossProduct(av).normalize();
        a.set((float) av.getX(), (float) av.getY(), (float) av.getZ());
        b.set((float) bv.getX(), (float) bv.getY(), (float) bv.getZ());
        build(q, roll);
        place();
        model.flush(plugin.effects().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void build(VfxQuality q, double roll) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int nm = crit ? 3 : 2;
        for (int i = 0; i < nm; i++) {
            Part p = model.block(i % 2 == 0 ? pal.block(1) : pal.block(0)).glow(i % 2 == 0 ? pal.accent() : pal.glow());
            p.size(0.001f);
            marks.add(p);
            markAng.add(roll + (i - (nm - 1) / 2.0) * (Math.PI / (nm + 1)) + r.nextDouble(-0.1, 0.1));
        }
        flash = model.block(pal.block(1)).glow(pal.accent());
        flash.size(0.001f);
        int ns = switch (q) {
            case LOW -> 0;
            case MEDIUM -> 4;
            case HIGH -> 8;
            case ULTRA -> 14;
        };
        if (crit) {
            ns += 4;
        }
        for (int i = 0; i < ns; i++) {
            Part p = model.block(i % 3 == 0 ? pal.block(2) : i % 3 == 1 ? pal.block(3) : pal.block(0)).glow(i % 2 == 0 ? pal.glow() : pal.accent());
            p.size(0.001f);
            shards.add(p);
            double ang = r.nextDouble(Math.PI * 2);
            double sp = r.nextDouble(0.9, 1.0 + 1.6);
            double fwd = r.nextDouble(-0.25, 0.55);
            Vector3f v = new Vector3f(a).mul((float) (Math.cos(ang) * sp)).add(new Vector3f(b).mul((float) (Math.sin(ang) * sp)))
                    .add(new Vector3f(dir).mul((float) fwd));
            shardVel.add(v);
        }
        int nr = switch (q) {
            case LOW -> 0;
            case MEDIUM -> 8;
            case HIGH -> 10;
            case ULTRA -> 14;
        };
        for (int i = 0; i < nr; i++) {
            Part p = model.block(i % 2 == 0 ? pal.block(0) : pal.block(2)).glow(pal.glow());
            p.size(0.001f);
            ring.add(p);
        }
        if (crit && q.ordinal() >= 1) {
            for (int i = 0; i < nr; i++) {
                Part p = model.block(pal.block(1)).glow(pal.accent());
                p.size(0.001f);
                ring2.add(p);
            }
            int rn = q.ordinal() >= 2 ? 8 : 5;
            for (int i = 0; i < rn; i++) {
                Part p = model.block(i % 2 == 0 ? pal.block(1) : pal.block(0)).glow(i % 2 == 0 ? pal.accent() : pal.glow());
                p.size(0.001f);
                rays.add(p);
            }
        }
    }

    private Vector3f planeDir(double ang) {
        return new Vector3f(a).mul((float) Math.cos(ang)).add(new Vector3f(b).mul((float) Math.sin(ang)));
    }

    private static Quaternionf along(Vector3f d) {
        return new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f(d).normalize());
    }

    private void place() {
        double p = Math.min(1.0, (double) age / life);
        double e = 1 - Math.pow(1 - p, 3);
        double out = Math.max(0, 1 - Math.max(0, p - 0.35) / 0.65);
        for (int i = 0; i < marks.size(); i++) {
            double ang = markAng.get(i);
            double grow = Math.min(1.0, p / 0.18);
            float len = (float) ((crit ? 2.6 : 1.9) * scale * grow * out);
            float th = (float) Math.max(0.001, (crit ? 0.1 : 0.07) * scale * out);
            marks.get(i).at(0f, 0f, 0f).size(th, th, len + 0.001f).rot(along(planeDir(ang)));
        }
        double fl = p < 0.25 ? p / 0.25 : Math.max(0, 1 - (p - 0.25) / 0.35);
        float fs = (float) ((crit ? 0.9 : 0.5) * scale * fl);
        flash.at(0f, 0f, 0f).size(fs + 0.001f).rot(new Quaternionf().rotationXYZ((float) (p * 3), (float) (p * 4), 0f));
        for (int i = 0; i < shards.size(); i++) {
            Vector3f v = shardVel.get(i);
            float k = (float) (e * 1.3 * scale);
            float sz = (float) (0.12 * scale * (1 - p));
            Vector3f c = new Vector3f(v).mul(k);
            if (motif.equals("EMBER")) {
                c.y += (float) (0.5 * p);
            } else if (motif.equals("ROCK")) {
                c.y -= (float) (0.5 * p * p);
            } else {
                c.y -= (float) (0.18 * p * p);
            }
            Part part = shards.get(i);
            if (motif.equals("SHARD") || motif.equals("BOLT") || motif.equals("STREAK")) {
                part.at(c).size(sz * 0.4f + 0.001f, sz * 0.4f + 0.001f, sz * 2.4f + 0.001f).rot(along(v));
            } else {
                part.at(c).size(sz + 0.001f).rot(new Quaternionf().rotationXYZ(i + (float) (p * 5), i * 2f, 0f));
            }
        }
        int n = ring.size();
        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2 * i / n + p * 0.6;
            double rr = (crit ? 2.2 : 1.4) * scale * e;
            Vector3f c = planeDir(ang).mul((float) rr);
            float w = (float) (0.2 * scale * (1 - p)) + 0.001f;
            ring.get(i).at(c).size(w * 1.8f, w * 0.5f, w * 0.6f).rot(new Quaternionf().rotationTo(new Vector3f(1, 0, 0), planeDir(ang + Math.PI / 2)));
        }
        int n2 = ring2.size();
        for (int i = 0; i < n2; i++) {
            double ang = Math.PI * 2 * (i + 0.5) / n2 - p;
            double p2 = Math.max(0, Math.min(1, p * 1.3 - 0.2));
            double rr = 3.2 * scale * (1 - Math.pow(1 - p2, 3));
            Vector3f c = planeDir(ang).mul((float) rr);
            float w = (float) (0.16 * scale * (1 - p2)) + 0.001f;
            ring2.get(i).at(c).size(w * 1.6f, w * 0.5f, w * 0.5f).rot(new Quaternionf().rotationTo(new Vector3f(1, 0, 0), planeDir(ang + Math.PI / 2)));
        }
        int nr = rays.size();
        for (int i = 0; i < nr; i++) {
            double ang = Math.PI * 2 * i / nr + 0.4;
            double grow = 1 - Math.pow(1 - Math.min(1, p / 0.3), 3);
            float len = (float) ((i % 2 == 0 ? 3.0 : 1.9) * scale * grow * out);
            Vector3f c = planeDir(ang).mul(len / 2f);
            rays.get(i).at(c).size(0.05f, 0.05f, len + 0.001f).rot(along(planeDir(ang)));
        }
    }

    @Override
    protected void tick(int dt) {
        place();
        model.flush(dt);
        if (age >= life) {
            finish();
        }
    }

    @Override
    protected void onStop() {
        model.remove();
    }
}
