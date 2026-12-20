package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Vo vun mo hinh: moi khoi bay ra theo huong ngau nhien, xoay, roi theo trong luc va thu nho dan.
 * Dung lai chinh cac Display Entity cua mo hinh nen khong tao them entity.
 */
public final class ShatterEffect extends ActiveEffect {

    private final Model model;
    private final int life;
    private final List<Vector3f> velocity = new ArrayList<>();
    private final List<Vector3f> spinAxis = new ArrayList<>();
    private final List<Float> spinSpeed = new ArrayList<>();
    private final List<Vector3f> baseSize = new ArrayList<>();

    /**
     * @param origin  tam vu no (the gioi), de day cac manh ra xa tam
     * @param power   toc do ban dau (block / tick)
     * @param lifeTicks thoi gian ton tai truoc khi bien mat
     */
    public ShatterEffect(AstraxSkillWeapon plugin, LivingEntity owner, Model model, org.bukkit.util.Vector origin,
                         double power, int lifeTicks) {
        super(plugin, owner);
        this.model = model;
        this.life = Math.max(6, lifeTicks);
        model.bake();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        org.bukkit.util.Vector mp = model.position();
        for (Part p : model.parts()) {
            Vector3f away = new Vector3f((float) (mp.getX() - origin.getX()) + p.center.x,
                    (float) (mp.getY() - origin.getY()) + p.center.y + 0.3f,
                    (float) (mp.getZ() - origin.getZ()) + p.center.z);
            if (away.lengthSquared() < 1.0E-4f) {
                away.set(r.nextFloat() - 0.5f, 0.5f, r.nextFloat() - 0.5f);
            }
            away.normalize().mul((float) power * (0.5f + r.nextFloat()));
            away.add((r.nextFloat() - 0.5f) * 0.1f, 0.08f * (float) power, (r.nextFloat() - 0.5f) * 0.1f);
            velocity.add(away);
            Vector3f axis = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f);
            if (axis.lengthSquared() < 1.0E-4f) {
                axis.set(0, 1, 0);
            }
            spinAxis.add(axis.normalize());
            spinSpeed.add((r.nextFloat() - 0.5f) * 0.9f);
            baseSize.add(new Vector3f(p.size));
        }
    }

    @Override
    protected void tick(int dt) {
        double progress = Math.min(1.0, (double) age / life);
        float shrink = progress < 0.6 ? 1f : (float) Math.max(0.0, 1.0 - (progress - 0.6) / 0.4);
        int i = 0;
        for (Part p : model.parts()) {
            Vector3f v = velocity.get(i);
            v.mul((float) Math.pow(0.96, dt));
            v.y -= 0.04f * dt;
            p.center.add(new Vector3f(v).mul(dt));
            p.rot.set(new Quaternionf().fromAxisAngleRad(spinAxis.get(i), spinSpeed.get(i) * dt).mul(p.rot));
            p.size.set(baseSize.get(i)).mul(shrink);
            i++;
        }
        model.dirty = true;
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
