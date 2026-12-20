package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Hoa sen khong lo no ra tai diem va cham: 3 tang canh hoa xoay nguoc chieu, vong ngoc bay len. Trang tri. */
public final class LotusEffect extends ActiveEffect {

    private static final int LAYERS = 3;
    private static final int PETALS = 8;
    private static final int GEMS = 8;

    private final Model model;
    private final Part[] petals = new Part[LAYERS * PETALS];
    private final Part[] gems = new Part[GEMS];
    private final float radius;
    private final int life;

    public LotusEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, Material m1, Material m2, Color main,
                       Color accent, double radius) {
        super(plugin, owner);
        this.radius = (float) Math.max(2.0, Math.min(10.0, radius));
        this.life = Math.max(10, plugin.getConfig().getInt("effects.flair.lotus.life-ticks", 40));
        model = new Model(plugin, at);
        for (int i = 0; i < petals.length; i++) {
            int layer = i / PETALS;
            petals[i] = model.block(layer == 1 ? m2 : m1).glow(layer == 1 ? accent : main);
        }
        for (int i = 0; i < GEMS; i++) {
            gems[i] = model.block(m2).glow(accent);
        }
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private static float ease(double x) {
        double c = Math.max(0, Math.min(1, x));
        return (float) (1 - Math.pow(1 - c, 3));
    }

    private void place() {
        double p = Math.min(1.0, (double) age / life);
        float open = ease(p * 1.6);
        float fade = p > 0.7 ? (float) ((1 - p) / 0.3) : 1f;
        for (int l = 0; l < LAYERS; l++) {
            float tiltMax = 0.35f + l * 0.4f;
            float tilt = 0.05f + open * tiltMax;
            float len = radius * (0.45f + 0.22f * l) * (0.25f + 0.75f * open) * fade;
            float base = radius * 0.12f * (l + 1);
            for (int i = 0; i < PETALS; i++) {
                double a = Math.PI * 2 * i / PETALS + l * Math.PI / PETALS + age * 0.025 * (l % 2 == 0 ? 1 : -1);
                Vector3f d = new Vector3f((float) (Math.cos(a) * Math.sin(tilt)), (float) Math.cos(tilt),
                        (float) (Math.sin(a) * Math.sin(tilt)));
                float bx = (float) Math.cos(a) * base;
                float bz = (float) Math.sin(a) * base;
                float w = Math.max(0.02f, radius * 0.07f * fade);
                petals[l * PETALS + i].at(bx + d.x * len / 2, d.y * len / 2, bz + d.z * len / 2)
                        .size(w, Math.max(0.02f, len), 0.05f)
                        .rot(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z).rotateY((float) -a));
            }
        }
        for (int i = 0; i < GEMS; i++) {
            double a = Math.PI * 2 * i / GEMS - age * 0.12;
            float r = radius * (0.5f + 0.5f * (float) p);
            float y = 0.3f + (float) p * radius * 0.9f + (float) Math.sin(age * 0.2 + i) * 0.2f;
            float sz = 0.24f * fade;
            gems[i].at((float) Math.cos(a) * r, y, (float) Math.sin(a) * r).size(Math.max(0.01f, sz))
                    .rot(new Quaternionf().rotationXYZ(age * 0.2f + i, age * 0.17f, 0.6f));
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
