package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Ba vong ma phap nghieng xoay quanh nguoi ra chieu nhu con quay hoi chuyen, kem vuong mien o dau. Trang tri. */
public final class GyroEffect extends ActiveEffect {

    private static final int RINGS = 3;
    private static final int PER = 10;

    private final LivingEntity target;
    private final Model model;
    private final Part[] shards = new Part[RINGS * PER];
    private final Part[] crown = new Part[6];
    private final int life;

    public GyroEffect(AstraxSkillWeapon plugin, LivingEntity target, Material m1, Material m2, Color main, Color accent,
                      int life) {
        super(plugin, target);
        this.target = target;
        this.life = Math.max(12, life);
        model = new Model(plugin, target.getLocation());
        for (int i = 0; i < shards.length; i++) {
            int ring = i / PER;
            shards[i] = model.block(ring == 1 ? m2 : m1).glow(ring == 1 ? accent : main);
        }
        for (int i = 0; i < crown.length; i++) {
            crown[i] = model.block(m2).glow(accent);
        }
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double p = Math.min(1.0, (double) age / life);
        float env = (float) (p < 0.2 ? p / 0.2 : p > 0.75 ? (1 - p) / 0.25 : 1.0);
        float cy = (float) target.getHeight() * 0.55f;
        for (int r = 0; r < RINGS; r++) {
            Quaternionf tilt = new Quaternionf().rotationXYZ(0.9f * (r - 1) + age * 0.03f * r,
                    age * 0.05f * (r + 1) * (r % 2 == 0 ? 1 : -1), 0.6f * (r - 1));
            float rad = (1.2f + r * 0.35f) * (0.4f + 0.6f * env);
            for (int i = 0; i < PER; i++) {
                double a = Math.PI * 2 * i / PER + age * (0.25 + r * 0.08) * (r % 2 == 0 ? 1 : -1);
                Vector3f v = new Vector3f((float) Math.cos(a) * rad, 0, (float) Math.sin(a) * rad);
                tilt.transform(v);
                float w = Math.max(0.01f, 0.2f * env);
                shards[r * PER + i].at(v.x, cy + v.y, v.z).size(w, w, w * 3f)
                        .rot(new Quaternionf(tilt).rotateY((float) -a));
            }
        }
        float top = (float) target.getHeight() + 0.5f;
        for (int i = 0; i < crown.length; i++) {
            double a = Math.PI * 2 * i / crown.length + age * 0.08;
            float h = (0.35f + 0.15f * (i % 2)) * env;
            crown[i].at((float) Math.cos(a) * 0.35f, top + h / 2, (float) Math.sin(a) * 0.35f)
                    .size(0.08f * env + 0.005f, Math.max(0.01f, h), 0.08f * env + 0.005f);
        }
    }

    @Override
    protected void tick(int dt) {
        if (!target.isValid()) {
            finish();
            return;
        }
        model.moveTo(target.getLocation());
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
