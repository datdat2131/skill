package com.astrax.skillweapon.effect;

import com.astrax.skillweapon.AstraxSkillWeapon;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.joml.Quaternionf;

/** Hai xoan oc manh pha le bay len quanh nguoi ra chieu, doi mau theo hai sac (chinh / phu). Trang tri. */
public final class HelixEffect extends ActiveEffect {

    private static final int PER = 9;

    private final LivingEntity target;
    private final Model model;
    private final Part[][] strands = new Part[2][PER];
    private final float height;
    private final int life;

    public HelixEffect(AstraxSkillWeapon plugin, LivingEntity target, Material m1, Material m2, Color main, Color accent,
                       float height, int life) {
        super(plugin, target);
        this.target = target;
        this.height = height;
        this.life = Math.max(10, life);
        model = new Model(plugin, target.getLocation());
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < PER; i++) {
                strands[s][i] = model.block(s == 0 ? m1 : m2).glow(s == 0 ? main : accent);
            }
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
        double env = p > 0.75 ? (1 - p) / 0.25 : 1.0;
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < PER; i++) {
                double u = ((age * 0.045 + i / (double) PER) % 1.0);
                double a = u * Math.PI * 4 + s * Math.PI + age * 0.3;
                double r = 0.95 + 0.35 * Math.sin(u * Math.PI);
                float sz = (float) (0.22 * Math.sin(u * Math.PI) * env + 0.01);
                strands[s][i].at((float) (Math.cos(a) * r), (float) (u * height), (float) (Math.sin(a) * r))
                        .size(sz, sz * 2.4f, sz).rot(new Quaternionf().rotationXYZ((float) (age * 0.4 + i), (float) a, 0.5f));
            }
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
