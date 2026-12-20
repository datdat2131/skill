package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.joml.Quaternionf;

/** An chu tren mat dat: hai hinh vuong chong tao ngoi sao 8 canh xoay cham, 4 tru rune bay len. Trang tri / bao hieu. */
public final class SigilEffect extends ActiveEffect {

    private static final int BARS = 8;
    private static final int RUNES = 4;

    private final Model model;
    private final Part[] bars = new Part[BARS];
    private final Part[] runes = new Part[RUNES];
    private final Part gem;
    private final double radius;
    private final int life;
    private final LivingEntity follow;

    /** follow != null: an chu di theo sinh vat do (vd. duoi chan boss). */
    public SigilEffect(AstraxSkillWeapon plugin, LivingEntity owner, Location at, Material m1, Material m2,
                       Color main, Color accent, double radius, int life, LivingEntity follow) {
        super(plugin, owner);
        this.radius = Math.max(1.0, radius);
        this.life = Math.max(8, life);
        this.follow = follow;
        model = new Model(plugin, at.clone().add(0, 0.08, 0));
        for (int i = 0; i < BARS; i++) {
            bars[i] = model.block(i < 4 ? m1 : m2).glow(i < 4 ? main : accent);
        }
        for (int i = 0; i < RUNES; i++) {
            runes[i] = model.block(m2).glow(accent);
        }
        gem = model.block(m1).glow(Color.WHITE);
        place();
        model.flush(fx().interval());
    }

    @Override
    public boolean isCounted() {
        return false;
    }

    private void place() {
        double p = Math.min(1.0, (double) age / life);
        double env = p < 0.2 ? p / 0.2 : (p > 0.8 ? (1 - p) / 0.2 : 1.0);
        float e = (float) Math.max(0.001, env);
        double spin = age * 0.07;
        double h = radius * 0.72 * e;
        for (int k = 0; k < 2; k++) {
            for (int j = 0; j < 4; j++) {
                double a = j * Math.PI / 2 + k * Math.PI / 4 + spin * (k == 0 ? 1 : -1);
                bars[k * 4 + j].at((float) (Math.cos(a) * h), 0, (float) (Math.sin(a) * h))
                        .size(0.14f * e, 0.04f, (float) (2 * h * 0.98)).rot(new Quaternionf().rotationY((float) -a));
            }
        }
        for (int i = 0; i < RUNES; i++) {
            double a = Math.PI * 2 * i / RUNES - spin * 1.6;
            float y = (float) (0.35 + 0.25 * Math.sin(age * 0.25 + i * 1.6));
            runes[i].at((float) (Math.cos(a) * radius * 1.05 * e), y, (float) (Math.sin(a) * radius * 1.05 * e))
                    .size(0.28f * e, 0.7f * e, 0.28f * e).rot(new Quaternionf().rotationXYZ(0.3f, (float) (age * 0.2), 0.3f));
        }
        gem.at(0, 0.45f + 0.15f * (float) Math.sin(age * 0.3), 0).size(0.4f * e)
                .rot(new Quaternionf().rotationXYZ((float) (age * 0.3), (float) (age * 0.25), 0.785f));
    }

    @Override
    protected void tick(int dt) {
        if (follow != null) {
            if (!follow.isValid()) {
                finish();
                return;
            }
            model.moveTo(follow.getLocation().add(0, 0.08, 0));
        }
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
