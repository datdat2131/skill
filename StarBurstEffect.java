package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/** Chum tia sao bung ra tu diem va cham theo moi huong (vach sang 3D), hai mau xen ke. Trang tri. */
public final class StarBurstEffect extends ActiveEffect {

    private static final int RAYS = 16;
    private static final int LIFE = 12;

    private final Model model;
    private final Part[] rays = new Part[RAYS];
    private final Vector[] dirs = new Vector[RAYS];
    private final float[] lens = new float[RAYS];
    private final double reach;

    public StarBurstEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, Material m1, Material m2,
                           Color main, Color accent, double reach) {
        super(plugin, owner);
        this.reach = Math.max(2.0, reach);
        model = new Model(plugin, at.clone().add(0, 0.6, 0));
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < RAYS; i++) {
            double a = Math.PI * 2 * i / RAYS + r.nextDouble(-0.15, 0.15);
            double el = r.nextDouble(0.05, 1.2);
            dirs[i] = new Vector(Math.cos(a) * Math.cos(el), Math.sin(el), Math.sin(a) * Math.cos(el)).normalize();
            lens[i] = (float) r.nextDouble(1.2, 2.8);
            rays[i] = model.block(i % 2 == 0 ? m1 : m2).glow(i % 2 == 0 ? main : accent);
        }
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double p = Math.min(1.0, (double) age / LIFE);
        double e = 1 - Math.pow(1 - p, 3);
        float th = (float) Math.max(0.01, 0.2 * (1 - p));
        for (int i = 0; i < RAYS; i++) {
            double d = reach * (0.2 + 0.8 * e);
            float len = lens[i] * (float) (1 - 0.6 * p);
            Vector c = dirs[i].clone().multiply(d);
            rays[i].at((float) c.getX(), (float) c.getY(), (float) c.getZ()).size(th, len, th).rot(Rot.upTo(dirs[i]));
        }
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
